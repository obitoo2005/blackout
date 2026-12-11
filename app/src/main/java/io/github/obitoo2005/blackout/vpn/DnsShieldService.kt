package io.github.obitoo2005.blackout.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.obitoo2005.blackout.BlackoutApp
import io.github.obitoo2005.blackout.MainActivity
import io.github.obitoo2005.blackout.R
import io.github.obitoo2005.blackout.core.BlockStore
import io.github.obitoo2005.blackout.core.FilterState
import io.github.obitoo2005.blackout.core.Settings
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * DNS-only VPN. Only the virtual DNS resolver address (10.111.222.2) is routed
 * into the tunnel, so ordinary traffic never passes through a remote server.
 *
 * Allowed queries are resolved upstream over UDP; blocked names get a sinkhole
 * answer (0.0.0.0 / ::) before they ever touch the network.
 */
class DnsShieldService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null
    private var reader: Thread? = null
    private var resolverPool: ExecutorService? = null

    @Volatile
    private var active = false

    @Volatile
    private var tunInput: FileInputStream? = null

    @Volatile
    private var tunOutput: FileOutputStream? = null

    private lateinit var settings: Settings
    private lateinit var store: BlockStore

    private val outputLock = Any()
    private var notificationCounter = 0

    override fun onCreate() {
        super.onCreate()
        settings = Settings.get(this)
        store = (application as BlackoutApp).blockStore
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat(
            buildNotification(
                title = "Arming Blackout",
                text = "Starting the local DNS firewall",
            ),
        )

        if (tunInterface != null) return START_STICKY

        FilterState.starting.value = true
        FilterState.clearError()

        val tunnel = try {
            buildTunnel()
        } catch (e: Exception) {
            Log.e(TAG, "Could not establish VPN", e)
            null
        } ?: run {
            FilterState.fail("Android did not allow the VPN to start. Check VPN permission and any other active VPN.")
            stopSelf()
            return START_NOT_STICKY
        }

        tunInterface = tunnel
        active = true
        settings.wasRunning = true
        resolverPool = Executors.newFixedThreadPool(4) { runnable ->
            Thread(runnable, "blackout-resolver").apply { isDaemon = true }
        }

        val input = FileInputStream(tunnel.fileDescriptor)
        val output = FileOutputStream(tunnel.fileDescriptor)
        tunInput = input
        tunOutput = output

        FilterState.resetSession()
        FilterState.running.value = true
        FilterState.starting.value = false
        updateNotification()

        reader = Thread({ pump(input, output) }, "blackout-dns").apply {
            isDaemon = true
            start()
        }

        return START_STICKY
    }

    private fun buildTunnel(): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession(getString(R.string.vpn_session_name))
            .setMtu(1500)
            .addAddress(TUN_ADDRESS, 32)
            .addDnsServer(DNS_ADDRESS)
            .addRoute(DNS_ADDRESS, 32)
            .setBlocking(true)
            .setConfigureIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        return builder.establish()
    }

    private fun pump(input: FileInputStream, output: FileOutputStream) {
        val buffer = ByteArray(65_535)
        try {
            while (active) {
                val length = try {
                    input.read(buffer)
                } catch (e: IOException) {
                    break
                }
                if (length <= 0) continue
                try {
                    handlePacket(buffer, length, output)
                } catch (e: Exception) {
                    Log.w(TAG, "Skipped malformed packet", e)
                }
            }
        } finally {
            if (active) {
                FilterState.fail("The DNS tunnel stopped unexpectedly.")
                stopSelf()
            }
        }
    }

    private fun handlePacket(buffer: ByteArray, length: Int, output: FileOutputStream) {
        if (length < 28) return
        val version = (buffer[0].toInt() ushr 4) and 0x0F
        if (version != 4) return
        val headerLength = (buffer[0].toInt() and 0x0F) * 4
        if (headerLength < 20 || length < headerLength + 8) return
        if ((buffer[9].toInt() and 0xFF) != 17) return // UDP only

        val totalLength = readU16(buffer, 2)
        if (totalLength < headerLength + 8 || totalLength > length) return
        val dstPort = readU16(buffer, headerLength + 2)
        if (dstPort != 53) return
        val udpLength = readU16(buffer, headerLength + 4)
        if (udpLength < 8 || headerLength + udpLength > totalLength) return

        val payloadStart = headerLength + 8
        val payloadEnd = headerLength + udpLength
        val query = buffer.copyOfRange(payloadStart, payloadEnd)
        val question = DnsPacket.parseQuery(query) ?: return

        FilterState.recordQuery()

        val clientIp = buffer.copyOfRange(12, 16)
        val sourcePort = readU16(buffer, headerLength)
        val serverIp = buffer.copyOfRange(16, 20)

        if (store.isBlocked(question.name)) {
            val response = DnsPacket.blockedResponse(query, question)
            writeResponse(output, response, clientIp, sourcePort, serverIp)
            onBlocked(question.name)
        } else {
            forwardQuery(output, query, question, clientIp, sourcePort, serverIp)
        }
    }

    private fun forwardQuery(
        output: FileOutputStream,
        query: ByteArray,
        question: DnsQuestion,
        clientIp: ByteArray,
        clientPort: Int,
        serverIp: ByteArray,
    ) {
        val executor = resolverPool ?: return
        executor.execute {
            val response = resolveUpstream(query)
                ?: DnsPacket.servfailResponse(query, question)
            if (!active) return@execute
            try {
                writeResponse(output, response, clientIp, clientPort, serverIp)
            } catch (e: IOException) {
                Log.w(TAG, "Could not deliver DNS response", e)
            }
        }
    }

    private fun resolveUpstream(query: ByteArray): ByteArray? {
        val packet = DatagramPacket(query, query.size)
        for (upstream in UPSTREAMS) {
            val socket = DatagramSocket()
            try {
                if (!protect(socket)) continue
                socket.soTimeout = 2000
                packet.address = InetAddress.getByName(upstream)
                packet.port = 53
                socket.send(packet)

                val responseBuffer = ByteArray(8192)
                val response = DatagramPacket(responseBuffer, responseBuffer.size)
                socket.receive(response)
                if (response.length >= 12) {
                    return responseBuffer.copyOf(response.length)
                }
            } catch (e: Exception) {
                Log.d(TAG, "Resolver $upstream did not answer", e)
            } finally {
                socket.close()
            }
        }
        return null
    }

    private fun writeResponse(
        output: FileOutputStream,
        dnsPayload: ByteArray,
        clientIp: ByteArray,
        clientPort: Int,
        serverIp: ByteArray,
    ) {
        val udpLength = 8 + dnsPayload.size
        val totalLength = 20 + udpLength
        val packet = ByteArray(totalLength)
        packet[0] = 0x45
        writeU16(packet, 2, totalLength)
        writeU16(packet, 4, 0)
        writeU16(packet, 6, 0)
        packet[8] = 64
        packet[9] = 17
        System.arraycopy(serverIp, 0, packet, 12, 4)
        System.arraycopy(clientIp, 0, packet, 16, 4)
        writeU16(packet, 10, ipChecksum(packet, 0, 20))

        writeU16(packet, 20, 53)
        writeU16(packet, 22, clientPort)
        writeU16(packet, 24, udpLength)
        writeU16(packet, 26, 0)
        System.arraycopy(dnsPayload, 0, packet, 28, dnsPayload.size)

        synchronized(outputLock) {
            output.write(packet)
        }
    }

    private fun onBlocked(host: String) {
        FilterState.recordBlocked(host)
        notificationCounter++
        if (notificationCounter % 15 == 1) {
            updateNotification()
        }
    }

    private fun updateNotification() {
        val blocked = FilterState.blocked.value
        val text = if (blocked == 0L) {
            "Watching DNS on this device"
        } else {
            "$blocked request${if (blocked == 1L) "" else "s"} stopped this session"
        }
        try {
            NotificationManagerCompat.from(this)
                .notify(NOTIFICATION_ID, buildNotification("Blackout is on", text))
        } catch (e: SecurityException) {
            Log.d(TAG, "Notification permission unavailable", e)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            2,
            Intent(this, DnsShieldService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop", stop)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
        }
    }

    override fun onRevoke() {
        FilterState.fail("VPN access was revoked. Turn Blackout back on to continue.")
        stopSelf()
    }

    override fun onDestroy() {
        active = false
        FilterState.running.value = false
        FilterState.starting.value = false
        settings.wasRunning = false
        resolverPool?.shutdownNow()
        resolverPool = null
        try {
            tunInput?.close()
        } catch (_: Exception) {
        }
        try {
            tunOutput?.close()
        } catch (_: Exception) {
        }
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInput = null
        tunOutput = null
        tunInterface = null
        reader?.interrupt()
        reader = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DnsShield"
        private const val ACTION_STOP = "io.github.obitoo2005.blackout.action.STOP"
        private const val CHANNEL_ID = "blackout_status"
        private const val NOTIFICATION_ID = 0xB1AC
        private const val TUN_ADDRESS = "10.111.222.1"
        private const val DNS_ADDRESS = "10.111.222.2"

        private val UPSTREAMS = listOf("1.1.1.1", "1.0.0.1", "8.8.8.8")

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, DnsShieldService::class.java),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DnsShieldService::class.java))
        }
    }
}

private fun readU16(data: ByteArray, offset: Int): Int =
    ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

private fun writeU16(data: ByteArray, offset: Int, value: Int) {
    data[offset] = ((value ushr 8) and 0xFF).toByte()
    data[offset + 1] = (value and 0xFF).toByte()
}

private fun ipChecksum(data: ByteArray, offset: Int, length: Int): Int {
    var sum = 0
    var i = 0
    while (i < length) {
        sum += ((data[offset + i].toInt() and 0xFF) shl 8) or
            (data[offset + i + 1].toInt() and 0xFF)
        i += 2
    }
    while ((sum ushr 16) != 0) {
        sum = (sum and 0xFFFF) + (sum ushr 16)
    }
    return sum.inv() and 0xFFFF
}

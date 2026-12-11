package io.github.obitoo2005.blackout.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import io.github.obitoo2005.blackout.core.Settings

/**
 * Brings the firewall back after a reboot, but only if the user left it on and
 * the VPN consent is still valid. No consent => no background start.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val settings = Settings.get(context)
        if (!settings.wasRunning || !settings.autoStart) return
        try {
            if (VpnService.prepare(context) != null) return
            DnsShieldService.start(context)
        } catch (e: Exception) {
            Log.w("BlackoutBoot", "Could not restart the firewall after boot", e)
        }
    }
}

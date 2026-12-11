package io.github.obitoo2005.blackout.core

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ListSource(
    val id: String,
    val title: String,
    val description: String,
    val url: String,
)

object ListCatalog {
    val sources = listOf(
        ListSource(
            id = "stevenblack",
            title = "StevenBlack Unified",
            description = "Ads, trackers and malware hosts",
            url = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        ),
        ListSource(
            id = "adaway",
            title = "AdAway",
            description = "Community mobile-ad host list",
            url = "https://adaway.org/hosts.txt",
        ),
        ListSource(
            id = "1hosts",
            title = "1Hosts Lite",
            description = "Broad, lightweight tracker coverage",
            url = "https://raw.githubusercontent.com/badmojr/1Hosts/master/Lite/hosts.txt",
        ),
        ListSource(
            id = "kadhosts",
            title = "KADhosts",
            description = "Polish community ad & tracking list",
            url = "https://raw.githubusercontent.com/PolishFiltersTeam/KADhosts/master/KADhosts.txt",
        ),
    )
}

/**
 * Owns the domain rules. The built-in seed is always active; optional lists are
 * downloaded by the user and cached as plain text. All matching is local.
 */
class BlockStore(context: Context, private val settings: Settings) {

    private val appContext = context.applicationContext
    private val listsDir = File(appContext.filesDir, "lists").apply { mkdirs() }
    private val bundled = HashSet<String>(512)
    private val downloaded = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    @Volatile
    private var blockedSnapshot: Set<String> = emptySet()

    @Volatile
    private var allowSnapshot: Set<String> = emptySet()

    val ruleCount = MutableStateFlow(0)
    val seedCount = MutableStateFlow(0)
    val syncing = MutableStateFlow(false)
    val syncMessage = MutableStateFlow<String?>(null)
    val sourceCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val updatedAt = MutableStateFlow<Map<String, Long>>(emptyMap())
    val allowlistState = MutableStateFlow<List<String>>(emptyList())

    init {
        loadSeed()
        rebuild()
        Thread {
            loadCachedLists()
            rebuild()
        }.apply {
            name = "blackout-list-loader"
            isDaemon = true
            start()
        }
    }

    /** True when the hostname, or any parent domain, is on an active list. */
    fun isBlocked(host: String): Boolean {
        var name = host.lowercase(Locale.ROOT).trim('.')
        if (name.isEmpty()) return false
        val blocks = blockedSnapshot
        val allows = allowSnapshot
        while (true) {
            if (name in allows) return false
            if (name in blocks) return true
            val dot = name.indexOf('.')
            if (dot < 0) return false
            name = name.substring(dot + 1)
        }
    }

    fun setSourceEnabled(id: String, enabled: Boolean) {
        settings.setSourceEnabled(id, enabled)
        rebuild()
    }

    fun addToAllowlist(raw: String): String? {
        val domain = normalizeDomain(raw) ?: return null
        val next = settings.allowlist().toMutableSet().apply { add(domain) }
        settings.setAllowlist(next)
        rebuild()
        return domain
    }

    fun removeFromAllowlist(domain: String) {
        val next = settings.allowlist().toMutableSet().apply { remove(domain) }
        settings.setAllowlist(next)
        rebuild()
    }

    fun refresh() = rebuild()

    /**
     * Downloads every enabled source in sequence. Failures leave the previous
     * cached copy in place. Returns the number of lists that were refreshed.
     */
    suspend fun updateAll(): Int {
        if (syncing.value) return 0
        syncing.value = true
        var refreshed = 0
        var failed = 0
        try {
            val enabled = ListCatalog.sources.filter { settings.isSourceEnabled(it.id) }
            if (enabled.isEmpty()) {
                syncMessage.value = "All extra lists are off — the built-in seed stays active."
                return 0
            }
            for (source in enabled) {
                syncMessage.value = "Fetching ${source.title}…"
                try {
                    val domains = download(source)
                    try {
                        saveCache(source.id, domains)
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not cache list ${source.id}", e)
                    }
                    downloaded[source.id] = domains
                    settings.setLastUpdated(source.id, System.currentTimeMillis())
                    refreshed++
                    rebuild()
                } catch (e: Exception) {
                    Log.w(TAG, "List download failed: ${source.id}", e)
                    failed++
                }
            }
            syncMessage.value = when {
                refreshed > 0 && failed == 0 ->
                    "Refreshed $refreshed list${if (refreshed == 1) "" else "s"} · " +
                        "${ruleCount.value} rules armed"
                refreshed > 0 ->
                    "$refreshed refreshed, $failed failed. Old copies kept."
                else -> "Could not reach the list servers. Old copies kept."
            }
            return refreshed
        } finally {
            syncing.value = false
        }
    }

    private fun loadSeed() {
        try {
            appContext.assets.open("blocklist.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { parseLine(it, bundled) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not load the bundled seed list", e)
        }
        seedCount.value = bundled.size
    }

    private fun loadCachedLists() {
        for (source in ListCatalog.sources) {
            val file = cacheFile(source.id)
            if (!file.isFile) continue
            val domains = HashSet<String>(4096)
            try {
                file.bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.forEach { parseLine(it, domains) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not read cached list ${source.id}", e)
                continue
            }
            if (domains.isNotEmpty()) downloaded[source.id] = domains
        }
    }

    private fun rebuild() {
        val expected = bundled.size + downloaded.values.sumOf { it.size }
        val active = HashSet<String>(expected)
        active.addAll(bundled)
        for (source in ListCatalog.sources) {
            if (settings.isSourceEnabled(source.id)) {
                downloaded[source.id]?.let { active.addAll(it) }
            }
        }
        blockedSnapshot = active
        val allowed = settings.allowlist()
        allowSnapshot = allowed
        allowlistState.value = allowed.sorted()
        ruleCount.value = active.size
        sourceCounts.value = downloaded.mapValues { it.value.size }
        updatedAt.value = ListCatalog.sources.associate { it.id to settings.lastUpdated(it.id) }
    }

    private suspend fun download(source: ListSource): Set<String> = withContext(Dispatchers.IO) {
        val connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty(
                "User-Agent",
                "Blackout/1.0 (Android; +https://github.com/obitoo2005/blackout)",
            )
            setRequestProperty("Accept", "text/plain, */*")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("HTTP $status")
            val result = HashSet<String>(4096)
            connection.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    if (result.size < MAX_RULES_PER_SOURCE) parseLine(line, result)
                }
            }
            if (result.size < 10) throw IOException("List looked empty (${result.size} rules)")
            result
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun saveCache(id: String, domains: Set<String>) = withContext(Dispatchers.IO) {
        val target = cacheFile(id)
        val temp = File(target.parentFile, "$id.tmp")
        temp.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write("# Blackout cached list\n")
            for (domain in domains) {
                writer.write(domain)
                writer.write("\n")
            }
        }
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) throw IOException("Could not save cache")
        }
    }

    private fun cacheFile(id: String) = File(listsDir, "$id.txt")

    private fun parseLine(raw: String, out: MutableSet<String>) {
        var line = raw.trim()
        if (line.isEmpty()) return
        if (line.startsWith("#") || line.startsWith("!") || line.startsWith(";")) return
        val comment = line.indexOf('#')
        if (comment >= 0) line = line.substring(0, comment).trim()
        if (line.isEmpty()) return

        var candidate: String
        if (line.startsWith("||")) {
            candidate = line.removePrefix("||").substringBefore('^').substringBefore('$').trim()
        } else {
            val fields = line.split(WHITESPACE, limit = 2)
            candidate = if (
                fields.size == 2 &&
                fields[0] in HOSTS_PREFIXES
            ) {
                fields[1].trim().substringBefore(' ').substringBefore('\t')
            } else {
                fields[0].trim()
            }
        }

        candidate = candidate
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .trim()
            .trim('.')
            .lowercase(Locale.ROOT)
        val normalized = normalizeDomain(candidate) ?: return
        out.add(normalized)
    }

    companion object {
        private const val TAG = "BlockStore"
        private const val MAX_RULES_PER_SOURCE = 400_000

        private val WHITESPACE = Regex("\\s+")
        private val HOSTS_PREFIXES = setOf("0.0.0.0", "127.0.0.1", "::1", "::", "255.255.255.255")
        private val DOMAIN_REGEX = Regex(
            "^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?" +
                "(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$",
        )

        fun normalizeDomain(input: String): String? {
            var value = input.trim().lowercase(Locale.ROOT)
            if (value.isEmpty()) return null
            value = value
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore(':')
                .trim()
                .trim('.')
            if (value.isEmpty() || value.length > 253 || !value.contains('.')) return null
            if (!DOMAIN_REGEX.matches(value)) return null
            val labels = value.split('.')
            if (labels.any { it.isEmpty() }) return null
            if (labels.last().all(Char::isDigit)) return null
            if (labels.all { label -> label.all(Char::isDigit) }) return null
            return value
        }
    }
}

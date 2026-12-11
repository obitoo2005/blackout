package io.github.obitoo2005.blackout.core

import kotlinx.coroutines.flow.MutableStateFlow
import java.util.ArrayDeque

data class BlockedEntry(val host: String, val at: Long)

/**
 * In-memory state shared between the VPN service and the UI. Everything here
 * is intentionally ephemeral: no history is written to disk.
 */
object FilterState {
    private const val MAX_LOG = 80

    val running = MutableStateFlow(false)
    val starting = MutableStateFlow(false)
    val blocked = MutableStateFlow(0L)
    val queries = MutableStateFlow(0L)
    val recent = MutableStateFlow<List<BlockedEntry>>(emptyList())
    val error = MutableStateFlow<String?>(null)

    private val log = ArrayDeque<BlockedEntry>()

    fun resetSession() {
        blocked.value = 0L
        queries.value = 0L
        synchronized(log) {
            log.clear()
            recent.value = emptyList()
        }
    }

    fun recordQuery() {
        queries.value += 1
    }

    fun recordBlocked(host: String) {
        blocked.value += 1
        val entry = BlockedEntry(host, System.currentTimeMillis())
        synchronized(log) {
            log.addFirst(entry)
            while (log.size > MAX_LOG) log.removeLast()
            recent.value = log.toList()
        }
    }

    fun fail(message: String) {
        running.value = false
        starting.value = false
        error.value = message
    }

    fun clearError() {
        error.value = null
    }
}

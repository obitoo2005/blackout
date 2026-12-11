package io.github.obitoo2005.blackout.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Small typed wrapper around SharedPreferences. All state is local to the
 * device; there is no account and no server-side sync.
 */
class Settings private constructor(private val prefs: SharedPreferences) {

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    /** Re-arm the firewall after a reboot. Only used if the user left it on. */
    var autoStart: Boolean
        get() = prefs.getBoolean(KEY_AUTOSTART, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTOSTART, value).apply()

    /**
     * True while the user wants protection. Written by the VPN service so the
     * boot receiver knows whether it should come back up.
     */
    var wasRunning: Boolean
        get() = prefs.getBoolean(KEY_WAS_RUNNING, false)
        set(value) = prefs.edit().putBoolean(KEY_WAS_RUNNING, value).apply()

    fun isSourceEnabled(id: String): Boolean =
        prefs.getBoolean("source_enabled_$id", true)

    fun setSourceEnabled(id: String, enabled: Boolean) {
        prefs.edit().putBoolean("source_enabled_$id", enabled).apply()
    }

    fun lastUpdated(id: String): Long = prefs.getLong("source_updated_$id", 0L)

    fun setLastUpdated(id: String, timestamp: Long) {
        prefs.edit().putLong("source_updated_$id", timestamp).apply()
    }

    fun allowlist(): Set<String> =
        prefs.getStringSet(KEY_ALLOWLIST, emptySet())?.toSet() ?: emptySet()

    fun setAllowlist(domains: Set<String>) {
        prefs.edit().putStringSet(KEY_ALLOWLIST, domains).apply()
    }

    companion object {
        private const val FILE = "blackout_settings"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_AUTOSTART = "auto_start"
        private const val KEY_WAS_RUNNING = "was_running"
        private const val KEY_ALLOWLIST = "allowlist"

        @Volatile
        private var instance: Settings? = null

        fun get(context: Context): Settings =
            instance ?: synchronized(this) {
                instance ?: Settings(
                    context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE),
                ).also { instance = it }
            }
    }
}

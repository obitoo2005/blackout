package io.github.obitoo2005.blackout.core

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AuditApp(
    val label: String,
    val packageName: String,
    val permissions: List<String>,
    val isSystem: Boolean,
)

/**
 * Local-only audit of dangerous permissions held by installed apps. Android
 * does not let an ordinary app revoke another app's permissions, so the UI
 * links each result to the system settings page.
 */
object PermissionAuditor {

    private val watched = listOf(
        Manifest.permission.RECORD_AUDIO to "Microphone",
        Manifest.permission.CAMERA to "Camera",
        Manifest.permission.ACCESS_FINE_LOCATION to "Location",
        Manifest.permission.ACCESS_COARSE_LOCATION to "Location",
        Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Background location",
        Manifest.permission.READ_CONTACTS to "Contacts",
        Manifest.permission.READ_SMS to "SMS",
        Manifest.permission.READ_CALL_LOG to "Call log",
        Manifest.permission.BODY_SENSORS to "Body sensors",
        Manifest.permission.ACTIVITY_RECOGNITION to "Activity",
        Manifest.permission.READ_PHONE_STATE to "Phone state",
        Manifest.permission.READ_CALENDAR to "Calendar",
    )

    suspend fun scan(context: Context): List<AuditApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val found = ArrayList<AuditApp>()
        for (pkg in packages) {
            if (pkg.packageName == context.packageName) continue
            val requested = pkg.requestedPermissions ?: continue
            val granted = LinkedHashSet<String>()
            for ((permission, label) in watched) {
                if (permission !in requested) continue
                val state = try {
                    pm.checkPermission(permission, pkg.packageName)
                } catch (_: Exception) {
                    PackageManager.PERMISSION_DENIED
                }
                if (state == PackageManager.PERMISSION_GRANTED) granted.add(label)
            }
            if (granted.isEmpty()) continue
            if ("Location" in granted) {
                // Precise and approximate share one UI chip.
                granted.remove("Location")
                granted.add("Location")
            }
            val appInfo = pkg.applicationInfo ?: continue
            val label = appInfo.loadLabel(pm)?.toString()?.trim()
                .takeUnless { it.isNullOrEmpty() }
                ?: pkg.packageName
            found.add(
                AuditApp(
                    label = label,
                    packageName = pkg.packageName,
                    permissions = granted.toList(),
                    isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                ),
            )
        }
        found.sortedWith(
            compareByDescending<AuditApp> { it.permissions.size }
                .thenBy { it.label.lowercase() },
        )
    }
}

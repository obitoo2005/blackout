package io.github.obitoo2005.blackout.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings

object SystemLinks {
    const val GITHUB_URL = "https://github.com/obitoo2005/blackout"

    fun bluetooth(context: Context) {
        openIntent(
            context,
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            "Bluetooth settings are not available.",
        )
    }

    fun location(context: Context) {
        openIntent(
            context,
            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
            "Location settings are not available.",
        )
    }

    fun ads(context: Context) {
        try {
            context.startActivity(
                Intent("com.google.android.gms.settings.ADS_PRIVACY")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
            openUrl(context, "https://adssettings.google.com/")
        }
    }

    fun privacyDashboard(context: Context) {
        val candidates = listOf(
            "android.settings.PRIVACY_DASHBOARD",
            "android.settings.PRIVACY_SETTINGS",
            Settings.ACTION_SECURITY_SETTINGS,
            Settings.ACTION_SETTINGS,
        )
        for (action in candidates) {
            try {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
                // try the next one
            }
        }
        openIntent(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun vpnSettings(context: Context) {
        openIntent(
            context,
            Intent(Settings.ACTION_VPN_SETTINGS),
            "VPN settings are not available.",
        )
    }

    fun appSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        ).setData(android.net.Uri.fromParts("package", context.packageName, null))
        openIntent(context, intent, "App settings are not available.")
    }

    fun openAppDetails(context: Context, packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        ).setData(android.net.Uri.fromParts("package", packageName, null))
        openIntent(context, intent, "Could not open that app's settings.")
    }
}

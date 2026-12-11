package io.github.obitoo2005.blackout.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.obitoo2005.blackout.BuildConfig
import io.github.obitoo2005.blackout.core.Settings

@Composable
fun GuideScreen() {
    val context = LocalContext.current
    val settings = remember { Settings.get(context) }
    var autoStart by remember { mutableStateOf(settings.autoStart) }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsGranted = granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        PageHeader(
            kicker = "guide",
            title = "Field manual",
            subtitle = "How the local firewall works, how to keep it alive, and what it honestly cannot do.",
        )
        Spacer(Modifier.height(22.dp))

        QuietCard {
            SectionLabel("How it works")
            Spacer(Modifier.height(13.dp))
            Step(
                number = "01",
                title = "Only DNS takes the tunnel",
                body = "Blackout registers a VPN with a single route: a virtual resolver. " +
                    "Your browsing and app traffic never pass through it.",
            )
            Step(
                number = "02",
                title = "Names die before connections",
                body = "A blocked domain gets 0.0.0.0 or :: straight back from the phone. " +
                    "Allowed lookups go to Cloudflare 1.1.1.1, with Google DNS as fallback.",
            )
            Step(
                number = "03",
                title = "No account, no server",
                body = "Rules are merged and matched on-device. There is no remote filtering " +
                    "backend and no profile to log into.",
                last = true,
            )
        }

        Spacer(Modifier.height(12.dp))
        QuietCard {
            SectionLabel("Keep it armed")
            Spacer(Modifier.height(6.dp))
            GuideAction(
                title = "Always-on VPN",
                body = "Android → Network → VPN → Blackout, then enable Always-on. Leave " +
                    "'Block connections without VPN' off — Blackout routes only DNS, so lockdown " +
                    "would cut your internet.",
                action = "Open",
                onClick = { SystemLinks.vpnSettings(context) },
            )
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(vertical = 12.dp))
            GuideAction(
                title = "Notifications",
                body = when {
                    Build.VERSION.SDK_INT < 33 -> "Not needed on this Android version."
                    notificationsGranted -> "Allowed. The live status notification can appear."
                    else -> "Needed for the ongoing status notification. Filtering works without it."
                },
                action = if (notificationsGranted || Build.VERSION.SDK_INT < 33) "Settings" else "Allow",
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33 && !notificationsGranted) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        SystemLinks.appSettings(context)
                    }
                },
            )
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(vertical = 12.dp))
            GuideAction(
                title = "Battery",
                body = "Aggressive OEM battery savers can stop long-running services. Set " +
                    "Blackout to unrestricted in app settings.",
                action = "Open",
                onClick = { SystemLinks.appSettings(context) },
            )
            HorizontalDivider(color = Hairline, modifier = Modifier.padding(vertical = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = "Restart after reboot", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Only when you left protection on and the system still allows the VPN.",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = autoStart,
                    onCheckedChange = {
                        autoStart = it
                        settings.autoStart = it
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF0A1205),
                        checkedTrackColor = Acid,
                        checkedBorderColor = Acid,
                        uncheckedThumbColor = Muted,
                        uncheckedTrackColor = Color(0xFF1A2420),
                        uncheckedBorderColor = Hairline,
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        QuietCard(borderColor = Danger.copy(alpha = 0.28f)) {
            SectionLabel("Honest limits", danger = true)
            Spacer(Modifier.height(11.dp))
            Limit("No silent Bluetooth, location or permission flipping. Android needs your tap — or device-owner powers.")
            Limit("Apps with their own DoH/DoT resolver, or hardcoded IPs, walk around the DNS layer.")
            Limit("First-party and CNAME-cloaked trackers can slip past host lists.")
            Limit("A blocked domain can occasionally break a legitimate feature. Add it to the allowlist.")
            Limit("This is a DNS firewall, not a packet-level tracker blocker.", last = true)
        }

        Spacer(Modifier.height(12.dp))
        QuietCard {
            SectionLabel("Data")
            Spacer(Modifier.height(10.dp))
            Text(
                text = "No analytics. No crash SDK. No account. Blackout only talks to the list " +
                    "servers you request, the upstream DNS resolver, and GitHub if you open the source link.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            GuideAction(
                title = "Source code & docs",
                body = "github.com/obitoo2005/blackout",
                action = "Open",
                onClick = { openUrl(context, SystemLinks.GITHUB_URL) },
            )
        }

        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .background(Acid, CircleShape),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "BLACKOUT ${BuildConfig.VERSION_NAME} · NO TELEMETRY",
                color = Muted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Built to be boring. No login, no growth loops, no nonsense.",
            color = Muted.copy(alpha = 0.8f),
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionLabel(text: String, danger: Boolean = false) {
    Text(
        text = text.uppercase(),
        color = if (danger) Danger else Acid,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
    )
}

@Composable
private fun Step(number: String, title: String, body: String, last: Boolean = false) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = number,
            color = Acid,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
            modifier = Modifier.width(28.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                text = body,
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!last) Spacer(Modifier.height(13.dp))
        }
    }
}

@Composable
private fun GuideAction(
    title: String,
    body: String,
    action: String,
    onClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                text = body,
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onClick) {
            Text(text = action, color = Acid)
        }
    }
}

@Composable
private fun Limit(text: String, last: Boolean = false) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .background(Danger, CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = text,
                color = Paper,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!last) Spacer(Modifier.height(9.dp))
        }
    }
}

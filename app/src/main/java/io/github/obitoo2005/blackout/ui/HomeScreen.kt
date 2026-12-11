package io.github.obitoo2005.blackout.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.obitoo2005.blackout.VpnController
import io.github.obitoo2005.blackout.core.BlockedEntry
import io.github.obitoo2005.blackout.core.FilterState

@Composable
fun HomeScreen(vpn: VpnController, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    val running by FilterState.running.collectAsState()
    val starting by FilterState.starting.collectAsState()
    val blocked by FilterState.blocked.collectAsState()
    val queries by FilterState.queries.collectAsState()
    val recent by FilterState.recent.collectAsState()
    val error by FilterState.error.collectAsState()

    val statusColor = when {
        running -> Acid
        starting -> Ice
        else -> Muted
    }
    val statusText = when {
        running -> "Live"
        starting -> "Arming"
        else -> "Off"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BlackoutWordmark()
            Spacer(Modifier.weight(1f))
            StatusPill(text = statusText, color = statusColor)
        }

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF111C13), Color(0xFF080E0B)),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (running) Acid.copy(alpha = 0.45f) else Hairline,
                            Hairline,
                            Hairline,
                        ),
                    ),
                    shape = RoundedCornerShape(28.dp),
                )
                .padding(20.dp),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Acid.copy(alpha = if (running) 0.13f else 0.04f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.10f),
                        radius = size.width * 0.72f,
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                )
            }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (running) "Sinkhole active" else if (starting) "Connecting" else "Standby",
                        color = statusColor,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "LOCAL · NO ROOT",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                        ),
                    )
                }

                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (running || starting) "Silence\nis on." else "You are\nexposed.",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 36.sp,
                                lineHeight = 38.sp,
                                letterSpacing = (-1.2).sp,
                            ),
                            color = Paper,
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(
                            text = if (running || starting) {
                                "Ad and tracker domains are dying before they load."
                            } else {
                                "One switch. One Android consent prompt. Then it runs itself."
                            },
                            color = Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    ShieldMark(active = running, modifier = Modifier.size(104.dp))
                }

                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabeledValue(
                        label = "Blocked · session",
                        value = formatCompact(blocked),
                        valueColor = if (blocked > 0) Acid else Paper,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(42.dp)
                            .background(Hairline),
                    )
                    Spacer(Modifier.width(20.dp))
                    LabeledValue(
                        label = "DNS lookups",
                        value = formatCompact(queries),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = Hairline)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (running || starting) "PROTECTION ON" else "PROTECTION OFF",
                            color = statusColor,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = when {
                                starting -> "Waiting for Android…"
                                running -> "Filtering DNS on this device"
                                else -> "Tap the switch to arm"
                            },
                            color = Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Switch(
                        checked = running || starting,
                        onCheckedChange = {
                            if (running || starting) vpn.disable() else vpn.enable()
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
        }

        if (error != null) {
            Spacer(Modifier.height(14.dp))
            QuietCard(borderColor = Danger.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "VPN DID NOT START",
                            color = Danger,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = error.orEmpty(),
                            color = Paper,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    TextButton(onClick = { FilterState.clearError() }) {
                        Text(text = "Dismiss", color = Muted)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = "MANUAL SWITCHES",
            color = Acid,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "Android won't let an app flip these. One tap takes you there.",
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(
                code = "BT",
                title = "Bluetooth",
                subtitle = "Kill it when you're not using it",
                onClick = { SystemLinks.bluetooth(context) },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                code = "LOC",
                title = "Location",
                subtitle = "Scanning, history & access",
                onClick = { SystemLinks.location(context) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(
                code = "AD",
                title = "Ad settings",
                subtitle = "Reset your advertising ID",
                onClick = { SystemLinks.ads(context) },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                code = "PVT",
                title = "Privacy dashboard",
                subtitle = "See who used mic & camera",
                onClick = { SystemLinks.privacyDashboard(context) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "BLOCKED JUST NOW",
                color = Acid,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatNumber(blocked),
                color = Muted,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Spacer(Modifier.height(10.dp))
        RecentBlockedCard(recent)

        Spacer(Modifier.height(20.dp))
        QuietCard(modifier = Modifier.clickable(onClick = onOpenGuide)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "KEEP IT ARMED",
                        color = Acid,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Always-on VPN & reboot survival",
                        color = Paper,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Open the field guide",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(text = "→", color = Acid, fontSize = 20.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Blackout filters DNS locally. It can't read encrypted traffic, force apps " +
                "that ignore the VPN, or flip system radios. The audit tab shows who still has access.",
            color = Muted.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun RecentBlockedCard(entries: List<BlockedEntry>) {
    QuietCard {
        if (entries.isEmpty()) {
            Text(
                text = "Nothing blocked yet. Open an app and watch this list flicker.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            return@QuietCard
        }
        entries.take(5).forEachIndexed { index, entry ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(5.dp)
                        .background(Acid, RoundedCornerShape(50)),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = entry.host,
                    color = Paper,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = formatClock(entry.at),
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                )
            }
            if (index < minOf(entries.size, 5) - 1) {
                HorizontalDivider(
                    color = Hairline,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
        }
    }
}

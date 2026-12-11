package io.github.obitoo2005.blackout.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingScreen(onStart: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1710), Ink, Ink),
                ),
            )
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BlackoutWordmark()
            Spacer(Modifier.weight(1f))
            Text(
                text = "v1.0",
                color = Muted,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
        }

        Spacer(Modifier.height(40.dp))
        ShieldMark(active = true, modifier = Modifier.size(116.dp))
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Your phone talks.\nBlackout makes it stop.",
            style = MaterialTheme.typography.displayMedium,
            color = Paper,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "A local DNS firewall that kills ad, tracker and telemetry domains " +
                "before they resolve. One button, no account, no remote server for your traffic.",
            color = Muted,
            style = MaterialTheme.typography.bodyLarge,
        )

        Spacer(Modifier.height(30.dp))
        QuietCard {
            InfoRow("Blocks ads, trackers and analytics across every app — not just the browser.")
            InfoRow("Runs entirely on this device through Android's VPN slot. Your traffic is not routed anywhere.")
            InfoRow("Shows which apps still hold the microphone, camera and location keys.")
            InfoRow("Free and open source. No telemetry, no ad SDK, no login.")
        }

        Spacer(Modifier.height(14.dp))
        QuietCard(borderColor = Danger.copy(alpha = 0.30f)) {
            Text(
                text = "HONEST LIMITS",
                color = Danger,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = "Android does not allow one app to switch off Bluetooth, close another " +
                    "app's microphone, or revoke its permissions. Blackout gives you one-tap " +
                    "shortcuts and an on-device permission audit for those. It also cannot " +
                    "filter apps that bypass the system resolver with their own DoH/DoT service.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Acid,
                contentColor = Color(0xFF0A1205),
            ),
        ) {
            Text(
                text = "Arm Blackout",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Explore first", color = Muted)
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Allowed DNS lookups are resolved by Cloudflare 1.1.1.1 (Google DNS as fallback). " +
                "Blocked names never leave this phone. You can change this later by editing the app.",
            color = Muted.copy(alpha = 0.8f),
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(18.dp))
    }
}

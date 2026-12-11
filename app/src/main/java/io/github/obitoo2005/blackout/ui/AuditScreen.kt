package io.github.obitoo2005.blackout.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.obitoo2005.blackout.core.AuditApp
import io.github.obitoo2005.blackout.core.PermissionAuditor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AuditApp>?>(null) }
    var scanning by remember { mutableStateOf(true) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(scanRequest) {
        scanning = true
        scanError = null
        try {
            apps = withContext(Dispatchers.IO) { PermissionAuditor.scan(context) }
        } catch (e: Exception) {
            scanError = e.message ?: "The scan failed."
            apps = emptyList()
        }
        scanning = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageHeader(
                kicker = "audit",
                title = "Permission watch",
                subtitle = "Which apps can still see your microphone, camera, location and contacts. Everything is scanned on this phone.",
            )
            Spacer(Modifier.height(20.dp))
        }

        item {
            QuietCard(borderColor = Acid.copy(alpha = 0.22f)) {
                Text(
                    text = "You revoke. Android doesn't let us do it silently.",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Opening an app's settings lets you flip each permission off. Blackout never " +
                        "reads app data — only the permission state Android already exposes.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { scanRequest++ },
                        enabled = !scanning,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Acid,
                            contentColor = Color(0xFF0A1205),
                            disabledContainerColor = Acid.copy(alpha = 0.4f),
                            disabledContentColor = Color(0xFF0A1205),
                        ),
                    ) {
                        Text(if (scanning) "Scanning…" else "Rescan")
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { SystemLinks.privacyDashboard(context) }) {
                        Text(text = "Privacy dashboard", color = Muted)
                    }
                }
            }
        }

        if (scanning) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Acid,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Scanning installed apps…",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else if (scanError != null) {
            item {
                QuietCard(borderColor = Danger.copy(alpha = 0.35f)) {
                    Text(
                        text = "SCAN FAILED",
                        color = Danger,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = scanError.orEmpty(),
                        color = Paper,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            val results = apps.orEmpty()
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${results.size} ${if (results.size == 1) "app" else "apps"} with access",
                    color = Acid,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                )
            }
            if (results.isEmpty()) {
                item {
                    QuietCard {
                        Text(
                            text = "No app currently holds the sensitive permissions we watch. " +
                                "That is unusual — and excellent.",
                            color = Paper,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                items(results, key = { it.packageName }) { app ->
                    AuditAppCard(
                        app = app,
                        onOpen = { SystemLinks.openAppDetails(context, app.packageName) },
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Watched: microphone, camera, location, background location, contacts, SMS, " +
                    "call log, body sensors, activity, phone state and calendar. System apps are labelled SYSTEM.",
                color = Muted.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditAppCard(app: AuditApp, onOpen: () -> Unit) {
    QuietCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Acid.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = Acid,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onOpen,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(text = "Open", color = Acid)
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            app.permissions.forEach { permission ->
                PermissionChip(permission)
            }
            if (app.isSystem) {
                PermissionChip("System app", quiet = true)
            }
        }
    }
}

@Composable
private fun PermissionChip(permission: String, quiet: Boolean = false) {
    val sensitive = permission == "Microphone" ||
        permission == "Camera" ||
        permission == "Location" ||
        permission == "Background location"
    val tint = when {
        quiet -> Muted
        sensitive -> Danger
        else -> Ice
    }
    Surface(
        color = tint.copy(alpha = 0.08f),
        shape = RoundedCornerShape(100.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
    ) {
        Text(
            text = permission,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = tint,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
        )
    }
}

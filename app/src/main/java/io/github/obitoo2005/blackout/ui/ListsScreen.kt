package io.github.obitoo2005.blackout.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.obitoo2005.blackout.BlackoutApp
import io.github.obitoo2005.blackout.core.ListCatalog
import io.github.obitoo2005.blackout.core.ListSource
import io.github.obitoo2005.blackout.core.Settings
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListsScreen() {
    val context = LocalContext.current
    val store = (context.applicationContext as BlackoutApp).blockStore
    val settings = remember { Settings.get(context) }
    val enabledState = remember {
        mutableStateMapOf<String, Boolean>().apply {
            ListCatalog.sources.forEach { put(it.id, settings.isSourceEnabled(it.id)) }
        }
    }
    val ruleCount by store.ruleCount.collectAsState()
    val seedCount by store.seedCount.collectAsState()
    val counts by store.sourceCounts.collectAsState()
    val updated by store.updatedAt.collectAsState()
    val syncing by store.syncing.collectAsState()
    val syncMessage by store.syncMessage.collectAsState()
    val allowlist by store.allowlistState.collectAsState()

    val scope = rememberCoroutineScope()
    var allowInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        PageHeader(
            kicker = "rules",
            title = "Blocklists",
            subtitle = "The built-in seed plus the community lists you choose. Everything is merged and matched on-device.",
        )
        Spacer(Modifier.height(20.dp))

        QuietCard(borderColor = Acid.copy(alpha = 0.22f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LabeledValue(
                    label = "Armed rules",
                    value = formatCompact(ruleCount.toLong()),
                    valueColor = Acid,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = if (syncing) "Syncing" else "Local only",
                    color = if (syncing) Ice else Acid,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Lists are fetched over HTTPS only when you ask. No background sync, no account.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(13.dp))
            Button(
                onClick = { scope.launch { store.updateAll() } },
                enabled = !syncing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Acid,
                    contentColor = Color(0xFF0A1205),
                    disabledContainerColor = Acid.copy(alpha = 0.4f),
                    disabledContentColor = Color(0xFF0A1205),
                ),
            ) {
                if (syncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        color = Color(0xFF0A1205),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Updating…")
                } else {
                    Text("Update lists now")
                }
            }
            val message = syncMessage
            if (message != null && !syncing) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = message,
                    color = Muted,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                )
            }
        }

        Spacer(Modifier.height(26.dp))
        SectionLabel("Built in")
        Spacer(Modifier.height(9.dp))
        QuietCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = "Blackout seed", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Ships inside the APK. Always active.",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = formatNumber(seedCount.toLong()),
                    color = Acid,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel("Community lists")
        Spacer(Modifier.height(9.dp))
        ListCatalog.sources.forEach { source ->
            val enabled = enabledState[source.id] ?: true
            SourceCard(
                source = source,
                enabled = enabled,
                count = counts[source.id] ?: 0,
                updatedAt = updated[source.id] ?: 0L,
                onToggle = { checked ->
                    enabledState[source.id] = checked
                    store.setSourceEnabled(source.id, checked)
                },
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = "Turning a list off removes its rules immediately. Cached copies stay on disk until the next download overwrites them.",
            color = Muted.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelMedium,
        )

        Spacer(Modifier.height(28.dp))
        SectionLabel("Allowlist")
        Spacer(Modifier.height(9.dp))
        QuietCard {
            Text(text = "Let a domain through", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Useful when a banking, delivery or streaming app misbehaves. Subdomains are included.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(13.dp))
            OutlinedTextField(
                value = allowInput,
                onValueChange = {
                    allowInput = it
                    inputError = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("tracker.example.com") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Acid,
                    unfocusedBorderColor = Hairline,
                    cursorColor = Acid,
                ),
            )
            if (inputError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = inputError.orEmpty(),
                    color = Danger,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val added = store.addToAllowlist(allowInput)
                    if (added == null) {
                        inputError = "Enter a valid domain, like ads.example.com"
                    } else {
                        allowInput = ""
                    }
                },
                enabled = allowInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Paper,
                    contentColor = Ink,
                    disabledContainerColor = Hairline,
                    disabledContentColor = Muted,
                ),
            ) {
                Text("Allow domain")
            }

            if (allowlist.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allowlist.forEach { domain ->
                        DomainChip(domain = domain) {
                            store.removeFromAllowlist(domain)
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Nothing is allowed. Every list rule applies.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "Lists: StevenBlack · AdAway · 1Hosts · KADhosts. Downloaded copies live in the app's private storage.",
            color = Muted.copy(alpha = 0.8f),
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(34.dp))
    }
}

@Composable
private fun SourceCard(
    source: ListSource,
    enabled: Boolean,
    count: Int,
    updatedAt: Long,
    onToggle: (Boolean) -> Unit,
) {
    QuietCard(
        borderColor = if (enabled) Acid.copy(alpha = 0.18f) else Hairline,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(text = source.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = source.description,
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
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
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (count > 0) "${formatNumber(count.toLong())} rules" else "not downloaded",
                color = if (count > 0) Paper else Muted,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (updatedAt > 0) formatStamp(updatedAt) else "tap update",
                color = Muted,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = Acid,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
    )
}

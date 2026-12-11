package io.github.obitoo2005.blackout

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.obitoo2005.blackout.core.FilterState
import io.github.obitoo2005.blackout.core.Settings
import io.github.obitoo2005.blackout.ui.Acid
import io.github.obitoo2005.blackout.ui.AuditScreen
import io.github.obitoo2005.blackout.ui.BlackoutTheme
import io.github.obitoo2005.blackout.ui.GuideScreen
import io.github.obitoo2005.blackout.ui.HomeScreen
import io.github.obitoo2005.blackout.ui.Ink
import io.github.obitoo2005.blackout.ui.ListsScreen
import io.github.obitoo2005.blackout.ui.Muted
import io.github.obitoo2005.blackout.ui.OnboardingScreen
import io.github.obitoo2005.blackout.vpn.DnsShieldService
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BlackoutTheme {
                val context = LocalContext.current
                val settings = remember { Settings.get(context) }
                var onboarded by remember { mutableStateOf(settings.onboardingDone) }
                val vpn = rememberVpnController()

                if (onboarded) {
                    MainScaffold(vpn)
                } else {
                    OnboardingScreen(
                        onStart = {
                            settings.onboardingDone = true
                            onboarded = true
                            vpn.enable()
                        },
                        onSkip = {
                            settings.onboardingDone = true
                            onboarded = true
                        },
                    )
                }
            }
        }
    }
}

class VpnController(
    val isOn: Boolean,
    val isStarting: Boolean,
    val enable: () -> Unit,
    val disable: () -> Unit,
)

@Composable
private fun rememberVpnController(): VpnController {
    val context = LocalContext.current
    val running by FilterState.running.collectAsState()
    val starting by FilterState.starting.collectAsState()

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnService(context)
        } else {
            FilterState.starting.value = false
            Toast.makeText(
                context,
                "Blackout needs Android's VPN consent to filter DNS.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val currentRunning = rememberUpdatedState(running)
    val currentStarting = rememberUpdatedState(starting)

    val enable = {
        if (!currentRunning.value && !currentStarting.value) {
            FilterState.starting.value = true
            FilterState.clearError()
            val consent = VpnService.prepare(context)
            if (consent != null) {
                consentLauncher.launch(consent)
            } else {
                startVpnService(context)
            }
        }
    }

    val disable = {
        DnsShieldService.stop(context)
        FilterState.running.value = false
        FilterState.starting.value = false
        Settings.get(context).wasRunning = false
    }

    return remember(running, starting) {
        VpnController(
            isOn = running || starting,
            isStarting = starting,
            enable = enable,
            disable = disable,
        )
    }
}

private fun startVpnService(context: Context) {
    try {
        DnsShieldService.start(context)
    } catch (e: Exception) {
        FilterState.fail("Could not start the VPN: ${e.message ?: "unknown error"}")
    }
}

private data class Tab(val label: String, val icon: ImageVector)

@Composable
private fun MainScaffold(vpn: VpnController) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember {
        listOf(
            Tab("Home", Icons.Filled.Home),
            Tab("Lists", Icons.Filled.List),
            Tab("Audit", Icons.Filled.Lock),
            Tab("Guide", Icons.Filled.Info),
        )
    }

    BackHandler(enabled = tab != 0) { tab = 0 }

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF080D0E),
                tonalElevation = 0.dp,
            ) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Acid,
                            selectedTextColor = Acid,
                            indicatorColor = Acid.copy(alpha = 0.12f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner),
        ) {
            when (tab) {
                0 -> HomeScreen(vpn = vpn, onOpenGuide = { tab = 3 })
                1 -> ListsScreen()
                2 -> AuditScreen()
                else -> GuideScreen()
            }
        }
    }
}

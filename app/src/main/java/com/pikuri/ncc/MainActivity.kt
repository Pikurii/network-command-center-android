package com.pikuri.ncc

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikuri.ncc.data.RouteKind
import com.pikuri.ncc.ui.MainViewModel
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.screens.DevicesScreen
import com.pikuri.ncc.ui.screens.MonitorsScreen
import com.pikuri.ncc.ui.screens.OverviewScreen
import com.pikuri.ncc.ui.screens.SettingsScreen
import com.pikuri.ncc.ui.screens.SetupScreen
import com.pikuri.ncc.ui.theme.LocalNccPalette
import com.pikuri.ncc.ui.theme.NccTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NccApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NccApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(state.settings.isConfigured, state.settings.notifyEnabled) {
        if (state.settings.isConfigured && state.settings.notifyEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    NccTheme(themeMode = state.settings.theme) {
        val p = LocalNccPalette.current
        if (!state.loaded) {
            Box(Modifier.fillMaxSize().background(p.bgPage))
            return@NccTheme
        }

        if (!state.settings.isConfigured) {
            SetupScreen(
                state = state,
                onTestRoutes = vm::testRoutes,
                onSaveAndConnect = { vm.saveSettings(it, reconnect = true) },
            )
            return@NccTheme
        }

        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val lang = state.settings.lang

        Scaffold(
            containerColor = p.bgPage,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = p.bgCard,
                            titleContentColor = p.textPrimary,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Wifi,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = state.serverConfig.appTitle,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = state.activeHost.ifBlank { state.serverConfig.appSubtitle },
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            if (state.activeRoute != RouteKind.NONE) {
                                val isLan = state.activeRoute == RouteKind.LAN
                                val badgeBg = if (isLan) p.okSoft else p.accentSoft
                                val badgeFg = if (isLan) p.ok else p.accent
                                Text(
                                    text = if (isLan) tr(lang, "route_lan") else tr(lang, "route_remote"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace,
                                    color = badgeFg,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            IconButton(onClick = { vm.refreshAll(forceResolve = true) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = tr(lang, "btn_refresh"),
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.border)
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = p.border)
                    NavigationBar(containerColor = p.bgCard, tonalElevation = 0.dp) {
                        val tabs = listOf(
                            Triple(tr(lang, "nav_overview"), Icons.Outlined.Dashboard, 0),
                            Triple(tr(lang, "nav_devices"), Icons.Outlined.Devices, 1),
                            Triple(tr(lang, "nav_monitors"), Icons.Outlined.MonitorHeart, 2),
                            Triple(tr(lang, "nav_settings"), Icons.Outlined.Settings, 3),
                        )
                        tabs.forEach { (label, icon, idx) ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = p.textPrimary,
                                    selectedTextColor = p.textPrimary,
                                    indicatorColor = p.bgRaised,
                                    unselectedIconColor = p.textMuted,
                                    unselectedTextColor = p.textMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (selectedTab) {
                    0 -> OverviewScreen(
                        state = state,
                        onRefresh = { vm.refreshAll(forceResolve = true) },
                        onRunSpeedtest = vm::triggerSpeedtest,
                        onRunDiagnose = vm::runDiagnose,
                        onDismissDiagnose = vm::dismissDiagnose,
                        onOpenDevices = { selectedTab = 1 },
                        onOpenMonitors = { selectedTab = 2 },
                    )
                    1 -> DevicesScreen(
                        state = state,
                        onRefresh = { vm.refreshAll(forceResolve = false) },
                        onScanLan = vm::scanLan,
                        onTogglePin = vm::togglePin,
                        onToggleTrust = vm::toggleTrust,
                        onSendWol = vm::sendWol,
                        onSetBlocked = vm::setBlocked,
                    )
                    2 -> MonitorsScreen(
                        state = state,
                        onRefresh = { vm.refreshAll(forceResolve = false) },
                        onAddMonitor = vm::addMonitor,
                        onDeleteMonitor = vm::deleteMonitor,
                    )
                    3 -> SettingsScreen(
                        state = state,
                        onTestRoutes = vm::testRoutes,
                        onSave = { vm.saveSettings(it, reconnect = true) },
                    )
                }
            }
        }
    }
}

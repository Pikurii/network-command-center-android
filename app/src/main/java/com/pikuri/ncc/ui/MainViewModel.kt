package com.pikuri.ncc.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pikuri.ncc.data.AppSettings
import com.pikuri.ncc.data.DeviceItem
import com.pikuri.ncc.data.DiagnoseResult
import com.pikuri.ncc.data.MonitorItem
import com.pikuri.ncc.data.NccApiClient
import com.pikuri.ncc.data.RouteKind
import com.pikuri.ncc.data.RouteTestResult
import com.pikuri.ncc.data.ServerConfig
import com.pikuri.ncc.data.SettingsStore
import com.pikuri.ncc.data.SummaryData
import com.pikuri.ncc.widget.NccWidgetProvider
import com.pikuri.ncc.worker.NetworkMonitorWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiState(
    val loaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val serverConfig: ServerConfig = ServerConfig(),
    val summary: SummaryData? = null,
    val devices: List<DeviceItem> = emptyList(),
    val supportsBlacklist: Boolean = false,
    val monitors: List<MonitorItem> = emptyList(),
    val activeRoute: RouteKind = RouteKind.NONE,
    val activeHost: String = "",
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val lastUpdated: String = "--:--:--",
    val diagnoseResult: DiagnoseResult? = null,
    val isDiagnosing: Boolean = false,
    val localTest: RouteTestResult? = null,
    val remoteTest: RouteTestResult? = null,
    val isTestingRoutes: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SettingsStore(application)
    private val api = NccApiClient()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        NetworkMonitorWorker.ensureChannel(application)
        viewModelScope.launch {
            store.settingsFlow.collect { cfg ->
                val wasConfigured = _state.value.settings.isConfigured
                _state.update { it.copy(loaded = true, settings = cfg) }
                if (cfg.isConfigured && !wasConfigured) {
                    refreshAll(forceResolve = true)
                }
            }
        }
        // Lightweight foreground auto-refresh every 15 seconds while app is open
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                if (_state.value.settings.isConfigured && !_state.value.isRefreshing) {
                    refreshAll(forceResolve = false, silent = true)
                }
            }
        }
    }

    fun saveSettings(next: AppSettings, reconnect: Boolean = true) {
        viewModelScope.launch {
            store.saveSettings(next)
            NetworkMonitorWorker.schedule(getApplication(), next)
            _state.update { it.copy(settings = next) }
            if (reconnect && next.isConfigured) {
                refreshAll(forceResolve = true)
            }
        }
    }

    fun testRoutes(localUrl: String, remoteUrl: String, user: String, pass: String) {
        viewModelScope.launch {
            _state.update { it.copy(isTestingRoutes = true, localTest = null, remoteTest = null) }
            val localRes = if (localUrl.isNotBlank()) api.testSingleUrl(localUrl, user, pass) else null
            val remoteRes = if (remoteUrl.isNotBlank()) api.testSingleUrl(remoteUrl, user, pass) else null
            _state.update {
                it.copy(
                    isTestingRoutes = false,
                    localTest = localRes,
                    remoteTest = remoteRes,
                )
            }
        }
    }

    fun refreshAll(forceResolve: Boolean = false, silent: Boolean = false) {
        val cfg = _state.value.settings
        if (!cfg.isConfigured) return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(isRefreshing = true, error = null) }
            try {
                if (forceResolve) {
                    api.resolveRoute(cfg)
                }
                val serverCfg = api.fetchConfig(cfg)
                val summary = api.fetchSummary(cfg)
                val (devices, supportsBl) = api.fetchDevices(cfg)
                val monitors = api.fetchMonitors(cfg)

                val nowTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                val route = api.currentRoute
                val hostOnly = route.baseUrl
                    .removePrefix("https://")
                    .removePrefix("http://")

                _state.update {
                    it.copy(
                        serverConfig = serverCfg,
                        summary = summary,
                        devices = devices,
                        supportsBlacklist = supportsBl || serverCfg.supportsBlacklist,
                        monitors = monitors,
                        activeRoute = route.kind,
                        activeHost = hostOnly,
                        isRefreshing = false,
                        error = null,
                        lastUpdated = nowTime,
                    )
                }

                // Keep homescreen widget fresh whenever user checks app
                val pingStr = summary.pingInternetMs?.let { "${it.toInt()} ms" } ?: "- ms"
                val dlStr = summary.downloadMbps?.toInt()?.toString() ?: "-"
                val ulStr = summary.uploadMbps?.toInt()?.toString() ?: "-"
                store.saveMonitorSnapshot(
                    status = summary.status,
                    unknownCount = summary.devicesUnknown,
                    pingText = pingStr,
                    slaText = "${summary.sla24hPct}%",
                    speedText = "$dlStr / $ulStr M",
                    updatedText = nowTime.take(5),
                )
                NccWidgetProvider.updateAllWidgets(getApplication())
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isRefreshing = false,
                        error = e.message ?: "Server unreachable",
                    )
                }
            }
        }
    }

    fun togglePin(dev: DeviceItem) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.pinDevice(cfg, dev.mac, !dev.isPinned)
                refreshAll(silent = true)
                val isId = cfg.lang == "id"
                _messages.tryEmit(
                    if (!dev.isPinned) {
                        if (isId) "${dev.displayName} dipin" else "${dev.displayName} pinned"
                    } else {
                        if (isId) "Pin ${dev.displayName} dilepas" else "${dev.displayName} unpinned"
                    }
                )
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Error")
            }
        }
    }

    fun toggleTrust(dev: DeviceItem) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.trustDevice(cfg, dev.mac, !dev.isKnown)
                refreshAll(silent = true)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Error")
            }
        }
    }

    fun sendWol(dev: DeviceItem) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.sendWol(cfg, dev.mac)
                val isId = cfg.lang == "id"
                _messages.tryEmit(if (isId) "WoL dikirim ke ${dev.displayName}" else "WoL sent to ${dev.displayName}")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to send WoL")
            }
        }
    }

    fun setBlocked(dev: DeviceItem, blocked: Boolean) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                val msg = api.blockDevice(cfg, dev.mac, blocked)
                refreshAll(silent = true)
                _messages.tryEmit(msg)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to update blacklist")
            }
        }
    }

    fun scanLan() {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.scanDevices(cfg)
                val isId = cfg.lang == "id"
                _messages.tryEmit(if (isId) "Scan LAN dimulai..." else "LAN scan started...")
                delay(3500)
                refreshAll(silent = true)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Scan failed")
            }
        }
    }

    fun triggerSpeedtest(engine: String) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                val status = api.runSpeedtest(cfg, engine)
                val isId = cfg.lang == "id"
                val msg = if (status == "already_running") {
                    if (isId) "Speedtest sedang berjalan di server" else "Speedtest already running on server"
                } else {
                    if (isId) "Speedtest ($engine) dimulai di server" else "Speedtest ($engine) started on server"
                }
                _messages.tryEmit(msg)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Speedtest failed")
            }
        }
    }

    fun runDiagnose() {
        val cfg = _state.value.settings
        viewModelScope.launch {
            _state.update { it.copy(isDiagnosing = true, diagnoseResult = null) }
            try {
                val res = api.runDiagnose(cfg)
                _state.update { it.copy(isDiagnosing = false, diagnoseResult = res) }
            } catch (e: Exception) {
                _state.update { it.copy(isDiagnosing = false) }
                _messages.tryEmit(e.message ?: "Diagnose failed")
            }
        }
    }

    fun dismissDiagnose() {
        _state.update { it.copy(diagnoseResult = null, isDiagnosing = false) }
    }

    fun addMonitor(name: String, type: String, target: String) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.addMonitor(cfg, name, type, target)
                refreshAll(silent = true)
                val isId = cfg.lang == "id"
                _messages.tryEmit(if (isId) "Monitor ditambahkan" else "Monitor added")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to add monitor")
            }
        }
    }

    fun deleteMonitor(id: Int) {
        val cfg = _state.value.settings
        viewModelScope.launch {
            try {
                api.deleteMonitor(cfg, id)
                refreshAll(silent = true)
                val isId = cfg.lang == "id"
                _messages.tryEmit(if (isId) "Monitor dihapus" else "Monitor removed")
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to remove monitor")
            }
        }
    }
}

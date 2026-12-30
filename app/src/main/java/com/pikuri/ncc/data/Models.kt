package com.pikuri.ncc.data

enum class RouteKind { LAN, REMOTE, NONE }

data class AppSettings(
    val localUrl: String = "",
    val remoteUrl: String = "",
    val authUser: String = "",
    val authPass: String = "",
    val theme: String = "dark",   // "dark" | "light" | "system"
    val lang: String = "id",      // "id" | "en"
    val notifyEnabled: Boolean = true,
    val notifyUnknown: Boolean = true,
    val pollMinutes: Int = 15,
) {
    val isConfigured: Boolean
        get() = localUrl.isNotBlank() || remoteUrl.isNotBlank()
}

data class ServerConfig(
    val appTitle: String = "Network Command Center",
    val appSubtitle: String = "Homelab",
    val ispName: String = "ISP",
    val routerName: String = "Router",
    val routerIp: String = "",
    val ontName: String = "ONT",
    val ontIp: String = "",
    val internetName: String = "Internet",
    val internetIp: String = "1.1.1.1",
    val hasRouterDriver: Boolean = false,
    val supportsBlacklist: Boolean = false,
    val hasOntDriver: Boolean = false,
    val hasOntLayer: Boolean = false,
)

data class SummaryData(
    val status: String = "ok",
    val pingRouterMs: Double? = null,
    val pingOntMs: Double? = null,
    val pingInternetMs: Double? = null,
    val packetLossPct: Double? = null,
    val sla24hPct: Double = 100.0,
    val sla7dPct: Double = 100.0,
    val sla30dPct: Double = 100.0,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val speedtestPingMs: Double? = null,
    val devicesOnline: Int = 0,
    val devicesUnknown: Int = 0,
    val devicesPinned: Int = 0,
    val wanDownMbps: Double? = null,
    val wanUpMbps: Double? = null,
    val ontRxDbm: Double? = null,
    val ontTempC: Double? = null,
    val monitorsUp: Int = 0,
    val monitorsTotal: Int = 0,
    val uptimeSec: Long = 0L,
)

data class DeviceItem(
    val mac: String,
    val ip: String,
    val hostname: String,
    val customName: String,
    val vendor: String,
    val connectType: String,
    val rssi: String,
    val linkRate: Int,
    val downKbps: Double,
    val upKbps: Double,
    val isOnline: Boolean,
    val isKnown: Boolean,
    val isPinned: Boolean,
    val isBlocked: Boolean,
    val isProtected: Boolean,
) {
    val displayName: String
        get() = customName.ifBlank { hostname.ifBlank { ip.ifBlank { mac } } }
}

data class MonitorItem(
    val id: Int,
    val name: String,
    val monitorType: String,
    val target: String,
    val lastStatus: String,
    val lastMs: Double?,
    val uptime24h: Double,
    val lastChecked: String,
)

data class DiagnoseCheck(
    val name: String,
    val status: String,
    val detail: String,
)

data class DiagnoseResult(
    val overall: String,
    val summary: String,
    val checks: List<DiagnoseCheck>,
    val ts: String,
)

data class RouteTestResult(
    val ok: Boolean,
    val latencyMs: Long? = null,
    val message: String,
)

package com.pikuri.ncc.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ActiveRoute(
    val baseUrl: String,
    val kind: RouteKind,
)

class NccApiClient {

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(1800, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .writeTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(5000, TimeUnit.MILLISECONDS)
        .readTimeout(20000, TimeUnit.MILLISECONDS)
        .writeTimeout(10000, TimeUnit.MILLISECONDS)
        .build()

    @Volatile
    var currentRoute: ActiveRoute = ActiveRoute("", RouteKind.NONE)
        private set

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        fun normalizeUrl(raw: String): String {
            var s = raw.trim()
            if (s.isEmpty()) return ""
            if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
                s = "http://$s"
            }
            return s.trimEnd('/')
        }
    }

    private fun buildRequest(
        url: String,
        settings: AppSettings,
        method: String = "GET",
        jsonBody: JSONObject? = null,
    ): Request {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
        if (settings.authUser.isNotBlank() && settings.authPass.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(settings.authUser, settings.authPass))
        }
        when (method.uppercase()) {
            "POST" -> builder.post((jsonBody?.toString() ?: "{}").toRequestBody(JSON_MEDIA))
            "PUT" -> builder.put((jsonBody?.toString() ?: "{}").toRequestBody(JSON_MEDIA))
            "DELETE" -> builder.delete()
            else -> builder.get()
        }
        return builder.build()
    }

    /**
     * Resolves the best active route:
     * 1. If localUrl is set, fast-probes /api/health (1.8s timeout). If reachable -> LAN.
     * 2. Otherwise falls back to remoteUrl -> REMOTE.
     */
    suspend fun resolveRoute(settings: AppSettings): ActiveRoute = withContext(Dispatchers.IO) {
        val local = normalizeUrl(settings.localUrl)
        val remote = normalizeUrl(settings.remoteUrl)

        if (local.isNotEmpty()) {
            if (remote.isEmpty()) {
                val route = ActiveRoute(local, RouteKind.LAN)
                currentRoute = route
                return@withContext route
            }
            // Both URLs configured: fast probe local LAN first
            val okLocal = try {
                val req = Request.Builder().url("$local/api/health").get().build()
                probeClient.newCall(req).execute().use { it.isSuccessful }
            } catch (_: Exception) {
                false
            }
            if (okLocal) {
                val route = ActiveRoute(local, RouteKind.LAN)
                currentRoute = route
                return@withContext route
            }
            val route = ActiveRoute(remote, RouteKind.REMOTE)
            currentRoute = route
            return@withContext route
        }

        if (remote.isNotEmpty()) {
            val route = ActiveRoute(remote, RouteKind.REMOTE)
            currentRoute = route
            return@withContext route
        }

        val none = ActiveRoute("", RouteKind.NONE)
        currentRoute = none
        none
    }

    suspend fun testSingleUrl(rawUrl: String, authUser: String, authPass: String): RouteTestResult =
        withContext(Dispatchers.IO) {
            val url = normalizeUrl(rawUrl)
            if (url.isEmpty()) {
                return@withContext RouteTestResult(false, null, "URL kosong")
            }
            val tempSettings = AppSettings(localUrl = url, authUser = authUser, authPass = authPass)
            val start = System.currentTimeMillis()
            try {
                val req = buildRequest("$url/api/summary", tempSettings)
                probeClient.newCall(req).execute().use { res ->
                    val elapsed = System.currentTimeMillis() - start
                    when {
                        res.code == 401 -> RouteTestResult(false, elapsed, "HTTP 401: Cek Basic Auth")
                        !res.isSuccessful -> RouteTestResult(false, elapsed, "HTTP ${res.code}")
                        else -> {
                            val obj = JSONObject(res.body?.string().orEmpty())
                            val ping = obj.optDoubleOrNull("ping_internet_ms")
                            val sla = obj.optDouble("sla_24h_pct", 100.0)
                            RouteTestResult(
                                true,
                                elapsed,
                                "OK (${elapsed}ms) - Ping ${ping ?: "-"} ms, SLA ${sla}%",
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                RouteTestResult(false, null, e.message ?: "Unreachable")
            }
        }

    private suspend fun executeJson(
        settings: AppSettings,
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        val local = normalizeUrl(settings.localUrl)
        val remote = normalizeUrl(settings.remoteUrl)
        if (local.isEmpty() && remote.isEmpty()) {
            throw IOException("Server URL is not configured.")
        }

        // Choose primary route, then fallback to alternate if dual-URL is configured
        val route = if (currentRoute.baseUrl.isNotEmpty() &&
            (currentRoute.baseUrl == local || currentRoute.baseUrl == remote)
        ) {
            currentRoute
        } else {
            resolveRoute(settings)
        }

        val candidates = buildList {
            add(route)
            if (route.kind == RouteKind.LAN && remote.isNotEmpty()) {
                add(ActiveRoute(remote, RouteKind.REMOTE))
            } else if (route.kind == RouteKind.REMOTE && local.isNotEmpty()) {
                add(ActiveRoute(local, RouteKind.LAN))
            }
        }

        var lastError: Exception? = null
        for (cand in candidates) {
            try {
                val client = if (cand.kind == RouteKind.LAN && candidates.size > 1 && method == "GET") {
                    probeClient
                } else {
                    apiClient
                }
                val req = buildRequest("${cand.baseUrl}$path", settings, method, body)
                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (res.code == 401) {
                        throw IOException("HTTP 401: Check HTTP Basic Auth credentials.")
                    }
                    if (!res.isSuccessful) {
                        val detail = try {
                            JSONObject(raw).optString("detail").ifBlank { "HTTP ${res.code}" }
                        } catch (_: Exception) {
                            "HTTP ${res.code}"
                        }
                        throw IOException(detail)
                    }
                    currentRoute = cand
                    return@withContext if (raw.isBlank()) JSONObject() else JSONObject(raw)
                }
            } catch (e: IOException) {
                lastError = e
                // Don't retry alternate route on HTTP 400/401 application errors
                if (e.message?.startsWith("HTTP 401") == true || e.message?.contains("dilindungi") == true) {
                    throw e
                }
            }
        }
        throw lastError ?: IOException("Server unreachable.")
    }

    suspend fun fetchConfig(settings: AppSettings): ServerConfig {
        val j = executeJson(settings, "/api/config")
        return ServerConfig(
            appTitle = j.optString("app_title", "Network Command Center"),
            appSubtitle = j.optString("app_subtitle", "Homelab"),
            ispName = j.optString("isp_name", "ISP"),
            routerName = j.optString("router_name", "Router"),
            routerIp = j.optString("router_ip", ""),
            ontName = j.optString("ont_name", "ONT"),
            ontIp = j.optString("ont_ip", ""),
            internetName = j.optString("internet_name", "Internet"),
            internetIp = j.optString("internet_ip", "1.1.1.1"),
            hasRouterDriver = j.optBoolean("has_router_driver", false),
            supportsBlacklist = j.optBoolean("supports_blacklist", false),
            hasOntDriver = j.optBoolean("has_ont_driver", false),
            hasOntLayer = j.optBoolean("has_ont_layer", false),
        )
    }

    suspend fun fetchSummary(settings: AppSettings): SummaryData {
        val j = executeJson(settings, "/api/summary")
        return SummaryData(
            status = j.optString("status", "ok"),
            pingRouterMs = j.optDoubleOrNull("ping_router_ms"),
            pingOntMs = j.optDoubleOrNull("ping_ont_ms"),
            pingInternetMs = j.optDoubleOrNull("ping_internet_ms"),
            packetLossPct = j.optDoubleOrNull("packet_loss_pct"),
            sla24hPct = j.optDouble("sla_24h_pct", 100.0),
            sla7dPct = j.optDouble("sla_7d_pct", 100.0),
            sla30dPct = j.optDouble("sla_30d_pct", 100.0),
            downloadMbps = j.optDoubleOrNull("download_mbps"),
            uploadMbps = j.optDoubleOrNull("upload_mbps"),
            speedtestPingMs = j.optDoubleOrNull("speedtest_ping_ms"),
            devicesOnline = j.optInt("devices_online", 0),
            devicesUnknown = j.optInt("devices_unknown", 0),
            devicesPinned = j.optInt("devices_pinned", 0),
            wanDownMbps = j.optDoubleOrNull("wan_down_mbps"),
            wanUpMbps = j.optDoubleOrNull("wan_up_mbps"),
            ontRxDbm = j.optDoubleOrNull("ont_rx_dbm"),
            ontTempC = j.optDoubleOrNull("ont_temp_c"),
            monitorsUp = j.optInt("monitors_up", 0),
            monitorsTotal = j.optInt("monitors_total", 0),
            uptimeSec = j.optLong("uptime_sec", 0L),
        )
    }

    suspend fun fetchDevices(settings: AppSettings): Pair<List<DeviceItem>, Boolean> {
        val j = executeJson(settings, "/api/devices")
        val arr = j.optJSONArray("devices") ?: JSONArray()
        val supportsBl = j.optBoolean("supports_blacklist", false)
        val list = buildList {
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                add(
                    DeviceItem(
                        mac = d.optString("mac", ""),
                        ip = d.optString("ip", "-"),
                        hostname = d.optString("hostname", ""),
                        customName = d.optString("custom_name", ""),
                        vendor = d.optString("vendor", ""),
                        connectType = d.optString("connect_type", "LAN"),
                        rssi = d.optString("rssi", ""),
                        linkRate = d.optInt("link_rate", 0),
                        downKbps = d.optDouble("down_kbps", 0.0),
                        upKbps = d.optDouble("up_kbps", 0.0),
                        isOnline = d.optInt("is_online", 0) == 1 || d.optBoolean("is_online", false),
                        isKnown = d.optInt("is_known", 0) == 1 || d.optBoolean("is_known", false),
                        isPinned = d.optInt("is_pinned", 0) == 1 || d.optBoolean("is_pinned", false),
                        isBlocked = d.optBoolean("is_blocked", false),
                        isProtected = d.optBoolean("is_protected", false),
                    )
                )
            }
        }
        return list to supportsBl
    }

    suspend fun pinDevice(settings: AppSettings, mac: String, pinned: Boolean) {
        executeJson(settings, "/api/devices/$mac/pin", "POST", JSONObject().put("is_pinned", pinned))
    }

    suspend fun trustDevice(settings: AppSettings, mac: String, known: Boolean) {
        executeJson(settings, "/api/devices/$mac/trust", "POST", JSONObject().put("is_known", known))
    }

    suspend fun sendWol(settings: AppSettings, mac: String): String {
        val j = executeJson(settings, "/api/devices/$mac/wol", "POST")
        return j.optString("message", "WoL sent")
    }

    suspend fun blockDevice(settings: AppSettings, mac: String, blocked: Boolean): String {
        val j = executeJson(settings, "/api/devices/$mac/block", "POST", JSONObject().put("blocked", blocked))
        return j.optString("message", if (blocked) "Blocked" else "Unblocked")
    }

    suspend fun scanDevices(settings: AppSettings) {
        executeJson(settings, "/api/devices/scan", "POST")
    }

    suspend fun fetchMonitors(settings: AppSettings): List<MonitorItem> {
        val j = executeJson(settings, "/api/monitors")
        val arr = j.optJSONArray("monitors") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                add(
                    MonitorItem(
                        id = m.optInt("id", 0),
                        name = m.optString("name", ""),
                        monitorType = m.optString("monitor_type", "http"),
                        target = m.optString("target", ""),
                        lastStatus = m.optString("last_status", "unknown"),
                        lastMs = m.optDoubleOrNull("last_ms"),
                        uptime24h = m.optDouble("uptime_24h", 100.0),
                        lastChecked = m.optString("last_checked", ""),
                    )
                )
            }
        }
    }

    suspend fun addMonitor(settings: AppSettings, name: String, type: String, target: String) {
        val body = JSONObject()
            .put("name", name)
            .put("monitor_type", type)
            .put("target", target)
        executeJson(settings, "/api/monitors", "POST", body)
    }

    suspend fun deleteMonitor(settings: AppSettings, id: Int) {
        executeJson(settings, "/api/monitors/$id", "DELETE")
    }

    suspend fun runSpeedtest(settings: AppSettings, engine: String = "cloudflare"): String {
        val j = executeJson(settings, "/api/speedtest/run", "POST", JSONObject().put("engine", engine))
        return j.optString("status", "started")
    }

    suspend fun runDiagnose(settings: AppSettings): DiagnoseResult {
        val j = executeJson(settings, "/api/diagnose", "POST")
        val arr = j.optJSONArray("checks") ?: JSONArray()
        val checks = buildList {
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                add(
                    DiagnoseCheck(
                        name = c.optString("name", ""),
                        status = c.optString("status", "OK"),
                        detail = c.optString("detail", ""),
                    )
                )
            }
        }
        return DiagnoseResult(
            overall = j.optString("overall", "OK"),
            summary = j.optString("summary", ""),
            checks = checks,
            ts = j.optString("ts", ""),
        )
    }
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return if (v.isNaN()) null else v
}

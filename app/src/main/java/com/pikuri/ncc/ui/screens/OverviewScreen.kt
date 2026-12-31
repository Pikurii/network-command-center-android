package com.pikuri.ncc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.UiState
import com.pikuri.ncc.ui.theme.LocalNccPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onRunSpeedtest: (String) -> Unit,
    onRunDiagnose: () -> Unit,
    onDismissDiagnose: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenMonitors: () -> Unit,
) {
    val p = LocalNccPalette.current
    val lang = state.settings.lang
    val summary = state.summary
    var showSpeedtestPicker by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.error?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = p.critSoft),
                    border = BorderStroke(1.dp, p.crit.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = p.crit,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if ((summary?.devicesUnknown ?: 0) > 0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = p.warnSoft),
                    border = BorderStroke(1.dp, p.warn.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDevices),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(p.warn),
                        )
                        Text(
                            text = "${summary?.devicesUnknown} ${tr(lang, "unknown_banner")}",
                            color = p.warn,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // Status & 3-Layer Latency Card
            Card(
                colors = CardDefaults.cardColors(containerColor = p.bgCard),
                border = BorderStroke(1.dp, p.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    val status = summary?.status ?: if (state.error != null) "offline" else "ok"
                    val dotColor = when (status) {
                        "critical", "offline" -> p.crit
                        "warning" -> p.warn
                        else -> p.ok
                    }
                    val statusText = when (status) {
                        "critical" -> tr(lang, "status_crit")
                        "warning" -> tr(lang, "status_warn")
                        "offline" -> tr(lang, "status_offline")
                        else -> tr(lang, "status_ok")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Text(
                                text = statusText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                            )
                        }
                        Text(
                            text = state.lastUpdated,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = p.textMuted,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.border)

                    Row(modifier = Modifier.fillMaxWidth()) {
                        MetricCell(
                            label = state.serverConfig.routerName.ifBlank { "Router" },
                            value = formatNum(summary?.pingRouterMs),
                            unit = "ms",
                            valueColor = p.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (summary?.pingOntMs != null || state.serverConfig.hasOntLayer) {
                            VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                            MetricCell(
                                label = "ONT",
                                value = formatNum(summary?.pingOntMs),
                                unit = "ms",
                                valueColor = p.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                        MetricCell(
                            label = "Internet",
                            value = formatNum(summary?.pingInternetMs),
                            unit = "ms",
                            valueColor = p.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // SLA 24h / 7d / 30d Card
            Card(
                colors = CardDefaults.cardColors(containerColor = p.bgCard),
                border = BorderStroke(1.dp, p.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    val s24 = summary?.sla24hPct ?: 100.0
                    val s24Col = when {
                        s24 >= 99.5 -> p.ok
                        s24 >= 98.0 -> p.warn
                        else -> p.crit
                    }
                    MetricCell(
                        label = tr(lang, "sla_24"),
                        value = "${summary?.sla24hPct ?: "-"}",
                        unit = "%",
                        valueColor = s24Col,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                    MetricCell(
                        label = tr(lang, "sla_7"),
                        value = "${summary?.sla7dPct ?: "-"}",
                        unit = "%",
                        valueColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                    MetricCell(
                        label = tr(lang, "sla_30"),
                        value = "${summary?.sla30dPct ?: "-"}",
                        unit = "%",
                        valueColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Latest Speed Card
            Card(
                colors = CardDefaults.cardColors(containerColor = p.bgCard),
                border = BorderStroke(1.dp, p.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell(
                        label = tr(lang, "download"),
                        value = formatNum(summary?.downloadMbps),
                        unit = "Mbps",
                        valueColor = p.accent,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                    MetricCell(
                        label = tr(lang, "upload"),
                        value = formatNum(summary?.uploadMbps),
                        unit = "Mbps",
                        valueColor = p.violet,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Optional Hardware Telemetry (Live WAN + Optical Rx)
            val hasWan = summary?.wanDownMbps != null
            val hasRx = summary?.ontRxDbm != null
            if (hasWan || hasRx) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = p.bgCard),
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (hasWan) {
                            Column(
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 11.dp),
                            ) {
                                Text(tr(lang, "live_wan"), fontSize = 11.5.sp, color = p.textMuted, maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = formatNum(summary?.wanDownMbps),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.accent,
                                    )
                                    Text("/", fontSize = 14.sp, color = p.textMuted)
                                    Text(
                                        text = formatNum(summary?.wanUpMbps),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.violet,
                                    )
                                    Text(
                                        text = "M",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.textMuted,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    )
                                }
                            }
                        }
                        if (hasWan && hasRx) {
                            VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                        }
                        if (hasRx) {
                            val rx = summary?.ontRxDbm ?: -20.0
                            val rxCol = when {
                                rx in -25.0..-14.0 -> p.ok
                                rx in -27.0..-10.0 -> p.warn
                                else -> p.crit
                            }
                            MetricCell(
                                label = tr(lang, "optical_rx"),
                                value = formatNum(summary?.ontRxDbm),
                                unit = "dBm",
                                valueColor = rxCol,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Quick Jump Row (Devices + Monitors)
            Card(
                colors = CardDefaults.cardColors(containerColor = p.bgCard),
                border = BorderStroke(1.dp, p.border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell(
                        label = tr(lang, "devices_lbl"),
                        value = "${summary?.devicesOnline ?: 0}",
                        unit = tr(lang, "online_unit"),
                        valueColor = p.textPrimary,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenDevices),
                    )
                    VerticalDivider(thickness = 1.dp, color = p.border, modifier = Modifier.height(64.dp))
                    MetricCell(
                        label = tr(lang, "monitors_lbl"),
                        value = if ((summary?.monitorsTotal ?: 0) > 0) "${summary?.monitorsUp}/${summary?.monitorsTotal}" else "0",
                        unit = tr(lang, "targets_unit"),
                        valueColor = p.textPrimary,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenMonitors),
                    )
                }
            }

            // Quick Action Buttons (Diagnose + Speedtest)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            ) {
                OutlinedButton(
                    onClick = onRunDiagnose,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Text(tr(lang, "btn_diagnose"), color = p.textPrimary, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = { showSpeedtestPicker = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.btnPrimaryBg,
                        contentColor = p.btnPrimaryText,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp),
                ) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(tr(lang, "btn_speedtest"), fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (showSpeedtestPicker) {
        AlertDialog(
            onDismissRequest = { showSpeedtestPicker = false },
            containerColor = p.bgCard,
            title = { Text(tr(lang, "st_engine_title"), color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = p.bgRaised),
                        border = BorderStroke(1.dp, p.border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSpeedtestPicker = false
                                onRunSpeedtest("cloudflare")
                            },
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Cloudflare Edge", fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                            Text(tr(lang, "st_cf_desc"), fontSize = 12.sp, color = p.textSecondary)
                        }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = p.bgRaised),
                        border = BorderStroke(1.dp, p.border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSpeedtestPicker = false
                                onRunSpeedtest("ookla")
                            },
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Ookla Speedtest", fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                            Text(tr(lang, "st_ookla_desc"), fontSize = 12.sp, color = p.textSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedtestPicker = false }) {
                    Text(tr(lang, "btn_cancel"), color = p.textSecondary)
                }
            },
        )
    }

    if (state.isDiagnosing || state.diagnoseResult != null) {
        AlertDialog(
            onDismissRequest = onDismissDiagnose,
            containerColor = p.bgCard,
            title = { Text(tr(lang, "diag_title"), color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                if (state.isDiagnosing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = p.accent)
                        Text(tr(lang, "diag_running"), color = p.textSecondary, fontSize = 13.sp)
                    }
                } else {
                    val res = state.diagnoseResult!!
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        res.checks.forEach { chk ->
                            val icon = when (chk.status.uppercase()) {
                                "CRITICAL" -> Icons.Outlined.ErrorOutline
                                "WARNING" -> Icons.Outlined.WarningAmber
                                else -> Icons.Outlined.CheckCircle
                            }
                            val tint = when (chk.status.uppercase()) {
                                "CRITICAL" -> p.crit
                                "WARNING" -> p.warn
                                else -> p.ok
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                Column {
                                    Text(chk.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = p.textPrimary)
                                    Text(chk.detail, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, color = p.textMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissDiagnose) {
                    Text("OK", color = p.accent)
                }
            },
        )
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val p = LocalNccPalette.current
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = p.textMuted,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = p.textMuted,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

private fun formatNum(v: Double?): String {
    if (v == null) return "-"
    return if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.2f", v)
}

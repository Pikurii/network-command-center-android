package com.pikuri.ncc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.UiState
import com.pikuri.ncc.ui.theme.LocalNccPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorsScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onAddMonitor: (String, String, String) -> Unit,
    onDeleteMonitor: (Int) -> Unit,
) {
    val p = LocalNccPalette.current
    val lang = state.settings.lang
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (state.monitors.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MonitorHeart,
                        contentDescription = null,
                        tint = p.textMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(lang, "no_monitors"),
                        fontSize = 13.5.sp,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        border = BorderStroke(1.dp, p.border),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(tr(lang, "btn_add"), fontSize = 13.sp, color = p.textPrimary)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.monitors, key = { it.id }) { m ->
                        val isUp = m.lastStatus.equals("up", ignoreCase = true)
                        val isDown = m.lastStatus.equals("down", ignoreCase = true)
                        val dotCol = when {
                            isUp -> p.ok
                            isDown -> p.crit
                            else -> p.textMuted
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = p.bgCard),
                            border = BorderStroke(1.dp, p.border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(dotCol),
                                        )
                                        Text(
                                            text = m.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = p.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = m.monitorType.uppercase(),
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = p.textMuted,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(p.bgRaised)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                    Text(
                                        text = m.target,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = m.lastMs?.let { "${it.toInt()} ms" } ?: if (isDown) "DOWN" else "-",
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = dotCol,
                                    )
                                    Text(
                                        text = "${m.uptime24h}%",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = p.textMuted,
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteMonitor(m.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = tr(lang, "btn_delete"),
                                        tint = p.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.monitors.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = p.btnPrimaryBg,
                contentColor = p.btnPrimaryText,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = tr(lang, "btn_add"))
            }
        }
    }

    if (showAddDialog) {
        var monName by remember { mutableStateOf("") }
        var monType by remember { mutableStateOf("http") }
        var monTarget by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = p.bgCard,
            title = { Text(tr(lang, "btn_add"), color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = monName,
                        onValueChange = { monName = it },
                        label = { Text(tr(lang, "mon_name")) },
                        placeholder = { Text("Proxmox, Web, Minecraft") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(tr(lang, "mon_type"), fontSize = 12.sp, color = p.textMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("http" to "HTTP", "ping" to "ICMP", "tcp" to "TCP").forEach { (k, lbl) ->
                            FilterChip(
                                selected = monType == k,
                                onClick = { monType = k },
                                label = { Text(lbl, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = p.bgRaised,
                                    labelColor = p.textSecondary,
                                    selectedContainerColor = p.accentSoft,
                                    selectedLabelColor = p.accent,
                                ),
                            )
                        }
                    }
                    val ph = when (monType) {
                        "tcp" -> "192.168.1.10:25565"
                        "ping" -> "192.168.1.10"
                        else -> "https://example.com"
                    }
                    OutlinedTextField(
                        value = monTarget,
                        onValueChange = { monTarget = it },
                        label = { Text(tr(lang, "mon_target")) },
                        placeholder = { Text(ph, fontFamily = FontFamily.Monospace) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(tr(lang, "btn_cancel"), color = p.textSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = monName.isNotBlank() && monTarget.isNotBlank(),
                    onClick = {
                        onAddMonitor(monName.trim(), monType, monTarget.trim())
                        showAddDialog = false
                    },
                ) {
                    Text(tr(lang, "btn_save"), color = p.accent, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

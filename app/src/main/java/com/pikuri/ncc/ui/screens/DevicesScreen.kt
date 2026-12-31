package com.pikuri.ncc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikuri.ncc.data.DeviceItem
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.UiState
import com.pikuri.ncc.ui.theme.LocalNccPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onScanLan: () -> Unit,
    onTogglePin: (DeviceItem) -> Unit,
    onToggleTrust: (DeviceItem) -> Unit,
    onSendWol: (DeviceItem) -> Unit,
    onSetBlocked: (DeviceItem, Boolean) -> Unit,
) {
    val p = LocalNccPalette.current
    val lang = state.settings.lang
    var filter by rememberSaveable { mutableStateOf("ALL") }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmBlockTarget by remember { mutableStateOf<Pair<DeviceItem, Boolean>?>(null) }

    val filtered = remember(state.devices, filter, query) {
        val q = query.trim().lowercase()
        state.devices.filter { d ->
            val ct = d.connectType.uppercase()
            val matchesFilter = when (filter) {
                "PINNED" -> d.isPinned
                "BLOCKED" -> d.isBlocked
                "UNKNOWN" -> d.isOnline && !d.isKnown && !d.isBlocked
                "5G" -> d.isOnline && ct.contains("5G")
                "2.4G" -> d.isOnline && ct.contains("2.4")
                "LAN" -> d.isOnline && !ct.contains("5G") && !ct.contains("2.4")
                else -> d.isOnline
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) true
            else "${d.customName} ${d.hostname} ${d.ip} ${d.mac}".lowercase().contains(q)
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Search + Scan row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr(lang, "search_devices"), fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onScanLan,
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Text(tr(lang, "btn_scan"), fontSize = 12.5.sp, color = p.textPrimary)
                }
            }

            // Compact Filter Chips
            val filters = buildList {
                add("ALL" to tr(lang, "filter_all"))
                add("PINNED" to tr(lang, "filter_pinned"))
                add("5G" to tr(lang, "filter_5g"))
                add("2.4G" to tr(lang, "filter_24g"))
                add("LAN" to tr(lang, "filter_lan"))
                add("UNKNOWN" to tr(lang, "filter_unknown"))
                if (state.supportsBlacklist) {
                    add("BLOCKED" to tr(lang, "filter_blocked"))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = p.bgCard,
                            labelColor = p.textSecondary,
                            selectedContainerColor = p.bgRaised,
                            selectedLabelColor = p.textPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == key,
                            borderColor = p.border,
                            selectedBorderColor = p.accent.copy(alpha = 0.5f),
                        ),
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (filter == "PINNED") tr(lang, "no_pinned") else tr(lang, "no_devices"),
                        fontSize = 13.sp,
                        color = p.textMuted,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.mac }) { dev ->
                        DeviceRowCard(
                            dev = dev,
                            lang = lang,
                            supportsBlacklist = state.supportsBlacklist,
                            onTogglePin = { onTogglePin(dev) },
                            onToggleTrust = { onToggleTrust(dev) },
                            onSendWol = { onSendWol(dev) },
                            onBlockClick = { confirmBlockTarget = dev to !dev.isBlocked },
                        )
                    }
                }
            }
        }
    }

    confirmBlockTarget?.let { (dev, willBlock) ->
        AlertDialog(
            onDismissRequest = { confirmBlockTarget = null },
            containerColor = p.bgCard,
            title = {
                Text(
                    text = if (willBlock) tr(lang, "block_confirm_title") else tr(lang, "unblock_confirm_title"),
                    color = p.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (willBlock) tr(lang, "block_confirm_body") else tr(lang, "unblock_confirm_body"),
                        color = p.textSecondary,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "${dev.displayName} (${dev.mac})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = p.textPrimary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBlockTarget = null }) {
                    Text(tr(lang, "btn_cancel"), color = p.textSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmBlockTarget = null
                        onSetBlocked(dev, willBlock)
                    }
                ) {
                    Text(
                        text = tr(lang, "btn_confirm"),
                        color = if (willBlock) p.crit else p.ok,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun DeviceRowCard(
    dev: DeviceItem,
    lang: String,
    supportsBlacklist: Boolean,
    onTogglePin: () -> Unit,
    onToggleTrust: () -> Unit,
    onSendWol: () -> Unit,
    onBlockClick: () -> Unit,
) {
    val p = LocalNccPalette.current
    val hasTraffic = dev.isOnline && (dev.downKbps >= 1.0 || dev.upKbps >= 1.0)
    val ctype = dev.connectType.uppercase()

    Card(
        colors = CardDefaults.cardColors(containerColor = p.bgCard),
        border = BorderStroke(1.dp, p.border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (dev.isOnline) p.ok else p.textMuted.copy(alpha = 0.5f)),
                    )
                    Text(
                        text = dev.displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (dev.isBlocked) {
                        StatusTag(tr(lang, "blocked_tag"), p.critSoft, p.crit)
                    } else if (!dev.isOnline) {
                        StatusTag(tr(lang, "offline_tag"), p.bgRaised, p.textMuted)
                    } else if (!dev.isKnown) {
                        StatusTag(
                            text = tr(lang, "unknown_tag"),
                            bg = p.warnSoft,
                            fg = p.warn,
                            modifier = Modifier.clickable(onClick = onToggleTrust),
                        )
                    }
                }

                // Clean IP + Connection pill (never truncated)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = dev.ip,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = p.textMuted,
                        maxLines = 1,
                    )
                    StatusTag(
                        text = ctype,
                        bg = if (ctype == "5G") p.accentSoft else p.bgRaised,
                        fg = if (ctype == "5G") p.accent else p.textSecondary,
                    )
                }

                // Dedicated compact traffic line only when device is transferring data
                if (hasTraffic) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "↓ ${formatRate(dev.downKbps)}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = p.accent,
                            maxLines = 1,
                        )
                        Text(
                            text = "↑ ${formatRate(dev.upKbps)}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = p.violet,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (dev.isPinned) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Pin",
                        tint = if (dev.isPinned) p.accent else p.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onSendWol, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.PowerSettingsNew,
                        contentDescription = "Wake-on-LAN",
                        tint = p.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (supportsBlacklist && !dev.isProtected) {
                    IconButton(onClick = onBlockClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (dev.isBlocked) Icons.Outlined.VerifiedUser else Icons.Outlined.Block,
                            contentDescription = if (dev.isBlocked) "Unblock" else "Block",
                            tint = if (dev.isBlocked) p.crit else p.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatRate(kbps: Double): String {
    return if (kbps >= 1000.0) {
        String.format("%.1f MB/s", kbps / 1000.0)
    } else {
        "${kbps.toInt()} KB/s"
    }
}

@Composable
private fun StatusTag(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        color = fg,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

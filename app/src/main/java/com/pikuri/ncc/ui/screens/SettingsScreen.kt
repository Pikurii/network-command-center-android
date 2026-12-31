package com.pikuri.ncc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikuri.ncc.data.AppSettings
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.UiState
import com.pikuri.ncc.ui.theme.LocalNccPalette

@Composable
fun SettingsScreen(
    state: UiState,
    onTestRoutes: (String, String, String, String) -> Unit,
    onSave: (AppSettings) -> Unit,
) {
    val p = LocalNccPalette.current
    val lang = state.settings.lang

    var localUrl by rememberSaveable(state.settings.localUrl) { mutableStateOf(state.settings.localUrl) }
    var remoteUrl by rememberSaveable(state.settings.remoteUrl) { mutableStateOf(state.settings.remoteUrl) }
    var authUser by rememberSaveable(state.settings.authUser) { mutableStateOf(state.settings.authUser) }
    var authPass by rememberSaveable(state.settings.authPass) { mutableStateOf(state.settings.authPass) }
    var showPass by remember { mutableStateOf(false) }
    var theme by rememberSaveable(state.settings.theme) { mutableStateOf(state.settings.theme) }
    var appLang by rememberSaveable(state.settings.lang) { mutableStateOf(state.settings.lang) }
    var notifyEnabled by rememberSaveable(state.settings.notifyEnabled) { mutableStateOf(state.settings.notifyEnabled) }
    var notifyUnknown by rememberSaveable(state.settings.notifyUnknown) { mutableStateOf(state.settings.notifyUnknown) }
    var pollMinutes by rememberSaveable(state.settings.pollMinutes) { mutableIntStateOf(state.settings.pollMinutes) }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = p.ok,
        checkedBorderColor = p.ok,
        uncheckedThumbColor = p.textSecondary,
        uncheckedTrackColor = p.bgRaised,
        uncheckedBorderColor = p.border,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Section 1: Connection
        Card(
            colors = CardDefaults.cardColors(containerColor = p.bgCard),
            border = BorderStroke(1.dp, p.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr(lang, "sec_connection"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary,
                    )
                    Text(
                        text = tr(lang, "dual_url_hint"),
                        fontSize = 12.sp,
                        color = p.textMuted,
                    )
                }

                OutlinedTextField(
                    value = localUrl,
                    onValueChange = { localUrl = it },
                    label = { Text(tr(lang, "local_url"), maxLines = 1) },
                    placeholder = { Text("http://192.168.1.10:3020", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = remoteUrl,
                    onValueChange = { remoteUrl = it },
                    label = { Text(tr(lang, "remote_url"), maxLines = 1) },
                    placeholder = { Text("https://net.example.com", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = authUser,
                        onValueChange = { authUser = it },
                        label = { Text(tr(lang, "username"), maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = authPass,
                        onValueChange = { authPass = it },
                        label = { Text(tr(lang, "password"), maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    tint = p.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                state.localTest?.let { res ->
                    Text(
                        text = "LAN: ${res.message}",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (res.ok) p.ok else p.crit,
                    )
                }
                state.remoteTest?.let { res ->
                    Text(
                        text = "Remote: ${res.message}",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (res.ok) p.ok else p.crit,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                ) {
                    OutlinedButton(
                        onClick = { onTestRoutes(localUrl, remoteUrl, authUser, authPass) },
                        enabled = !state.isTestingRoutes && (localUrl.isNotBlank() || remoteUrl.isNotBlank()),
                        border = BorderStroke(1.dp, p.border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(if (state.isTestingRoutes) "..." else tr(lang, "btn_test"), color = p.textPrimary)
                    }
                    Button(
                        onClick = {
                            onSave(
                                AppSettings(
                                    localUrl = localUrl,
                                    remoteUrl = remoteUrl,
                                    authUser = authUser,
                                    authPass = authPass,
                                    theme = theme,
                                    lang = appLang,
                                    notifyEnabled = notifyEnabled,
                                    notifyUnknown = notifyUnknown,
                                    pollMinutes = pollMinutes,
                                )
                            )
                        },
                        enabled = localUrl.isNotBlank() || remoteUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.btnPrimaryBg,
                            contentColor = p.btnPrimaryText,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Text(tr(lang, "btn_save"), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Section 2: Appearance
        Card(
            colors = CardDefaults.cardColors(containerColor = p.bgCard),
            border = BorderStroke(1.dp, p.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = tr(lang, "sec_appearance"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tr(lang, "theme_lbl"), fontSize = 13.sp, color = p.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "dark" to tr(lang, "theme_dark"),
                            "light" to tr(lang, "theme_light"),
                            "system" to tr(lang, "theme_system"),
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = theme == k,
                                onClick = {
                                    theme = k
                                    onSave(state.settings.copy(theme = k))
                                },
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
                }

                HorizontalDivider(thickness = 1.dp, color = p.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tr(lang, "lang_lbl"), fontSize = 13.sp, color = p.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("id" to "Indonesia", "en" to "English").forEach { (k, lbl) ->
                            FilterChip(
                                selected = appLang == k,
                                onClick = {
                                    appLang = k
                                    onSave(state.settings.copy(lang = k))
                                },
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
                }
            }
        }

        // Section 3: Alerts
        Card(
            colors = CardDefaults.cardColors(containerColor = p.bgCard),
            border = BorderStroke(1.dp, p.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = tr(lang, "sec_alerts"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(tr(lang, "notify_lbl"), fontSize = 13.sp, color = p.textPrimary)
                    Switch(
                        checked = notifyEnabled,
                        colors = switchColors,
                        onCheckedChange = {
                            notifyEnabled = it
                            onSave(state.settings.copy(notifyEnabled = it))
                        },
                    )
                }

                if (notifyEnabled) {
                    HorizontalDivider(thickness = 1.dp, color = p.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tr(lang, "notify_unknown_lbl"), fontSize = 13.sp, color = p.textSecondary)
                        Switch(
                            checked = notifyUnknown,
                            colors = switchColors,
                            onCheckedChange = {
                                notifyUnknown = it
                                onSave(state.settings.copy(notifyUnknown = it))
                            },
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tr(lang, "poll_lbl"), fontSize = 13.sp, color = p.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = pollMinutes == mins,
                                    onClick = {
                                        pollMinutes = mins
                                        onSave(state.settings.copy(pollMinutes = mins))
                                    },
                                    label = { Text("${mins}m", fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = p.bgRaised,
                                        labelColor = p.textSecondary,
                                        selectedContainerColor = p.accentSoft,
                                        selectedLabelColor = p.accent,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Network Command Center · v1.0.1",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = p.textMuted,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp),
        )
    }
}

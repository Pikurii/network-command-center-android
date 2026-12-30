package com.pikuri.ncc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikuri.ncc.data.AppSettings
import com.pikuri.ncc.ui.Strings.tr
import com.pikuri.ncc.ui.UiState
import com.pikuri.ncc.ui.theme.LocalNccPalette

@Composable
fun SetupScreen(
    state: UiState,
    onTestRoutes: (String, String, String, String) -> Unit,
    onSaveAndConnect: (AppSettings) -> Unit,
) {
    val p = LocalNccPalette.current
    val lang = state.settings.lang

    var localUrl by rememberSaveable { mutableStateOf(state.settings.localUrl) }
    var remoteUrl by rememberSaveable { mutableStateOf(state.settings.remoteUrl) }
    var authUser by rememberSaveable { mutableStateOf(state.settings.authUser) }
    var authPass by rememberSaveable { mutableStateOf(state.settings.authPass) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgPage)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Wifi,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = "Network Command Center",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textPrimary,
            )
        }

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = p.bgCard),
            border = BorderStroke(1.dp, p.border),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = tr(lang, "setup_title"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary,
                )
                Text(
                    text = tr(lang, "setup_desc"),
                    fontSize = 13.sp,
                    color = p.textSecondary,
                    lineHeight = 18.sp,
                )

                OutlinedTextField(
                    value = localUrl,
                    onValueChange = { localUrl = it },
                    label = { Text(tr(lang, "local_url")) },
                    placeholder = { Text("http://192.168.1.10:3020", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = remoteUrl,
                    onValueChange = { remoteUrl = it },
                    label = { Text(tr(lang, "remote_url")) },
                    placeholder = { Text("https://net.example.com", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = tr(lang, "basic_auth"),
                    fontSize = 12.sp,
                    color = p.textMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = authUser,
                        onValueChange = { authUser = it },
                        label = { Text(tr(lang, "username")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = authPass,
                        onValueChange = { authPass = it },
                        label = { Text(tr(lang, "password")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f),
                    )
                }

                state.localTest?.let { res ->
                    Text(
                        text = "LAN: ${res.message}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (res.ok) p.ok else p.crit,
                    )
                }
                state.remoteTest?.let { res ->
                    Text(
                        text = "Remote: ${res.message}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (res.ok) p.ok else p.crit,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    OutlinedButton(
                        onClick = { onTestRoutes(localUrl, remoteUrl, authUser, authPass) },
                        enabled = !state.isTestingRoutes && (localUrl.isNotBlank() || remoteUrl.isNotBlank()),
                        border = BorderStroke(1.dp, p.border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text(
                            text = if (state.isTestingRoutes) "..." else tr(lang, "btn_test"),
                            color = p.textPrimary,
                        )
                    }
                    Button(
                        onClick = {
                            onSaveAndConnect(
                                state.settings.copy(
                                    localUrl = localUrl,
                                    remoteUrl = remoteUrl,
                                    authUser = authUser,
                                    authPass = authPass,
                                )
                            )
                        },
                        enabled = localUrl.isNotBlank() || remoteUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.btnPrimaryBg,
                            contentColor = p.btnPrimaryText,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text(tr(lang, "btn_connect"), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

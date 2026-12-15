package com.sudantha.fluxdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.R
import com.sudantha.fluxdns.ui.Conn
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.SelectChip
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Motion

@Composable
fun ConnectScreen(
    conn: Conn,
    initialUrl: String,
    initialUser: String,
    initialPass: String,
    onConnect: (url: String, user: String, pass: String) -> Unit,
) {
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    var user by rememberSaveable(initialUser) { mutableStateOf(initialUser.ifBlank { "admin" }) }
    var pass by rememberSaveable(initialPass) { mutableStateOf(initialPass) }
    var showPass by rememberSaveable { mutableStateOf(false) }

    val connecting = conn is Conn.Connecting
    val errMsg = (conn as? Conn.Failed)?.message
    var lastError by remember { mutableStateOf("") }
    LaunchedEffect(errMsg) { if (errMsg != null) lastError = errMsg }

    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Flux.backgroundBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = topPad + 24.dp,
                    bottom = botPad + 24.dp,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Flux.SurfaceRaised)
                        .border(1.dp, Flux.Accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_flux_logo),
                        contentDescription = "Flux DNS",
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Flux DNS",
                        style = MaterialTheme.typography.titleLarge,
                        color = Flux.Text,
                    )
                    Text(
                        "Private DNS Resolver Console",
                        color = Flux.Muted,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "YOUR NETWORK. YOUR RULES.",
                color = Flux.AccentSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.3.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Take control of your DNS.",
                color = Flux.Text,
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Connect to your private resolver to see and manage your network in real time.",
                color = Flux.Muted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(24.dp))

            FluxCard(highlight = true) {
                Text(
                    "Connect Endpoint",
                    style = MaterialTheme.typography.titleMedium,
                    color = Flux.Text,
                )
                Text(
                    "Enter your FluxDNS control plane URL and credentials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Flux.Muted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                )

                AnimatedVisibility(
                    visible = errMsg != null,
                    enter = expandVertically(Motion.enter()) + fadeIn(Motion.enter()),
                    exit = shrinkVertically(Motion.exit()) + fadeOut(Motion.exit()),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Flux.Danger.copy(alpha = 0.08f))
                            .border(1.dp, Flux.Danger.copy(alpha = 0.30f), RoundedCornerShape(9.dp))
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = Flux.Danger, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(errMsg ?: lastError, color = Flux.Danger, fontSize = 12.5.sp, lineHeight = 17.sp)
                    }
                }

                FluxField(
                    value = url,
                    onValueChange = { url = it },
                    label = "Dashboard URL",
                    placeholder = "https://dns.example.com or http://IP:8080",
                    monospace = true,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                )

                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectChip(
                        text = "https://",
                        selected = url.startsWith("https://", ignoreCase = true),
                        onClick = {
                            val bare = url.removePrefix("https://").removePrefix("http://")
                            url = "https://$bare"
                        },
                    )
                    SelectChip(
                        text = "http://",
                        selected = url.startsWith("http://", ignoreCase = true),
                        onClick = {
                            val bare = url.removePrefix("https://").removePrefix("http://")
                            url = "http://$bare"
                        },
                    )
                }

                Spacer(Modifier.height(12.dp))

                FluxField(
                    value = user,
                    onValueChange = { user = it },
                    label = "Username",
                    placeholder = "admin",
                    imeAction = ImeAction.Next,
                )

                Spacer(Modifier.height(12.dp))

                FluxField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = "Password",
                    placeholder = "Optional if login is disabled",
                    password = !showPass,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    onIme = { if (url.isNotBlank() && !connecting) onConnect(url, user, pass) },
                    trailing = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password",
                                tint = Flux.Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )

                Spacer(Modifier.height(18.dp))

                GradientButton(
                    text = if (connecting) "Connecting…" else "Connect",
                    loading = connecting,
                    enabled = url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onConnect(url, user, pass) },
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Credentials are encrypted locally with Android Keystore.",
                color = Flux.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

package com.sudantha.fluxdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.R
import com.sudantha.fluxdns.ui.Conn
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.SelectChip
import com.sudantha.fluxdns.ui.theme.Flux

@OptIn(ExperimentalLayoutApi::class)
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

    val glowAnim = rememberInfiniteTransition(label = "connectGlow")
    val pulse by glowAnim.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "halo",
    )

    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Flux.Screen)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Flux.Cyan.copy(alpha = 0.14f), Flux.Indigo.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.18f),
                        radius = size.minDimension * 0.65f * pulse,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                    radius = size.minDimension * 0.65f * pulse,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = topPad + 28.dp,
                    bottom = botPad + 28.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Flux.Cyan.copy(alpha = 0.20f), Flux.Surface),
                        ),
                    )
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(Flux.Cyan.copy(alpha = 0.7f), Flux.Violet.copy(alpha = 0.7f))),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_flux_logo),
                    contentDescription = "Flux DNS",
                    modifier = Modifier.size(58.dp),
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "Flux DNS",
                style = MaterialTheme.typography.headlineMedium,
                color = Flux.Text,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Connect to your private DNS filter dashboard to monitor live queries, shield threats, and tune resolvers.",
                style = MaterialTheme.typography.bodySmall,
                color = Flux.Muted,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )

            Spacer(Modifier.height(24.dp))

            FluxCard(highlight = true) {
                Text(
                    "Dashboard Connection",
                    style = MaterialTheme.typography.titleMedium,
                    color = Flux.Text,
                )
                Text(
                    "You can update these credentials anytime in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Flux.Muted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                )

                AnimatedVisibility(
                    visible = errMsg != null,
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150)),
                ) {
                    if (errMsg != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Flux.Red.copy(alpha = 0.12f))
                                .border(1.dp, Flux.Red.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = Flux.Red, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(errMsg, color = Flux.Red, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }

                FluxField(
                    value = url,
                    onValueChange = { url = it },
                    label = "Dashboard URL",
                    placeholder = "https://dns.yourdomain.com or http://IP:8080",
                    leading = Icons.Rounded.Language,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                )

                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    leading = Icons.Rounded.Person,
                    imeAction = ImeAction.Next,
                )

                Spacer(Modifier.height(12.dp))

                FluxField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = "Password (leave empty if login disabled)",
                    placeholder = "Enter admin password",
                    leading = Icons.Rounded.Lock,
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
                            )
                        }
                    },
                )

                Spacer(Modifier.height(20.dp))

                GradientButton(
                    text = if (connecting) "Connecting…" else "Connect Dashboard",
                    icon = Icons.Rounded.Dns,
                    loading = connecting,
                    enabled = url.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onConnect(url, user, pass) },
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "DoT • DoH • UDP/TCP • Encrypted Session Auth",
                color = Flux.Dim,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

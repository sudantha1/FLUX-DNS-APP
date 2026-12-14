package com.sudantha.fluxdns.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.BuildConfig
import com.sudantha.fluxdns.R
import com.sudantha.fluxdns.data.Catalog
import com.sudantha.fluxdns.data.Cfg.bool
import com.sudantha.fluxdns.data.Cfg.int
import com.sudantha.fluxdns.data.Cfg.str
import com.sudantha.fluxdns.data.Cfg.strList
import com.sudantha.fluxdns.data.Cfg.with
import com.sudantha.fluxdns.data.Cfg.withStrings
import com.sudantha.fluxdns.data.LiveStatus
import com.sudantha.fluxdns.ui.Conn
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GhostButton
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.PulseDot
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.ToggleRow
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.serialization.json.JsonObject
import java.util.Locale

@Composable
fun SettingsScreen(
    listState: LazyListState,
    contentPadding: PaddingValues,
    conn: Conn,
    savedUrl: String,
    savedUser: String,
    savedPass: String,
    config: JsonObject?,
    live: LiveStatus?,
    saving: Boolean,
    onSaveConnection: (url: String, user: String, pass: String) -> Unit,
    onLogout: () -> Unit,
    onUpdateConfig: (msg: String?, (JsonObject) -> JsonObject) -> Unit,
    onFlushCache: () -> Unit,
    onResetAnalytics: () -> Unit,
) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Flux.Surface,
            titleContentColor = Flux.Text,
            textContentColor = Flux.Muted,
            title = { Text("Clear Logs & Analytics?") },
            text = { Text("This permanently clears all saved DNS query logs and analytics history on your FluxDNS server.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetAnalytics()
                    },
                ) {
                    Text("Clear All", color = Flux.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = Flux.Muted)
                }
            },
        )
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        // 1. Dashboard URL, Username & Password Setup Card
        item(key = "conn_setup") {
            var url by rememberSaveable(savedUrl) { mutableStateOf(savedUrl) }
            var user by rememberSaveable(savedUser) { mutableStateOf(savedUser.ifBlank { "admin" }) }
            var pass by rememberSaveable(savedPass) { mutableStateOf(savedPass) }
            var showPass by rememberSaveable { mutableStateOf(false) }

            val connected = conn as? Conn.Connected
            val isConnecting = conn is Conn.Connecting

            FluxCard(highlight = true) {
                SectionHeader(
                    title = "Dashboard Connection",
                    subtitle = "Configure your FluxDNS server URL, username & password",
                    trailing = {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (connected != null) Flux.Green.copy(alpha = 0.14f) else Flux.Amber.copy(alpha = 0.14f),
                                )
                                .border(
                                    1.dp,
                                    if (connected != null) Flux.Green.copy(alpha = 0.4f) else Flux.Amber.copy(alpha = 0.4f),
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PulseDot(
                                color = if (connected != null) Flux.Green else Flux.Amber,
                                active = connected != null,
                                size = 6.dp,
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                when {
                                    connected != null -> "Online"
                                    isConnecting -> "Syncing…"
                                    else -> "Offline"
                                },
                                color = if (connected != null) Flux.Green else Flux.Amber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                )

                Spacer(Modifier.height(14.dp))

                FluxField(
                    value = url,
                    onValueChange = { url = it },
                    label = "Dashboard URL",
                    placeholder = "https://dns.yourdomain.com or http://IP:8080",
                    leading = Icons.Rounded.Language,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                )

                Spacer(Modifier.height(10.dp))

                FluxField(
                    value = user,
                    onValueChange = { user = it },
                    label = "Username",
                    placeholder = "admin",
                    leading = Icons.Rounded.Person,
                    imeAction = ImeAction.Next,
                )

                Spacer(Modifier.height(10.dp))

                FluxField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = "Password",
                    placeholder = "Admin password (empty if login disabled)",
                    leading = Icons.Rounded.Lock,
                    password = !showPass,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    onIme = { if (url.isNotBlank()) onSaveConnection(url, user, pass) },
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

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GradientButton(
                        text = "Save & Reconnect",
                        icon = Icons.Rounded.Sync,
                        loading = isConnecting,
                        enabled = url.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        onClick = { onSaveConnection(url, user, pass) },
                    )
                    if (connected?.authEnabled == true) {
                        GhostButton(
                            text = "Logout",
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            tint = Flux.Red,
                            onClick = onLogout,
                        )
                    }
                }
            }
        }

        // 2. Upstreams & EDNS Client Subnet (ECS)
        if (config != null) {
            item(key = "upstreams") {
                val initStrategy = config.str("upstreams.strategy", "parallel_best")
                val initTimeout = config.int("upstreams.timeout_sec", 3).toString()
                val initServers = config.strList("upstreams.servers").joinToString("\n")
                val initEcs = config.bool("ecs.enabled", true)
                val initV4 = config.int("ecs.ipv4_mask", 24).toString()
                val initV6 = config.int("ecs.ipv6_mask", 56).toString()
                val initCustomIp = config.str("ecs.custom_ip", "")

                var strategy by rememberSaveable(initStrategy) { mutableStateOf(initStrategy) }
                var timeout by rememberSaveable(initTimeout) { mutableStateOf(initTimeout) }
                var serversText by rememberSaveable(initServers) { mutableStateOf(initServers) }
                var ecsEnabled by rememberSaveable(initEcs) { mutableStateOf(initEcs) }
                var ecsV4 by rememberSaveable(initV4) { mutableStateOf(initV4) }
                var ecsV6 by rememberSaveable(initV6) { mutableStateOf(initV6) }
                var ecsCustom by rememberSaveable(initCustomIp) { mutableStateOf(initCustomIp) }

                val parsedLines = serversText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val isEcsPreset = ecsEnabled && Catalog.ecsPreset.all { it in parsedLines }
                val isPrivPreset = !isEcsPreset && Catalog.privacyPreset.all { it in parsedLines }

                FluxCard {
                    SectionHeader(
                        title = "Upstreams & ECS",
                        subtitle = "Configure fast upstream resolvers and nearest-CDN routing",
                    )
                    Spacer(Modifier.height(12.dp))

                    // Quick Presets
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetButton(
                            title = "ECS-Fast",
                            sub = "Google + Quad9 ECS",
                            active = isEcsPreset,
                            color = Flux.Cyan,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                serversText = Catalog.ecsPreset.joinToString("\n")
                                ecsEnabled = true
                                onUpdateConfig("ECS-Fast preset applied") {
                                    it.withStrings("upstreams.servers", Catalog.ecsPreset)
                                        .with("ecs.enabled", true)
                                }
                            },
                        )
                        PresetButton(
                            title = "Privacy",
                            sub = "Cloudflare + Quad9",
                            active = isPrivPreset,
                            color = Flux.Violet,
                            icon = Icons.Rounded.Shield,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                serversText = Catalog.privacyPreset.joinToString("\n")
                                ecsEnabled = false
                                onUpdateConfig("Privacy preset applied") {
                                    it.withStrings("upstreams.servers", Catalog.privacyPreset)
                                        .with("ecs.enabled", false)
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("Upstream Strategy", color = Flux.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))

                    val strategies = listOf(
                        "parallel_best" to "Parallel Best (Race 2 Fastest)",
                        "random" to "Random (Single + Fallback)",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        strategies.forEach { (id, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (strategy == id) Flux.Cyan.copy(alpha = 0.14f) else Flux.Bg.copy(alpha = 0.55f))
                                    .border(1.dp, if (strategy == id) Flux.Cyan.copy(alpha = 0.6f) else Flux.Stroke, RoundedCornerShape(12.dp))
                                    .clickable { strategy = id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, color = Flux.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                if (strategy == id) Icon(Icons.Rounded.CheckCircle, null, tint = Flux.Cyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FluxField(
                        value = timeout,
                        onValueChange = { timeout = it.filter(Char::isDigit) },
                        label = "Upstream Timeout (sec)",
                        keyboardType = KeyboardType.Number,
                    )

                    Spacer(Modifier.height(10.dp))
                    FluxField(
                        value = serversText,
                        onValueChange = { serversText = it },
                        label = "Upstream DNS Servers (one per line)",
                        placeholder = "https://dns.google/dns-query\n8.8.8.8:53",
                        singleLine = false,
                        minLines = 3,
                    )

                    Spacer(Modifier.height(10.dp))
                    ToggleRow(
                        title = "EDNS Client Subnet (ECS)",
                        desc = "Forward truncated subnet mask for nearest CDN edge routing.",
                        checked = ecsEnabled,
                        icon = Icons.Rounded.Dns,
                        tint = Flux.Cyan,
                        onChange = { ecsEnabled = it },
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FluxField(
                            value = ecsV4,
                            onValueChange = { ecsV4 = it.filter(Char::isDigit) },
                            label = "IPv4 Mask",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FluxField(
                            value = ecsV6,
                            onValueChange = { ecsV6 = it.filter(Char::isDigit) },
                            label = "IPv6 Mask",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    FluxField(
                        value = ecsCustom,
                        onValueChange = { ecsCustom = it },
                        label = "Custom ECS IP Override",
                        placeholder = "Auto (client IP)",
                    )

                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Save & Apply Upstreams",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val list = serversText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            val t = timeout.toIntOrNull()?.coerceIn(1, 30) ?: 3
                            val v4 = ecsV4.toIntOrNull()?.coerceIn(8, 32) ?: 24
                            val v6 = ecsV6.toIntOrNull()?.coerceIn(24, 128) ?: 56
                            onUpdateConfig("Upstreams & ECS applied live") {
                                it.with("upstreams.strategy", strategy)
                                    .with("upstreams.timeout_sec", t)
                                    .withStrings("upstreams.servers", list)
                                    .with("ecs.enabled", ecsEnabled)
                                    .with("ecs.ipv4_mask", v4)
                                    .with("ecs.ipv6_mask", v6)
                                    .with("ecs.custom_ip", ecsCustom.trim())
                            }
                        },
                    )
                }
            }

            // 3. DNS Cache & Performance
            item(key = "cache") {
                val initCache = config.bool("caching.enabled", true)
                val initStale = config.bool("caching.serve_stale", true)
                val initPrefetch = config.bool("caching.prefetch", true)
                val initMax = config.int("caching.max_items", 10000).toString()
                val initMinTtl = config.int("caching.min_ttl_sec", 60).toString()
                val initMaxTtl = config.int("caching.max_ttl_sec", 3600).toString()

                var cacheOn by rememberSaveable(initCache) { mutableStateOf(initCache) }
                var staleOn by rememberSaveable(initStale) { mutableStateOf(initStale) }
                var prefetchOn by rememberSaveable(initPrefetch) { mutableStateOf(initPrefetch) }
                var maxItems by rememberSaveable(initMax) { mutableStateOf(initMax) }
                var minTtl by rememberSaveable(initMinTtl) { mutableStateOf(initMinTtl) }
                var maxTtl by rememberSaveable(initMaxTtl) { mutableStateOf(initMaxTtl) }

                val c = live?.cache
                val sub = if (c != null) {
                    "${fmt(c.entries)} / ${fmt(c.maxItems)} entries • ${fmt(c.staleHits)} stale hits • ${fmt(c.prefetched)} prefetched"
                } else {
                    "Sharded wire-byte RAM cache + Serve-Stale (RFC 8767) + Prefetching"
                }

                FluxCard {
                    SectionHeader(
                        title = "DNS Cache & Performance",
                        subtitle = sub,
                        trailing = {
                            GhostButton(
                                text = "Flush",
                                icon = Icons.Rounded.CleaningServices,
                                onClick = onFlushCache,
                            )
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "In-Memory DNS Cache",
                        desc = "Sub-millisecond (~0.0 ms) sharded wire-byte response cache.",
                        checked = cacheOn,
                        icon = Icons.Rounded.Memory,
                        tint = Flux.Cyan,
                        onChange = { cacheOn = it },
                    )
                    HorizontalDivider(color = Flux.Stroke)
                    ToggleRow(
                        title = "Serve-Stale (0ms RFC 8767)",
                        desc = "Answer immediately from expired cache while refreshing in background.",
                        checked = staleOn,
                        icon = Icons.Rounded.Bolt,
                        tint = Flux.Green,
                        onChange = { staleOn = it },
                    )
                    HorizontalDivider(color = Flux.Stroke)
                    ToggleRow(
                        title = "Background Prefetch",
                        desc = "Proactively refresh popular records right before TTL expiry.",
                        checked = prefetchOn,
                        icon = Icons.Rounded.Sync,
                        tint = Flux.Violet,
                        onChange = { prefetchOn = it },
                    )

                    Spacer(Modifier.height(10.dp))
                    FluxField(
                        value = maxItems,
                        onValueChange = { maxItems = it.filter(Char::isDigit) },
                        label = "Max Cache Entries",
                        keyboardType = KeyboardType.Number,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FluxField(
                            value = minTtl,
                            onValueChange = { minTtl = it.filter(Char::isDigit) },
                            label = "Min TTL (sec)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FluxField(
                            value = maxTtl,
                            onValueChange = { maxTtl = it.filter(Char::isDigit) },
                            label = "Max TTL (sec)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Save Cache Settings",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val maxI = maxItems.toIntOrNull()?.coerceIn(100, 500000) ?: 10000
                            val minT = minTtl.toIntOrNull()?.coerceIn(0, 86400) ?: 60
                            val maxT = maxTtl.toIntOrNull()?.coerceIn(60, 86400) ?: 3600
                            onUpdateConfig("Cache settings saved") {
                                it.with("caching.enabled", cacheOn)
                                    .with("caching.serve_stale", staleOn)
                                    .with("caching.prefetch", prefetchOn)
                                    .with("caching.max_items", maxI)
                                    .with("caching.min_ttl_sec", minT)
                                    .with("caching.max_ttl_sec", maxT)
                            }
                        },
                    )
                }
            }

            // 4. Server Admin Credentials & Disk Storage
            item(key = "server_auth") {
                val initAdminUser = config.str("auth.username", "admin")
                val initAdminPass = config.str("auth.password", "")
                var adminUser by rememberSaveable(initAdminUser) { mutableStateOf(initAdminUser) }
                var adminPass by rememberSaveable(initAdminPass) { mutableStateOf(initAdminPass) }
                var showAdminPass by rememberSaveable { mutableStateOf(false) }

                val kb = live?.stats?.logSizeKb ?: 0.0
                val sizeText = if (kb >= 1024.0) {
                    String.format(Locale.US, "%.2f MB", kb / 1024.0)
                } else {
                    String.format(Locale.US, "%.1f KB", kb)
                }

                FluxCard {
                    SectionHeader(
                        title = "Server Admin & Disk Storage",
                        subtitle = "Disk logs: $sizeText saved (auto-pruned at 90 days / 40 MB)",
                        trailing = {
                            Icon(Icons.Rounded.Storage, null, tint = Flux.Cyan, modifier = Modifier.size(20.dp))
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    FluxField(
                        value = adminUser,
                        onValueChange = { adminUser = it },
                        label = "Server Admin Username",
                        leading = Icons.Rounded.Person,
                    )
                    Spacer(Modifier.height(10.dp))
                    FluxField(
                        value = adminPass,
                        onValueChange = { adminPass = it },
                        label = "Server Admin Password (empty = disable login)",
                        leading = Icons.Rounded.Lock,
                        password = !showAdminPass,
                        keyboardType = KeyboardType.Password,
                        trailing = {
                            IconButton(onClick = { showAdminPass = !showAdminPass }) {
                                Icon(
                                    if (showAdminPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = Flux.Muted,
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Update Server Login",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onUpdateConfig("Server login credentials updated") {
                                it.with("auth.username", adminUser.trim().ifBlank { "admin" })
                                    .with("auth.password", adminPass)
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostButton(
                        text = "Clear Saved Logs & Analytics",
                        icon = Icons.Rounded.DeleteForever,
                        tint = Flux.Red,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { confirmReset = true },
                    )
                }
            }
        }

        // 5. About Flux DNS Card
        item(key = "about") {
            FluxCard(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_flux_logo),
                        contentDescription = "Flux DNS",
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Flux DNS", style = MaterialTheme.typography.titleMedium, color = Flux.Text)
                        Text(
                            "v${BuildConfig.VERSION_NAME} • Native Private DNS Command Center",
                            color = Flux.Muted,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetButton(
    title: String,
    sub: String,
    active: Boolean,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) color.copy(alpha = 0.16f) else Flux.Bg.copy(alpha = 0.6f))
            .border(1.dp, if (active) color else Flux.Stroke, RoundedCornerShape(16.dp))
            .bounceClick(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, color = Flux.Text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
            if (active) {
                Icon(Icons.Rounded.CheckCircle, null, tint = color, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(sub, color = Flux.Muted, fontSize = 11.sp)
    }
}

package com.sudantha.fluxdns.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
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
import com.sudantha.fluxdns.ui.components.ScreenHeading
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.SectionLabel
import com.sudantha.fluxdns.ui.components.StatusDot
import com.sudantha.fluxdns.ui.components.ToggleRow
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.serialization.json.JsonObject
import java.util.Locale

@Composable
fun SettingsScreen(
    scrollState: ScrollState,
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
            title = { Text("Purge Logs & Analytics?") },
            text = { Text("This clears all persisted query logs and historical metrics on the FluxDNS server.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetAnalytics()
                    },
                ) {
                    Text("Purge", color = Flux.Danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = Flux.Muted)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeading(
            title = "Settings",
            subtitle = "Manage your server and connection.",
            eyebrow = "PREFERENCES",
            icon = Icons.Rounded.Tune,
        )

        // 1. Dashboard Endpoint & Credentials
        var url by rememberSaveable(savedUrl) { mutableStateOf(savedUrl) }
        var user by rememberSaveable(savedUser) { mutableStateOf(savedUser.ifBlank { "admin" }) }
        var pass by rememberSaveable(savedPass) { mutableStateOf(savedPass) }
        var showPass by rememberSaveable { mutableStateOf(false) }

        val connected = conn as? Conn.Connected
        val isConnecting = conn is Conn.Connecting

        FluxCard(highlight = true) {
            SectionHeader(
                title = "Dashboard Connection",
                subtitle = "Control plane URL and authentication credentials",
                trailing = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Flux.SurfaceHi)
                            .border(1.dp, Flux.Stroke, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusDot(active = connected != null, size = 6.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                connected != null -> "CONNECTED"
                                isConnecting -> "CONNECTING"
                                else -> "OFFLINE"
                            },
                            color = if (connected != null) Flux.Text else Flux.Muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
            )

            Spacer(Modifier.height(12.dp))

            FluxField(
                value = url,
                onValueChange = { url = it },
                label = "Dashboard URL",
                placeholder = "https://dns.example.com or http://IP:8080",
                monospace = true,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
            )

            Spacer(Modifier.height(10.dp))

            FluxField(
                value = user,
                onValueChange = { user = it },
                label = "Username",
                placeholder = "admin",
                imeAction = ImeAction.Next,
            )

            Spacer(Modifier.height(10.dp))

            FluxField(
                value = pass,
                onValueChange = { pass = it },
                label = "Password",
                placeholder = "Optional if server login is disabled",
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
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GradientButton(
                    text = "Save & Reconnect",
                    loading = isConnecting,
                    enabled = url.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    onClick = { onSaveConnection(url, user, pass) },
                )
                if (connected?.authEnabled == true) {
                    GhostButton(
                        text = "Sign Out",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        danger = true,
                        onClick = onLogout,
                    )
                }
            }
        }

        if (config != null) {
            // 2. Upstreams & EDNS Client Subnet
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
                    title = "Upstream Resolvers & ECS",
                    subtitle = "Forwarding resolvers and EDNS Client Subnet routing",
                )
                Spacer(Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetCard(
                        title = "ECS-Fast",
                        sub = "Google + Quad9 ECS",
                        active = isEcsPreset,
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
                    PresetCard(
                        title = "Privacy",
                        sub = "Cloudflare + Quad9",
                        active = isPrivPreset,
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

                Spacer(Modifier.height(12.dp))
                SectionLabel("Resolution Strategy")
                Spacer(Modifier.height(6.dp))

                val strategies = listOf(
                    "parallel_best" to "Parallel Best (race fastest two resolvers)",
                    "random" to "Random (single resolver with fallback)",
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    strategies.forEach { (id, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (strategy == id) Flux.Accent.copy(alpha = 0.10f) else Flux.Bg)
                                .border(
                                    1.dp,
                                    if (strategy == id) Flux.Accent.copy(alpha = 0.55f) else Flux.Stroke,
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable { strategy = id }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, color = Flux.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            if (strategy == id) Icon(Icons.Rounded.Check, null, tint = Flux.Accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                FluxField(
                    value = timeout,
                    onValueChange = { timeout = it.filter(Char::isDigit) },
                    label = "Timeout (sec)",
                    monospace = true,
                    keyboardType = KeyboardType.Number,
                )

                Spacer(Modifier.height(10.dp))
                FluxField(
                    value = serversText,
                    onValueChange = { serversText = it },
                    label = "Upstream Endpoints (one per line)",
                    placeholder = "https://dns.google/dns-query\n8.8.8.8:53",
                    monospace = true,
                    singleLine = false,
                    minLines = 3,
                )

                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "EDNS Client Subnet (ECS)",
                    desc = "Forward truncated prefix mask for nearest CDN POP selection.",
                    checked = ecsEnabled,
                    onChange = { ecsEnabled = it },
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluxField(
                        value = ecsV4,
                        onValueChange = { ecsV4 = it.filter(Char::isDigit) },
                        label = "IPv4 Prefix",
                        monospace = true,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                    FluxField(
                        value = ecsV6,
                        onValueChange = { ecsV6 = it.filter(Char::isDigit) },
                        label = "IPv6 Prefix",
                        monospace = true,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(10.dp))
                FluxField(
                    value = ecsCustom,
                    onValueChange = { ecsCustom = it },
                    label = "ECS Client IP Override",
                    placeholder = "Automatic",
                    monospace = true,
                )

                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Apply Upstreams",
                    loading = saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val list = serversText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val t = timeout.toIntOrNull()?.coerceIn(1, 30) ?: 3
                        val v4 = ecsV4.toIntOrNull()?.coerceIn(8, 32) ?: 24
                        val v6 = ecsV6.toIntOrNull()?.coerceIn(24, 128) ?: 56
                        onUpdateConfig("Upstream configuration applied") {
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

            // 3. DNS Cache & Performance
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
                "${fmt(c.entries)} / ${fmt(c.maxItems)} entries · ${fmt(c.staleHits)} stale · ${fmt(c.prefetched)} prefetched"
            } else {
                "Wire-byte RAM cache, RFC 8767 Serve-Stale, and proactive prefetch"
            }

            FluxCard {
                SectionHeader(
                    title = "Resolver Cache",
                    subtitle = sub,
                    trailing = {
                        GhostButton(text = "Flush", onClick = onFlushCache)
                    },
                )
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "In-Memory Wire Cache",
                    desc = "Sub-millisecond sharded response cache.",
                    checked = cacheOn,
                    onChange = { cacheOn = it },
                )
                HorizontalDivider(color = Flux.Stroke)
                ToggleRow(
                    title = "Serve-Stale (RFC 8767)",
                    desc = "Serve expired records immediately while revalidating asynchronously.",
                    checked = staleOn,
                    onChange = { staleOn = it },
                )
                HorizontalDivider(color = Flux.Stroke)
                ToggleRow(
                    title = "Proactive Prefetch",
                    desc = "Refresh hot domains prior to TTL expiration.",
                    checked = prefetchOn,
                    onChange = { prefetchOn = it },
                )

                Spacer(Modifier.height(10.dp))
                FluxField(
                    value = maxItems,
                    onValueChange = { maxItems = it.filter(Char::isDigit) },
                    label = "Max Entries",
                    monospace = true,
                    keyboardType = KeyboardType.Number,
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluxField(
                        value = minTtl,
                        onValueChange = { minTtl = it.filter(Char::isDigit) },
                        label = "Min TTL (sec)",
                        monospace = true,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                    FluxField(
                        value = maxTtl,
                        onValueChange = { maxTtl = it.filter(Char::isDigit) },
                        label = "Max TTL (sec)",
                        monospace = true,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Save Cache Policy",
                    loading = saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val maxI = maxItems.toIntOrNull()?.coerceIn(100, 500000) ?: 10000
                        val minT = minTtl.toIntOrNull()?.coerceIn(0, 86400) ?: 60
                        val maxT = maxTtl.toIntOrNull()?.coerceIn(60, 86400) ?: 3600
                        onUpdateConfig("Cache policy saved") {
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

            // 4. Server Admin Access & Disk Logs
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
                    title = "Server Access & Log Storage",
                    subtitle = "Persisted query log: $sizeText (90-day / 40 MB retention)",
                )
                Spacer(Modifier.height(12.dp))
                FluxField(
                    value = adminUser,
                    onValueChange = { adminUser = it },
                    label = "Server Admin Username",
                )
                Spacer(Modifier.height(10.dp))
                FluxField(
                    value = adminPass,
                    onValueChange = { adminPass = it },
                    label = "Server Admin Password (empty disables auth)",
                    password = !showAdminPass,
                    keyboardType = KeyboardType.Password,
                    trailing = {
                        IconButton(onClick = { showAdminPass = !showAdminPass }) {
                            Icon(
                                if (showAdminPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = Flux.Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Update Server Access",
                    loading = saving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onUpdateConfig("Server credentials updated") {
                            it.with("auth.username", adminUser.trim().ifBlank { "admin" })
                                .with("auth.password", adminPass)
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = "Purge Saved Logs & Analytics",
                    danger = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { confirmReset = true },
                )
            }
        }

        // 5. Build Metadata
        FluxCard(padding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_flux_logo),
                    contentDescription = "Flux DNS",
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Flux DNS", style = MaterialTheme.typography.titleSmall, color = Flux.Text)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} · Private DNS Control Client",
                        color = Flux.Muted,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    title: String,
    sub: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) Flux.Accent.copy(alpha = 0.12f) else Flux.Bg)
            .border(1.dp, if (active) Flux.Accent.copy(alpha = 0.6f) else Flux.Stroke, RoundedCornerShape(9.dp))
            .bounceClick(onClick = onClick)
            .padding(11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
            if (active) Icon(Icons.Rounded.Check, null, tint = Flux.Accent, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(sub, color = Flux.Muted, fontSize = 11.sp)
    }
}

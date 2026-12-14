package com.sudantha.fluxdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.Catalog
import com.sudantha.fluxdns.data.Cfg.bool
import com.sudantha.fluxdns.data.Cfg.int
import com.sudantha.fluxdns.data.Cfg.intList
import com.sudantha.fluxdns.data.Cfg.str
import com.sudantha.fluxdns.data.Cfg.strList
import com.sudantha.fluxdns.data.Cfg.with
import com.sudantha.fluxdns.data.Cfg.withInts
import com.sudantha.fluxdns.data.Cfg.withStrings
import com.sudantha.fluxdns.ui.components.Favicon
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.Segmented
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.ToggleRow
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.serialization.json.JsonObject

private val DAY_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldScreen(
    listState: LazyListState,
    contentPadding: PaddingValues,
    config: JsonObject?,
    saving: Boolean,
    onUpdateConfig: (msg: String?, (JsonObject) -> JsonObject) -> Unit,
) {
    var seg by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        item(key = "seg", contentType = "seg") {
            Segmented(
                options = listOf("Security", "Blocking & TLS", "Parental"),
                selected = seg,
                onSelect = { seg = it },
            )
        }

        if (config == null) {
            items(3, key = { "shield_sk_$it" }) {
                FluxCard {
                    Skeleton(Modifier.fillMaxWidth(0.5f), 18.dp)
                    Spacer(Modifier.height(12.dp))
                    Skeleton(Modifier.fillMaxWidth(), 56.dp)
                }
            }
            return@LazyColumn
        }

        when (seg) {
            0 -> {
                val threats = config.strList("blocking.threat_lists")
                val tifOn = Catalog.THREAT_TIF in threats
                val phishOn = Catalog.THREAT_PHISH in threats
                val rebindOn = config.bool("security.rebinding_protection", true)
                val rlOn = config.bool("security.rate_limit_enabled", false)

                item(key = "sec_threats") {
                    FluxCard {
                        SectionHeader(
                            title = "Threat Protection",
                            subtitle = "Real-time shield against malware, phishing, ransomware & C2 domains",
                        )
                        Spacer(Modifier.height(8.dp))
                        ToggleRow(
                            title = "HaGeZi Threat Intelligence",
                            desc = "Blocks malware, cryptojacking, scam, and command-and-control domains.",
                            checked = tifOn,
                            icon = Icons.Rounded.GppGood,
                            tint = Flux.Cyan,
                            onChange = { on ->
                                val next = if (on) (threats + Catalog.THREAT_TIF).distinct() else threats - Catalog.THREAT_TIF
                                onUpdateConfig(if (on) "Threat Intelligence enabled" else "Threat Intelligence paused") {
                                    it.withStrings("blocking.threat_lists", next)
                                }
                            },
                        )
                        HorizontalDivider(color = Flux.Stroke)
                        ToggleRow(
                            title = "Phishing Army Protection",
                            desc = "Blocks active phishing websites targeting credentials and banking logins.",
                            checked = phishOn,
                            icon = Icons.Rounded.Phishing,
                            tint = Flux.Violet,
                            onChange = { on ->
                                val next = if (on) (threats + Catalog.THREAT_PHISH).distinct() else threats - Catalog.THREAT_PHISH
                                onUpdateConfig(if (on) "Phishing Army enabled" else "Phishing Army paused") {
                                    it.withStrings("blocking.threat_lists", next)
                                }
                            },
                        )
                        HorizontalDivider(color = Flux.Stroke)
                        ToggleRow(
                            title = "DNS Rebinding Protection",
                            desc = "Prevents external domains from resolving to private LAN IPs (192.168.x.x / 127.0.0.1).",
                            checked = rebindOn,
                            icon = Icons.Rounded.Router,
                            tint = Flux.Green,
                            onChange = { on ->
                                onUpdateConfig("Rebinding protection updated") {
                                    it.with("security.rebinding_protection", on)
                                }
                            },
                        )
                    }
                }

                item(key = "sec_ratelimit") {
                    val initQps = config.int("security.rate_limit_qps", 50).toString()
                    val initBurst = config.int("security.rate_limit_burst", 100).toString()
                    var qps by rememberSaveable(initQps) { mutableStateOf(initQps) }
                    var burst by rememberSaveable(initBurst) { mutableStateOf(initBurst) }

                    FluxCard {
                        SectionHeader(
                            title = "Flood & Abuse Guard",
                            subtitle = "Token-bucket rate limiter protecting your VPS against UDP floods",
                        )
                        Spacer(Modifier.height(6.dp))
                        ToggleRow(
                            title = "Per-Client Rate Limiting",
                            desc = "Silently drops abusive clients exceeding the QPS & burst thresholds.",
                            checked = rlOn,
                            icon = Icons.Rounded.Speed,
                            tint = Flux.Amber,
                            onChange = { on ->
                                onUpdateConfig(if (on) "Rate limiting enabled" else "Rate limiting disabled") {
                                    it.with("security.rate_limit_enabled", on)
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FluxField(
                                value = qps,
                                onValueChange = { qps = it.filter(Char::isDigit) },
                                label = "Queries / Sec (QPS)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                            FluxField(
                                value = burst,
                                onValueChange = { burst = it.filter(Char::isDigit) },
                                label = "Burst Allowance",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        GradientButton(
                            text = "Save Rate Limit",
                            icon = Icons.Rounded.Security,
                            loading = saving,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val q = qps.toIntOrNull()?.coerceIn(1, 10000) ?: 50
                                val b = burst.toIntOrNull()?.coerceIn(1, 20000) ?: 100
                                onUpdateConfig("Rate limits saved") {
                                    it.with("security.rate_limit_qps", q)
                                        .with("security.rate_limit_burst", b)
                                }
                            },
                        )
                    }
                }
            }

            1 -> {
                val blockEnabled = config.bool("blocking.enabled", true)
                val curMode = config.str("blocking.block_type", "zeroip")
                val initTtl = config.int("blocking.block_ttl_sec", 60).toString()

                item(key = "blk_behavior") {
                    var mode by rememberSaveable(curMode) { mutableStateOf(curMode) }
                    var ttl by rememberSaveable(initTtl) { mutableStateOf(initTtl) }

                    FluxCard {
                        SectionHeader(
                            title = "Blocking Behavior",
                            subtitle = "Control how filtered DNS queries respond to client devices",
                        )
                        Spacer(Modifier.height(6.dp))
                        ToggleRow(
                            title = "Enable Ad & Tracker Blocking",
                            desc = "Pause or resume all blocklists instantly without removing them.",
                            checked = blockEnabled,
                            icon = Icons.Rounded.Shield,
                            tint = Flux.Cyan,
                            onChange = { on ->
                                onUpdateConfig(if (on) "Blocking resumed" else "Blocking paused") {
                                    it.with("blocking.enabled", on)
                                }
                            },
                        )

                        Spacer(Modifier.height(12.dp))
                        Text("Block Response Mode", color = Flux.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))

                        val modes = listOf(
                            Triple("zeroip", "ZeroIP (0.0.0.0 / ::)", "Fastest instant null response"),
                            Triple("nxdomain", "NXDOMAIN", "Non-existent domain standard reply"),
                            Triple("refused", "REFUSED", "Explicit policy refusal code"),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            modes.forEach { (id, title, sub) ->
                                OptionCard(
                                    title = title,
                                    subtitle = sub,
                                    selected = mode == id,
                                    onClick = { mode = id },
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        FluxField(
                            value = ttl,
                            onValueChange = { ttl = it.filter(Char::isDigit) },
                            label = "Block Response TTL (seconds)",
                            keyboardType = KeyboardType.Number,
                        )
                        Spacer(Modifier.height(14.dp))
                        GradientButton(
                            text = "Save Blocking Behavior",
                            loading = saving,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val t = ttl.toIntOrNull()?.coerceIn(1, 86400) ?: 60
                                onUpdateConfig("Blocking behavior saved") {
                                    it.with("blocking.block_type", mode)
                                        .with("blocking.block_ttl_sec", t)
                                }
                            },
                        )
                    }
                }

                item(key = "tls_setup") {
                    val curTls = config.str("tls.mode", "none")
                    val curDom = config.str("tls.domain", "")
                    val curCert = config.str("tls.cert_file", "")
                    val curKey = config.str("tls.key_file", "")

                    var tlsMode by rememberSaveable(curTls) { mutableStateOf(curTls) }
                    var tlsDomain by rememberSaveable(curDom) { mutableStateOf(curDom) }
                    var certFile by rememberSaveable(curCert) { mutableStateOf(curCert) }
                    var keyFile by rememberSaveable(curKey) { mutableStateOf(curKey) }

                    FluxCard {
                        SectionHeader(
                            title = "Android Private DNS (DoT / TLS)",
                            subtitle = "Configure DNS-over-TLS (Port 853) & Auto-TLS via Let's Encrypt",
                        )
                        Spacer(Modifier.height(12.dp))

                        val tlsModes = listOf(
                            Triple("none", "Disabled (UDP / TCP Only)", "Plain DNS without TLS listener"),
                            Triple("autocert", "Built-in Let's Encrypt", "Auto-TLS via Port 80 & DoT on Port 853"),
                            Triple("files", "Certificate Files", "Custom Certbot / acme.sh PEM files"),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tlsModes.forEach { (id, title, sub) ->
                                OptionCard(
                                    title = title,
                                    subtitle = sub,
                                    selected = tlsMode == id,
                                    onClick = { tlsMode = id },
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        FluxField(
                            value = tlsDomain,
                            onValueChange = { tlsDomain = it },
                            label = "Private DNS Hostname",
                            placeholder = "dns.yourdomain.com",
                            leading = Icons.Rounded.Dns,
                        )

                        AnimatedVisibility(visible = tlsMode == "files") {
                            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FluxField(
                                    value = certFile,
                                    onValueChange = { certFile = it },
                                    label = "Fullchain Cert File",
                                    placeholder = "/etc/letsencrypt/live/.../fullchain.pem",
                                )
                                FluxField(
                                    value = keyFile,
                                    onValueChange = { keyFile = it },
                                    label = "Private Key File",
                                    placeholder = "/etc/letsencrypt/live/.../privkey.pem",
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        GradientButton(
                            text = "Save TLS Settings",
                            icon = Icons.Rounded.Lock,
                            loading = saving,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onUpdateConfig("TLS settings saved (restart server if mode changed)") {
                                    it.with("tls.mode", tlsMode)
                                        .with("tls.domain", tlsDomain.trim())
                                        .with("tls.cert_file", certFile.trim())
                                        .with("tls.key_file", keyFile.trim())
                                }
                            },
                        )
                    }
                }
            }

            else -> {
                val safeSearch = config.bool("parental.safe_search", false)
                val blockedApps = config.strList("parental.apps")
                val blockedCats = config.strList("parental.categories")
                val recEnabled = config.bool("parental.recreation_enabled", false)

                item(key = "par_safesearch") {
                    FluxCard {
                        ToggleRow(
                            title = "SafeSearch & Restricted Mode",
                            desc = "Enforce explicit content filtering on Google, Bing, DuckDuckGo & YouTube.",
                            checked = safeSearch,
                            icon = Icons.Rounded.ChildCare,
                            tint = Flux.Green,
                            onChange = { on ->
                                onUpdateConfig(if (on) "SafeSearch enabled" else "SafeSearch disabled") {
                                    it.with("parental.safe_search", on)
                                }
                            },
                        )
                    }
                }

                item(key = "par_apps") {
                    FluxCard {
                        SectionHeader(
                            title = "Websites, Apps & Games",
                            subtitle = "Tap any service to block or unblock across your DNS network (${blockedApps.size} restricted)",
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Catalog.apps.forEach { app ->
                                val restricted = app.id in blockedApps
                                val bg by animateColorAsState(
                                    if (restricted) Flux.Red.copy(alpha = 0.14f) else Flux.Bg.copy(alpha = 0.65f),
                                    label = "appBg",
                                )
                                val border by animateColorAsState(
                                    if (restricted) Flux.Red.copy(alpha = 0.60f) else Flux.Stroke,
                                    label = "appBorder",
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bg)
                                        .border(1.dp, border, RoundedCornerShape(14.dp))
                                        .bounceClick {
                                            val next = if (restricted) blockedApps - app.id else blockedApps + app.id
                                            onUpdateConfig(
                                                if (restricted) "Unblocked ${app.name}" else "Restricted ${app.name}",
                                            ) {
                                                it.withStrings("parental.apps", next)
                                            }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Favicon(domain = app.domain, size = 24.dp, forced = Color(app.color))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        app.name,
                                        color = if (restricted) Flux.Red else Flux.Text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (restricted) {
                                        Spacer(Modifier.width(5.dp))
                                        Icon(Icons.Rounded.Block, null, tint = Flux.Red, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "par_cats") {
                    FluxCard {
                        SectionHeader(
                            title = "Restricted Categories",
                            subtitle = "Block entire categories of domains and services",
                        )
                        Spacer(Modifier.height(8.dp))
                        Catalog.categories.forEachIndexed { idx, cat ->
                            if (idx > 0) HorizontalDivider(color = Flux.Stroke)
                            val active = cat.id in blockedCats
                            ToggleRow(
                                title = cat.name,
                                desc = cat.desc,
                                checked = active,
                                icon = Icons.Rounded.FamilyRestroom,
                                tint = Flux.Red,
                                onChange = { on ->
                                    val next = if (on) (blockedCats + cat.id).distinct() else blockedCats - cat.id
                                    onUpdateConfig(if (on) "Restricted ${cat.name}" else "Allowed ${cat.name}") {
                                        it.withStrings("parental.categories", next)
                                    }
                                },
                            )
                        }
                    }
                }

                item(key = "par_recreation") {
                    val initStart = config.str("parental.recreation_start", "18:00")
                    val initEnd = config.str("parental.recreation_end", "20:00")
                    val curDays = config.intList("parental.recreation_days").ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) }

                    var start by rememberSaveable(initStart) { mutableStateOf(initStart) }
                    var end by rememberSaveable(initEnd) { mutableStateOf(initEnd) }
                    var days by rememberSaveable(curDays) { mutableStateOf(curDays) }

                    FluxCard {
                        SectionHeader(
                            title = "Recreation Time",
                            subtitle = "Daily window when restricted apps & categories are temporarily allowed",
                        )
                        Spacer(Modifier.height(6.dp))
                        ToggleRow(
                            title = "Enable Recreation Schedule",
                            desc = "Automatically lift parental app/category blocks during the window below.",
                            checked = recEnabled,
                            icon = Icons.Rounded.Schedule,
                            tint = Flux.Cyan,
                            onChange = { on ->
                                onUpdateConfig(if (on) "Recreation time enabled" else "Recreation time disabled") {
                                    it.with("parental.recreation_enabled", on)
                                }
                            },
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FluxField(
                                value = start,
                                onValueChange = { start = it },
                                label = "Allow From (HH:MM)",
                                placeholder = "18:00",
                                modifier = Modifier.weight(1f),
                            )
                            FluxField(
                                value = end,
                                onValueChange = { end = it },
                                label = "Allow Until (HH:MM)",
                                placeholder = "20:00",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Active Days", color = Flux.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            DAY_LABELS.forEachIndexed { dayIdx, label ->
                                val on = dayIdx in days
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (on) Flux.Cyan.copy(alpha = 0.20f) else Flux.Bg)
                                        .border(1.dp, if (on) Flux.Cyan else Flux.Stroke, CircleShape)
                                        .bounceClick {
                                            days = if (on) days - dayIdx else (days + dayIdx).sorted()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        color = if (on) Flux.Cyan else Flux.Muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        GradientButton(
                            text = "Save Recreation Schedule",
                            loading = saving,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onUpdateConfig("Recreation schedule saved") {
                                    it.with("parental.recreation_start", start.trim().ifBlank { "18:00" })
                                        .with("parental.recreation_end", end.trim().ifBlank { "20:00" })
                                        .withInts("parental.recreation_days", days)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Flux.Cyan.copy(alpha = 0.13f) else Flux.Bg.copy(alpha = 0.55f))
            .border(1.dp, if (selected) Flux.Cyan.copy(alpha = 0.6f) else Flux.Stroke, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Flux.Muted, fontSize = 12.sp)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Flux.Cyan, modifier = Modifier.size(20.dp))
        }
    }
}

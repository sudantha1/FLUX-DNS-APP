package com.sudantha.fluxdns.ui.screens

import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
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
import com.sudantha.fluxdns.ui.components.DomainMark
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.ScreenHeading
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.SectionLabel
import com.sudantha.fluxdns.ui.components.Segmented
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.ToggleRow
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.serialization.json.JsonObject

private val DAY_LABELS = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldScreen(
    scrollState: ScrollState,
    contentPadding: PaddingValues,
    config: JsonObject?,
    saving: Boolean,
    onUpdateConfig: (msg: String?, (JsonObject) -> JsonObject) -> Unit,
) {
    var seg by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeading(
            title = "Shield",
            subtitle = "Keep unwanted traffic out of your network.",
            eyebrow = "PROTECTION",
            icon = Icons.Rounded.Shield,
        )
        Segmented(
            options = listOf("Security", "Blocking & TLS", "Parental"),
            selected = seg,
            onSelect = { seg = it },
        )

        if (config == null) {
            repeat(3) {
                FluxCard {
                    Skeleton(Modifier.fillMaxWidth(0.5f), 16.dp)
                    Spacer(Modifier.height(10.dp))
                    Skeleton(Modifier.fillMaxWidth(), 48.dp)
                }
            }
            return@Column
        }

        when (seg) {
            0 -> {
                val threats = config.strList("blocking.threat_lists")
                val tifOn = Catalog.THREAT_TIF in threats
                val phishOn = Catalog.THREAT_PHISH in threats
                val rebindOn = config.bool("security.rebinding_protection", true)
                val rlOn = config.bool("security.rate_limit_enabled", false)

                FluxCard {
                    SectionHeader(
                        title = "Threat Protection",
                        subtitle = "Block malware, phishing, ransomware, and C2 infrastructure",
                    )
                    Spacer(Modifier.height(6.dp))
                    ToggleRow(
                        title = "HaGeZi Threat Intelligence",
                        desc = "Real-time feed blocking malware, cryptojacking, scam, and C2 domains.",
                        checked = tifOn,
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
                        desc = "Blocks active phishing domains targeting credentials and banking portals.",
                        checked = phishOn,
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
                        desc = "Drops public responses resolving to private RFC1918 / loopback ranges.",
                        checked = rebindOn,
                        onChange = { on ->
                            onUpdateConfig("Rebinding protection updated") {
                                it.with("security.rebinding_protection", on)
                            }
                        },
                    )
                }

                val initQps = config.int("security.rate_limit_qps", 50).toString()
                val initBurst = config.int("security.rate_limit_burst", 100).toString()
                var qps by rememberSaveable(initQps) { mutableStateOf(initQps) }
                var burst by rememberSaveable(initBurst) { mutableStateOf(initBurst) }

                FluxCard {
                    SectionHeader(
                        title = "Rate Limiting",
                        subtitle = "Token-bucket flood mitigation per client IP",
                    )
                    Spacer(Modifier.height(4.dp))
                    ToggleRow(
                        title = "Enable Per-Client Rate Limit",
                        desc = "Drops abusive UDP traffic exceeding configured QPS and burst budgets.",
                        checked = rlOn,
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
                            label = "QPS Limit",
                            monospace = true,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        FluxField(
                            value = burst,
                            onValueChange = { burst = it.filter(Char::isDigit) },
                            label = "Burst Limit",
                            monospace = true,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Apply Rate Limits",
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

            1 -> {
                val blockEnabled = config.bool("blocking.enabled", true)
                val curMode = config.str("blocking.block_type", "zeroip")
                val initTtl = config.int("blocking.block_ttl_sec", 60).toString()

                var mode by rememberSaveable(curMode) { mutableStateOf(curMode) }
                var ttl by rememberSaveable(initTtl) { mutableStateOf(initTtl) }

                FluxCard {
                    SectionHeader(
                        title = "Blocking Behavior",
                        subtitle = "Configure synthetic DNS response policy for blocked queries",
                    )
                    Spacer(Modifier.height(4.dp))
                    ToggleRow(
                        title = "Ad & Tracker Filtering",
                        desc = "Master switch for all subscribed blocklists and rules.",
                        checked = blockEnabled,
                        onChange = { on ->
                            onUpdateConfig(if (on) "Filtering resumed" else "Filtering paused") {
                                it.with("blocking.enabled", on)
                            }
                        },
                    )

                    Spacer(Modifier.height(10.dp))
                    SectionLabel("Response Mode")
                    Spacer(Modifier.height(8.dp))

                    val modes = listOf(
                        Triple("zeroip", "ZeroIP (0.0.0.0 / ::)", "Lowest latency null route"),
                        Triple("nxdomain", "NXDOMAIN", "Standard non-existent domain code"),
                        Triple("refused", "REFUSED", "Administrative policy refusal"),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        modes.forEach { (id, title, sub) ->
                            RadioRow(title = title, subtitle = sub, selected = mode == id) { mode = id }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FluxField(
                        value = ttl,
                        onValueChange = { ttl = it.filter(Char::isDigit) },
                        label = "Block Response TTL (sec)",
                        monospace = true,
                        keyboardType = KeyboardType.Number,
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Save Response Policy",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val t = ttl.toIntOrNull()?.coerceIn(1, 86400) ?: 60
                            onUpdateConfig("Response policy saved") {
                                it.with("blocking.block_type", mode)
                                    .with("blocking.block_ttl_sec", t)
                            }
                        },
                    )
                }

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
                        title = "TLS & Private DNS (DoT)",
                        subtitle = "Configure Port 853 DNS-over-TLS and certificate provisioning",
                    )
                    Spacer(Modifier.height(10.dp))

                    val tlsModes = listOf(
                        Triple("none", "Disabled", "UDP / TCP plain DNS only"),
                        Triple("autocert", "ACME Let's Encrypt", "Automatic TLS via Port 80 & DoT Port 853"),
                        Triple("files", "Certificate Files", "Custom PEM fullchain & private key paths"),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tlsModes.forEach { (id, title, sub) ->
                            RadioRow(title = title, subtitle = sub, selected = tlsMode == id) { tlsMode = id }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FluxField(
                        value = tlsDomain,
                        onValueChange = { tlsDomain = it },
                        label = "Private DNS Hostname",
                        placeholder = "dns.example.com",
                        monospace = true,
                    )

                    if (tlsMode == "files") {
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = certFile,
                            onValueChange = { certFile = it },
                            label = "Fullchain Certificate Path",
                            placeholder = "/etc/letsencrypt/live/.../fullchain.pem",
                            monospace = true,
                        )
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = keyFile,
                            onValueChange = { keyFile = it },
                            label = "Private Key Path",
                            placeholder = "/etc/letsencrypt/live/.../privkey.pem",
                            monospace = true,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Save TLS Configuration",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onUpdateConfig("TLS settings saved (restart service if mode changed)") {
                                it.with("tls.mode", tlsMode)
                                    .with("tls.domain", tlsDomain.trim())
                                    .with("tls.cert_file", certFile.trim())
                                    .with("tls.key_file", keyFile.trim())
                            }
                        },
                    )
                }
            }

            else -> {
                val safeSearch = config.bool("parental.safe_search", false)
                val blockedApps = config.strList("parental.apps")
                val blockedCats = config.strList("parental.categories")
                val recEnabled = config.bool("parental.recreation_enabled", false)

                FluxCard {
                    ToggleRow(
                        title = "SafeSearch Enforcement",
                        desc = "Enforce SafeSearch on Google, Bing, DuckDuckGo, and YouTube Restricted Mode.",
                        checked = safeSearch,
                        onChange = { on ->
                            onUpdateConfig(if (on) "SafeSearch enabled" else "SafeSearch disabled") {
                                it.with("parental.safe_search", on)
                            }
                        },
                    )
                }

                FluxCard {
                    SectionHeader(
                        title = "Restricted Services",
                        subtitle = "Toggle individual platforms (${blockedApps.size} restricted)",
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Catalog.apps.forEach { app ->
                            val restricted = app.id in blockedApps
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (restricted) Flux.Danger.copy(alpha = 0.10f) else Flux.Bg)
                                    .border(
                                        1.dp,
                                        if (restricted) Flux.Danger.copy(alpha = 0.45f) else Flux.Stroke,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .bounceClick {
                                        val next = if (restricted) blockedApps - app.id else blockedApps + app.id
                                        onUpdateConfig(if (restricted) "Allowed ${app.name}" else "Blocked ${app.name}") {
                                            it.withStrings("parental.apps", next)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DomainMark(domain = app.domain, size = 22.dp)
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    app.name,
                                    color = if (restricted) Flux.Danger else Flux.Text,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                FluxCard {
                    SectionHeader(
                        title = "Content Categories",
                        subtitle = "Domain category restrictions",
                    )
                    Spacer(Modifier.height(6.dp))
                    Catalog.categories.forEachIndexed { idx, cat ->
                        if (idx > 0) HorizontalDivider(color = Flux.Stroke)
                        val active = cat.id in blockedCats
                        ToggleRow(
                            title = cat.name,
                            desc = cat.desc,
                            checked = active,
                            onChange = { on ->
                                val next = if (on) (blockedCats + cat.id).distinct() else blockedCats - cat.id
                                onUpdateConfig(if (on) "Blocked ${cat.name}" else "Allowed ${cat.name}") {
                                    it.withStrings("parental.categories", next)
                                }
                            },
                        )
                    }
                }

                val initStart = config.str("parental.recreation_start", "18:00")
                val initEnd = config.str("parental.recreation_end", "20:00")
                val curDays = config.intList("parental.recreation_days").ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) }

                var start by rememberSaveable(initStart) { mutableStateOf(initStart) }
                var end by rememberSaveable(initEnd) { mutableStateOf(initEnd) }
                var days by rememberSaveable(curDays) { mutableStateOf(curDays) }

                FluxCard {
                    SectionHeader(
                        title = "Scheduled Bypass Window",
                        subtitle = "Temporarily lift service and category blocks during scheduled hours",
                    )
                    Spacer(Modifier.height(4.dp))
                    ToggleRow(
                        title = "Enable Daily Schedule",
                        checked = recEnabled,
                        onChange = { on ->
                            onUpdateConfig(if (on) "Schedule enabled" else "Schedule disabled") {
                                it.with("parental.recreation_enabled", on)
                            }
                        },
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FluxField(
                            value = start,
                            onValueChange = { start = it },
                            label = "Start (HH:MM)",
                            placeholder = "18:00",
                            monospace = true,
                            modifier = Modifier.weight(1f),
                        )
                        FluxField(
                            value = end,
                            onValueChange = { end = it },
                            label = "End (HH:MM)",
                            placeholder = "20:00",
                            monospace = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Active Days")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_LABELS.forEachIndexed { dayIdx, label ->
                            val on = dayIdx in days
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (on) Flux.Accent.copy(alpha = 0.14f) else Flux.Bg)
                                    .border(1.dp, if (on) Flux.Accent.copy(alpha = 0.6f) else Flux.Stroke, RoundedCornerShape(7.dp))
                                    .bounceClick { days = if (on) days - dayIdx else (days + dayIdx).sorted() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    color = if (on) Flux.Text else Flux.Muted,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "Save Schedule",
                        loading = saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onUpdateConfig("Schedule saved") {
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

@Composable
private fun RadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Flux.Accent.copy(alpha = 0.10f) else Flux.Bg)
            .border(1.dp, if (selected) Flux.Accent.copy(alpha = 0.55f) else Flux.Stroke, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Flux.Text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
            Text(subtitle, color = Flux.Muted, fontSize = 11.5.sp)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = Flux.Accent, modifier = Modifier.size(17.dp))
    }
}

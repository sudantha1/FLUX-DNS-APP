package com.sudantha.fluxdns.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.Analytics
import com.sudantha.fluxdns.data.Catalog
import com.sudantha.fluxdns.data.Cfg.bool
import com.sudantha.fluxdns.data.ClientIp
import com.sudantha.fluxdns.data.Destination
import com.sudantha.fluxdns.data.LiveStatus
import com.sudantha.fluxdns.data.NameCount
import com.sudantha.fluxdns.data.SetupInfo
import com.sudantha.fluxdns.ui.dashboardMetric
import com.sudantha.fluxdns.ui.dashboardRatio
import com.sudantha.fluxdns.ui.components.AnimatedValue
import com.sudantha.fluxdns.ui.components.CountryCodeBadge
import com.sudantha.fluxdns.ui.components.DomainMark
import com.sudantha.fluxdns.ui.components.Donut
import com.sudantha.fluxdns.ui.components.DonutSeg
import com.sudantha.fluxdns.ui.components.EmptyHint
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.GhostButton
import com.sudantha.fluxdns.ui.components.Legend
import com.sudantha.fluxdns.ui.components.LinearBar
import com.sudantha.fluxdns.ui.components.ProgressRing
import com.sudantha.fluxdns.ui.components.RoundIconButton
import com.sudantha.fluxdns.ui.components.ScreenHeading
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.SectionLabel
import com.sudantha.fluxdns.ui.components.SelectChip
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.SmallBadge
import com.sudantha.fluxdns.ui.components.StatusDot
import com.sudantha.fluxdns.ui.components.TimelineChart
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.compact
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Mono
import com.sudantha.fluxdns.ui.theme.Motion
import kotlinx.serialization.json.JsonObject
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    scrollState: ScrollState,
    contentPadding: PaddingValues,
    config: JsonObject?,
    setup: SetupInfo?,
    live: LiveStatus?,
    analytics: Analytics?,
    range: String,
    device: String,
    loading: Boolean,
    onRangeChange: (String) -> Unit,
    onDeviceChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleBlocking: (Boolean) -> Unit,
    onQuickDomainAction: (kind: String, domain: String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var showEndpoints by rememberSaveable { mutableStateOf(false) }
    var showDevicePicker by rememberSaveable { mutableStateOf(false) }
    var intelTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedCountry by rememberSaveable { mutableStateOf<String?>(null) }

    val protectionKnown = config != null
    val blockingOn = config?.bool("blocking.enabled", true) ?: true
    val totalRules = (live?.blocking?.denylistExact ?: 0L) + (live?.blocking?.denylistWildcard ?: 0L)

    if (showDevicePicker) {
        val devices = analytics?.availableDevices ?: emptyList()
        ModalBottomSheet(
            onDismissRequest = { showDevicePicker = false },
            containerColor = Flux.Surface,
            contentColor = Flux.Text,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("Client Device Filter", style = MaterialTheme.typography.titleMedium, color = Flux.Text)
                Text(
                    "Filter analytics by DoT client identifier.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                )
                DeviceRow("All devices", device.isEmpty()) {
                    onDeviceChange("")
                    showDevicePicker = false
                }
                devices.forEach { dev ->
                    DeviceRow(dev, device == dev) {
                        onDeviceChange(dev)
                        showDevicePicker = false
                    }
                }
            }
        }
    }

    // Pre-composed verticalScroll Column eliminates lazy mid-scroll first-time composition jank.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeading(
            title = "Overview",
            subtitle = "Your DNS network, at a glance.",
            eyebrow = "NETWORK CONTROL",
            icon = Icons.Rounded.Analytics,
        )

        // 1. Engine & Protection Status Card
        FluxCard(highlight = protectionKnown && blockingOn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(43.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (protectionKnown && blockingOn) Flux.Accent.copy(alpha = 0.20f) else Flux.SurfaceHi)
                        .border(1.dp, if (protectionKnown && blockingOn) Flux.Accent.copy(alpha = 0.42f) else Flux.StrokeHi, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = if (protectionKnown && blockingOn) Flux.AccentSoft else Flux.Muted, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(active = protectionKnown && blockingOn, size = 6.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (!protectionKnown) "CHECKING STATUS" else if (blockingOn) "FILTERING ACTIVE" else "FILTERING PAUSED",
                            color = if (protectionKnown && blockingOn) Flux.AccentSoft else Flux.Muted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                    Text(
                        if (!protectionKnown) "Connecting to resolver" else if (blockingOn) "You're protected" else "Protection is paused",
                        color = Flux.Text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = protectionKnown && blockingOn,
                    onCheckedChange = onToggleBlocking,
                    enabled = protectionKnown,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Flux.AccentDeep,
                        checkedBorderColor = Flux.AccentDeep,
                        uncheckedThumbColor = Flux.Muted,
                        uncheckedTrackColor = Flux.SurfaceHi,
                        uncheckedBorderColor = Flux.StrokeHi,
                    ),
                )
            }

            Text(
                if (!protectionKnown) "Your protection status will appear when the resolver connects."
                else if (blockingOn) "Threats and trackers are filtered automatically."
                else "DNS still resolves, but filtering rules are currently bypassed.",
                color = Flux.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (!setup?.dotHostname.isNullOrBlank()) {
                Text(
                    setup.dotHostname,
                    color = Flux.AccentSoft,
                    style = Mono.copy(fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            HorizontalDivider(color = Flux.Stroke, modifier = Modifier.padding(vertical = 13.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TelemetryCell("RULES", if (live != null) compact(totalRules) else "—", Modifier.weight(1f))
                TelemetryCell("CACHE", if (live != null) compact(live.cache.entries) else "—", Modifier.weight(1f))
                TelemetryCell(
                    "MEMORY",
                    if (live != null) String.format(Locale.US, "%.1f MB", live.stats.heapMb) else "—",
                    Modifier.weight(1f),
                )
                TelemetryCell("ROUTINES", if (live != null) "${live.stats.goroutines}" else "—", Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(Flux.SurfaceHi)
                    .border(1.dp, Flux.Stroke, RoundedCornerShape(9.dp))
                    .clickable { showEndpoints = !showEndpoints }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Endpoints & Private DNS Setup",
                    color = Flux.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (showEndpoints) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = Flux.Muted,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(
                visible = showEndpoints,
                enter = expandVertically(Motion.enter()) + fadeIn(Motion.enter()),
                exit = shrinkVertically(Motion.exit()) + fadeOut(Motion.exit()),
            ) {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EndpointRow(
                        label = "DNS-over-TLS (Android Private DNS)",
                        value = setup?.dotHostname?.takeIf { it.isNotBlank() } ?: "Not configured",
                        context = context,
                        onToast = onToast,
                    )
                    EndpointRow(
                        label = "DNS-over-HTTPS (DoH)",
                        value = setup?.dohUrl?.takeIf { it.isNotBlank() } ?: "--",
                        context = context,
                        onToast = onToast,
                    )
                    EndpointRow(
                        label = "DNS Server (UDP / TCP)",
                        value = if (!setup?.serverHost.isNullOrBlank()) {
                            setup.serverHost + (setup.dnsPort ?: ":53")
                        } else {
                            "--"
                        },
                        context = context,
                        onToast = onToast,
                    )
                    EndpointRow(
                        label = "Client IP",
                        value = setup?.clientIp?.takeIf { it.isNotBlank() } ?: "--",
                        context = context,
                        onToast = onToast,
                    )
                    GhostButton(
                        text = "Open Android Network Settings",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                            }.onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                            }
                        },
                    )
                }
            }
        }

        // 2. Scope & Time Window Bar
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Flux.Surface)
                        .border(1.dp, Flux.Stroke, RoundedCornerShape(9.dp))
                        .bounceClick { showDevicePicker = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SCOPE:",
                        color = Flux.Dim,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.7.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = device.ifEmpty { "All devices" },
                        color = Flux.Text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Rounded.ExpandMore, null, tint = Flux.Muted, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                RoundIconButton(icon = Icons.Rounded.Refresh, contentDescription = "Refresh analytics", onClick = onRefresh)
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Catalog.ranges.forEach { (key, label) ->
                    SelectChip(text = label, selected = range == key, onClick = { onRangeChange(key) })
                }
            }
        }

        // 3. Key Metrics Grid
        val total = analytics?.totalQueries ?: 0L
        val blocked = analytics?.blockedQueries ?: 0L
        val pct = dashboardRatio(blocked, total)

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                label = "Queries", value = dashboardMetric(total, analytics != null) { if (it >= 1_000_000) compact(it) else fmt(it) },
                detail = "Total requests", icon = Icons.Rounded.Analytics, loading = analytics == null && loading,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            MetricCard(
                label = "Blocked", value = dashboardMetric(blocked, analytics != null) { if (it >= 1_000_000) compact(it) else fmt(it) },
                detail = "Filtered rules", icon = Icons.Rounded.Block, loading = analytics == null && loading,
                valueColor = if (blocked > 0) Flux.Danger else Flux.Text,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            FluxCard(modifier = Modifier.weight(1f).fillMaxHeight(), padding = PaddingValues(11.dp)) {
                SectionLabel("Ratio")
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    ProgressRing(
                        fraction = pct,
                        color = Flux.Accent,
                        stroke = 4.dp,
                        modifier = Modifier.size(62.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                String.format(Locale.US, "%.1f%%", pct * 100f),
                                style = Mono.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                color = Flux.Text,
                            )
                            Text("blocked", color = Flux.Muted, fontSize = 8.5.sp)
                        }
                    }
                }
            }
        }

        // 4. Query Volume Timeline
        FluxCard {
            SectionHeader(title = "Query Volume", subtitle = "Requests over time (local timezone)")
            Spacer(Modifier.height(12.dp))
            val pts = analytics?.timeline ?: emptyList()
            if (pts.size >= 2) {
                TimelineChart(points = pts, rangeKey = range)
            } else if (loading) {
                Skeleton(Modifier.fillMaxWidth(), 155.dp)
            } else {
                EmptyHint("No query volume recorded in this window.")
            }
        }

        // 5. Protocol & Cache Efficiency (Unified 3-color monochrome + Sapphire bar)
        val denom = total.coerceAtLeast(1L)
        val encPct = if (total > 0) (analytics?.encryptedQueries ?: 0L).toFloat() / denom else 0f
        val cachePct = if (total > 0) (analytics?.cachedQueries ?: 0L).toFloat() / denom else 0f
        val secPct = if (total > 0) (analytics?.dnssecQueries ?: 0L).toFloat() / denom else 0f

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RatioCard("ENCRYPTED", "DoT / DoH", encPct, Modifier.weight(1f))
            RatioCard("CACHE HIT", "~0.0 ms RAM", cachePct, Modifier.weight(1f))
            RatioCard("DNSSEC", "AD Validated", secPct, Modifier.weight(1f))
        }

        // 6. Traffic Breakdown Table
        val tabs = listOf("Blocked", "Resolved", "Roots", "Reasons", "Devices", "Client IPs")
        FluxCard {
            SectionHeader(title = "Traffic Breakdown", subtitle = "Ranked domains, policies, devices & client networks")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    SelectChip(text = label, selected = intelTab == idx, onClick = { intelTab = idx })
                }
            }
            Spacer(Modifier.height(12.dp))

            when (intelTab) {
                0 -> RankedDomains(
                    items = analytics?.blockedDomains ?: emptyList(),
                    barColor = Flux.Danger,
                    prefix = "",
                    actionLabel = "Allow",
                    onAction = { onQuickDomainAction("allow", it) },
                    empty = "No blocked domains in this period.",
                )
                1 -> RankedDomains(
                    items = analytics?.resolvedDomains ?: emptyList(),
                    barColor = Flux.Accent,
                    prefix = "",
                    actionLabel = "Block",
                    onAction = { onQuickDomainAction("deny", it) },
                    empty = "No resolved domains in this period.",
                )
                2 -> RankedDomains(
                    items = analytics?.rootDomains ?: emptyList(),
                    barColor = Flux.Accent,
                    prefix = "*.",
                    actionLabel = null,
                    onAction = null,
                    empty = "No root domains in this period.",
                )
                3 -> RankedCounts(
                    items = analytics?.blockReasons ?: emptyList(),
                    empty = "No block triggers in this period.",
                )
                4 -> RankedCounts(
                    items = analytics?.devices ?: emptyList(),
                    empty = "No DoT device identifiers recorded.",
                )
                else -> RankedIps(items = analytics?.clientIps ?: emptyList())
            }
        }

        // 7. Big Tech Distribution (Monochromatic Sapphire-Slate tonal scale)
        val g = analytics?.gafam
        val segs = remember(g) {
            listOf(
                DonutSeg("Google", g?.google ?: 0, Flux.Accent),
                DonutSeg("Meta", g?.meta ?: 0, Flux.AccentSoft),
                DonutSeg("Apple", g?.apple ?: 0, Color(0xFFBDD8FF)),
                DonutSeg("Microsoft", g?.microsoft ?: 0, Flux.AccentDeep),
                DonutSeg("Amazon", g?.amazon ?: 0, Color(0xFF7389AB)),
                DonutSeg("Others", g?.others ?: 0, Flux.StrokeHi),
            )
        }
        val sum = segs.sumOf { it.value }
        val bigTechPct = if (sum > 0) ((sum - (g?.others ?: 0)) * 100f / sum) else 0f

        FluxCard {
            SectionHeader(title = "Provider Distribution", subtitle = "Share of traffic routed to major ecosystems")
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Donut(segs = segs, size = 114.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            String.format(Locale.US, "%.0f%%", bigTechPct),
                            style = Mono.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = Flux.Text,
                        )
                        Text("GAFAM", color = Flux.Dim, fontSize = 9.5.sp, letterSpacing = 0.6.sp)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    segs.filter { it.value > 0 || it.name == "Others" }.forEach { s ->
                        val p = if (sum > 0) String.format(Locale.US, "%.1f%%", s.value * 100f / sum) else "0.0%"
                        Legend(s.color, s.name, p, compact(s.value))
                    }
                }
            }
        }

        // 8. Destination Countries
        val dests = analytics?.destinations ?: emptyList()
        FluxCard {
            SectionHeader(title = "Traffic Destinations", subtitle = "Resolved upstream server jurisdictions")
            Spacer(Modifier.height(10.dp))
            if (dests.isEmpty()) {
                EmptyHint("Destination jurisdictions appear as DNS answers resolve.")
            } else {
                val maxCount = dests.maxOf { it.count }.coerceAtLeast(1L)
                dests.take(12).forEachIndexed { idx, d ->
                    if (idx > 0) HorizontalDivider(color = Flux.Stroke)
                    DestinationItem(
                        dest = d,
                        maxCount = maxCount,
                        expanded = expandedCountry == d.code,
                        onToggle = { expandedCountry = if (expandedCountry == d.code) null else d.code },
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    detail: String,
    icon: ImageVector,
    loading: Boolean,
    modifier: Modifier = Modifier,
    valueColor: Color = Flux.Text,
) {
    FluxCard(modifier = modifier.heightIn(min = 108.dp), padding = PaddingValues(11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(label, Modifier.weight(1f))
            Icon(icon, null, tint = Flux.AccentSoft, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Skeleton(Modifier.fillMaxWidth(0.75f), 23.dp)
        } else {
            AnimatedValue(value, color = valueColor, modifier = Modifier.height(27.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(detail, color = Flux.Muted, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            color = Flux.Muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        )
        Spacer(Modifier.height(3.dp))
        AnimatedValue(value, fontSize = 13.sp, modifier = Modifier.height(19.dp))
    }
}

@Composable
private fun RatioCard(label: String, sub: String, fraction: Float, modifier: Modifier = Modifier) {
    FluxCard(modifier = modifier, padding = PaddingValues(12.dp)) {
        SectionLabel(label)
        Spacer(Modifier.height(6.dp))
        AnimatedValue(
            String.format(Locale.US, "%.1f%%", (fraction * 100f).coerceIn(0f, 100f)),
            fontSize = 17.sp,
            modifier = Modifier.height(24.dp),
        )
        Text(sub, color = Flux.Dim, fontSize = 10.5.sp, modifier = Modifier.padding(top = 1.dp))
        Spacer(Modifier.height(8.dp))
        LinearBar(fraction = fraction, color = Flux.Accent, height = 3.dp)
    }
}

@Composable
private fun DeviceRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Flux.Accent.copy(alpha = 0.12f) else Flux.SurfaceHi)
            .border(1.dp, if (selected) Flux.Accent.copy(alpha = 0.5f) else Flux.Stroke, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, color = Flux.Text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, null, tint = Flux.Accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EndpointRow(
    label: String,
    value: String,
    context: Context,
    onToast: (String) -> Unit,
) {
    val canCopy = value.isNotBlank() && value != "--" && value != "Not configured"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Flux.Bg)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(8.dp))
            .clickable(enabled = canCopy) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                onToast("Copied $value")
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Flux.Dim, fontSize = 10.5.sp)
            Text(
                value,
                style = Mono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                color = if (canCopy) Flux.Text else Flux.Dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        if (canCopy) Icon(Icons.Rounded.ContentCopy, "Copy", tint = Flux.Muted, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun RankedDomains(
    items: List<NameCount>,
    barColor: Color,
    prefix: String,
    actionLabel: String?,
    onAction: ((String) -> Unit)?,
    empty: String,
) {
    if (items.isEmpty()) {
        EmptyHint(empty)
        return
    }
    val max = items.maxOf { it.count }.coerceAtLeast(1L)
    Column {
        items.take(10).forEachIndexed { idx, it ->
            if (idx > 0) HorizontalDivider(color = Flux.Stroke)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DomainMark(domain = it.name, size = 28.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        prefix + it.name,
                        style = Mono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = Flux.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    LinearBar(fraction = it.count.toFloat() / max, color = barColor, height = 2.5.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    compact(it.count),
                    style = Mono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = Flux.Muted,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.width(8.dp))
                    val isDanger = actionLabel == "Block"
                    Text(
                        actionLabel,
                        color = if (isDanger) Flux.Danger else Flux.Text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Flux.SurfaceHi)
                            .border(
                                1.dp,
                                if (isDanger) Flux.Danger.copy(alpha = 0.32f) else Flux.StrokeHi,
                                RoundedCornerShape(6.dp),
                            )
                            .bounceClick { onAction(it.name) }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedCounts(items: List<NameCount>, empty: String) {
    if (items.isEmpty()) {
        EmptyHint(empty)
        return
    }
    val max = items.maxOf { it.count }.coerceAtLeast(1L)
    Column {
        items.take(10).forEachIndexed { idx, it ->
            if (idx > 0) HorizontalDivider(color = Flux.Stroke)
            Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        it.name,
                        color = Flux.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        fmt(it.count),
                        style = Mono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = Flux.Muted,
                    )
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = it.count.toFloat() / max, color = Flux.Accent, height = 2.5.dp)
            }
        }
    }
}

@Composable
private fun RankedIps(items: List<ClientIp>) {
    if (items.isEmpty()) {
        EmptyHint("No client IPs recorded in this period.")
        return
    }
    val max = items.maxOf { it.count }.coerceAtLeast(1L)
    Column {
        items.take(10).forEachIndexed { idx, it ->
            if (idx > 0) HorizontalDivider(color = Flux.Stroke)
            Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!it.country.isNullOrBlank()) {
                        CountryCodeBadge(it.country)
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            it.ip,
                            style = Mono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = Flux.Text,
                        )
                        val meta = listOfNotNull(
                            it.isp?.takeIf { s -> s.isNotBlank() },
                            it.location?.takeIf { l -> l.isNotBlank() },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, color = Flux.Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(
                        fmt(it.count),
                        style = Mono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = Flux.Muted,
                    )
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = it.count.toFloat() / max, color = Flux.Accent, height = 2.5.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationItem(
    dest: Destination,
    maxCount: Long,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CountryCodeBadge(dest.code)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dest.name.ifBlank { dest.code },
                        color = Flux.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        fmt(dest.count),
                        style = Mono.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = Flux.Muted,
                    )
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = dest.count.toFloat() / maxCount, color = Flux.Accent, height = 2.5.dp)
            }
        }
        AnimatedVisibility(
            visible = expanded && dest.topDomains.isNotEmpty(),
            enter = expandVertically(Motion.enter()) + fadeIn(Motion.enter()),
            exit = shrinkVertically(Motion.exit()) + fadeOut(Motion.exit()),
        ) {
            FlowRow(
                modifier = Modifier.padding(top = 8.dp, start = 38.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dest.topDomains.forEach { dom -> SmallBadge(text = dom, highlighted = true) }
            }
        }
    }
}

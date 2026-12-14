package com.sudantha.fluxdns.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.sudantha.fluxdns.ui.components.AnimatedNumber
import com.sudantha.fluxdns.ui.components.Donut
import com.sudantha.fluxdns.ui.components.DonutSeg
import com.sudantha.fluxdns.ui.components.EmptyHint
import com.sudantha.fluxdns.ui.components.Favicon
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.GhostButton
import com.sudantha.fluxdns.ui.components.Legend
import com.sudantha.fluxdns.ui.components.LinearBar
import com.sudantha.fluxdns.ui.components.ProgressRing
import com.sudantha.fluxdns.ui.components.PulseDot
import com.sudantha.fluxdns.ui.components.RoundIconButton
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.SelectChip
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.SmallBadge
import com.sudantha.fluxdns.ui.components.TimelineChart
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.compact
import com.sudantha.fluxdns.ui.components.flagEmoji
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.serialization.json.JsonObject
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    listState: LazyListState,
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
                Text("Filter by Device", style = MaterialTheme.typography.titleLarge, color = Flux.Text)
                Text(
                    "Devices identified via DoT hostname or client ID.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                )
                DeviceOptionRow(
                    name = "All devices",
                    selected = device.isEmpty(),
                    onClick = { onDeviceChange(""); showDevicePicker = false },
                )
                devices.forEach { dev ->
                    DeviceOptionRow(
                        name = dev,
                        selected = device == dev,
                        onClick = { onDeviceChange(dev); showDevicePicker = false },
                    )
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        // 1. Hero Protection Core Card
        item(key = "hero", contentType = "hero") {
            FluxCard(highlight = blockingOn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (blockingOn) {
                                    Brush.linearGradient(listOf(Flux.Cyan.copy(alpha = 0.24f), Flux.Violet.copy(alpha = 0.24f)))
                                } else {
                                    Brush.linearGradient(listOf(Flux.Amber.copy(alpha = 0.20f), Flux.Surface))
                                },
                            )
                            .border(
                                1.dp,
                                if (blockingOn) Flux.Cyan.copy(alpha = 0.45f) else Flux.Amber.copy(alpha = 0.45f),
                                RoundedCornerShape(18.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (blockingOn) Icons.Rounded.Shield else Icons.Rounded.PauseCircle,
                            contentDescription = null,
                            tint = if (blockingOn) Flux.Cyan else Flux.Amber,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulseDot(
                                color = if (blockingOn) Flux.Green else Flux.Amber,
                                active = blockingOn,
                                size = 8.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (blockingOn) "Protection Active" else "Filtering Paused",
                                color = Flux.Text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                            )
                        }
                        Text(
                            text = setup?.dotHostname?.takeIf { it.isNotBlank() }
                                ?: "Ultra-low latency DoT • DoH • UDP/TCP",
                            color = Flux.Muted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Switch(
                        checked = blockingOn,
                        onCheckedChange = onToggleBlocking,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Flux.Cyan,
                            checkedBorderColor = Flux.Cyan,
                            uncheckedThumbColor = Flux.Muted,
                            uncheckedTrackColor = Flux.Bg,
                            uncheckedBorderColor = Flux.StrokeHi,
                        ),
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 4-metric live server telemetry strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Flux.Bg.copy(alpha = 0.65f))
                        .border(1.dp, Flux.Stroke, RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TelemetryStat(
                        label = "Rules",
                        value = if (live != null) compact(totalRules) else "—",
                        color = Flux.Cyan,
                    )
                    TelemetryDivider()
                    TelemetryStat(
                        label = "Cache",
                        value = if (live != null) compact(live.cache.entries) else "—",
                        color = Flux.Blue,
                    )
                    TelemetryDivider()
                    TelemetryStat(
                        label = "RAM",
                        value = if (live != null) String.format(Locale.US, "%.1fM", live.stats.heapMb) else "—",
                        color = Flux.Green,
                    )
                    TelemetryDivider()
                    TelemetryStat(
                        label = "Threads",
                        value = if (live != null) "${live.stats.goroutines}" else "—",
                        color = Flux.Violet,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Expandable Endpoints & Android Private DNS bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Flux.SurfaceHi.copy(alpha = 0.6f))
                        .clickable { showEndpoints = !showEndpoints }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = Flux.Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Endpoints & Android Private DNS",
                        color = Flux.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (showEndpoints) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = Flux.Muted,
                    )
                }

                AnimatedVisibility(
                    visible = showEndpoints,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EndpointCopyRow(
                            label = "Android Private DNS (DoT)",
                            value = setup?.dotHostname?.takeIf { it.isNotBlank() } ?: "Not configured",
                            context = context,
                            onToast = onToast,
                        )
                        EndpointCopyRow(
                            label = "DNS-over-HTTPS (DoH)",
                            value = setup?.dohUrl?.takeIf { it.isNotBlank() } ?: "--",
                            context = context,
                            onToast = onToast,
                        )
                        EndpointCopyRow(
                            label = "DNS Server (UDP / TCP)",
                            value = if (!setup?.serverHost.isNullOrBlank()) {
                                setup.serverHost + (setup.dnsPort ?: ":53")
                            } else {
                                "--"
                            },
                            context = context,
                            onToast = onToast,
                        )
                        EndpointCopyRow(
                            label = "Your Current IP",
                            value = setup?.clientIp?.takeIf { it.isNotBlank() } ?: "--",
                            context = context,
                            onToast = onToast,
                        )
                        GhostButton(
                            text = "Open Android Network / Private DNS Settings",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
        }

        // 2. Time-Range & Device Filter Strip
        item(key = "filters", contentType = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Flux.Surface)
                            .border(1.dp, Flux.Stroke, RoundedCornerShape(14.dp))
                            .bounceClick { showDevicePicker = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Devices, null, tint = Flux.Cyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            device.ifEmpty { "All devices" },
                            color = Flux.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.ExpandMore, null, tint = Flux.Muted, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    RoundIconButton(
                        icon = Icons.Rounded.Refresh,
                        tint = Flux.Cyan,
                        size = 42.dp,
                        onClick = onRefresh,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Catalog.ranges.forEach { (key, label) ->
                        SelectChip(
                            text = label,
                            selected = range == key,
                            onClick = { onRangeChange(key) },
                        )
                    }
                }
            }
        }

        // 3. Three Animated KPI Bento Cards
        item(key = "kpis", contentType = "kpis") {
            val total = analytics?.totalQueries ?: 0L
            val blocked = analytics?.blockedQueries ?: 0L
            val pct = if (total > 0) (blocked.toFloat() / total.toFloat()) else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FluxCard(
                    modifier = Modifier.weight(1f),
                    padding = PaddingValues(14.dp),
                ) {
                    Text("TOTAL QUERIES", color = Flux.Muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Spacer(Modifier.height(8.dp))
                    if (analytics == null && loading) {
                        Skeleton(Modifier.fillMaxWidth(0.7f), 26.dp)
                    } else {
                        AnimatedNumber(
                            value = total,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Flux.Text,
                            compactMode = total >= 1_000_000,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("resolved + filtered", color = Flux.Dim, fontSize = 11.sp)
                }

                FluxCard(
                    modifier = Modifier.weight(1f),
                    padding = PaddingValues(14.dp),
                ) {
                    Text("BLOCKED", color = Flux.Red.copy(alpha = 0.85f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Spacer(Modifier.height(8.dp))
                    if (analytics == null && loading) {
                        Skeleton(Modifier.fillMaxWidth(0.7f), 26.dp)
                    } else {
                        AnimatedNumber(
                            value = blocked,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Flux.Red,
                            compactMode = blocked >= 1_000_000,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("ads & threats", color = Flux.Dim, fontSize = 11.sp)
                }

                FluxCard(
                    modifier = Modifier.weight(0.95f),
                    padding = PaddingValues(12.dp),
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ProgressRing(
                            fraction = pct,
                            color = Flux.Red,
                            stroke = 6.dp,
                            modifier = Modifier.size(66.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    String.format(Locale.US, "%.1f%%", pct * 100f),
                                    color = Flux.Text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text("shield", color = Flux.Dim, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. Interactive Smooth Timeline Area Chart
        item(key = "timeline", contentType = "timeline") {
            FluxCard {
                SectionHeader(
                    title = "Query Evolution",
                    subtitle = "Touch or drag across graph to inspect",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Flux.Cyan))
                            Text(" Total  ", color = Flux.Muted, fontSize = 11.sp)
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Flux.Red))
                            Text(" Blocked", color = Flux.Muted, fontSize = 11.sp)
                        }
                    },
                )
                Spacer(Modifier.height(14.dp))
                val pts = analytics?.timeline ?: emptyList()
                if (pts.size >= 2) {
                    TimelineChart(points = pts, rangeKey = range)
                } else if (loading) {
                    Skeleton(Modifier.fillMaxWidth(), 165.dp)
                } else {
                    EmptyHint("Traffic timeline will appear once queries arrive in this period.")
                }
            }
        }

        // 5. Security & Cache Efficiency Rings
        item(key = "efficiency", contentType = "efficiency") {
            val total = (analytics?.totalQueries ?: 0L).coerceAtLeast(1L)
            val encPct = if (analytics != null && analytics.totalQueries > 0) {
                analytics.encryptedQueries.toFloat() / total
            } else {
                0f
            }
            val cachePct = if (analytics != null && analytics.totalQueries > 0) {
                analytics.cachedQueries.toFloat() / total
            } else {
                0f
            }
            val secPct = if (analytics != null && analytics.totalQueries > 0) {
                analytics.dnssecQueries.toFloat() / total
            } else {
                0f
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EfficiencyMiniCard(
                    title = "Encrypted",
                    sub = "DoT / DoH",
                    fraction = encPct,
                    color = Flux.Green,
                    icon = Icons.Rounded.Lock,
                    modifier = Modifier.weight(1f),
                )
                EfficiencyMiniCard(
                    title = "RAM Cache",
                    sub = "~0.0 ms",
                    fraction = cachePct,
                    color = Flux.Cyan,
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.weight(1f),
                )
                EfficiencyMiniCard(
                    title = "DNSSEC",
                    sub = "AD Valid",
                    fraction = secPct,
                    color = Flux.Teal,
                    icon = Icons.Rounded.Security,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 6. Multi-View Traffic Intelligence Card
        item(key = "intel", contentType = "intel") {
            val tabs = listOf("Blocked", "Resolved", "Roots", "Reasons", "Devices", "Client IPs")
            FluxCard {
                SectionHeader(
                    title = "Traffic Intelligence",
                    subtitle = "Top domains, block triggers, devices & client networks",
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        SelectChip(
                            text = label,
                            selected = intelTab == idx,
                            onClick = { intelTab = idx },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                AnimatedContent(
                    targetState = intelTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "intelSwitch",
                ) { current ->
                    when (current) {
                        0 -> RankedDomainList(
                            items = analytics?.blockedDomains ?: emptyList(),
                            color = Flux.Red,
                            prefix = "",
                            actionLabel = "Allow",
                            onAction = { onQuickDomainAction("allow", it) },
                            empty = "No blocked domains in this time window.",
                        )
                        1 -> RankedDomainList(
                            items = analytics?.resolvedDomains ?: emptyList(),
                            color = Flux.Cyan,
                            prefix = "",
                            actionLabel = "Block",
                            onAction = { onQuickDomainAction("deny", it) },
                            empty = "No resolved domains in this time window.",
                        )
                        2 -> RankedDomainList(
                            items = analytics?.rootDomains ?: emptyList(),
                            color = Flux.Indigo,
                            prefix = "*.",
                            actionLabel = null,
                            onAction = null,
                            empty = "No root domains recorded yet.",
                        )
                        3 -> RankedSimpleList(
                            items = analytics?.blockReasons ?: emptyList(),
                            color = Flux.Amber,
                            empty = "No blocked queries in this period.",
                        )
                        4 -> RankedSimpleList(
                            items = analytics?.devices ?: emptyList(),
                            color = Flux.Violet,
                            empty = "No DoT device hostnames recorded.",
                        )
                        else -> RankedClientIpList(
                            items = analytics?.clientIps ?: emptyList(),
                        )
                    }
                }
            }
        }

        // 7. GAFAM Dominance Card
        item(key = "gafam", contentType = "gafam") {
            val g = analytics?.gafam
            val segs = remember(g) {
                listOf(
                    DonutSeg("Google", g?.google ?: 0, Flux.Blue),
                    DonutSeg("Meta", g?.meta ?: 0, Flux.Indigo),
                    DonutSeg("Amazon", g?.amazon ?: 0, Flux.Amber),
                    DonutSeg("Apple", g?.apple ?: 0, Color(0xFFE2E8F0)),
                    DonutSeg("Microsoft", g?.microsoft ?: 0, Flux.Teal),
                    DonutSeg("Others", g?.others ?: 0, Flux.Dim),
                )
            }
            val sum = segs.sumOf { it.value }
            val bigTech = sum - (g?.others ?: 0)
            val bigTechPct = if (sum > 0) (bigTech * 100f / sum) else 0f

            FluxCard {
                SectionHeader(
                    title = "GAFAM Dominance",
                    subtitle = "Share of queries going to Google, Meta, Amazon, Apple & Microsoft",
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Donut(segs = segs, size = 126.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                String.format(Locale.US, "%.0f%%", bigTechPct),
                                color = Flux.Text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            )
                            Text("Big Tech", color = Flux.Muted, fontSize = 10.5.sp)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        segs.filter { it.value > 0 || it.name == "Others" }.forEach { s ->
                            val p = if (sum > 0) String.format(Locale.US, "%.1f%%", s.value * 100f / sum) else "0%"
                            Legend(s.color, s.name, "$p (${compact(s.value)})")
                        }
                    }
                }
            }
        }

        // 8. Global Traffic Destinations Card
        item(key = "destinations", contentType = "destinations") {
            val dests = analytics?.destinations ?: emptyList()
            FluxCard {
                SectionHeader(
                    title = "Traffic Destinations",
                    subtitle = "Resolved server countries (tap a country for top domains)",
                    trailing = {
                        Icon(Icons.Rounded.Public, null, tint = Flux.Cyan, modifier = Modifier.size(20.dp))
                    },
                )
                Spacer(Modifier.height(12.dp))
                if (dests.isEmpty()) {
                    EmptyHint("Traffic destinations appear automatically as queries resolve.")
                } else {
                    val maxCount = dests.maxOf { it.count }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        dests.take(12).forEach { d ->
                            DestinationRow(
                                dest = d,
                                maxCount = maxCount,
                                expanded = expandedCountry == d.code,
                                onToggle = {
                                    expandedCountry = if (expandedCountry == d.code) null else d.code
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        Text(label, color = Flux.Muted, fontSize = 10.5.sp)
    }
}

@Composable
private fun TelemetryDivider() {
    Box(Modifier.width(1.dp).height(28.dp).background(Flux.Stroke))
}

@Composable
private fun DeviceOptionRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Flux.Cyan.copy(alpha = 0.14f) else Flux.SurfaceHi)
            .border(1.dp, if (selected) Flux.Cyan.copy(alpha = 0.55f) else Flux.Stroke, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, color = Flux.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Flux.Cyan, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EndpointCopyRow(
    label: String,
    value: String,
    context: Context,
    onToast: (String) -> Unit,
) {
    val canCopy = value.isNotBlank() && value != "--" && value != "Not configured"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Flux.Bg.copy(alpha = 0.7f))
            .border(1.dp, Flux.Stroke, RoundedCornerShape(12.dp))
            .clickable(enabled = canCopy) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                onToast("Copied: $value")
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Flux.Muted, fontSize = 11.sp)
            Text(
                value,
                color = if (canCopy) Flux.Text else Flux.Dim,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (canCopy) {
            Icon(Icons.Rounded.ContentCopy, "Copy", tint = Flux.Cyan, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun EfficiencyMiniCard(
    title: String,
    sub: String,
    fraction: Float,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    FluxCard(modifier = modifier, padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(title, color = Flux.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            String.format(Locale.US, "%.1f%%", (fraction * 100f).coerceIn(0f, 100f)),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Text(sub, color = Flux.Dim, fontSize = 10.5.sp)
        Spacer(Modifier.height(8.dp))
        LinearBar(fraction = fraction, color = color, height = 5.dp)
    }
}

@Composable
private fun RankedDomainList(
    items: List<NameCount>,
    color: Color,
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.take(12).forEach { it ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Favicon(domain = it.name, size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            prefix + it.name,
                            color = Flux.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearBar(fraction = it.count.toFloat() / max, color = color, height = 4.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(compact(it.count), color = Flux.Muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    if (actionLabel != null && onAction != null) {
                        Spacer(Modifier.width(8.dp))
                        val btnColor = if (actionLabel == "Allow") Flux.Green else Flux.Red
                        Text(
                            actionLabel,
                            color = btnColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(btnColor.copy(alpha = 0.13f))
                                .border(1.dp, btnColor.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                                .bounceClick { onAction(it.name) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankedSimpleList(items: List<NameCount>, color: Color, empty: String) {
    if (items.isEmpty()) {
        EmptyHint(empty)
        return
    }
    val max = items.maxOf { it.count }.coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.take(12).forEach { it ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        it.name,
                        color = Flux.Text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(fmt(it.count), color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = it.count.toFloat() / max, color = color, height = 4.dp)
            }
        }
    }
}

@Composable
private fun RankedClientIpList(items: List<ClientIp>) {
    if (items.isEmpty()) {
        EmptyHint("No client IPs recorded in this period.")
        return
    }
    val max = items.maxOf { it.count }.coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.take(12).forEach { it ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(it.ip, color = Flux.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        val meta = buildList {
                            if (!it.isp.isNullOrBlank()) add(it.isp)
                            val loc = listOfNotNull(flagEmoji(it.country).takeIf { f -> f.isNotEmpty() }, it.location).joinToString(" ")
                            if (loc.isNotBlank()) add(loc)
                        }.joinToString(" • ")
                        if (meta.isNotEmpty()) {
                            Text(meta, color = Flux.Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(fmt(it.count), color = Flux.Cyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = it.count.toFloat() / max, color = Flux.Cyan, height = 4.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationRow(
    dest: Destination,
    maxCount: Long,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Flux.Bg.copy(alpha = 0.55f))
            .border(1.dp, if (expanded) Flux.Cyan.copy(alpha = 0.4f) else Flux.Stroke, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(flagEmoji(dest.code).ifEmpty { "🌐" }, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dest.name.ifBlank { dest.code },
                        color = Flux.Text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(fmt(dest.count), color = Flux.Cyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(5.dp))
                LinearBar(fraction = dest.count.toFloat() / maxCount, color = Flux.Blue, height = 4.dp)
            }
        }
        AnimatedVisibility(visible = expanded && dest.topDomains.isNotEmpty()) {
            Column(Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = Flux.Stroke, modifier = Modifier.padding(bottom = 8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dest.topDomains.forEach { dom ->
                        SmallBadge(text = dom, color = Flux.Cyan)
                    }
                }
            }
        }
    }
}

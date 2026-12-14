package com.sudantha.fluxdns.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.LogEntry
import com.sudantha.fluxdns.ui.LogRow
import com.sudantha.fluxdns.ui.LogsState
import com.sudantha.fluxdns.ui.components.EmptyHint
import com.sudantha.fluxdns.ui.components.Favicon
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.PulseDot
import com.sudantha.fluxdns.ui.components.RoundIconButton
import com.sudantha.fluxdns.ui.components.SelectChip
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.SmallBadge
import com.sudantha.fluxdns.ui.components.StatusTag
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LOG_FILTERS = listOf(
    "ALL" to "All",
    "BLOCKED" to "Blocked",
    "CACHED" to "Cached",
    "RESOLVED" to "Resolved",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    listState: LazyListState,
    contentPadding: PaddingValues,
    state: LogsState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onTogglePause: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onDomainAction: (kind: String, domain: String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var inspected by remember { mutableStateOf<LogEntry?>(null) }

    val timeFmt = remember { SimpleDateFormat("h:mm:ss a", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }

    LaunchedEffect(listState, state.hasMore, state.loading) {
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 8
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd && state.hasMore && !state.loading) {
                onLoadMore()
            }
        }
    }

    if (inspected != null) {
        val e = inspected!!
        ModalBottomSheet(
            onDismissRequest = { inspected = null },
            containerColor = Flux.Surface,
            contentColor = Flux.Text,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Favicon(domain = e.domain, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.domain, style = MaterialTheme.typography.titleMedium, color = Flux.Text)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            StatusTag(e.status)
                            if (e.qtype.isNotBlank()) SmallBadge(e.qtype, Flux.Cyan)
                            if (!e.protocol.isNullOrBlank()) SmallBadge(e.protocol, Flux.Violet)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                InspectorRow("Timestamp", "${dateFmt.format(Date(e.ts))} • ${timeFmt.format(Date(e.ts))}", context, null)
                InspectorRow("Domain", e.domain, context, onToast)
                if (!e.answerIp.isNullOrBlank()) {
                    InspectorRow("Resolved Answer", e.answerIp, context, onToast)
                }
                if (!e.reason.isNullOrBlank()) {
                    InspectorRow("Rule / Reason", e.reason, context, onToast)
                }
                val client = e.clientId?.takeIf { it.isNotBlank() } ?: e.clientIp.orEmpty()
                if (client.isNotBlank()) {
                    InspectorRow("Client", client, context, onToast)
                }
                InspectorRow("Latency", String.format(Locale.US, "%.2f ms", e.latencyMs), context, null)

                Spacer(Modifier.height(6.dp))
                GradientButton(
                    text = if (e.isBlocked) "Add ${e.domain} to Allowlist" else "Block ${e.domain} in Denylist",
                    icon = if (e.isBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onDomainAction(if (e.isBlocked) "allow" else "deny", e.domain)
                        inspected = null
                    },
                )
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        item(key = "controls", contentType = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FluxField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    label = "Search logs",
                    placeholder = "Domains, client IPs, or block reasons…",
                    leading = Icons.Rounded.Search,
                    trailing = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, "Clear", tint = Flux.Muted)
                            }
                        }
                    } else {
                        null
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LOG_FILTERS.forEach { (key, label) ->
                            SelectChip(
                                text = label,
                                selected = state.filter == key,
                                onClick = { onFilterChange(key) },
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Live / Paused streaming pill
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (state.paused) Flux.Amber.copy(alpha = 0.14f) else Flux.Green.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                if (state.paused) Flux.Amber.copy(alpha = 0.45f) else Flux.Green.copy(alpha = 0.45f),
                                RoundedCornerShape(50),
                            )
                            .bounceClick(onClick = onTogglePause)
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PulseDot(
                            color = if (state.paused) Flux.Amber else Flux.Green,
                            active = !state.paused,
                            size = 7.dp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (state.paused) "PAUSED" else "LIVE",
                            color = if (state.paused) Flux.Amber else Flux.Green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            if (state.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = if (state.paused) Flux.Amber else Flux.Green,
                            modifier = Modifier.size(15.dp),
                        )
                    }

                    Spacer(Modifier.width(6.dp))
                    RoundIconButton(
                        icon = Icons.Rounded.Refresh,
                        tint = Flux.Cyan,
                        size = 38.dp,
                        onClick = onRefresh,
                    )
                }
            }
        }

        if (state.rows.isEmpty() && state.loading) {
            items(6, key = { "sk_$it" }, contentType = { "skeleton" }) {
                FluxCard(padding = PaddingValues(14.dp)) {
                    Skeleton(Modifier.fillMaxWidth(0.65f), 16.dp)
                    Spacer(Modifier.height(8.dp))
                    Skeleton(Modifier.fillMaxWidth(0.45f), 12.dp)
                }
            }
        } else if (state.rows.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                FluxCard {
                    EmptyHint("No matching DNS query logs found.")
                }
            }
        } else {
            items(
                items = state.rows,
                key = { it.id },
                contentType = { "log" },
            ) { row ->
                LogItemCard(
                    row = row,
                    timeText = remember(row.e.ts) { timeFmt.format(Date(row.e.ts)) },
                    dateText = remember(row.e.ts) { dateFmt.format(Date(row.e.ts)) },
                    onClick = { inspected = row.e },
                    onAction = {
                        onDomainAction(if (row.e.isBlocked) "allow" else "deny", row.e.domain)
                    },
                )
            }

            item(key = "footer", contentType = "footer") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Flux.Cyan, strokeWidth = 2.2.dp)
                    } else {
                        Text(
                            if (state.hasMore) "Loaded ${state.rows.size} queries • scroll for more"
                            else "Showing all ${state.rows.size} matching queries",
                            color = Flux.Dim,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogItemCard(
    row: LogRow,
    timeText: String,
    dateText: String,
    onClick: () -> Unit,
    onAction: () -> Unit,
) {
    val e = row.e
    val blocked = e.isBlocked
    val borderColor = if (blocked) Flux.Red.copy(alpha = 0.32f) else Flux.Stroke
    val latencyColor = when {
        e.latencyMs < 2.0 -> Flux.Green
        e.latencyMs < 45.0 -> Flux.Cyan
        else -> Flux.Amber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (blocked) Flux.Red.copy(alpha = 0.06f) else Flux.Surface)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Favicon(domain = e.domain, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    e.domain,
                    color = Flux.Text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = buildString {
                    if (!e.reason.isNullOrBlank()) append(e.reason)
                    if (!e.answerIp.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("→ ").append(e.answerIp)
                    }
                }
                if (sub.isNotEmpty()) {
                    Text(
                        sub,
                        color = if (blocked) Flux.Red.copy(alpha = 0.85f) else Flux.Muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            val actColor = if (blocked) Flux.Green else Flux.Red
            Text(
                if (blocked) "Allow" else "Deny",
                color = actColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(actColor.copy(alpha = 0.13f))
                    .border(1.dp, actColor.copy(alpha = 0.30f), RoundedCornerShape(9.dp))
                    .bounceClick(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }

        Spacer(Modifier.height(9.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusTag(e.status)
            if (e.qtype.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                SmallBadge(e.qtype)
            }
            val client = e.clientId?.takeIf { it.isNotBlank() } ?: e.clientIp.orEmpty()
            val proto = e.protocol?.takeIf { it.isNotBlank() }
            if (client.isNotBlank() || proto != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    buildString {
                        append(client)
                        if (proto != null) {
                            if (isNotEmpty()) append(" · ")
                            append(proto)
                        }
                    },
                    color = Flux.Muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            Text(
                String.format(Locale.US, "%.1f ms", e.latencyMs),
                color = latencyColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "$dateText · $timeText",
                color = Flux.Dim,
                fontSize = 10.5.sp,
            )
        }
    }
}

@Composable
private fun InspectorRow(
    label: String,
    value: String,
    context: Context,
    onToast: ((String) -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Flux.Bg.copy(alpha = 0.65f))
            .border(1.dp, Flux.Stroke, RoundedCornerShape(12.dp))
            .clickable(enabled = onToast != null) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                onToast?.invoke("Copied $label")
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Flux.Muted, fontSize = 11.sp)
            Text(value, color = Flux.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
        if (onToast != null) {
            Icon(Icons.Rounded.ContentCopy, "Copy", tint = Flux.Cyan, modifier = Modifier.size(16.dp))
        }
    }
}

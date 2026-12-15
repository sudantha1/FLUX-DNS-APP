package com.sudantha.fluxdns.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.Catalog
import com.sudantha.fluxdns.data.Cfg.strList
import com.sudantha.fluxdns.data.Cfg.strMap
import com.sudantha.fluxdns.data.Cfg.withMap
import com.sudantha.fluxdns.data.Cfg.withStrings
import com.sudantha.fluxdns.data.LiveStatus
import com.sudantha.fluxdns.ui.components.DomainMark
import com.sudantha.fluxdns.ui.components.EmptyHint
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GhostButton
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.ScreenHeading
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.Segmented
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.SmallBadge
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Mono
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    listState: LazyListState,
    contentPadding: PaddingValues,
    config: JsonObject?,
    live: LiveStatus?,
    onUpdateConfig: (msg: String?, (JsonObject) -> JsonObject) -> Unit,
    onAddDomain: (kind: String, domain: String) -> Unit,
    onRemoveDomain: (kind: String, domain: String) -> Unit,
    onRefreshLists: () -> Unit,
    onToast: (String) -> Unit,
) {
    var seg by rememberSaveable { mutableIntStateOf(0) }
    var showCatalog by rememberSaveable { mutableStateOf(false) }

    val activeLists = config?.strList("blocking.denylists") ?: emptyList()
    val listCounts = remember(live?.blocking?.lists) {
        live?.blocking?.lists?.associate { it.url to it.count } ?: emptyMap()
    }

    if (showCatalog && config != null) {
        var customUrl by rememberSaveable { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showCatalog = false },
            containerColor = Flux.Surface,
            contentColor = Flux.Text,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text("Blocklist Directory", style = MaterialTheme.typography.titleMedium, color = Flux.Text)
                Text(
                    "Maintained ad, telemetry, and malware filter subscriptions.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                )

                Catalog.blocklists.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = Flux.Stroke)
                    val added = item.url in activeLists
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = Flux.Text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                            Text(item.desc, color = Flux.Muted, fontSize = 11.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                            Text(item.site, style = Mono.copy(fontSize = 10.5.sp), color = Flux.Dim, modifier = Modifier.padding(top = 3.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (added) "Active" else "Enable",
                            color = if (added) Flux.AccentSoft else Flux.Text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (added) Flux.Accent.copy(alpha = 0.14f) else Flux.SurfaceHi)
                                .border(
                                    1.dp,
                                    if (added) Flux.Accent.copy(alpha = 0.5f) else Flux.StrokeHi,
                                    RoundedCornerShape(7.dp),
                                )
                                .bounceClick {
                                    val next = if (added) activeLists - item.url else activeLists + item.url
                                    onUpdateConfig(if (added) "Removed ${item.name}" else "Enabled ${item.name}") {
                                        it.withStrings("blocking.denylists", next)
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }

                HorizontalDivider(color = Flux.Stroke, modifier = Modifier.padding(vertical = 10.dp))
                Text("Custom List URL", color = Flux.Text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                Spacer(Modifier.height(8.dp))
                FluxField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = "https://example.com/blocklist.txt",
                    monospace = true,
                    keyboardType = KeyboardType.Uri,
                )
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = "Add URL",
                    icon = Icons.Rounded.Add,
                    enabled = customUrl.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val u = customUrl.trim()
                        if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) {
                            onToast("Enter a valid http(s):// URL")
                        } else {
                            if (u !in activeLists) {
                                onUpdateConfig("Custom blocklist added") {
                                    it.withStrings("blocking.denylists", activeLists + u)
                                }
                            }
                            customUrl = ""
                            showCatalog = false
                        }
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
        item(key = "heading", contentType = "heading") {
            ScreenHeading(
                title = "Rules & lists",
                subtitle = "Fine-tune what your resolver allows and blocks.",
                eyebrow = "POLICY CONTROL",
                icon = Icons.AutoMirrored.Rounded.Rule,
            )
        }
        item(key = "seg", contentType = "seg") {
            Segmented(
                options = listOf("Lists", "Denylist", "Allowlist", "Rewrites"),
                selected = seg,
                onSelect = { seg = it },
            )
        }

        if (config == null) {
            items(3, key = { "lists_sk_$it" }) {
                FluxCard {
                    Skeleton(Modifier.fillMaxWidth(0.55f), 16.dp)
                    Spacer(Modifier.height(10.dp))
                    Skeleton(Modifier.fillMaxWidth(), 44.dp)
                }
            }
            return@LazyColumn
        }

        when (seg) {
            0 -> {
                val totalRules = (live?.blocking?.denylistExact ?: 0L) + (live?.blocking?.denylistWildcard ?: 0L)
                item(key = "bl_summary") {
                    FluxCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (live?.blocking?.refreshing == true) "Syncing subscriptions…"
                                    else "${fmt(totalRules)} Compiled Rules",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Flux.Text,
                                )
                                Text(
                                    text = live?.blocking?.lastRefresh?.let { "Last sync: $it" }
                                        ?: "${activeLists.size} active lists",
                                    color = Flux.Muted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            GhostButton(
                                text = "Sync",
                                icon = Icons.Rounded.Refresh,
                                onClick = onRefreshLists,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = "Manage Blocklists",
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showCatalog = true },
                        )
                    }
                }

                if (activeLists.isEmpty()) {
                    item(key = "bl_empty") {
                        FluxCard { EmptyHint("No filter lists enabled.") }
                    }
                } else {
                    items(activeLists, key = { "bl_$it" }) { url ->
                        val cat = Catalog.blocklists.find { it.url == url }
                        val count = listCounts[url]
                        FluxCard(padding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        cat?.name ?: url,
                                        color = Flux.Text,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        cat?.desc ?: "Custom remote filter subscription",
                                        color = Flux.Muted,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 8.dp),
                                    ) {
                                        SmallBadge(
                                            text = if (count != null) "${fmt(count)} rules" else "Syncing",
                                            highlighted = true,
                                        )
                                        if (cat != null) {
                                            Text(
                                                cat.site,
                                                style = Mono.copy(fontSize = 10.5.sp),
                                                color = Flux.Dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig("Blocklist removed") {
                                            it.withStrings("blocking.denylists", activeLists - url)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = Flux.Muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val deny = config.strList("blocking.manual_deny")
                item(key = "deny_add") {
                    var input by rememberSaveable { mutableStateOf("") }
                    FluxCard {
                        SectionHeader(
                            title = "Denylist",
                            subtitle = "Block exact domains and all subdomains (*.domain.com)",
                        )
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = input,
                            onValueChange = { input = it },
                            label = "Domain",
                            placeholder = "ads.example.com",
                            monospace = true,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                            onIme = {
                                if (input.isNotBlank()) {
                                    onAddDomain("deny", input)
                                    input = ""
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Block Domain",
                            danger = true,
                            enabled = input.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onAddDomain("deny", input)
                                input = ""
                            },
                        )
                    }
                }

                if (deny.isEmpty()) {
                    item(key = "deny_empty") { FluxCard { EmptyHint("Denylist is empty.") } }
                } else {
                    items(deny, key = { "deny_$it" }) { domain ->
                        DomainRuleItem(domain = domain, isDeny = true) { onRemoveDomain("deny", domain) }
                    }
                }
            }

            2 -> {
                val allow = config.strList("blocking.allowlists")
                item(key = "allow_add") {
                    var input by rememberSaveable { mutableStateOf("") }
                    FluxCard {
                        SectionHeader(
                            title = "Allowlist",
                            subtitle = "Bypass all blocklists, CNAME checks, and category restrictions",
                        )
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = input,
                            onValueChange = { input = it },
                            label = "Domain",
                            placeholder = "example.com",
                            monospace = true,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                            onIme = {
                                if (input.isNotBlank()) {
                                    onAddDomain("allow", input)
                                    input = ""
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Allow Domain",
                            enabled = input.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onAddDomain("allow", input)
                                input = ""
                            },
                        )
                    }
                }

                if (allow.isEmpty()) {
                    item(key = "allow_empty") { FluxCard { EmptyHint("Allowlist is empty.") } }
                } else {
                    items(allow, key = { "allow_$it" }) { domain ->
                        DomainRuleItem(domain = domain, isDeny = false) { onRemoveDomain("allow", domain) }
                    }
                }
            }

            else -> {
                val rewrites = config.strMap("custom_dns")
                val entries = rewrites.entries.toList()

                item(key = "rw_add") {
                    var host by rememberSaveable { mutableStateOf("") }
                    var ip by rememberSaveable { mutableStateOf("") }

                    FluxCard {
                        SectionHeader(
                            title = "DNS Rewrites",
                            subtitle = "Static A / AAAA overrides for local and split-horizon hosts",
                        )
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = host,
                            onValueChange = { host = it },
                            label = "Hostname",
                            placeholder = "router.lan",
                            monospace = true,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        )
                        Spacer(Modifier.height(8.dp))
                        FluxField(
                            value = ip,
                            onValueChange = { ip = it },
                            label = "Target IP",
                            placeholder = "192.168.1.1",
                            monospace = true,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Add Rewrite",
                            enabled = host.isNotBlank() && ip.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val h = host.trim().lowercase()
                                val target = ip.trim()
                                if (h.isNotEmpty() && target.isNotEmpty()) {
                                    onUpdateConfig("Mapped $h → $target") {
                                        it.withMap("custom_dns", rewrites + (h to target))
                                    }
                                    host = ""
                                    ip = ""
                                }
                            },
                        )
                    }
                }

                if (entries.isEmpty()) {
                    item(key = "rw_empty") { FluxCard { EmptyHint("No DNS rewrites configured.") } }
                } else {
                    items(entries, key = { "rw_${it.key}" }) { (domain, targetIp) ->
                        FluxCard(padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DomainMark(domain = domain, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(domain, style = Mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = Flux.Text)
                                    Text(targetIp, style = Mono.copy(fontSize = 11.5.sp), color = Flux.Muted)
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig("Removed rewrite $domain") {
                                            it.withMap("custom_dns", rewrites - domain)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.Close, "Delete", tint = Flux.Muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DomainRuleItem(
    domain: String,
    isDeny: Boolean,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(Flux.Surface)
            .border(
                1.dp,
                if (isDeny) Flux.Danger.copy(alpha = 0.25f) else Flux.Stroke,
                RoundedCornerShape(11.dp),
            )
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DomainMark(domain = domain, size = 26.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            "*.$domain",
            style = Mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = Flux.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Close, "Remove", tint = Flux.Muted, modifier = Modifier.size(18.dp))
        }
    }
}

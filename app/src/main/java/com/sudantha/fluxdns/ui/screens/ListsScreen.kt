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
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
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
import com.sudantha.fluxdns.ui.components.EmptyHint
import com.sudantha.fluxdns.ui.components.Favicon
import com.sudantha.fluxdns.ui.components.FluxCard
import com.sudantha.fluxdns.ui.components.FluxField
import com.sudantha.fluxdns.ui.components.GhostButton
import com.sudantha.fluxdns.ui.components.GradientButton
import com.sudantha.fluxdns.ui.components.SectionHeader
import com.sudantha.fluxdns.ui.components.Segmented
import com.sudantha.fluxdns.ui.components.Skeleton
import com.sudantha.fluxdns.ui.components.SmallBadge
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.components.fmt
import com.sudantha.fluxdns.ui.theme.Flux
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
                Text("Blocklist Catalog", style = MaterialTheme.typography.titleLarge, color = Flux.Text)
                Text(
                    "Curated community ad, tracker & malware lists — automatically refreshed.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                )

                Catalog.blocklists.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = Flux.Stroke)
                    val added = item.url in activeLists
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                            Text(item.desc, color = Flux.Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                            Text(item.site, color = Flux.Cyan, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        val c = if (added) Flux.Green else Flux.Cyan
                        Text(
                            if (added) "ADDED" else "ADD",
                            color = c,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.copy(alpha = 0.14f))
                                .border(1.dp, c.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                .bounceClick {
                                    val next = if (added) activeLists - item.url else activeLists + item.url
                                    onUpdateConfig(if (added) "Removed ${item.name}" else "Added ${item.name}") {
                                        it.withStrings("blocking.denylists", next)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                HorizontalDivider(color = Flux.Stroke, modifier = Modifier.padding(vertical = 10.dp))
                Text("Custom Remote Blocklist URL", color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                FluxField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = "https://example.com/hosts.txt",
                    leading = Icons.Rounded.Link,
                    keyboardType = KeyboardType.Uri,
                )
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = "Add Custom Blocklist",
                    icon = Icons.Rounded.Add,
                    enabled = customUrl.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val u = customUrl.trim()
                        if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) {
                            onToast("Enter a valid http(s):// blocklist URL")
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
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
                    Skeleton(Modifier.fillMaxWidth(0.55f), 18.dp)
                    Spacer(Modifier.height(10.dp))
                    Skeleton(Modifier.fillMaxWidth(), 48.dp)
                }
            }
            return@LazyColumn
        }

        when (seg) {
            0 -> {
                val totalRules = (live?.blocking?.denylistExact ?: 0L) + (live?.blocking?.denylistWildcard ?: 0L)
                item(key = "bl_summary") {
                    FluxCard(highlight = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (live?.blocking?.refreshing == true) "Refreshing blocklists…"
                                    else "${fmt(totalRules)} Active Rules",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Flux.Text,
                                )
                                Text(
                                    text = live?.blocking?.lastRefresh?.let { "Updated $it" }
                                        ?: "${activeLists.size} active subscription lists",
                                    color = Flux.Muted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            GhostButton(
                                text = "Refresh",
                                icon = Icons.Rounded.Refresh,
                                onClick = onRefreshLists,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        GradientButton(
                            text = "Add Blocklist",
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showCatalog = true },
                        )
                    }
                }

                if (activeLists.isEmpty()) {
                    item(key = "bl_empty") {
                        FluxCard {
                            EmptyHint("No blocklists active yet. Tap Add Blocklist above to pick from HaGeZi, OISD, AdGuard & more.")
                        }
                    }
                } else {
                    items(activeLists, key = { "bl_$it" }) { url ->
                        val cat = Catalog.blocklists.find { it.url == url }
                        val count = listCounts[url]
                        FluxCard(padding = PaddingValues(15.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        cat?.name ?: url,
                                        color = Flux.Text,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        cat?.desc ?: "Custom remote blocklist",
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
                                            text = if (count != null) "${fmt(count)} domains" else "Syncing…",
                                            color = Flux.Cyan,
                                        )
                                        if (cat != null) {
                                            Text(cat.site, color = Flux.Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Flux.Red)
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
                            title = "Manual Denylist",
                            subtitle = "Block specific domains and all of their subdomains (*.domain.com)",
                        )
                        Spacer(Modifier.height(12.dp))
                        FluxField(
                            value = input,
                            onValueChange = { input = it },
                            label = "Domain to block",
                            placeholder = "ads.example.com",
                            leading = Icons.Rounded.Block,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                            onIme = {
                                if (input.isNotBlank()) {
                                    onAddDomain("deny", input)
                                    input = ""
                                }
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = "Add to Denylist",
                            icon = Icons.Rounded.Block,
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
                    item(key = "deny_empty") {
                        FluxCard { EmptyHint("No domains in your Denylist yet.") }
                    }
                } else {
                    items(deny, key = { "deny_$it" }) { domain ->
                        DomainRuleRow(
                            domain = domain,
                            isDeny = true,
                            onDelete = { onRemoveDomain("deny", domain) },
                        )
                    }
                }
            }

            2 -> {
                val allow = config.strList("blocking.allowlists")
                item(key = "allow_add") {
                    var input by rememberSaveable { mutableStateOf("") }
                    FluxCard {
                        SectionHeader(
                            title = "Manual Allowlist",
                            subtitle = "Domains here are never blocked, overriding all Blocklists & Parental Controls",
                        )
                        Spacer(Modifier.height(12.dp))
                        FluxField(
                            value = input,
                            onValueChange = { input = it },
                            label = "Domain to allow",
                            placeholder = "example.com",
                            leading = Icons.Rounded.CheckCircle,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                            onIme = {
                                if (input.isNotBlank()) {
                                    onAddDomain("allow", input)
                                    input = ""
                                }
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = "Add to Allowlist",
                            icon = Icons.Rounded.CheckCircle,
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
                    item(key = "allow_empty") {
                        FluxCard { EmptyHint("No domains in your Allowlist yet.") }
                    }
                } else {
                    items(allow, key = { "allow_$it" }) { domain ->
                        DomainRuleRow(
                            domain = domain,
                            isDeny = false,
                            onDelete = { onRemoveDomain("allow", domain) },
                        )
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
                            title = "Custom DNS Rewrites",
                            subtitle = "Map custom LAN hostnames directly to local or remote IP addresses",
                        )
                        Spacer(Modifier.height(12.dp))
                        FluxField(
                            value = host,
                            onValueChange = { host = it },
                            label = "Hostname",
                            placeholder = "router.home or nas.local",
                            leading = Icons.AutoMirrored.Rounded.AltRoute,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        )
                        Spacer(Modifier.height(10.dp))
                        FluxField(
                            value = ip,
                            onValueChange = { ip = it },
                            label = "Target IP Address",
                            placeholder = "192.168.1.1",
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = "Save DNS Rewrite",
                            icon = Icons.Rounded.Add,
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
                    item(key = "rw_empty") {
                        FluxCard { EmptyHint("No custom DNS rewrites configured.") }
                    }
                } else {
                    items(entries, key = { "rw_${it.key}" }) { (domain, targetIp) ->
                        FluxCard(padding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Favicon(domain = domain, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(domain, color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("→ $targetIp", color = Flux.Cyan, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateConfig("Removed rewrite $domain") {
                                            it.withMap("custom_dns", rewrites - domain)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Flux.Red)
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
private fun DomainRuleRow(
    domain: String,
    isDeny: Boolean,
    onDelete: () -> Unit,
) {
    val accent = if (isDeny) Flux.Red else Flux.Green
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDeny) Flux.Red.copy(alpha = 0.06f) else Flux.Surface)
            .border(1.dp, if (isDeny) Flux.Red.copy(alpha = 0.28f) else Flux.Stroke, RoundedCornerShape(18.dp))
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Favicon(domain = domain, size = 32.dp)
        Spacer(Modifier.width(10.dp))
        Text("*.", color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            domain,
            color = Flux.Text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, "Remove", tint = Flux.Red)
        }
    }
}

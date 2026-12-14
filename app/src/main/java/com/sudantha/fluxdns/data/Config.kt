package com.sudantha.fluxdns.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * The server config is kept as a raw JsonObject so that every field (including ones the app
 * doesn't know about) is round-tripped untouched on PUT /api/config — exactly like the web UI.
 */
object Cfg {
    fun JsonObject.at(path: String): JsonElement? {
        var cur: JsonElement? = this
        for (k in path.split('.')) cur = (cur as? JsonObject)?.get(k) ?: return null
        return cur
    }

    fun JsonObject.bool(path: String, def: Boolean = false): Boolean =
        (at(path) as? JsonPrimitive)?.booleanOrNull ?: def

    fun JsonObject.int(path: String, def: Int): Int =
        (at(path) as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toDoubleOrNull()?.toInt() } ?: def

    fun JsonObject.str(path: String, def: String = ""): String =
        (at(path) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull ?: def

    fun JsonObject.strList(path: String): List<String> =
        (at(path) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

    fun JsonObject.intList(path: String): List<Int> =
        (at(path) as? JsonArray)?.mapNotNull { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: emptyList()

    fun JsonObject.strMap(path: String): Map<String, String> =
        (at(path) as? JsonObject)?.mapValues { (_, v) -> (v as? JsonPrimitive)?.contentOrNull ?: v.toString() } ?: emptyMap()

    /** Returns a copy with [value] written at the dotted [path], creating intermediate objects as needed. */
    fun JsonObject.with(path: String, value: JsonElement): JsonObject = setPath(this, path.split('.'), value)

    fun JsonObject.with(path: String, value: Boolean) = with(path, JsonPrimitive(value))
    fun JsonObject.with(path: String, value: Int) = with(path, JsonPrimitive(value))
    fun JsonObject.with(path: String, value: String) = with(path, JsonPrimitive(value))
    fun JsonObject.withStrings(path: String, value: List<String>) = with(path, JsonArray(value.map { JsonPrimitive(it) }))
    fun JsonObject.withInts(path: String, value: List<Int>) = with(path, JsonArray(value.map { JsonPrimitive(it) }))
    fun JsonObject.withMap(path: String, value: Map<String, String>) =
        with(path, JsonObject(value.mapValues { JsonPrimitive(it.value) }))

    private fun setPath(obj: JsonObject, keys: List<String>, value: JsonElement): JsonObject {
        val m = obj.toMutableMap()
        if (keys.size == 1) {
            m[keys[0]] = value
        } else {
            val child = m[keys[0]] as? JsonObject ?: JsonObject(emptyMap())
            m[keys[0]] = setPath(child, keys.drop(1), value)
        }
        return JsonObject(m)
    }
}

object Catalog {
    data class Blocklist(val name: String, val desc: String, val url: String, val site: String)
    data class AppItem(val id: String, val name: String, val domain: String, val color: Long)
    data class Category(val id: String, val name: String, val desc: String)

    const val THREAT_TIF = "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/wildcard/tif.mini-onlydomains.txt"
    const val THREAT_PHISH = "https://phishing.army/download/phishing_army_blocklist.txt"

    val blocklists = listOf(
        Blocklist("HaGeZi Light", "Clean, lightweight ad & tracker list with virtually zero breakage.", "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/wildcard/light-onlydomains.txt", "github.com/hagezi/dns-blocklists"),
        Blocklist("HaGeZi Pro", "Comprehensive protection against ads, trackers, telemetry, and metrics.", "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/wildcard/pro-onlydomains.txt", "github.com/hagezi/dns-blocklists"),
        Blocklist("OISD Small", "Balanced everyday ad & tracker list prioritized for zero false positives.", "https://small.oisd.nl/domainswild2", "oisd.nl"),
        Blocklist("OISD Big", "Full OISD combined list (~200k+ entries) for thorough blocking.", "https://big.oisd.nl/domainswild2", "oisd.nl"),
        Blocklist("AdGuard DNS Filter", "Combines AdGuard Base, EasyList, EasyPrivacy, and mobile ad filters.", "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt", "github.com/AdguardTeam/AdguardSDNSFilter"),
        Blocklist("EasyPrivacy", "Blocks tracking scripts, web beacons, and analytics services.", "https://v.firebog.net/hosts/Easyprivacy.txt", "easylist.to"),
        Blocklist("StevenBlack Hosts", "Consolidated unified hosts file for adware and malware domains.", "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts", "github.com/StevenBlack/hosts"),
    )

    val apps = listOf(
        AppItem("tiktok", "TikTok", "tiktok.com", 0xFFFE2C55),
        AppItem("x", "X (Twitter)", "x.com", 0xFF111827),
        AppItem("instagram", "Instagram", "instagram.com", 0xFFE1306C),
        AppItem("tinder", "Tinder", "tinder.com", 0xFFFF4458),
        AppItem("snapchat", "Snapchat", "snapchat.com", 0xFFEAB308),
        AppItem("reddit", "Reddit", "reddit.com", 0xFFFF4500),
        AppItem("facebook", "Facebook", "facebook.com", 0xFF1877F2),
        AppItem("youtube", "YouTube", "youtube.com", 0xFFEF4444),
        AppItem("telegram", "Telegram", "telegram.org", 0xFF229ED9),
        AppItem("roblox", "Roblox", "roblox.com", 0xFF475569),
        AppItem("tumblr", "Tumblr", "tumblr.com", 0xFF1E3A8A),
        AppItem("twitch", "Twitch", "twitch.tv", 0xFF9146FF),
        AppItem("discord", "Discord", "discord.com", 0xFF5865F2),
    )

    val categories = listOf(
        Category("adult", "Adult Content", "Blocks explicit adult websites and domains."),
        Category("gambling", "Gambling", "Blocks online betting, casinos, and gambling platforms."),
        Category("dating", "Dating", "Blocks dating websites and matchmaking apps."),
        Category("piracy", "Piracy", "Blocks torrent, P2P, and unauthorized streaming portals."),
        Category("gaming", "Online Gaming", "Blocks gaming stores, launchers, and multiplayer networks."),
        Category("social", "Social Media", "Blocks major social networks like Facebook, Instagram, TikTok, and Reddit."),
        Category("remote", "Remote Access Tools", "Blocks AnyDesk, TeamViewer, RustDesk, and remote control tools."),
    )

    val ecsPreset = listOf("https://dns.google/dns-query", "https://dns11.quad9.net/dns-query", "8.8.8.8:53")
    val privacyPreset = listOf("https://cloudflare-dns.com/dns-query", "https://dns.quad9.net/dns-query", "1.1.1.1:53")

    val ranges = listOf(
        "30m" to "30m", "6h" to "6h", "24h" to "24h", "7d" to "7d", "30d" to "30d", "90d" to "3mo", "all" to "All",
    )
}

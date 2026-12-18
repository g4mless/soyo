package io.github.g4mless.soyo.browser

import android.content.Context
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

/**
 * Host-based network blocking. Bundled snapshot parsed from EasyList +
 * EasyPrivacy + ABPindo (Standard) and Fanboy Annoyance/Social (Ketat extra).
 * Lists are dual-licensed GPL3 / CC BY-SA 3.0; see README attribution.
 * Suffix matching against a hash set, decisions cached per host.
 */
object Adblock {
    @Volatile private var standard: Set<String> = emptySet()
    @Volatile private var ketat: Set<String> = emptySet()
    @Volatile var loaded = false
        private set
    private val cache = HashMap<String, Boolean>()

    fun init(context: Context) {
        if (loaded) return
        thread(name = "soyo-blocklist") {
            standard = load(context, "blocklist.txt")
            ketat = load(context, "blocklist-ketat.txt")
            loaded = true
            maybeUpdate(context)
        }
    }

    private fun load(context: Context, asset: String): Set<String> {
        val updated = File(context.filesDir, asset)
        val lines = try {
            if (updated.exists() && updated.length() > 1000) updated.readLines()
            else context.assets.open(asset).bufferedReader().readLines()
        } catch (e: Exception) { emptyList() }
        return lines.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toHashSet()
    }

    /** Weekly background refresh of the Standard list from EasyList hosts. */
    private fun maybeUpdate(context: Context) {
        try {
            val prefs = context.getSharedPreferences("soyo", Context.MODE_PRIVATE)
            val last = prefs.getLong("blocklistUpdated", 0)
            if (System.currentTimeMillis() - last < 7L * 24 * 3600 * 1000) return
            val hosts = HashSet<String>()
            for (url in listOf(
                "https://easylist.to/easylist/easylist.txt",
                "https://easylist.to/easylist/easyprivacy.txt"
            )) {
                URL(url).openStream().bufferedReader().forEachLine { line ->
                    val m = Regex("""^\|\|([a-z0-9.-]+\.[a-z]{2,})(?:\^|/|\$|:)""")
                        .find(line.trim().lowercase())
                    if (m != null) hosts.add(m.groupValues[1])
                }
            }
            if (hosts.size > 5000) {
                File(context.filesDir, "blocklist.txt").writeText(hosts.joinToString("\n"))
                standard = hosts
                synchronized(cache) { cache.clear() }
                prefs.edit().putLong("blocklistUpdated", System.currentTimeMillis()).apply()
            }
        } catch (e: Exception) {
            // Offline or list moved: bundled snapshot keeps working.
        }
    }

    fun isBlocked(host: String?, mode: String): Boolean {
        if (host.isNullOrBlank() || mode == "Off" || !loaded) return false
        val h = host.lowercase()
        val key = "$mode:$h"
        synchronized(cache) { cache[key]?.let { return it } }
        var candidate = h
        var blocked = false
        while (true) {
            if (candidate in standard || (mode == "Ketat" && candidate in ketat)) { blocked = true; break }
            val dot = candidate.indexOf('.')
            if (dot < 0) break
            candidate = candidate.substring(dot + 1)
            if (!candidate.contains('.')) break
        }
        synchronized(cache) { if (cache.size < 10000) cache[key] = blocked }
        return blocked
    }

    /** Generic cosmetic CSS + MutationObserver for late ads. Ketat adds cookie banners. */
    fun cosmeticScript(mode: String): String {
        val base = """
            .adsbygoogle,ins.adsbygoogle,[id^='google_ads'],[id*='taboola'],[class*='taboola'],
            [id*='outbrain'],[class*='outbrain'],.ad-container,.ad-wrapper,.advertisement,
            [aria-label='Advertisement'],iframe[src*='doubleclick'],iframe[src*='googlesyndication']
            {display:none!important}
        """.trimIndent().replace("\n", "")
        val ketatCss = """
            [class*='cookie-banner'],[id*='cookie-banner'],[class*='cookie-consent'],
            [id*='cookie-consent'],[class*='gdpr'],[id*='onetrust'],.cc-window
            {display:none!important}
        """.trimIndent().replace("\n", "")
        val css = if (mode == "Ketat") base + ketatCss else base
        return """
            (function(){if(window.__soyoCosmetic)return;window.__soyoCosmetic=1;
            var s=document.createElement('style');s.textContent="$css";
            (document.head||document.documentElement).appendChild(s);
            new MutationObserver(function(){if(!s.isConnected)
            {(document.head||document.documentElement).appendChild(s);}})
            .observe(document.documentElement,{childList:true,subtree:true});})();
        """.trimIndent()
    }
}

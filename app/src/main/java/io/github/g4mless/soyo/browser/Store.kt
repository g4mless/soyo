package io.github.g4mless.soyo.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Tiny SharedPreferences+JSON store. No Room/DataStore: ringan++ is the point. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("soyo", Context.MODE_PRIVATE)

    data class Entry(val url: String, val title: String, val time: Long = System.currentTimeMillis(), val extra: String = "")
    data class TabState(val url: String, val title: String, val group: String = "")

    private fun readEntries(key: String): MutableList<Entry> {
        val raw = prefs.getString(key, null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Entry(o.optString("u"), o.optString("t"), o.optLong("ts"), o.optString("x"))
            }
        } catch (e: Exception) { mutableListOf() }
    }

    private fun writeEntries(key: String, list: List<Entry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("u", it.url).put("t", it.title).put("ts", it.time).put("x", it.extra)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun history(): MutableList<Entry> = readEntries("history")
    fun addHistory(url: String, title: String) {
        if (url.isBlank() || url == "about:blank") return
        val list = history()
        list.removeAll { it.url == url }
        list.add(0, Entry(url, title.ifBlank { url }))
        writeEntries("history", list.take(500))
    }
    fun clearHistory() = prefs.edit().remove("history").apply()

    fun bookmarks(): MutableList<Entry> = readEntries("bookmarks")
    fun toggleBookmark(url: String, title: String): Boolean {
        val list = bookmarks()
        val exists = list.any { it.url == url }
        if (exists) list.removeAll { it.url == url } else list.add(0, Entry(url, title.ifBlank { url }))
        writeEntries("bookmarks", list)
        return !exists
    }
    fun isBookmarked(url: String) = bookmarks().any { it.url == url }
    fun removeBookmark(url: String) = writeEntries("bookmarks", bookmarks().filter { it.url != url })

    fun reading(): MutableList<Entry> = readEntries("reading")
    fun addReading(url: String, title: String, archivePath: String) {
        val list = reading(); list.removeAll { it.url == url }
        list.add(0, Entry(url, title.ifBlank { url }, extra = archivePath))
        writeEntries("reading", list)
    }
    fun removeReading(url: String) = writeEntries("reading", reading().filter { it.url != url })

    fun saveTabs(tabs: List<TabState>, active: Int) {
        val arr = JSONArray()
        tabs.forEach { arr.put(JSONObject().put("u", it.url).put("t", it.title).put("g", it.group)) }
        prefs.edit().putString("tabs", arr.toString()).putInt("activeTab", active).apply()
    }
    fun loadTabs(): Pair<List<TabState>, Int> {
        val raw = prefs.getString("tabs", null) ?: return emptyList<TabState>() to 0
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TabState(o.optString("u"), o.optString("t"), o.optString("g"))
            } to prefs.getInt("activeTab", 0)
        } catch (e: Exception) { emptyList<TabState>() to 0 }
    }

    var searchEngine: String
        get() = prefs.getString("engine", "DuckDuckGo")!!
        set(v) = prefs.edit().putString("engine", v).apply()
    var protectionMode: String // Standard | Ketat | Off
        get() = prefs.getString("protection", "Standard")!!
        set(v) = prefs.edit().putString("protection", v).apply()
    var suggestionsEnabled: Boolean
        get() = prefs.getBoolean("suggestions", true)
        set(v) = prefs.edit().putBoolean("suggestions", v).apply()
    var privateLockEnabled: Boolean
        get() = prefs.getBoolean("privateLock", false)
        set(v) = prefs.edit().putBoolean("privateLock", v).apply()

    /** Per-site settings + remembered permissions, keyed by host/origin. */
    fun siteString(key: String): String? = prefs.getString("site:$key", null)
    fun putSiteString(key: String, value: String?) {
        val e = prefs.edit()
        if (value == null) e.remove("site:$key") else e.putString("site:$key", value)
        e.apply()
    }
    fun clearAll() = prefs.edit().clear().apply()
}

object SearchEngines {
    val names = listOf("DuckDuckGo", "Google", "Bing", "Brave", "Startpage")
    fun url(engine: String, query: String): String {
        val q = java.net.URLEncoder.encode(query, "UTF-8")
        return when (engine) {
            "Google" -> "https://www.google.com/search?q=$q"
            "Bing" -> "https://www.bing.com/search?q=$q"
            "Brave" -> "https://search.brave.com/search?q=$q"
            "Startpage" -> "https://www.startpage.com/sp/search?query=$q"
            else -> "https://duckduckgo.com/?q=$q"
        }
    }
}

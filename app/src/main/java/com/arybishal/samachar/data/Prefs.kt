package com.arybishal.samachar.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** All user state persisted on-device (SharedPreferences). No account, no tracking. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("samachar", Context.MODE_PRIVATE)

    var onboardingSeen: Boolean
        get() = sp.getBoolean("onboardingSeen", false)
        set(v) = sp.edit().putBoolean("onboardingSeen", v).apply()
    var darkMode: Boolean
        get() = sp.getBoolean("dark", false); set(v) = sp.edit().putBoolean("dark", v).apply()
    var fontScale: Float
        get() = sp.getFloat("font", 17.5f); set(v) = sp.edit().putFloat("font", v).apply()
    // v1.9.0 Liquid Glass: on/off kill-switch + intensity 0.4..1.6 (defaults on/1.0)
    var glassEnabled: Boolean
        get() = sp.getBoolean("glassEnabled", true); set(v) = sp.edit().putBoolean("glassEnabled", v).apply()
    var glassIntensity: Float
        get() = sp.getFloat("glassIntensity", 1f).coerceIn(0.4f, 1.6f)
        set(v) = sp.edit().putFloat("glassIntensity", v.coerceIn(0.4f, 1.6f)).apply()
    var myRashi: Int
        get() = sp.getInt("myRashi", -1); set(v) = sp.edit().putInt("myRashi", v).apply()
    var rashifalPush: Boolean
        get() = sp.getBoolean("rashiPush", true); set(v) = sp.edit().putBoolean("rashiPush", v).apply()
    var breakingPush: Boolean
        get() = sp.getBoolean("breakingPush", true); set(v) = sp.edit().putBoolean("breakingPush", v).apply()
    var digestPush: Boolean
        get() = sp.getBoolean("digestPush", true); set(v) = sp.edit().putBoolean("digestPush", v).apply()
    var quietHours: Boolean
        // v1.7.0: default ON (only affects installs that never toggled it)
        get() = sp.getBoolean("quiet", true); set(v) = sp.edit().putBoolean("quiet", v).apply()
    var offlineCache: Boolean
        get() = sp.getBoolean("offline", true); set(v) = sp.edit().putBoolean("offline", v).apply()
    // v1.4.0 offline + auto-refresh
    var autoRefresh: Boolean
        get() = sp.getBoolean("autoRefresh", true); set(v) = sp.edit().putBoolean("autoRefresh", v).apply()
    var wifiOnlyRefresh: Boolean
        get() = sp.getBoolean("wifiOnlyRefresh", false); set(v) = sp.edit().putBoolean("wifiOnlyRefresh", v).apply()
    var offlinePackWifiSync: Boolean
        get() = sp.getBoolean("offlinePackWifi", false); set(v) = sp.edit().putBoolean("offlinePackWifi", v).apply()
    // v1.5.0 refresh timing: 25/40/60/120 minutes (default 2h, old installs
    // have no key so they keep the v1.4.0 behaviour until user changes it)
    var autoRefreshMinutes: Int
        get() = OfflineLimits.validInterval(sp.getInt("autoRefreshMinutes", 120))
        set(v) = sp.edit().putInt("autoRefreshMinutes", OfflineLimits.validInterval(v)).apply()
    var chargingOnlyRefresh: Boolean
        get() = sp.getBoolean("chargingOnlyRefresh", false)
        set(v) = sp.edit().putBoolean("chargingOnlyRefresh", v).apply()
    // v2.0.0 morning 7AM WiFi-only fresh replace (user order 2026-12-27)
    var morningRefresh: Boolean
        get() = sp.getBoolean("morningRefresh", true)
        set(v) = sp.edit().putBoolean("morningRefresh", v).apply()
    var morningLastRunDay: String
        get() = sp.getString("morningLastRunDay", "") ?: ""
        set(v) = sp.edit().putString("morningLastRunDay", v).apply()
    var morningLastStatus: String
        get() = sp.getString("morningLastStatus", "") ?: ""
        set(v) = sp.edit().putString("morningLastStatus", v).apply()
    var offlinePackAt: Long
        get() = sp.getLong("offlinePackAt", 0); set(v) = sp.edit().putLong("offlinePackAt", v).apply()
    var lastAutoRefreshAt: Long
        get() = sp.getLong("lastAutoRefresh", 0); set(v) = sp.edit().putLong("lastAutoRefresh", v).apply()
    var pushCategories: Set<String>
        get() = sp.getStringSet("pushCats", setOf("मुख्य", "खेलकुद", "परदेश")) ?: emptySet()
        set(v) = sp.edit().putStringSet("pushCats", v).apply()
    var enabledSources: Set<String>
        get() = sp.getStringSet("sources", SOURCES.map { it.id }.toSet()) ?: SOURCES.map { it.id }.toSet()
        set(v) = sp.edit().putStringSet("sources", v).apply()
    var lastFetchAt: Long
        get() = sp.getLong("lastFetch", 0); set(v) = sp.edit().putLong("lastFetch", v).apply()
    var seenBreakingIds: Set<String>
        get() = sp.getStringSet("seenBreaking", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("seenBreaking", v.take(200).toSet()).apply()
    // v1.5.0 headline notification: every 2 or 3 hours, 10 titles (InboxStyle)
    var headlinePush: Boolean
        get() = sp.getBoolean("headlinePush", true); set(v) = sp.edit().putBoolean("headlinePush", v).apply()
    var headlineIntervalHours: Int
        get() = sp.getInt("headlineHours", 2).let { if (it == 3) 3 else 2 }
        set(v) = sp.edit().putInt("headlineHours", if (v == 3) 3 else 2).apply()
    var seenHeadlineIds: Set<String>
        get() = sp.getStringSet("seenHeadlines", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("seenHeadlines", v.take(300).toSet()).apply()
    /** ids of the last headline notification, in shown order (tap -> list) */
    var lastHeadlineIds: List<String>
        get() = (sp.getString("lastHeadlines", "") ?: "").split("\n").filter { it.isNotBlank() }
        set(v) = sp.edit().putString("lastHeadlines", v.joinToString("\n")).apply()

    // ---- v1.7.0 unified notification history (no repeats, daily cap) ----
    /** Max individual news notifications per day; 0 = no cap. */
    var notifyDailyCap: Int
        get() = NotifyHistory.validDailyCap(
            sp.getInt("notifyDailyCap", NotifyHistory.DEFAULT_DAILY_CAP))
        set(v) = sp.edit().putInt("notifyDailyCap", NotifyHistory.validDailyCap(v)).apply()

    /**
     * One history for breaking + digest + morning. First read seeds it
     * from the old per-type seen-sets so nothing already notified before
     * the update comes back.
     */
    fun notifiedHistory(now: Long = System.currentTimeMillis()): LinkedHashMap<String, Long> {
        val raw = sp.getString("notifiedHistory", null)
        if (raw != null) return NotifyHistory.prune(NotifyHistory.parse(raw), now)
        val seeded = LinkedHashMap<String, Long>()
        for (id in seenBreakingIds + seenHeadlineIds) {
            when {
                id.startsWith("t:") -> { /* old title hashCode: not reusable */ }
                id.isNotBlank() -> seeded["i:$id"] = now
            }
        }
        val pruned = NotifyHistory.prune(seeded, now)
        saveNotifiedHistory(pruned)
        return pruned
    }
    fun saveNotifiedHistory(history: Map<String, Long>) {
        sp.edit().putString("notifiedHistory", NotifyHistory.serialize(history)).apply()
    }
    /** Record + persist in one step; call only for actually-posted news. */
    fun markNotified(items: List<NewsItem>, now: Long = System.currentTimeMillis()) {
        if (items.isEmpty()) return
        saveNotifiedHistory(NotifyHistory.record(notifiedHistory(now), items, now))
        addNotifySentToday(items.size, now)
    }
    fun notifySentToday(now: Long = System.currentTimeMillis()): Int =
        if (sp.getString("notifyDay", "") == NotifyHistory.dayKey(now))
            sp.getInt("notifySentToday", 0) else 0
    fun addNotifySentToday(count: Int, now: Long = System.currentTimeMillis()) {
        val today = notifySentToday(now)
        sp.edit().putString("notifyDay", NotifyHistory.dayKey(now))
            .putInt("notifySentToday", today + count).apply()
    }
    /** How many more news notifications may be sent today. */
    fun notifyRemainingToday(now: Long = System.currentTimeMillis()): Int =
        NotifyHistory.remainingToday(notifyDailyCap, notifySentToday(now))

    // v1.8.0 match reminder bell (front icon on next-match card)
    var matchReminders: Set<String>
        get() = sp.getStringSet("matchReminders", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("matchReminders", v.take(50).toSet()).apply()
    var matchReminderSent: Set<String>
        get() = sp.getStringSet("matchReminderSent", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("matchReminderSent", v.take(100).toSet()).apply()
    fun toggleMatchReminder(id: String): Boolean {
        val cur = matchReminders.toMutableSet()
        val on = if (id in cur) { cur.remove(id); false } else { cur.add(id); true }
        matchReminders = cur; return on
    }

    // ---- bookmarks (full item JSON so Saved works offline) ----
    fun bookmarks(): List<NewsItem> {
        val raw = sp.getString("bookmarks", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { newsFromJson(arr.getJSONObject(it)) }
        } catch (_: Exception) { emptyList() }
    }
    fun isBookmarked(id: String): Boolean = bookmarks().any { it.id == id }
    fun toggleBookmark(item: NewsItem): Boolean {
        val list = bookmarks().toMutableList()
        val exists = list.any { it.id == item.id }
        if (exists) list.removeAll { it.id == item.id } else list.add(0, item)
        val arr = JSONArray()
        list.forEach { arr.put(newsToJson(it)) }
        sp.edit().putString("bookmarks", arr.toString()).apply()
        return !exists
    }

    // ---- cached news feed ----
    fun saveCachedNews(items: List<NewsItem>) {
        if (!offlineCache) return
        val arr = JSONArray()
        items.take(200).forEach { arr.put(newsToJson(it)) }
        sp.edit().putString("cachedNews", arr.toString()).apply()
    }
    fun cachedNews(): List<NewsItem> {
        val raw = sp.getString("cachedNews", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { newsFromJson(arr.getJSONObject(it)) }
        } catch (_: Exception) { emptyList() }
    }

    fun saveString(key: String, value: String) = sp.edit().putString(key, value).apply()
    fun getString(key: String): String? = sp.getString(key, null)
    fun removeString(key: String) = sp.edit().remove(key).apply()
    fun saveLong(key: String, value: Long) = sp.edit().putLong(key, value).apply()
    fun getLong(key: String): Long = sp.getLong(key, 0)

    // ---- user-added news sources (v1.1.0) ----
    fun customSources(): List<NewsSource> {
        val raw = sp.getString("customSources", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                NewsSource(o.optString("id"), o.optString("nameNp"), o.optString("nameEn"),
                    o.optString("feedUrl"), o.optString("homeUrl"))
            }.filter { it.feedUrl.isNotBlank() }
        } catch (_: Exception) { emptyList() }
    }
    fun addCustomSource(src: NewsSource) {
        val list = customSources().filter { it.feedUrl != src.feedUrl } + src
        saveCustomSources(list)
        enabledSources = enabledSources + src.id
    }
    fun removeCustomSource(id: String) {
        saveCustomSources(customSources().filter { it.id != id })
        enabledSources = enabledSources - id
    }
    private fun saveCustomSources(list: List<NewsSource>) {
        val arr = JSONArray()
        list.forEach { s -> arr.put(JSONObject().apply {
            put("id", s.id); put("nameNp", s.nameNp); put("nameEn", s.nameEn)
            put("feedUrl", s.feedUrl); put("homeUrl", s.homeUrl)
        }) }
        sp.edit().putString("customSources", arr.toString()).apply()
    }
    /** All sources the app should fetch: built-in + user-added. */
    fun allSources(): List<NewsSource> = SOURCES + customSources()

    // ---- radio favourites / share watchlist / misc v1.1.0 ----
    var radioFavs: Set<String>
        get() = sp.getStringSet("radioFavs", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("radioFavs", v).apply()
    var watchlist: Set<String>
        get() = sp.getStringSet("watchlist", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("watchlist", v).apply()
    var ipoAlert: Boolean
        get() = sp.getBoolean("ipoAlert", true); set(v) = sp.edit().putBoolean("ipoAlert", v).apply()
    var weatherPlace: String
        get() = sp.getString("weatherPlace", "काठमाडौं") ?: "काठमाडौं"
        set(v) = sp.edit().putString("weatherPlace", v).apply()
    // ---- pardesi tools local data (v1.2.0): expenses / documents / savings ----
    // Stored ONLY on-device in app-private SharedPreferences; never uploaded.
    fun expenses(): List<AbroadTools.Expense> {
        val raw = sp.getString("expenses", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                AbroadTools.Expense(o.optLong("id"), o.optString("title"),
                    o.optDouble("amount"), o.optString("category", "अन्य"),
                    o.optLong("day"))
            }.sortedByDescending { it.dateEpochDay }
        } catch (_: Exception) { emptyList() }
    }
    fun saveExpenses(list: List<AbroadTools.Expense>) {
        val arr = JSONArray()
        list.take(2000).forEach { e -> arr.put(JSONObject().apply {
            put("id", e.id); put("title", e.title); put("amount", e.amount)
            put("category", e.category); put("day", e.dateEpochDay)
        }) }
        sp.edit().putString("expenses", arr.toString()).apply()
    }
    data class DocExpiry(val name: String, val expiryEpochDay: Long)
    fun docExpiries(): List<DocExpiry> {
        val raw = sp.getString("docExpiry", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                DocExpiry(o.optString("name"), o.optLong("day"))
            }.filter { it.name.isNotBlank() }.sortedBy { it.expiryEpochDay }
        } catch (_: Exception) { emptyList() }
    }
    fun saveDocExpiries(list: List<DocExpiry>) {
        val arr = JSONArray()
        list.forEach { d -> arr.put(JSONObject().apply {
            put("name", d.name); put("day", d.expiryEpochDay)
        }) }
        sp.edit().putString("docExpiry", arr.toString()).apply()
    }
    var monthlyIncome: Double
        get() = sp.getString("monthlyIncome", "0")?.toDoubleOrNull() ?: 0.0
        set(v) = sp.edit().putString("monthlyIncome", v.toString()).apply()
    var savingsTarget: Double
        get() = sp.getString("savingsTarget", "0")?.toDoubleOrNull() ?: 0.0
        set(v) = sp.edit().putString("savingsTarget", v.toString()).apply()
    var prayerCity: String
        get() = sp.getString("prayerCity", "Dubai|United Arab Emirates|8") ?: "Dubai|United Arab Emirates|8"
        set(v) = sp.edit().putString("prayerCity", v).apply()
    var seenMatchIds: Set<String>
        get() = sp.getStringSet("seenMatch", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("seenMatch", v.take(100).toSet()).apply()
    // v1.6.0 Nepali voice speed (0.8/1.0/1.15/1.3); pack presence is read
    // from files, not prefs, so a deleted pack never looks installed.
    var voiceSpeed: Float
        get() = sp.getFloat("voiceSpeed", 1.0f).let {
            if (it in listOf(0.8f, 1.0f, 1.15f, 1.3f)) it else 1.0f }
        set(v) = sp.edit().putFloat("voiceSpeed", v).apply()
    var seenIpoCompanies: Set<String>
        get() = sp.getStringSet("seenIpo", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("seenIpo", v).apply()
}

fun newsToJson(n: NewsItem): JSONObject = JSONObject().apply {
    put("id", n.id); put("title", n.title); put("summary", n.summary); put("body", n.body)
    put("image", n.imageUrl ?: JSONObject.NULL); put("link", n.link)
    put("sourceId", n.sourceId); put("sourceName", n.sourceName); put("category", n.category)
    put("publishedAt", n.publishedAt); put("dupCount", n.dupCount)
}

fun newsFromJson(o: JSONObject): NewsItem = NewsItem(
    // decode entities so old cached items don't show literal &nbsp;
    id = o.optString("id"), title = Rss.decodeEntities(o.optString("title")),
    summary = Rss.decodeEntities(o.optString("summary")),
    body = Rss.decodeEntities(o.optString("body")),
    imageUrl = if (o.isNull("image")) null else o.optString("image").ifBlank { null },
    link = o.optString("link"), sourceId = o.optString("sourceId"), sourceName = o.optString("sourceName"),
    category = o.optString("category", "समाज"), publishedAt = o.optLong("publishedAt"),
    dupCount = o.optInt("dupCount", 1),
)

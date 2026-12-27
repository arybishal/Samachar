package com.arybishal.samachar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * v1.4.0 offline-first storage + sync.
 *
 * Limits (battery/data/storage friendly, shown honestly in UI):
 * - News feed cache: latest 200 items (existing Prefs cache).
 * - Full-body prefetch: every item the home/category lists can show —
 *   top 120 latest plus top items of each category, union capped at 160,
 *   4 concurrent extractions, per-article text capped by ArticleExtract.
 * - Body store cap 60 MB / 300 articles / 14 days, oldest evicted first;
 *   bookmarked articles are never evicted by the cap cleanup.
 * - Image disk cache stays capped at 40 MB (Components.pruneDiskCache).
 * - Library downloads are user-chosen and reported separately; they are
 *   not silently deleted by news-cache cleanup.
 */
object OfflineLimits {
    const val PREFETCH_MAX = 160
    const val PREFETCH_LATEST = 120
    const val PREFETCH_PER_CATEGORY = 20
    const val PREFETCH_CONCURRENCY = 4
    const val BODY_CAP_BYTES = 60L * 1024 * 1024
    const val BODY_MAX_COUNT = 300
    const val BODY_MAX_AGE_MS = 14L * 24 * 60 * 60 * 1000
    const val AUTO_REFRESH_HOURS = 2L
    const val STALE_MS = 2L * 60 * 60 * 1000

    /** v1.5.0 user timing options (minutes). WorkManager periodic minimum
     *  is 15 min, so 25 is safely above it. Default stays 120 (2 hours). */
    val REFRESH_INTERVALS_MIN = listOf(25, 40, 60, 120)
    const val DEFAULT_REFRESH_MIN = 120

    fun validInterval(minutes: Int): Int =
        if (minutes in REFRESH_INTERVALS_MIN) minutes else DEFAULT_REFRESH_MIN

    fun intervalLabelNp(minutes: Int): String = when (validInterval(minutes)) {
        25 -> "२५ मिनेट"
        40 -> "४० मिनेट"
        60 -> "१ घण्टा"
        else -> "२ घण्टा"
    }

    fun isStale(lastAt: Long, now: Long = System.currentTimeMillis()): Boolean =
        lastAt <= 0 || now - lastAt >= STALE_MS

    /** Stale against the user's chosen interval (app-open refresh). */
    fun isStaleFor(lastAt: Long, intervalMinutes: Int,
                   now: Long = System.currentTimeMillis()): Boolean =
        lastAt <= 0 || now - lastAt >= validInterval(intervalMinutes) * 60_000L

    /** Raw stale check (app-open refresh uses 30 min, not user interval). */
    fun isStaleMinutes(lastAt: Long, minutes: Int,
                       now: Long = System.currentTimeMillis()): Boolean =
        lastAt <= 0 || now - lastAt >= minutes * 60_000L

    /** Items whose full body must be readable offline: everything shown. */
    fun prefetchSet(items: List<NewsItem>): List<NewsItem> {
        val byId = LinkedHashMap<String, NewsItem>()
        items.sortedByDescending { it.publishedAt }.take(PREFETCH_LATEST)
            .forEach { byId[it.id] = it }
        for (cat in CATEGORIES) {
            items.filter { it.category == cat }
                .sortedByDescending { it.publishedAt }
                .take(PREFETCH_PER_CATEGORY)
                .forEach { byId.putIfAbsent(it.id, it) }
        }
        return byId.values.take(PREFETCH_MAX)
    }

    data class CacheEntry(val key: String, val bytes: Long, val at: Long, val protected: Boolean = false)

    /** Pure eviction plan: expired first, then oldest until under caps. */
    fun evictionPlan(entries: List<CacheEntry>, now: Long = System.currentTimeMillis(),
                     capBytes: Long = BODY_CAP_BYTES, maxCount: Int = BODY_MAX_COUNT,
                     maxAgeMs: Long = BODY_MAX_AGE_MS): List<String> {
        val remove = mutableListOf<String>()
        var remaining = entries.filter { e ->
            val expired = !e.protected && now - e.at > maxAgeMs
            if (expired) remove.add(e.key)
            !expired
        }
        var total = remaining.sumOf { it.bytes }
        val oldestFirst = remaining.filter { !it.protected }.sortedBy { it.at }
        for (e in oldestFirst) {
            if (total <= capBytes && remaining.size <= maxCount) break
            remove.add(e.key); total -= e.bytes
            remaining = remaining.filter { it.key != e.key }
        }
        return remove
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0 -> "० KB"
        bytes < 1024 -> "${npNum(bytes)} B"
        bytes < 1024 * 1024 -> "${npNum(bytes / 1024)} KB"
        else -> "${npGrouped(bytes / (1024.0 * 1024.0), 1)} MB"
    }

    fun updatedLabel(at: Long, now: Long = System.currentTimeMillis()): String =
        if (at <= 0) "अपडेट समय छैन" else "अपडेट: ${timeAgoNp(at, now)}"

    fun offlineLabel(at: Long): String =
        if (at <= 0) "Offline · सुरक्षित data छैन"
        else "Offline · ${timeAgoNp(at)} को data"
}

/** Persistent full-article bodies in app-private files (never uploaded). */
object ArticleBodyStore {
    private fun dir(context: Context): File =
        File(context.filesDir, "offline_bodies").apply { mkdirs() }

    fun keyFor(item: NewsItem): String {
        val raw = item.id.ifBlank { item.link }
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun read(context: Context, item: NewsItem): List<String> {
        val f = File(dir(context), keyFor(item) + ".json")
        if (!f.exists()) return emptyList()
        return try {
            val o = JSONObject(f.readText(Charsets.UTF_8))
            val arr = o.optJSONArray("paragraphs") ?: return emptyList()
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } catch (_: Exception) { emptyList() }
    }

    fun has(context: Context, item: NewsItem): Boolean =
        File(dir(context), keyFor(item) + ".json").exists()

    fun write(context: Context, item: NewsItem, paragraphs: List<String>) {
        val clean = paragraphs.map { it.trim() }.filter { it.isNotBlank() }
            .take(100).map { it.take(6000) }
        if (clean.isEmpty() || clean.sumOf { it.length } < 200) return
        try {
            val o = JSONObject().apply {
                put("id", item.id); put("link", item.link)
                put("source", item.sourceName); put("at", System.currentTimeMillis())
                put("paragraphs", JSONArray(clean))
            }
            val tmp = File(dir(context), keyFor(item) + ".tmp")
            tmp.writeText(o.toString(), Charsets.UTF_8)
            val dest = File(dir(context), keyFor(item) + ".json")
            if (!tmp.renameTo(dest)) { dest.writeText(o.toString(), Charsets.UTF_8); tmp.delete() }
        } catch (_: Exception) { }
    }

    /** Morning replace: delete old bodies except keepIds (new news +
     *  bookmarks). Library downloads/voice live elsewhere, never here. */
    fun deleteExcept(context: Context, keepIds: Set<String>): Int {
        val keepKeys = keepIds.map { id ->
            MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }.toSet()
        var deleted = 0
        dir(context).listFiles { f -> f.name.endsWith(".json") }?.forEach { f ->
            if (f.name.removeSuffix(".json") !in keepKeys && f.delete()) deleted++
        }
        return deleted
    }

    fun count(context: Context): Int =
        dir(context).listFiles { f -> f.name.endsWith(".json") }?.size ?: 0

    fun sizeBytes(context: Context): Long =
        dir(context).listFiles()?.sumOf { it.length() } ?: 0

    fun prune(context: Context, protectedIds: Set<String> = emptySet()) {
        val files = dir(context).listFiles { f -> f.name.endsWith(".json") }?.toList() ?: return
        val protectedKeys = protectedIds.map { id ->
            MessageDigest.getInstance("SHA-256").digest(id.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }.toSet()
        val entries = files.map { f ->
            OfflineLimits.CacheEntry(f.name.removeSuffix(".json"), f.length(),
                f.lastModified(), f.name.removeSuffix(".json") in protectedKeys)
        }
        for (key in OfflineLimits.evictionPlan(entries)) {
            File(dir(context), "$key.json").delete()
        }
        // stray temp files from an interrupted write
        dir(context).listFiles { f -> f.name.endsWith(".tmp") }?.forEach { it.delete() }
    }

    fun clear(context: Context) {
        dir(context).listFiles()?.forEach { it.delete() }
    }
}

/** Small key-data snapshots (fx/weather/gold/rashifal/NEPSE/sports). */
object KeyDataCache {
    private fun save(prefs: Prefs, key: String, json: String) {
        prefs.saveString("cache_$key", json)
        prefs.saveLong("cacheAt_$key", System.currentTimeMillis())
    }
    private fun load(prefs: Prefs, key: String): String? = prefs.getString("cache_$key")
    fun at(prefs: Prefs, key: String): Long = prefs.getLong("cacheAt_$key")

    fun saveFx(prefs: Prefs, fx: List<Repository.FxRate>) {
        if (fx.isEmpty()) return
        val arr = JSONArray()
        fx.forEach { r -> arr.put(JSONObject().apply {
            put("code", r.code); put("name", r.nameNp); put("buy", r.buy)
            put("sell", r.sell); put("unit", r.unit); put("date", r.date)
        }) }
        save(prefs, "fx", arr.toString())
    }
    fun loadFx(prefs: Prefs): List<Repository.FxRate> = try {
        val arr = JSONArray(load(prefs, "fx") ?: "[]")
        (0 until arr.length()).map { val o = arr.getJSONObject(it)
            Repository.FxRate(o.optString("code"), o.optString("name"),
                o.optDouble("buy"), o.optDouble("sell"), o.optInt("unit", 1), o.optString("date")) }
    } catch (_: Exception) { emptyList() }

    fun saveWeather(prefs: Prefs, w: Repository.Weather?) {
        if (w == null) return
        save(prefs, "weather", JSONObject().apply {
            put("temp", w.tempC); put("code", w.code) }.toString())
    }
    fun loadWeather(prefs: Prefs): Repository.Weather? = try {
        val o = JSONObject(load(prefs, "weather") ?: return null)
        Repository.Weather(o.optDouble("temp"), o.optInt("code"))
    } catch (_: Exception) { null }

    fun saveGold(prefs: Prefs, g: Repository.Gold?) {
        if (g == null) return
        save(prefs, "gold", JSONObject().apply {
            put("perTola", g.perTola); put("change", g.changePct)
            put("silver", g.silverPerTola) }.toString())
    }
    fun loadGold(prefs: Prefs): Repository.Gold? = try {
        val o = JSONObject(load(prefs, "gold") ?: return null)
        Repository.Gold(o.optDouble("perTola"), o.optDouble("change"), o.optDouble("silver"))
    } catch (_: Exception) { null }

    fun saveRashifal(prefs: Prefs, r: Repository.Rashifal?) {
        if (r == null) return
        save(prefs, "rashifal", JSONObject().apply {
            put("title", r.title); put("intro", r.intro); put("tithi", r.tithi)
            put("link", r.link); put("date", r.dateLabel)
            put("byRashi", JSONObject(r.byRashi))
        }.toString())
    }
    fun loadRashifal(prefs: Prefs): Repository.Rashifal? = try {
        val o = JSONObject(load(prefs, "rashifal") ?: return null)
        val map = mutableMapOf<String, String>()
        val by = o.optJSONObject("byRashi") ?: JSONObject()
        by.keys().forEach { k -> map[k] = by.optString(k) }
        if (map.isEmpty()) null else Repository.Rashifal(
            o.optString("title"), o.optString("intro"), o.optString("tithi"),
            map, o.optString("link"), o.optString("date"))
    } catch (_: Exception) { null }

    fun saveNepse(prefs: Prefs, m: ShareData.Market?) {
        if (m == null) return
        save(prefs, "nepse", JSONObject().apply {
            put("index", m.index); put("change", m.change); put("pct", m.changePct)
            put("high", m.high); put("low", m.low); put("prev", m.previousClose)
            put("turnover", m.turnover); put("shares", m.tradedShares)
            put("txns", m.transactions); put("scrips", m.scripsTraded)
            put("time", m.generatedTime)
            put("open", m.marketOpen ?: JSONObject.NULL)
        }.toString())
    }
    fun loadNepse(prefs: Prefs): ShareData.Market? = try {
        val o = JSONObject(load(prefs, "nepse") ?: return null)
        ShareData.Market(o.optDouble("index"), o.optDouble("change"), o.optDouble("pct"),
            o.optDouble("high"), o.optDouble("low"), o.optDouble("prev"),
            o.optDouble("turnover"), o.optDouble("shares"), o.optDouble("txns"),
            o.optDouble("scrips"), o.optString("time"),
            if (o.isNull("open")) null else o.optBoolean("open"))
    } catch (_: Exception) { null }

    fun saveSports(prefs: Prefs, feed: SportsData.SportsFeed) {
        fun matches(list: List<SportsData.Match>) = JSONArray().apply {
            list.forEach { m -> put(JSONObject().apply {
                put("id", m.id); put("home", m.home); put("away", m.away)
                put("hs", m.homeScore); put("as", m.awayScore); put("league", m.league)
                put("date", m.date); put("time", m.time); put("played", m.played)
                put("sport", m.sport); put("format", m.format); put("venue", m.venue)
                put("result", m.resultText); put("status", m.status.name)
                put("start", m.startEpochMs); put("title", m.title); put("link", m.link)
                put("series", m.seriesId); put("event", m.eventId); put("women", m.women)
            }) }
        }
        val news = JSONArray()
        feed.news.take(30).forEach { news.put(newsToJson(it)) }
        save(prefs, "sports", JSONObject().apply {
            put("upcoming", matches(feed.upcoming)); put("results", matches(feed.results))
            put("criUp", matches(feed.cricketUpcoming)); put("criRes", matches(feed.cricketResults))
            put("criLive", matches(feed.cricketLive))
            put("news", news)
        }.toString())
    }
    fun loadSports(prefs: Prefs): SportsData.SportsFeed? = try {
        val o = JSONObject(load(prefs, "sports") ?: return null)
        fun matches(key: String): List<SportsData.Match> {
            val arr = o.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { val m = arr.getJSONObject(it)
                SportsData.Match(m.optString("id"), m.optString("home"), m.optString("away"),
                    m.optString("hs"), m.optString("as"), m.optString("league"),
                    m.optString("date"), m.optString("time"), m.optBoolean("played"),
                    sport = m.optString("sport", "football"), format = m.optString("format"),
                    venue = m.optString("venue"), resultText = m.optString("result"),
                    status = try { SportsData.Status.valueOf(m.optString("status"))
                        } catch (_: Exception) {
                            if (m.optBoolean("played")) SportsData.Status.FINISHED
                            else SportsData.Status.UPCOMING },
                    startEpochMs = m.optLong("start"), title = m.optString("title"),
                    link = m.optString("link"), seriesId = m.optString("series"),
                    eventId = m.optString("event"), women = m.optBoolean("women")) }
        }
        val newsArr = o.optJSONArray("news") ?: JSONArray()
        SportsData.SportsFeed(matches("upcoming"), matches("results"),
            (0 until newsArr.length()).map { newsFromJson(newsArr.getJSONObject(it)) },
            cricketUpcoming = matches("criUp"), cricketResults = matches("criRes"),
            cricketLive = matches("criLive"))
    } catch (_: Exception) { null }

    fun clear(prefs: Prefs) {
        listOf("fx", "weather", "gold", "rashifal", "nepse", "sports").forEach {
            prefs.removeString("cache_$it"); prefs.saveLong("cacheAt_$it", 0)
        }
    }
}

data class SyncResult(
    val news: List<NewsItem>,
    val failedSources: List<String>,
    val bodiesReady: Int,
    val bodiesTotal: Int,
    val fetchedFresh: Boolean = false,
    val techNews: List<NewsItem> = emptyList(),
    val offlineCount: Int = 0,
)

/**
 * One sync used by manual refresh, app-open refresh, the 2-hour worker and
 * the Offline Pack, so every path caches the same things the same way.
 * Directories / constitution index / patro / tools data are bundled in the
 * app already and therefore offline without download; the pack refreshes
 * the dynamic data + full news bodies + images (images via UI callback).
 */
object SyncEngine {
    suspend fun syncAll(
        context: Context,
        prefs: Prefs,
        prefetchBodies: Boolean = true,
        replaceOldNews: Boolean = false,
        onNewsReady: ((List<NewsItem>) -> Unit)? = null,
        onProgress: ((done: Int, total: Int, label: String) -> Unit)? = null,
    ): SyncResult = coroutineScope {
        onProgress?.invoke(0, 1, "समाचार लोड हुँदैछ…")
        val result = Repository.fetchNews(prefs.enabledSources, prefs.allSources())
        val items = if (result.items.isNotEmpty()) result.items else prefs.cachedNews()
        if (result.items.isNotEmpty()) {
            // fetch FIRST succeeded — only now may old news be deleted
            // (morning WiFi replace). Bookmarks always kept.
            if (replaceOldNews) {
                ArticleBodyStore.deleteExcept(context,
                    result.items.map { it.id }.toSet() +
                        prefs.bookmarks().map { it.id }.toSet())
            }
            prefs.saveCachedNews(result.items)
            prefs.lastFetchAt = System.currentTimeMillis()
            onNewsReady?.invoke(result.items) // UI fresh now, bodies follow
        }
        // key data in parallel; each failure keeps the previous snapshot
        val fx = async { Repository.fetchFx() }
        val weather = async { Repository.fetchWeather() }
        val gold = async { Repository.fetchGold() }
        val rashifal = async { Repository.fetchRashifal() }
        val nepse = async { ShareData.fetchMarket() }
        val sports = async { SportsData.fetch() }
        val phone = async { PhoneData.phonesDaily(prefs) } // daily TTL inside
        val tech = async { TechData.fetch() } // v1.5.0 Nepal tech + gadgets
        KeyDataCache.saveFx(prefs, fx.await())
        KeyDataCache.saveWeather(prefs, weather.await())
        KeyDataCache.saveGold(prefs, gold.await())
        KeyDataCache.saveRashifal(prefs, rashifal.await())
        KeyDataCache.saveNepse(prefs, nepse.await())
        val feed = sports.await()
        // per-section merge: a failed section never wipes cached data
        val mergedFeed = SportsData.mergeFeed(KeyDataCache.loadSports(prefs), feed)
        if (mergedFeed != null) KeyDataCache.saveSports(prefs, mergedFeed)
        phone.await()
        val (techFresh, _) = tech.await()
        val techItems = if (techFresh.isNotEmpty()) {
            TechData.saveCache(prefs, techFresh); techFresh
        } else TechData.loadCache(prefs)

        var ready = 0
        // news prefetch set + latest tech/gadget items, same body store/caps
        val targets = if (prefetchBodies && prefs.offlineCache)
            (OfflineLimits.prefetchSet(items) + techItems.take(60))
                .distinctBy { it.id } else emptyList()
        if (targets.isNotEmpty()) {
            val done = java.util.concurrent.atomic.AtomicInteger(0)
            val semaphore = Semaphore(OfflineLimits.PREFETCH_CONCURRENCY)
            targets.map { item ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val ok = ensureBody(context, item)
                        val d = done.incrementAndGet()
                        onProgress?.invoke(d, targets.size,
                            "नयाँ पूरा समाचार सुरक्षित हुँदैछ (${npNum(d)}/${npNum(targets.size)})")
                        ok
                    }
                }
            }.awaitAll().count { it }.also { ready = it }
        }
        val offlineCount = withContext(Dispatchers.IO) {
            ArticleBodyStore.prune(context, prefs.bookmarks().map { it.id }.toSet())
            ArticleBodyStore.count(context)
        }
        SyncResult(items, result.failedSources, ready, targets.size,
            result.items.isNotEmpty(), techItems, offlineCount)
    }

    /**
     * Store the FULL body for one item; true only when a full-quality
     * body is readable offline. v1.7.0: a short stored description no
     * longer counts as done — it is re-extracted and replaced when the
     * live extraction is longer.
     */
    suspend fun ensureBody(context: Context, item: NewsItem): Boolean {
        val stored = ArticleBodyStore.read(context, item)
        if (ArticleExtract.isFullBody(stored, item.summary)) return true
        val feedParas = item.body.split(Regex("\\n{2,}"))
            .map { it.trim() }.filter { it.length > 2 }
        if (ArticleExtract.isFullBody(feedParas, item.summary) &&
            ArticleExtract.chars(feedParas) > ArticleExtract.chars(stored)) {
            ArticleBodyStore.write(context, item, feedParas)
            return true
        }
        if (item.link.isBlank()) return false
        val extracted = try { ArticleExtract.fetchParagraphs(item.link) }
            catch (_: Exception) { emptyList() }
        val best = listOf(stored, feedParas, extracted)
            .maxByOrNull { ArticleExtract.chars(it) } ?: emptyList()
        if (ArticleExtract.chars(best) > ArticleExtract.chars(stored)) {
            ArticleBodyStore.write(context, item, best)
        }
        return ArticleExtract.isFullBody(best, item.summary)
    }
}

object StorageInfo {
    data class Usage(val bodies: Long, val bodyCount: Int, val images: Long,
                     val library: Long, val total: Long)

    fun usage(context: Context): Usage {
        fun dirSize(f: File): Long =
            if (!f.exists()) 0 else f.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val bodies = ArticleBodyStore.sizeBytes(context)
        val images = dirSize(File(context.cacheDir, "images"))
        val library = dirSize(File(context.filesDir, "library"))
        return Usage(bodies, ArticleBodyStore.count(context), images, library,
            bodies + images + library)
    }

    fun clearNewsCache(context: Context, prefs: Prefs) {
        ArticleBodyStore.clear(context)
        File(context.cacheDir, "images").listFiles()?.forEach { it.delete() }
        KeyDataCache.clear(prefs)
        prefs.offlinePackAt = 0
    }
}

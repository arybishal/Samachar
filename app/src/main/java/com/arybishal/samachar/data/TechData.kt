package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * v1.5.0 Nepal tech bloggers/channels + Gadgets.
 *
 * Feeds verified live 2026-12-23 (HTTP 200 + current items, checked from
 * the build machine through the same Net rules the app uses):
 * - TechPana English  https://techpana.com/en/feed/        30 items, same-day
 *   (the Nepali /feed/ returns a page with no items, so English is used
 *   and labelled English in the UI — never presented as Nepali)
 * - ICT Frame नेपाली  https://np.ictframe.com/feed/        10 items, same-day
 * - ICT Frame         https://ictframe.com/feed/           10 items, same-day
 * - NepaliTelecom     https://www.nepalitelecom.com/feed   10 items, same-day
 * - Gadgets in Nepal  https://www.gadgetsinnepal.com.np/feed/ 20 items
 * - Techmandu         https://techmandu.com/feed/          11 items
 * - TechSansar        https://techsansar.com/feed/         10 items (older;
 *   its date is shown on every item like all sources)
 * GadgetByte Nepal and TechLekh have NO working RSS (404 / redirect to
 * home, checked 2026-12-23) — they are link-only cards, never scraped
 * into fake feed items. GadgetByte phone prices already ship in
 * मोबाइल मूल्य with source credit.
 *
 * Every item keeps its source name + Original link (reader), and full
 * bodies are prefetched into the same offline body store as news, so
 * tech/gadget articles read fully offline within the existing caps.
 */
object TechData {
    val SOURCES: List<NewsSource> = listOf(
        NewsSource("techpana", "TechPana (English)", "TechPana",
            "https://techpana.com/en/feed/", "https://techpana.com"),
        NewsSource("ictframe-np", "ICT Frame नेपाली", "ICT Frame Nepali",
            "https://np.ictframe.com/feed/", "https://np.ictframe.com"),
        NewsSource("ictframe", "ICT Frame", "ICT Frame",
            "https://ictframe.com/feed/", "https://ictframe.com"),
        NewsSource("nepalitelecom", "NepaliTelecom", "NepaliTelecom",
            "https://www.nepalitelecom.com/feed", "https://www.nepalitelecom.com"),
        NewsSource("gadgetsinnepal", "Gadgets in Nepal", "Gadgets in Nepal",
            "https://www.gadgetsinnepal.com.np/feed/", "https://www.gadgetsinnepal.com.np"),
        NewsSource("techmandu", "Techmandu", "Techmandu",
            "https://techmandu.com/feed/", "https://techmandu.com"),
        NewsSource("techsansar", "TechSansar", "TechSansar",
            "https://techsansar.com/feed/", "https://techsansar.com"),
    )

    /** Well-known Nepali tech outlets without a working feed: link only. */
    val LINK_ONLY: List<Pair<String, String>> = listOf(
        "GadgetByte Nepal" to "https://www.gadgetbytenepal.com",
        "TechLekh" to "https://techlekh.com",
    )

    const val CATEGORY = "ग्याजेट्स"
    const val PER_SOURCE = 20
    const val MAX_ITEMS = 120

    private val GADGET_KEYWORDS = listOf(
        "phone", "smartphone", "iphone", "samsung", "xiaomi", "redmi", "vivo",
        "oppo", "honor", "laptop", "tablet", "earbud", "buds", "watch",
        "camera", "gadget", "price in nepal", "launched", "launch", "review",
        "मोबाइल", "फोन", "ल्यापटप", "ग्याजेट", "मूल्य", "सार्वजनिक",
    )

    /** Gadgets = gadget-source items + gadget-looking tech items. Pure. */
    fun isGadget(item: NewsItem): Boolean {
        if (item.sourceId == "gadgetsinnepal") return true
        val hay = (item.title + " " + item.summary).lowercase()
        return GADGET_KEYWORDS.any { hay.contains(it) }
    }

    fun gadgetsOf(items: List<NewsItem>): List<NewsItem> =
        items.filter { isGadget(it) }.sortedByDescending { it.publishedAt }

    /** Force the tech category so reader/related/offline treat it uniformly. */
    fun asTech(item: NewsItem): NewsItem = item.copy(category = CATEGORY)

    suspend fun fetch(): Pair<List<NewsItem>, List<String>> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val results = SOURCES.map { src ->
                    async {
                        val xml = Net.get(src.feedUrl)
                        val items = if (xml.isNullOrBlank()) emptyList()
                        else try { Rss.parse(xml, src) } catch (_: Exception) { emptyList() }
                        src to items.take(PER_SOURCE).map { asTech(it) }
                    }
                }.awaitAll()
                val all = results.flatMap { it.second }
                    .distinctBy { it.id }
                    .sortedByDescending { it.publishedAt }
                    .take(MAX_ITEMS)
                val failed = results.filter { it.second.isEmpty() }.map { it.first.nameNp }
                all to failed
            }
        }

    // ---- offline cache (same JSON shape as news cache) ----
    fun saveCache(prefs: Prefs, items: List<NewsItem>) {
        if (items.isEmpty()) return
        val arr = JSONArray()
        items.take(MAX_ITEMS).forEach { arr.put(newsToJson(it)) }
        prefs.saveString("cachedTechNews", arr.toString())
        prefs.saveLong("cachedTechAt", System.currentTimeMillis())
    }

    fun loadCache(prefs: Prefs): List<NewsItem> = try {
        val arr = JSONArray(prefs.getString("cachedTechNews") ?: "[]")
        (0 until arr.length()).map { newsFromJson(arr.getJSONObject(it)) }
    } catch (_: Exception) { emptyList() }

    fun cacheAt(prefs: Prefs): Long = prefs.getLong("cachedTechAt")
}

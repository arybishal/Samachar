package com.arybishal.samachar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

/**
 * कथा / लेख / किताब / धर्म library (v1.4.0).
 *
 * Copyright rule (strict): only public-domain underlying works or openly
 * licensed (CC BY-SA) texts, with source + licence credited on every item
 * and in the reader. No pirated/copyrighted novels, no modern translations
 * of unknown rights. Verified live 2026-12-22:
 * - Nepali Wikibooks (ne.wikibooks.org, CC BY-SA): भानुभक्तको रामायण,
 *   मुनामदन, श्रीमद्भगवद्गीता chapters, दुर्गा सप्तसती, रविकृत रामायण,
 *   महाभारत, चाणक्यनीति, गीताध्यानम्, बालपुस्तक:हात्ती र खरायो.
 * - Nepali Wikipedia (ne.wikipedia.org, CC BY-SA): long articles.
 * Honest limit: no verified open Nepali full text of शिव पुराण / भागवत
 * पुराण was found, so they are NOT included as books; the पुराण overview
 * article is included and the UI says so plainly.
 */
object LibraryData {
    const val CAT_KATHA = "कथा"
    const val CAT_LEKH = "लेख"
    const val CAT_KITAB = "किताब"
    const val CAT_DHARMA = "धर्म"
    val CATEGORIES = listOf(CAT_KATHA, CAT_LEKH, CAT_KITAB, CAT_DHARMA)

    private const val WIKIBOOKS = "ne.wikibooks.org"
    private const val WIKIPEDIA = "ne.wikipedia.org"
    private const val CC = "CC BY-SA (विकिमीडिया खुला इजाजत)"
    private const val MAX_CHAPTERS = 80
    private const val MAX_CHAPTER_CHARS = 300_000

    data class ChapterRef(val title: String, val pageTitle: String)

    data class Item(
        val id: String,
        val title: String,
        val author: String,
        val category: String,
        val subCategory: String,
        val description: String,
        val host: String,
        val mainPage: String,
        val sourceName: String,
        val licence: String,
        val chapters: List<ChapterRef> = emptyList(),
        val discoverChapters: Boolean = false,
        val chapterHint: String = "",
    ) {
        val sourceUrl: String get() = "https://$host/wiki/" +
            URLEncoder.encode(mainPage.replace(' ', '_'), "UTF-8")
    }

    data class DownloadedChapter(val title: String, val pageTitle: String,
                                 val paragraphs: List<String>)
    data class Downloaded(val itemId: String, val at: Long,
                          val chapters: List<DownloadedChapter>, val bytes: Long)

    private fun wb(id: String, title: String, author: String, cat: String, sub: String,
                   desc: String, page: String = title, licence: String = CC,
                   chapters: List<ChapterRef> = emptyList(),
                   discover: Boolean = false, hint: String = "") = Item(
        id, title, author, cat, sub, desc, WIKIBOOKS, page,
        "नेपाली विकिपुस्तक", licence, chapters, discover, hint)

    private fun wp(id: String, title: String, cat: String, sub: String, desc: String) = Item(
        id, title, "नेपाली विकिपिडिया समुदाय", cat, sub, desc, WIKIPEDIA, title,
        "नेपाली विकिपिडिया", CC)

    val CATALOGUE: List<Item> = listOf(
        // ---------- कथा ----------
        wb("hathi-kharayo", "हात्ती र खरायो", "नेपाली विकिपुस्तक (बालपुस्तक)", CAT_KATHA,
            "बालकथा", "बालबालिकाका लागि छोटो नेपाली कथा।",
            page = "बालपुस्तक:हात्ती र खरायो"),
        wp("lokkatha", "लोककथा", CAT_KATHA, "लोक साहित्य",
            "नेपाली लोककथाको परिचय र परम्परा।"),
        wp("nepali-lokkatha", "नेपाली लोककथा", CAT_KATHA, "लोक साहित्य",
            "नेपालका लोककथाहरूको बारेमा लामो लेख।"),
        wp("gaunkhane-katha", "गाउँखाने कथा", CAT_KATHA, "लोक साहित्य",
            "गाउँखाने कथाको परम्परा र उदाहरणहरू।"),
        wp("golsimal", "गोलसिमल", CAT_KATHA, "लोककथा",
            "प्रसिद्ध नेपाली लोककथा गोलसिमलको बारेमा।"),
        // ---------- लेख ----------
        wp("nepal-lekh", "नेपाल", CAT_LEKH, "नेपाल परिचय",
            "नेपालको इतिहास, भूगोल, संस्कृति र समाजको विस्तृत लेख।"),
        wp("deusi-bhailo", "देउसी भैली", CAT_LEKH, "संस्कृति",
            "तिहारको देउसी-भैली परम्पराको बारेमा।"),
        wp("bharatiya-dharma", "भारतीय धर्महरू", CAT_LEKH, "धर्म/दर्शन",
            "दक्षिण एसियामा उत्पत्ति भएका धर्महरूको परिचय।"),
        wp("dharma-lekh", "धर्म", CAT_LEKH, "धर्म/दर्शन",
            "धर्मको अर्थ, इतिहास र विभिन्न परम्परामा यसको स्थान।"),
        // ---------- किताब / उपन्यास ----------
        wb("munamadan", "मुनामदन", "लक्ष्मीप्रसाद देवकोटा", CAT_KITAB, "खण्डकाव्य",
            "देवकोटाको प्रसिद्ध खण्डकाव्य — मुनामदनको कथा।",
            licence = "मूल कृति नेपालमा सार्वजनिक क्षेत्र (लेखकको मृत्यु १९५९, जीवन+५०); विकिपुस्तक पाठ $CC"),
        wb("bhanubhakta-ramayan", "भानुभक्तको रामायण", "भानुभक्त आचार्य", CAT_KITAB,
            "महाकाव्य", "आदिकवि भानुभक्तको नेपाली रामायण — सातै काण्ड।",
            licence = "मूल कृति सार्वजनिक क्षेत्र (१८१४–१८६८); विकिपुस्तक पाठ $CC",
            chapters = listOf("बालकाण्ड", "अयोध्याकाण्ड", "अरण्यकाण्ड", "किष्किन्धाकाण्ड",
                "सुन्दरकाण्ड", "युद्धकाण्ड", "उत्तरकाण्ड").map {
                ChapterRef(it, "भानुभक्तको रामायण/$it") },
            discover = true, hint = "काण्ड"),
        wb("chanakya", "चाणक्यनीति", "चाणक्य (परम्परागत)", CAT_KITAB, "नीति",
            "चाणक्यनीतिका श्लोक र नेपाली अर्थ, अध्याय अनुसार।",
            licence = "प्राचीन मूल पाठ सार्वजनिक क्षेत्र; विकिपुस्तक पाठ $CC",
            discover = true, hint = "अध्याय"),
        // ---------- धर्म ----------
        wb("gita", "श्रीमद्भगवद्गीता", "वेदव्यास (परम्परागत)", CAT_DHARMA, "गीता",
            "गीताका अध्यायहरू — मूल श्लोक, पदच्छेद र नेपाली अर्थसहित (विकिपुस्तकमा उपलब्ध अध्यायहरू)।",
            licence = "प्राचीन मूल ग्रन्थ सार्वजनिक क्षेत्र; नेपाली पाठ/अर्थ $CC",
            chapters = listOf(
                ChapterRef("पृष्ठभूमि", "श्रीमद्भगवद्गीता पृष्ठभूमि"),
                ChapterRef("गीताध्यानम्", "गीताध्यानम्"),
            ), discover = true, hint = "अध्याय"),
        wb("ramayan-bhanu-dharma", "भानुभक्तको रामायण", "भानुभक्त आचार्य", CAT_DHARMA,
            "रामायण", "भानुभक्तको नेपाली रामायण — सातै काण्ड, पाठका लागि।",
            licence = "मूल कृति सार्वजनिक क्षेत्र (१८१४–१८६८); विकिपुस्तक पाठ $CC",
            chapters = listOf("बालकाण्ड", "अयोध्याकाण्ड", "अरण्यकाण्ड", "किष्किन्धाकाण्ड",
                "सुन्दरकाण्ड", "युद्धकाण्ड", "उत्तरकाण्ड").map {
                ChapterRef(it, "भानुभक्तको रामायण/$it") },
            discover = true, hint = "काण्ड"),
        wb("ravi-ramayan", "रविकृत रामायण", "रवि (परम्परागत पाठ)", CAT_DHARMA, "रामायण",
            "विकिपुस्तकमा उपलब्ध रविकृत रामायणको पाठ।",
            licence = "विकिपुस्तक पाठ $CC"),
        wb("mahabharat", "महाभारत", "वेदव्यास (परम्परागत)", CAT_DHARMA, "महाभारत",
            "विकिपुस्तकमा उपलब्ध महाभारत पाठ (खण्ड अनुसार)। भाषा/अनुवादको गुणस्तर खण्डअनुसार फरक हुन सक्छ।",
            licence = "प्राचीन मूल ग्रन्थ सार्वजनिक क्षेत्र; विकिपुस्तक पाठ $CC",
            discover = true, hint = "खण्ड"),
        wb("durga-saptashati", "दुर्गा सप्तसती", "मार्कण्डेय पुराण (परम्परागत)", CAT_DHARMA,
            "पाठ/स्तोत्र", "देवी चण्डीको कथा, पाठ विधि र मन्त्रहरू (विकिपुस्तक पाठ)।",
            licence = "प्राचीन मूल पाठ सार्वजनिक क्षेत्र; विकिपुस्तक पाठ $CC"),
        wb("gita-dhyanam", "गीताध्यानम्", "परम्परागत स्तोत्र", CAT_DHARMA, "पाठ/स्तोत्र",
            "गीता पाठअघि गरिने ध्यान स्तोत्र, नेपाली अर्थसहित।",
            licence = "प्राचीन मूल स्तोत्र सार्वजनिक क्षेत्र; विकिपुस्तक पाठ $CC"),
        wp("puran-parichaya", "पुराण", CAT_DHARMA, "पुराण परिचय",
            "अठार महापुराणको परिचय — शिव पुराण, भागवत पुराण लगायत सबैको सार। " +
                "पूर्ण नेपाली खुला अनुवाद verified नभेटिएकाले पूर्ण ग्रन्थ राखिएको छैन।"),
        wp("dharma-dharma", "धर्म", CAT_DHARMA, "धर्म परिचय",
            "धर्मको अर्थ र हिन्दू, बौद्ध, जैन, सिख परम्परामा यसको स्थान।"),
    )

    fun byCategory(cat: String?): List<Item> =
        if (cat.isNullOrBlank() || cat == "सबै") CATALOGUE
        else CATALOGUE.filter { it.category == cat }

    fun item(id: String): Item? = CATALOGUE.firstOrNull { it.id == id }

    // ---------- daily shloka (ancient verses, own Nepali summary) ----------
    data class Shloka(val verse: String, val meaning: String, val ref: String)
    val SHLOKAS = listOf(
        Shloka("कर्मण्येवाधिकारस्ते मा फलेषु कदाचन ।\nमा कर्मफलहेतुर्भूर्मा ते सङ्गोऽस्त्वकर्मणि ॥",
            "कर्म गर्नु तिम्रो अधिकार हो, फलमा होइन। फलको आसक्तिले कर्म नगर, अकर्ममा पनि आसक्त नहोऊ।",
            "श्रीमद्भगवद्गीता २.४७"),
        Shloka("योगः कर्मसु कौशलम् ।",
            "कर्ममा कुशलता नै योग हो।", "श्रीमद्भगवद्गीता २.५०"),
        Shloka("मन एव मनुष्याणां कारणं बन्धमोक्षयोः ।",
            "मन नै मानिसको बन्धन र मोक्ष दुवैको कारण हो।", "अमृतबिन्दु उपनिषद् (परम्परागत)"),
        Shloka("सत्यमेव जयते नानृतम् ।",
            "सत्यको नै जय हुन्छ, असत्यको हुँदैन।", "मुण्डक उपनिषद् ३.१.६"),
        Shloka("वसुधैव कुटुम्बकम् ।",
            "सारा पृथ्वी नै एउटा परिवार हो।", "महा उपनिषद् (परम्परागत)"),
        Shloka("अहिंसा परमो धर्मः ।",
            "अहिंसा सबैभन्दा ठूलो धर्म हो।", "महाभारत (परम्परागत उक्ति)"),
        Shloka("विद्या ददाति विनयं विनयाद्याति पात्रताम् ।",
            "विद्याले विनय दिन्छ, विनयबाट योग्यता आउँछ।", "हितोपदेश (परम्परागत)"),
    )

    fun shlokaForDay(epochDay: Long = java.time.LocalDate.now().toEpochDay()): Shloka =
        SHLOKAS[(epochDay % SHLOKAS.size).toInt().let { if (it < 0) it + SHLOKAS.size else it }]

    // ---------- fetching (MediaWiki API, https + SSRF rules via Net) ----------
    private fun apiUrl(host: String, params: Map<String, String>): String {
        val q = params.entries.joinToString("&") {
            it.key + "=" + URLEncoder.encode(it.value, "UTF-8")
        }
        return "https://$host/w/api.php?$q"
    }

    /** Chapter list: explicit catalogue chapters + discovered internal links. */
    suspend fun chapterRefs(item: Item): List<ChapterRef> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, ChapterRef>()
        item.chapters.forEach { out[it.pageTitle] = it }
        if (item.discoverChapters) {
            val raw = Net.get(apiUrl(item.host, mapOf(
                "action" to "parse", "page" to item.mainPage, "prop" to "links",
                "format" to "json", "formatversion" to "2", "redirects" to "1")), 20000)
            if (!raw.isNullOrBlank()) {
                try {
                    val links = JSONObject(raw).optJSONObject("parse")
                        ?.optJSONArray("links") ?: JSONArray()
                    for (i in 0 until links.length()) {
                        val o = links.optJSONObject(i) ?: continue
                        if (o.optInt("ns", 0) != 0) continue
                        val title = o.optString("title")
                        if (title.isBlank() || title == item.mainPage) continue
                        val relevant = title.startsWith(item.mainPage) ||
                            (item.chapterHint.isNotBlank() && title.contains(item.chapterHint) &&
                                (title.contains(item.title.substringBefore(' ')) ||
                                    title.contains("श्रीमद्भगवद्गीता") ||
                                    title.contains("चाणक्यनीति") ||
                                    title.contains("महाभारत")))
                        if (relevant && !out.containsKey(title)) {
                            out[title] = ChapterRef(
                                title.removePrefix(item.mainPage).trim('/', ' ')
                                    .ifBlank { title }, title)
                        }
                        if (out.size >= MAX_CHAPTERS) break
                    }
                } catch (_: Exception) { }
            }
        }
        if (out.isEmpty()) out[item.mainPage] = ChapterRef(item.title, item.mainPage)
        out.values.take(MAX_CHAPTERS)
    }

    /** Plain-text paragraphs of one wiki page; empty on failure/missing. */
    suspend fun fetchChapter(item: Item, pageTitle: String): List<String> =
        withContext(Dispatchers.IO) {
            val raw = Net.get(apiUrl(item.host, mapOf(
                "action" to "query", "prop" to "extracts", "explaintext" to "1",
                "exsectionformat" to "plain", "titles" to pageTitle,
                "format" to "json", "formatversion" to "2", "redirects" to "1")), 30000)
                ?: return@withContext emptyList()
            try {
                val pages = JSONObject(raw).optJSONObject("query")
                    ?.optJSONArray("pages") ?: return@withContext emptyList()
                if (pages.length() == 0) return@withContext emptyList()
                val page = pages.getJSONObject(0)
                if (page.has("missing")) return@withContext emptyList()
                cleanExtract(page.optString("extract"))
            } catch (_: Exception) { emptyList() }
        }

    /** Pure extract cleaner (unit-tested). */
    fun cleanExtract(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val lines = text.take(MAX_CHAPTER_CHARS).lines().map { it.trim() }
        val paras = mutableListOf<String>()
        val buf = StringBuilder()
        fun flush() {
            val t = buf.toString().replace(Regex("\\s+"), " ").trim()
            if (t.length >= 2) paras.add(t)
            buf.clear()
        }
        for (line in lines) {
            when {
                line.isBlank() -> flush()
                line.startsWith("==") -> { flush(); paras.add(line.trim('=', ' ')) }
                else -> { if (buf.isNotEmpty()) buf.append(' '); buf.append(line) }
            }
            if (paras.size >= 600) break
        }
        flush()
        return paras.filter { it.isNotBlank() }
    }

    // ---------- downloads (app-private files, user-chosen) ----------
    private fun dir(context: Context): File =
        File(context.filesDir, "library").apply { mkdirs() }
    private fun file(context: Context, id: String): File =
        File(dir(context), id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    fun downloaded(context: Context, id: String): Downloaded? {
        val f = file(context, id)
        if (!f.exists()) return null
        return try {
            val o = JSONObject(f.readText(Charsets.UTF_8))
            val arr = o.optJSONArray("chapters") ?: JSONArray()
            val chapters = (0 until arr.length()).map { i ->
                val c = arr.getJSONObject(i)
                val paras = c.optJSONArray("paragraphs") ?: JSONArray()
                DownloadedChapter(c.optString("title"), c.optString("page"),
                    (0 until paras.length()).map { paras.optString(it) })
            }.filter { it.paragraphs.isNotEmpty() }
            if (chapters.isEmpty()) null
            else Downloaded(id, o.optLong("at"), chapters, f.length())
        } catch (_: Exception) { null }
    }

    fun downloadSize(context: Context, id: String): Long =
        file(context, id).takeIf { it.exists() }?.length() ?: 0

    fun totalDownloadBytes(context: Context): Long =
        dir(context).listFiles()?.sumOf { it.length() } ?: 0

    fun deleteDownload(context: Context, id: String) { file(context, id).delete() }

    /**
     * Download every chapter for offline reading with progress.
     * Partial success is saved and reported honestly (downloaded/total).
     */
    suspend fun download(
        context: Context, item: Item,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Pair<Int, Int> {
        val refs = chapterRefs(item)
        val chapters = mutableListOf<DownloadedChapter>()
        refs.forEachIndexed { i, ref ->
            val paras = fetchChapter(item, ref.pageTitle)
            if (paras.isNotEmpty()) chapters.add(
                DownloadedChapter(ref.title, ref.pageTitle, paras))
            onProgress(i + 1, refs.size)
        }
        if (chapters.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                val o = JSONObject().apply {
                    put("id", item.id); put("at", System.currentTimeMillis())
                    put("chapters", JSONArray().apply {
                        chapters.forEach { c -> put(JSONObject().apply {
                            put("title", c.title); put("page", c.pageTitle)
                            put("paragraphs", JSONArray(c.paragraphs))
                        }) }
                    })
                }
                val tmp = File(dir(context), item.id + ".tmp")
                tmp.writeText(o.toString(), Charsets.UTF_8)
                val dest = file(context, item.id)
                if (!tmp.renameTo(dest)) { dest.writeText(o.toString(), Charsets.UTF_8); tmp.delete() }
            }
        }
        return chapters.size to refs.size
    }

    // ---------- reading position + bookmarks (local only) ----------
    data class ReadingPos(val chapter: Int, val itemIndex: Int, val bookmarked: Boolean)

    fun readingPos(prefs: Prefs, id: String): ReadingPos {
        val raw = prefs.getString("libpos_$id") ?: return ReadingPos(0, 0, false)
        val parts = raw.split("|")
        return ReadingPos(parts.getOrNull(0)?.toIntOrNull() ?: 0,
            parts.getOrNull(1)?.toIntOrNull() ?: 0,
            parts.getOrNull(2) == "1")
    }

    fun saveReadingPos(prefs: Prefs, id: String, pos: ReadingPos) {
        prefs.saveString("libpos_$id",
            "${pos.chapter}|${pos.itemIndex}|${if (pos.bookmarked) 1 else 0}")
    }
}

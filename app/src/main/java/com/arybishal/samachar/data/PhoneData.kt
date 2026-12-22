package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Nepal mobile phone prices (v1.3.0).
 *
 * Source verified live 2026-12-22: GadgetByte Nepal's public price-list
 * page — one server-rendered page with a brand section + table per brand
 * ("Model | Best Buying Price", variant in the model cell, e.g.
 * "Galaxy A07 (4+64GB) | Rs. 25,499"). robots.txt disallows only
 * admin/login/search/pagination/filter params, not this page.
 * GadgetByte is an unofficial aggregator (it republishes authorised-
 * distributor MRP/Best Buying Prices), so the UI labels it as such and
 * links back. Fetched at most once per 24h per device (cache below),
 * never hammered. Every price shown is parsed from the page — nothing
 * is invented; on parse/network failure the stale cache (with its date)
 * or an honest empty state is shown.
 */
data class Phone(
    val model: String,
    val brand: String,
    val priceNpr: Long,
    /** Short spec line derived from the variant, e.g. "4GB RAM • 64GB storage". */
    val specs: String,
    val imageUrl: String?,
    val sourceUrl: String,
)

object PhoneData {
    const val SOURCE_NAME = "GadgetByte Nepal"
    const val SOURCE_URL = "https://www.gadgetbytenepal.com/category/mobile-price-in-nepal/"
    const val SOURCE_NOTE =
        "मूल्य स्रोत: GadgetByte Nepal (gadgetbytenepal.com) — यो आधिकारिक होइन, " +
            "अधिकृत वितरकको MRP/Best Buying Price सङ्कलन गर्ने स्वतन्त्र साइट हो। " +
            "पसलमा मूल्य फरक हुन सक्छ, किन्नुअघि पसलमै पुष्टि गर्नुहोस्।"

    private const val CACHE_KEY = "phoneCache"
    private const val CACHE_AT_KEY = "phoneCacheAt"
    const val CACHE_TTL_MS = 24L * 60 * 60 * 1000

    /** One fetch of the public price page; empty list on any failure. */
    suspend fun fetchPhones(): List<Phone> = withContext(Dispatchers.IO) {
        val html = Net.get(SOURCE_URL) ?: return@withContext emptyList()
        val phones = try { parse(html) } catch (_: Exception) { emptyList() }
        // A real page parses to 100+ rows; a tiny result means the layout
        // changed / a block page came back — treat as failure so the
        // caller keeps the stale cache instead of replacing it.
        if (phones.size < 20) emptyList() else phones
    }

    /**
     * Daily auto-update: cache younger than 24h is returned as-is;
     * otherwise refetch, save on success, and fall back to the stale
     * cache on failure. [force] is the manual refresh button.
     * Returns phones to their fetch timestamp (0 = never fetched).
     */
    suspend fun phonesDaily(prefs: Prefs, force: Boolean = false): Pair<List<Phone>, Long> {
        val (cached, at) = loadCache(prefs)
        val fresh = cached.isNotEmpty() && at > 0 &&
            System.currentTimeMillis() - at < CACHE_TTL_MS
        if (fresh && !force) return cached to at
        val fetched = fetchPhones()
        if (fetched.isEmpty()) return cached to at
        val now = System.currentTimeMillis()
        saveCache(prefs, fetched, now)
        return fetched to now
    }

    // ---------- cache (hand-rolled JSON: pure + unit-testable) ----------

    fun saveCache(prefs: Prefs, phones: List<Phone>, at: Long = System.currentTimeMillis()) {
        prefs.saveString(CACHE_KEY, encodeJson(phones))
        prefs.saveString(CACHE_AT_KEY, at.toString())
    }

    fun loadCache(prefs: Prefs): Pair<List<Phone>, Long> {
        val raw = prefs.getString(CACHE_KEY) ?: return emptyList<Phone>() to 0L
        val at = prefs.getString(CACHE_AT_KEY)?.toLongOrNull() ?: 0L
        return decodeJson(raw) to at
    }

    fun encodeJson(phones: List<Phone>): String = buildString {
        append('[')
        phones.forEachIndexed { i, p ->
            if (i > 0) append(',')
            append("{\"model\":").append(jsonStr(p.model))
            append(",\"brand\":").append(jsonStr(p.brand))
            append(",\"price\":").append(p.priceNpr)
            append(",\"specs\":").append(jsonStr(p.specs))
            append(",\"image\":").append(p.imageUrl?.let { jsonStr(it) } ?: "null")
            append(",\"url\":").append(jsonStr(p.sourceUrl))
            append('}')
        }
        append(']')
    }

    fun decodeJson(raw: String): List<Phone> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<Phone>()
        // Objects are flat (our own format); split on top-level braces.
        var depth = 0; var start = -1; var inStr = false; var esc = false
        for (i in raw.indices) {
            val c = raw[i]
            when {
                esc -> esc = false
                c == '\\' && inStr -> esc = true
                c == '"' -> inStr = !inStr
                inStr -> Unit
                c == '{' -> { if (depth == 0) start = i; depth++ }
                c == '}' -> {
                    depth--
                    if (depth == 0 && start >= 0) {
                        parseJsonObject(raw.substring(start, i + 1))?.let { out.add(it) }
                        start = -1
                    }
                }
            }
        }
        return out
    }

    private fun parseJsonObject(obj: String): Phone? {
        fun str(key: String): String? {
            val m = Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(obj) ?: return null
            return unescapeJson(m.groupValues[1])
        }
        val model = str("model")?.takeIf { it.isNotBlank() } ?: return null
        val price = Regex("\"price\"\\s*:\\s*(\\d+)").find(obj)
            ?.groupValues?.get(1)?.toLongOrNull() ?: return null
        return Phone(
            model = model,
            brand = str("brand") ?: "",
            priceNpr = price,
            specs = str("specs") ?: "",
            imageUrl = str("image"),
            sourceUrl = str("url") ?: SOURCE_URL,
        )
    }

    private fun jsonStr(s: String): String = buildString {
        append('"')
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\")
            '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
        }
        append('"')
    }

    private fun unescapeJson(s: String): String {
        if (!s.contains('\\')) return s
        val sb = StringBuilder(); var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        val hex = s.substring(i + 2, minOf(i + 6, s.length))
                        hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                        i += 2 + hex.length
                    }
                    else -> { sb.append(n); i += 2 }
                }
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }

    // ---------- pure helpers ----------

    fun brands(phones: List<Phone>): List<String> =
        phones.map { it.brand }.filter { it.isNotBlank() }
            .distinct().sortedBy { it.lowercase() }

    /**
     * Filter by free-text [query] (model/brand/specs), exact [brand]
     * (null/blank/"सबै" = all) and inclusive price bounds (null = open).
     */
    fun filter(
        phones: List<Phone>,
        query: String = "",
        brand: String? = null,
        minPrice: Long? = null,
        maxPrice: Long? = null,
    ): List<Phone> {
        val q = query.trim().lowercase()
        return phones.filter { p ->
            (brand.isNullOrBlank() || brand == "सबै" || p.brand.equals(brand, true)) &&
                (minPrice == null || p.priceNpr >= minPrice) &&
                (maxPrice == null || p.priceNpr <= maxPrice) &&
                (q.isEmpty() || p.model.lowercase().contains(q) ||
                    p.brand.lowercase().contains(q) || p.specs.lowercase().contains(q))
        }
    }

    // ---------- parser (pure, unit-testable) ----------

    private val KNOWN_BRANDS = setOf(
        "samsung", "apple", "apple iphone", "xiaomi", "redmi", "poco", "honor",
        "oppo", "vivo", "realme", "oneplus", "nothing", "infinix", "tecno",
        "zte", "nubia", "motorola", "nokia", "itel", "blackview", "ai+",
    )

    private fun normalizeBrand(raw: String): String = when (raw.trim().lowercase()) {
        "apple iphone", "iphone" -> "Apple"
        "poco" -> "POCO"
        "oppo" -> "OPPO"
        "zte" -> "ZTE"
        "vivo" -> "Vivo"
        "ai+" -> "Ai+"
        else -> raw.trim().replaceFirstChar { it.uppercase() }
    }

    /** Model-prefix overrides (e.g. the Tecno table follows ZTE's). */
    private fun brandFor(model: String, sectionBrand: String): String {
        val m = model.lowercase()
        return when {
            m.startsWith("spark") || m.startsWith("pova") || m.startsWith("camon") -> "Tecno"
            m.startsWith("iphone") -> "Apple"
            m.startsWith("galaxy") -> "Samsung"
            sectionBrand.isNotBlank() -> sectionBrand
            else -> normalizeBrand(model.substringBefore(' '))
        }
    }

    private fun stripTags(html: String): String =
        Rss.decodeEntities(html.replace(Regex("<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ").trim()

    /**
     * Parse the GadgetByte price page. Only the per-brand tables are
     * read: everything from the "Mobile Price in Nepal Overview"
     * heading on is cut, because that section repeats the same phones
     * in budget-segment tables (with occasional conflicting figures).
     * Struck-through old prices (<del>/<s>) are dropped before the
     * current price is read.
     */
    fun parse(html: String): List<Phone> {
        if (html.isBlank()) return emptyList()
        val cut = html.indexOf("Mobile Price in Nepal Overview", ignoreCase = true)
        val page = if (cut > 0) html.substring(0, cut) else html

        val token = Regex(
            "(?is)<h2\\b[^>]*>(.*?)</h2>|<tr\\b[^>]*>(.*?)</tr>")
        val cellRe = Regex("(?is)<t[dh]\\b[^>]*>(.*?)</t[dh]>")
        val hrefRe = Regex("(?is)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']+)[\"']")
        val struckRe = Regex("(?is)<(del|s|strike)\\b[^>]*>.*?</\\1>")
        val priceRe = Regex("\\d{1,3}(?:,\\d{2,3})+|\\d{4,}")
        // (4+64GB) (12GB + 256GB) (6/128GB) (128GB) (16+1TB)
        val variantRe = Regex(
            "\\(\\s*(\\d+)\\s*(?:GB)?\\s*[+/\\-]\\s*(\\d+)\\s*(GB|TB)\\s*\\)" +
                "|\\(\\s*(\\d+)\\s*(GB|TB)\\s*\\)", RegexOption.IGNORE_CASE)

        var sectionBrand = ""
        val out = mutableListOf<Phone>()
        for (m in token.findAll(page)) {
            val heading = m.groupValues[1]
            if (heading.isNotEmpty()) {
                val text = stripTags(heading)
                if (text.lowercase() in KNOWN_BRANDS) sectionBrand = normalizeBrand(text)
                continue
            }
            val cells = cellRe.findAll(m.groupValues[2]).map { it.groupValues[1] }.toList()
            if (cells.size < 2) continue
            val modelCell = cells[0]
            val priceCell = cells[1]
            val modelText = stripTags(modelCell)
                .replace(Regex("(?i)\\(\\s*new\\s*\\)"), " ")
                .replace(Regex("\\s+"), " ").trim()
            if (modelText.isBlank() || modelText.equals("Model", true)) continue

            val priceText = stripTags(priceCell.replace(struckRe, " "))
            val price = priceRe.findAll(priceText)
                .mapNotNull { it.value.replace(",", "").toLongOrNull() }
                .lastOrNull() ?: continue
            if (price !in 3_000..2_000_000) continue

            val variant = variantRe.find(modelText)
            val specs: String
            val model: String
            if (variant != null) {
                val g = variant.groupValues
                specs = if (g[1].isNotEmpty())
                    "${g[1]}GB RAM • ${g[2]}${g[3].uppercase()} storage"
                else "${g[4]}${g[5].uppercase()} storage"
                model = (modelText.removeRange(variant.range))
                    .replace(Regex("\\s+"), " ").trim().trim('+', '-', ' ')
            } else {
                specs = ""
                model = modelText
            }
            if (model.isBlank()) continue

            val href = hrefRe.find(modelCell)?.groupValues?.get(1)?.trim()
            val sourceUrl = when {
                href.isNullOrBlank() -> SOURCE_URL
                href.startsWith("https://") -> href
                href.startsWith("http://") -> "https://" + href.removePrefix("http://")
                href.startsWith("/") -> "https://www.gadgetbytenepal.com$href"
                else -> SOURCE_URL
            }
            out.add(Phone(model, brandFor(model, sectionBrand), price, specs, null, sourceUrl))
        }
        return out.distinctBy { Triple(it.model.lowercase(), it.specs, it.priceNpr) }
    }
}

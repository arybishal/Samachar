package com.arybishal.samachar.data

data class NewsSource(val id: String, val nameNp: String, val nameEn: String, val feedUrl: String, val homeUrl: String)

/** Feeds verified live 2026-12-21 (HTTP 200 + current items). Only verified feeds ship. */
val SOURCES = listOf(
    NewsSource("onlinekhabar", "अनलाइनखबर", "OnlineKhabar", "https://www.onlinekhabar.com/feed", "https://www.onlinekhabar.com"),
    NewsSource("setopati", "सेतोपाटी", "Setopati", "https://www.setopati.com/feed", "https://www.setopati.com"),
    NewsSource("ratopati", "रातोपाटी", "Ratopati", "https://www.ratopati.com/feed", "https://www.ratopati.com"),
    NewsSource("annapurna", "अन्नपूर्ण पोस्ट", "Annapurna Post", "https://annapurnapost.com/rss", "https://annapurnapost.com"),
    NewsSource("khabarhub", "खबरहब", "Khabarhub", "https://www.khabarhub.com/feed", "https://www.khabarhub.com"),
    NewsSource("bbcnepali", "BBC नेपाली", "BBC Nepali", "https://feeds.bbci.co.uk/nepali/rss.xml", "https://www.bbc.com/nepali"),
    NewsSource("deshsanchar", "देशसञ्चार", "DeshSanchar", "https://deshsanchar.com/feed", "https://deshsanchar.com"),
    NewsSource("nepalkhabar", "नेपालखबर", "NepalKhabar", "https://nepalkhabar.com/feed", "https://nepalkhabar.com"),
)

data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val body: String,          // full text if feed provides it, else ""
    val imageUrl: String?,
    val link: String,
    val sourceId: String,
    val sourceName: String,
    val category: String,      // one of CATEGORIES (excluding मुख्य)
    val publishedAt: Long,     // epoch millis, 0 if unknown
    val dupCount: Int = 1,     // how many portals carried the same story
)

val CATEGORIES = listOf("मुख्य", "राजनीति", "समाज", "अर्थ", "खेलकुद", "मनोरञ्जन", "प्रदेश", "परदेश", "अन्तर्राष्ट्रिय")

private val CATEGORY_KEYWORDS: List<Pair<String, List<String>>> = listOf(
    "खेलकुद" to listOf("खेल", "क्रिकेट", "फुटबल", "भलिबल", "खेलाडी", "कप", "लिग", "गोल", "विकेट", "sport", "cricket", "football"),
    "परदेश" to listOf("परदेश", "दुबई", "कतार", "साउदी", "मलेसिया", "वैदेशिक रोजगार", "श्रमिक", "आप्रवासी", "प्रवासी", "विदेशमा रहेका", "रेमिट्यान्स", "विप्रेषण"),
    "अर्थ" to listOf("अर्थ", "बैंक", "बजेट", "शेयर", "नेप्से", "व्यापार", "उद्योग", "महँगी", "मूल्यवृद्धि", "आर्थिक", "business", "economy", "राष्ट्र बैंक"),
    "मनोरञ्जन" to listOf("चलचित्र", "फिल्म", "गीत", "कलाकार", "मनोरञ्जन", "अभिनेता", "अभिनेत्री", "गायक", "गायिका", "entertainment"),
    "राजनीति" to listOf("राजनीति", "सरकार", "मन्त्री", "संसद", "पार्टी", "कांग्रेस", "एमाले", "माओवादी", "प्रधानमन्त्री", "राष्ट्रपति", "निर्वाचन", "politics", "नेता"),
    "प्रदेश" to listOf("प्रदेश", "जिल्ला", "नगरपालिका", "गाउँपालिका", "स्थानीय तह", "मुख्यमन्त्री"),
    "अन्तर्राष्ट्रिय" to listOf("अन्तर्राष्ट्रिय", "भारत", "चीन", "पाकिस्तान", "युक्रेन", "रुस", "इजरायल", "गाजा", "world", "international"),
    "समाज" to listOf("समाज", "शिक्षा", "स्वास्थ्य", "विद्यालय", "अस्पताल", "प्रहरी", "अदालत", "दुर्घटना", "घटना", "social"),
)

fun categorize(feedCategories: List<String>, title: String, summary: String): String {
    val t = title.lowercase(); val sum = summary.lowercase()
    val feed = feedCategories.joinToString(" ").lowercase()
    // Disaster/rescue/accident is समाज, never खेलकुद (v2.0.3 screenshot:
    // helicopter rescue hero was badged खेलकुद via a summary keyword).
    val emergency = listOf("दुर्घटना", "उद्धार", "हेलिकप्टर", "पहिरो", "बाढी",
        "भूकम्प", "भुकम्प", "आगलागी", "विस्फोट", "मृत्यु", "हत्या")
    if (emergency.any { t.contains(it) }) return "समाज"
    // Score: feed category exact + title hits weigh far above summary,
    // so one stray summary word cannot hijack the category.
    var best = "समाज"; var bestScore = 0
    for ((cat, keys) in CATEGORY_KEYWORDS) {
        var score = 0
        if (feed.contains(cat.lowercase())) score += 5
        for (k in keys) {
            val key = k.lowercase()
            if (t.contains(key)) score += 3
            if (sum.contains(key)) score += 1
        }
        // खेलकुद needs a title/feed signal, summary alone is not enough
        if (cat == "खेलकुद" && !feed.contains("खेल") &&
            keys.none { t.contains(it.lowercase()) }) score = 0
        if (score > bestScore) { bestScore = score; best = cat }
    }
    return best
}

val BREAKING_KEYWORDS = listOf("ब्रेकिङ", "breaking", "ताजा अपडेट", "भर्खरै", "just in")
fun isBreaking(item: NewsItem): Boolean =
    BREAKING_KEYWORDS.any { item.title.lowercase().contains(it) } || item.dupCount >= 3

/** Genuine emergency (item 24): disaster/accident keywords. To avoid false
 *  alarms a single portal is NOT enough unless the headline itself carries a
 *  strong emergency word AND another portal carries the same story
 *  (dupCount >= 2), or 3+ portals confirm. */
val EMERGENCY_KEYWORDS = listOf(
    "भूकम्प", "भुकम्प", "earthquake", "बाढी", "पहिरो", "आगलागी", "विस्फोट",
    "दुर्घटना", "मृत्यु", "ज्यान गयो", "हवाई दुर्घटना", "विमान दुर्घटना",
    "बस दुर्घटना", "हत्या", "गोली", "बम", "आतङ्क", "आपतकाल", "उद्धार",
)
fun isEmergency(item: NewsItem): Boolean {
    val t = item.title.lowercase()
    val kw = EMERGENCY_KEYWORDS.any { t.contains(it) }
    return (kw && item.dupCount >= 2) || item.dupCount >= 4
}

private val NP_DIGITS = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')
fun npDigits(s: String): String = s.map { if (it.isDigit()) NP_DIGITS[it - '0'] else it }.joinToString("")
fun npNum(n: Long): String = npDigits(n.toString())
fun npNum(n: Int): String = npDigits(n.toString())

/** Indian digit grouping (1,52,300) with Nepali digits. */
fun npGrouped(value: Double, decimals: Int = 0): String {
    // JDK DecimalFormat does not honour the secondary grouping size in
    // "#,##,##0", so group manually: last 3 digits, then pairs.
    val plain = String.format(java.util.Locale.US, "%.${decimals}f", value)
    val neg = plain.startsWith("-")
    val unsigned = plain.removePrefix("-")
    val intPart = unsigned.substringBefore(".")
    val fracPart = unsigned.substringAfter(".", "")
    val grouped = if (intPart.length <= 3) intPart else {
        val head = intPart.dropLast(3)
        val tail = intPart.takeLast(3)
        val pairs = mutableListOf<String>()
        var rest = head
        while (rest.length > 2) { pairs.add(0, rest.takeLast(2)); rest = rest.dropLast(2) }
        if (rest.isNotEmpty()) pairs.add(0, rest)
        (pairs + tail).joinToString(",")
    }
    val out = (if (neg) "-" else "") + grouped + if (decimals > 0) ".$fracPart" else ""
    return npDigits(out)
}

fun timeAgoNp(publishedAt: Long, now: Long = System.currentTimeMillis()): String {
    if (publishedAt <= 0) return ""
    val diffMin = ((now - publishedAt) / 60000).coerceAtLeast(0)
    return when {
        diffMin < 1 -> "भर्खरै"
        diffMin < 60 -> "${npNum(diffMin)} मिनेटअघि"
        diffMin < 60 * 24 -> "${npNum(diffMin / 60)} घण्टाअघि"
        diffMin < 60 * 24 * 7 -> "${npNum(diffMin / (60 * 24))} दिनअघि"
        else -> {
            val sameYear = java.util.Calendar.getInstance().apply { timeInMillis = publishedAt }
                .get(java.util.Calendar.YEAR) == java.util.Calendar.getInstance().apply { timeInMillis = now }
                .get(java.util.Calendar.YEAR)
            val f = java.text.SimpleDateFormat(if (sameYear) "d MMM" else "d MMM yyyy", java.util.Locale.ENGLISH)
            npDigits(f.format(java.util.Date(publishedAt)))
        }
    }
}

fun normalizeTitle(t: String): String =
    t.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

/** Dedupe same story across portals; keep richest copy, count duplicates. */
fun dedupe(items: List<NewsItem>): List<NewsItem> {
    val sorted = items.sortedByDescending { it.publishedAt }
    val kept = mutableListOf<NewsItem>()
    val keptTokens = mutableListOf<Set<String>>()
    for (item in sorted) {
        val tokens = normalizeTitle(item.title).split(" ").filter { it.length > 2 }.toSet()
        var dupIdx = -1
        for (i in kept.indices) {
            val other = keptTokens[i]
            if (tokens.isEmpty() || other.isEmpty()) continue
            val inter = tokens.intersect(other).size
            val sim = inter.toDouble() / minOf(tokens.size, other.size)
            if (sim >= 0.72) { dupIdx = i; break }
        }
        if (dupIdx >= 0) {
            val k = kept[dupIdx]
            // v1.6.1: never merge summary/body from another portal's item —
            // that put a different story's summary under the headline.
            kept[dupIdx] = k.copy(
                dupCount = k.dupCount + 1,
                imageUrl = k.imageUrl ?: item.imageUrl,
            )
        } else {
            kept.add(item); keptTokens.add(tokens)
        }
    }
    return kept
}

/** Top story: most repeated across portals, then image, then recency. */
fun topStory(items: List<NewsItem>): NewsItem? {
    val now = System.currentTimeMillis()
    return items.maxByOrNull { item ->
        val ageH = if (item.publishedAt > 0) (now - item.publishedAt) / 3600000.0 else 48.0
        item.dupCount * 10 + (if (item.imageUrl != null) 3 else 0) - ageH.coerceIn(0.0, 48.0) * 0.15
    }
}

/**
 * Does [summary] belong to this article? Guards the reader against a
 * mismatched summary (wrong story text under the headline): the summary
 * must share meaningful words with the title or the body.
 */
fun summaryBelongs(title: String, summary: String, body: String): Boolean {
    val clean = Rss.decodeEntities(summary).trim()
    if (clean.length < 20) return false
    // keep Devanagari combining marks (\p{M}) or words shatter into letters
    fun tokens(t: String) = Rss.decodeEntities(t).lowercase()
        .replace(Regex("[^\\p{L}\\p{M}\\p{N} ]"), " ")
        .split(Regex("\\s+")).filter { it.length > 2 }.toSet()
    val sumTokens = tokens(clean)
    if (sumTokens.isEmpty()) return false
    val hay = tokens(title) + tokens(body.take(2000))
    if (hay.isEmpty()) return true
    val shared = sumTokens.intersect(hay).size
    val ratio = shared.toDouble() / sumTokens.size
    return ratio >= 0.34 || (shared >= 2 && ratio >= 0.2)
}

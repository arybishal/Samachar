package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

object Net {
    fun get(url: String, timeoutMs: Int = 15000): String? {
        // Security (v1.2.0, hardened v1.4.0): https only (http upgraded),
        // no private hosts, redirects followed manually (max 3) and every
        // redirect target re-validated, 5 MB response cap.
        var current = when {
            url.startsWith("https://") -> url
            url.startsWith("http://") -> "https://" + url.removePrefix("http://")
            else -> return null
        }
        repeat(4) {
            if (!ArticleExtract.isSafePublicUrl(current) || !current.startsWith("https://")) return null
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    connectTimeout = timeoutMs; readTimeout = timeoutMs
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Samachar/1.5.0 (+https://github.com/arybishal/Samachar)")
                    setRequestProperty("Accept", "application/rss+xml, application/xml, text/html, application/json, */*")
                    setRequestProperty("Accept-Encoding", "gzip")
                    instanceFollowRedirects = false
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    current = try {
                        val next = URL(URL(current), loc).toString()
                        if (next.startsWith("http://")) "https://" + next.removePrefix("http://") else next
                    } catch (_: Exception) { return null }
                } else if (code !in 200..299) {
                    return null
                } else {
                    // v1.7.0: decompress explicitly — some portals
                    // (TechPana) serve gzip bodies that otherwise parse
                    // as garbage with zero paragraphs.
                    val rawStream = if (conn.contentEncoding?.contains("gzip", true) == true)
                        java.util.zip.GZIPInputStream(conn.inputStream) else conn.inputStream
                    val bytes = rawStream.use { input ->
                        val buf = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(chunk)
                            if (n < 0) break
                            buf.write(chunk, 0, n)
                            if (buf.size() > 5 * 1024 * 1024) return null
                        }
                        buf.toByteArray()
                    }
                    return String(bytes, Charsets.UTF_8)
                }
            } catch (_: Exception) { return null } finally { conn?.disconnect() }
        }
        return null
    }
}

data class FetchResult(val items: List<NewsItem>, val okSources: Int, val failedSources: List<String>)

object Repository {
    suspend fun fetchNews(enabledSourceIds: Set<String>, allSources: List<NewsSource> = SOURCES): FetchResult = withContext(Dispatchers.IO) {
        val sources = allSources.filter { it.id in enabledSourceIds }
        coroutineScope {
            val results = sources.map { src ->
                async {
                    val xml = Net.get(src.feedUrl, timeoutMs = 8000)
                    if (xml.isNullOrBlank()) src to emptyList()
                    else src to try { Rss.parse(xml, src) } catch (_: Exception) { emptyList() }
                }
            }.awaitAll()
            val all = results.flatMap { it.second }
            val failed = results.filter { it.second.isEmpty() }.map { it.first.nameNp }
            FetchResult(dedupe(all).sortedByDescending { it.publishedAt }, sources.size - failed.size, failed)
        }
    }

    // ---------- Nepal Rastra Bank forex (official API, verified live) ----------
    data class FxRate(val code: String, val nameNp: String, val buy: Double, val sell: Double, val unit: Int, val date: String) {
        val perUnitBuy: Double get() = buy / unit
    }
    private val FX_NAMES = mapOf(
        "AED" to "युएई दिराम", "QAR" to "कतारी रियाल", "SAR" to "साउदी रियाल",
        "MYR" to "मलेसियन रिङ्गिट", "USD" to "अमेरिकी डलर", "EUR" to "युरो",
        "GBP" to "बेलायती पाउण्ड", "AUD" to "अस्ट्रेलियन डलर", "JPY" to "जापानी येन",
        "KRW" to "कोरियन वन", "INR" to "भारतीय रुपैयाँ",
    )
    val FX_CODES = listOf("AED", "QAR", "SAR", "MYR", "USD")

    suspend fun fetchFx(): List<FxRate> = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val from = today.minusDays(7)
        val url = "https://www.nrb.org.np/api/forex/v1/rates?page=1&per_page=10&from=$from&to=$today"
        val raw = Net.get(url) ?: return@withContext emptyList()
        try {
            val payload = JSONObject(raw).getJSONObject("data").getJSONArray("payload")
            if (payload.length() == 0) return@withContext emptyList()
            // payload is oldest-first; take the latest day, keep previous for change calc in UI via cache
            val latest = payload.getJSONObject(payload.length() - 1)
            val date = latest.optString("date")
            val rates = latest.getJSONArray("rates")
            val out = mutableListOf<FxRate>()
            for (i in 0 until rates.length()) {
                val r = rates.getJSONObject(i)
                val cur = r.getJSONObject("currency")
                val code = cur.optString("iso3")
                out.add(FxRate(code, FX_NAMES[code] ?: cur.optString("name"),
                    r.optString("buy").toDoubleOrNull() ?: 0.0,
                    r.optString("sell").toDoubleOrNull() ?: 0.0,
                    cur.optInt("unit", 1), date))
            }
            out.distinctBy { it.code }
        } catch (_: Exception) { emptyList() }
    }

    // ---------- Kathmandu weather: Open-Meteo (no key, verified live) ----------
    data class Weather(val tempC: Double, val code: Int)
    suspend fun fetchWeather(lat: Double = 27.7172, lon: Double = 85.3240): Weather? = withContext(Dispatchers.IO) {
        val raw = Net.get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=Asia%2FKathmandu")
            ?: return@withContext null
        try {
            val cur = JSONObject(raw).getJSONObject("current")
            Weather(cur.optDouble("temperature_2m"), cur.optInt("weather_code"))
        } catch (_: Exception) { null }
    }
    fun weatherLabelNp(code: Int): String = when (code) {
        0 -> "घमाइलो"; 1, 2 -> "आंशिक बादल"; 3 -> "बादल लागेको"
        45, 48 -> "कुहिरो"; 51, 53, 55, 56, 57 -> "सिमसिमे पानी"
        61, 63, 65, 66, 67, 80, 81, 82 -> "पानी परेको"
        71, 73, 75, 77, 85, 86 -> "हिउँ"
        95, 96, 99 -> "चट्याङसहित पानी"
        else -> "मौसम"
    }

    // ---------- Gold: Hamro Patro daily hallmark rate per tola (verified parseable) ----------
    data class Gold(val perTola: Double, val changePct: Double, val silverPerTola: Double = 0.0)
    suspend fun fetchGold(): Gold? = withContext(Dispatchers.IO) {
        val html = Net.get("https://www.hamropatro.com/gold") ?: return@withContext null
        try {
            val text = Rss.htmlToText(html)
            val idx = text.indexOf("Gold (Hallmark)")
            if (idx < 0) return@withContext null
            val window = text.substring(idx, minOf(text.length, idx + 300))
            val priceMatch = Regex("Rs\\s*([0-9][0-9,]*)").find(window) ?: return@withContext null
            val price = priceMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return@withContext null
            val pctMatch = Regex("([+-])\\s*([0-9]+\\.[0-9]+)\\s*%").find(window)
            val pct = if (pctMatch != null) {
                val v = pctMatch.groupValues[2].toDoubleOrNull() ?: 0.0
                if (pctMatch.groupValues[1] == "-") -v else v
            } else 0.0
            // Verified label on hamropatro.com/gold: "Silver Per Tola" -> Rs …
            val sIdx = text.indexOf("Silver Per Tola")
            var silver = 0.0
            if (sIdx >= 0) {
                val sWin = text.substring(sIdx, minOf(text.length, sIdx + 300))
                silver = Regex("Rs\\s*([0-9][0-9,]*)").find(sWin)?.groupValues?.get(1)
                    ?.replace(",", "")?.toDoubleOrNull() ?: 0.0
            }
            Gold(price, pct, silver)
        } catch (_: Exception) { null }
    }

    // ---------- Daily rashifal: Khabarhub (ज्योतिष पण्डित सूर्यनाथ लुइटेल), verified daily ----------
    data class Rashifal(val title: String, val intro: String, val tithi: String, val byRashi: Map<String, String>, val link: String, val dateLabel: String)

    suspend fun fetchRashifal(): Rashifal? = withContext(Dispatchers.IO) {
        val feedUrl = "https://www.khabarhub.com/?s=%E0%A4%B0%E0%A4%BE%E0%A4%B6%E0%A4%BF%E0%A4%AB%E0%A4%B2&feed=rss2"
        val xml = Net.get(feedUrl) ?: return@withContext null
        // first item whose title contains राशिफल and a BS date (daily post)
        val itemBlocks = Regex("<item[ >](.*?)</item>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { it.groupValues[1] }.toList()
        var link: String? = null; var title = ""
        for (block in itemBlocks) {
            val t = Rss.cleanText(Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL).find(block)?.groupValues?.get(1)) ?: continue
            if (t.contains("राशिफल") && (t.contains("आज") || t.contains("गते"))) {
                title = t
                link = Rss.cleanText(Regex("<link>(.*?)</link>", RegexOption.DOT_MATCHES_ALL).find(block)?.groupValues?.get(1))?.trim()
                break
            }
        }
        if (link.isNullOrBlank()) return@withContext null
        val html = Net.get(link) ?: return@withContext null
        parseRashifalHtml(html, title, link)
    }

    val RASHI_NAMES = listOf("मेष", "वृष", "मिथुन", "कर्कट", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुम्भ", "मीन")

    fun parseRashifalHtml(html: String, title: String, link: String): Rashifal? {
        val text = Rss.htmlToText(html)
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        val byRashi = mutableMapOf<String, String>()
        var intro = ""
        var tithi = ""
        for (i in lines.indices) {
            val line = lines[i]
            if (line.contains("तिथि") && tithi.isBlank() && line.length < 220) {
                val m = Regex("([^।]*तिथि)").find(line)
                if (m != null) tithi = m.groupValues[1].trim()
                if (intro.isBlank() && line.contains("राशिफल").not()) intro = line
            }
            for (rashi in RASHI_NAMES) {
                if (byRashi.containsKey(rashi)) continue
                // line is "मेष :" or "कर्कट : अनुत्पादक ..."
                val prefix = Regex("^$rashi\\s*[:：]\\s*(.*)$").find(line)
                if (prefix != null) {
                    val rest = prefix.groupValues[1].trim()
                    val body = if (rest.length > 25) rest else lines.getOrNull(i + 1)?.trim() ?: ""
                    if (body.length > 25 && !body.contains("प्रकाशित")) byRashi[rashi] = body
                }
            }
        }
        if (byRashi.size < 8) return null
        val dateLabel = title.replace(Regex("\\s+"), " ").trim()
        return Rashifal(title, intro, tithi, byRashi, link, dateLabel)
    }
}

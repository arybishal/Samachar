package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Share market (NEPSE) data.
 *
 * Source verified live 2026-12-22: YONEPSE static JSON
 * (github.com/Shubhamnpk/yonepse, MIT) — GitHub Actions scrape of official
 * NEPSE + Merolagani + ShareSansar, served from raw.githubusercontent.com,
 * no key needed. The official NEPSE API needs a WASM token handshake and
 * is deliberately not scraped.
 *
 * Honest limits (shown in-app): market data refreshes hourly Mon–Fri
 * 11:00–16:00 NPT, IPO/dividend daily ~17:00 — intraday figures can be up
 * to ~1 hour old, never tick-live. Single-maintainer repo, so failures
 * fail soft. No separate FPO/right-share/debenture feed exists in this
 * source; IPO result checking is link-out to official CDSC only (BOID is
 * never collected in-app).
 */
object ShareData {
    private const val BASE = "https://raw.githubusercontent.com/Shubhamnpk/yonepse/main"
    const val CDSC_RESULT_URL = "https://iporesult.cdsc.com.np/"

    const val SOURCE_NOTE =
        "Data: YONEPSE (NEPSE/Merolagani/ShareSansar बाट सङ्कलित, delayed — बजार समयमा करिब १ घण्टासम्म पुरानो हुन सक्छ)। " +
        "यो लगानी सल्लाह होइन; निर्णयअघि आधिकारिक स्रोतबाट पुष्टि गर्नुहोस्।"

    data class Market(
        val index: Double, val change: Double, val changePct: Double,
        val high: Double, val low: Double, val previousClose: Double,
        val turnover: Double, val tradedShares: Double, val transactions: Double,
        val scripsTraded: Double, val generatedTime: String, val marketOpen: Boolean?,
    )

    data class Stock(
        val symbol: String, val name: String, val ltp: Double,
        val change: Double, val changePct: Double,
        val high: Double = 0.0, val low: Double = 0.0, val volume: Double = 0.0,
    )

    data class Ipo(
        val company: String, val units: String, val dateRange: String,
        val announcementDate: String, val url: String, val reservedFor: String,
    )

    data class Dividend(
        val symbol: String, val bonus: Double, val cash: Double, val total: Double,
        val announceDate: String, val bookClose: String, val fiscalYear: String,
    )

    data class Detail(
        val gainers: List<Stock>, val losers: List<Stock>,
        val companies: List<Stock>, val ipos: List<Ipo>,
        val dividends: List<Dividend>,
    )

    /** Light fetch for the home tile + share header. */
    suspend fun fetchMarket(): Market? = withContext(Dispatchers.IO) {
        coroutineScope {
            val indices = async { Net.get("$BASE/data/market/indices.json", 20000) }
            val summary = async { Net.get("$BASE/data/market/summary.json", 20000) }
            val status = async { Net.get("$BASE/data/market/status.json", 15000) }
            parseMarket(indices.await(), summary.await(), status.await())
        }
    }

    /** Heavier fetch for the share screen (top stocks, all companies, IPO, dividend). */
    suspend fun fetchDetail(): Detail = withContext(Dispatchers.IO) {
        coroutineScope {
            val top = async { Net.get("$BASE/data/market/top_stocks.json", 25000) }
            val companies = async { Net.get("$BASE/data/nepse_data.json", 25000) }
            val ipo = async { Net.get("$BASE/data/ipo/upcoming.json", 20000) }
            val dividend = async { Net.get("$BASE/data/dividend/history.json", 25000) }
            val (gainers, losers) = parseTopStocks(top.await())
            Detail(gainers, losers, parseCompanies(companies.await()),
                parseIpos(ipo.await()), parseDividends(dividend.await()))
        }
    }

    fun parseMarket(indicesRaw: String?, summaryRaw: String?, statusRaw: String?): Market? {
        if (indicesRaw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(indicesRaw)
            var nepse: JSONObject? = null
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("index").equals("NEPSE Index", true)) { nepse = o; break }
            }
            val n = nepse ?: return null
            var turnover = 0.0; var shares = 0.0; var txns = 0.0; var scrips = 0.0
            if (!summaryRaw.isNullOrBlank()) {
                val s = JSONArray(summaryRaw)
                for (i in 0 until s.length()) {
                    val o = s.getJSONObject(i)
                    val detail = o.optString("detail").lowercase()
                    val value = o.optString("value").replace(",", "").toDoubleOrNull()
                        ?: o.optDouble("value", 0.0)
                    when {
                        detail.contains("total turnover") -> turnover = value
                        detail.contains("traded shares") -> shares = value
                        detail.contains("total transactions") -> txns = value
                        detail.contains("scrips traded") -> scrips = value
                    }
                }
            }
            val open = if (!statusRaw.isNullOrBlank()) {
                try { JSONObject(statusRaw).optBoolean("is_open") } catch (_: Exception) { null }
            } else null
            Market(
                index = n.optDouble("close"), change = n.optDouble("change"),
                changePct = n.optDouble("perChange"), high = n.optDouble("high"),
                low = n.optDouble("low"), previousClose = n.optDouble("previousClose"),
                turnover = turnover, tradedShares = shares, transactions = txns,
                scripsTraded = scrips, generatedTime = n.optString("generatedTime"),
                marketOpen = open,
            )
        } catch (_: Exception) { null }
    }

    fun parseTopStocks(raw: String?): Pair<List<Stock>, List<Stock>> {
        if (raw.isNullOrBlank()) return emptyList<Stock>() to emptyList()
        return try {
            val o = JSONObject(raw)
            fun list(key: String): List<Stock> {
                val a = o.optJSONArray(key) ?: return emptyList()
                return (0 until a.length()).map { i ->
                    val s = a.getJSONObject(i)
                    Stock(s.optString("symbol"), s.optString("securityName"),
                        s.optDouble("ltp"), s.optDouble("pointChange"),
                        s.optDouble("percentageChange"))
                }.filter { it.symbol.isNotBlank() }
            }
            list("top_gainer") to list("top_loser")
        } catch (_: Exception) { emptyList<Stock>() to emptyList() }
    }

    fun parseCompanies(raw: String?): List<Stock> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val s = a.getJSONObject(i)
                Stock(s.optString("symbol"), s.optString("name"), s.optDouble("ltp"),
                    s.optDouble("change"), s.optDouble("percent_change"),
                    s.optDouble("high"), s.optDouble("low"), s.optDouble("volume"))
            }.filter { it.symbol.isNotBlank() }.distinctBy { it.symbol }.sortedBy { it.symbol }
        } catch (_: Exception) { emptyList() }
    }

    fun parseIpos(raw: String?): List<Ipo> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Ipo(o.optString("company"), o.optString("units"),
                    o.optString("date_range"), o.optString("announcement_date"),
                    o.optString("url"), o.optString("reserved_for"))
            }.filter { it.company.isNotBlank() }
        } catch (_: Exception) { emptyList() }
    }

    /** Latest dividend announcements (bonus/cash/book-close), newest first. */
    fun parseDividends(raw: String?, limit: Int = 20): List<Dividend> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val o = JSONObject(raw)
            val symbols = o.getJSONArray("symbols")
            val records = o.getJSONArray("records")
            val out = mutableListOf<Dividend>()
            for (i in 0 until records.length()) {
                val r = records.getJSONArray(i)
                val symIdx = r.optInt(0, -1)
                if (symIdx !in 0 until symbols.length()) continue
                out.add(Dividend(
                    symbol = symbols.optString(symIdx),
                    bonus = r.optDouble(1), cash = r.optDouble(2), total = r.optDouble(3),
                    announceDate = if (r.isNull(4)) "" else r.optString(4).takeIf { it != "null" } ?: "",
                    bookClose = if (r.isNull(5)) "" else r.optString(5),
                    fiscalYear = r.optString(6),
                ))
            }
            // Records with missing dates must not sort first ("null" > digits
            // lexicographically) nor duplicate LazyColumn keys (v1.1.0 crash).
            out.filter { it.symbol.isNotBlank() }
                .distinctBy { it.symbol + "|" + it.announceDate + "|" + it.bookClose + "|" + it.total }
                .sortedWith(compareByDescending<Dividend> { it.announceDate.isNotBlank() }
                    .thenByDescending { it.announceDate })
                .take(limit)
        } catch (_: Exception) { emptyList() }
    }
}

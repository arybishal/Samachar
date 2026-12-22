package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * खेलकुद data (v1.2.0 item 9). Honest sources, verified live 2026-12-22:
 * - Nepal football fixtures/results: TheSportsDB free API (test key "123",
 *   Nepal team id 140146) — results/fixtures, NOT tick-live scores.
 * - Sports news: Hamrokhelkud RSS (hamrokhelkud.com/feed, HTTP 200) +
 *   खेलकुद category from the main portals already in the app.
 * - Cricket live: no reliable free live-score API found, so link-out to
 *   official/reputed live pages (CAN, ESPNcricinfo, ICC) — never fake scores.
 */
object SportsData {
    const val SOURCE_NOTE =
        "Football fixture/result: TheSportsDB (मितिसहित देखाइएको छ; data पुरानो हुन सक्छ)। समाचार: Hamrokhelkud + " +
        "मुख्य portal हरू, स्रोतसहित। Cricket live score का लागि तलको आधिकारिक link प्रयोग गर्नुहोस् — " +
        "app ले अनुमानित score देखाउँदैन।"

    data class Match(
        val id: String, val home: String, val away: String,
        val homeScore: String, val awayScore: String,
        val league: String, val date: String, val time: String,
        val played: Boolean,
    )

    data class SportsFeed(
        val upcoming: List<Match>, val results: List<Match>,
        val news: List<NewsItem>,
    )

    private const val NEPAL_FOOTBALL_ID = "140146"
    private const val BASE = "https://www.thesportsdb.com/api/v1/json/123"

    val CRICKET_LINKS = listOf(
        Triple("CAN — Cricket Association of Nepal", "आधिकारिक website", "https://cricketnepal.org.np/"),
        Triple("ESPNcricinfo — Nepal", "live score, schedule, result", "https://www.cricinfo.com/team/nepal-33/match-schedule-fixtures-and-results"),
        Triple("ICC — Nepal", "आधिकारिक ICC page", "https://www.icc-cricket.com/teams/nepal"),
        Triple("ANFA — Football Association", "आधिकारिक website", "https://the-anfa.com/"),
        Triple("Hamrokhelkud", "नेपाली खेल समाचार", "https://www.hamrokhelkud.com/"),
    )

    suspend fun fetch(): SportsFeed = withContext(Dispatchers.IO) {
        coroutineScope {
            val next = async { Net.get("$BASE/eventsnext.php?id=$NEPAL_FOOTBALL_ID", 15000) }
            val last = async { Net.get("$BASE/eventslast.php?id=$NEPAL_FOOTBALL_ID", 15000) }
            val rss = async { Net.get("https://www.hamrokhelkud.com/feed", 15000) }
            val news = rss.await()?.let { xml ->
                try {
                    Rss.parse(xml, NewsSource("hamrokhelkud", "Hamrokhelkud", "Hamrokhelkud",
                        "https://www.hamrokhelkud.com/feed", "https://www.hamrokhelkud.com"))
                } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val today = java.time.LocalDate.now().toString()
            SportsFeed(
                parseMatches(next.await(), played = false)
                    .filter { it.date.isBlank() || it.date >= today }
                    .sortedBy { it.date },
                parseMatches(last.await(), played = true)
                    .sortedByDescending { it.date },
                news.sortedByDescending { it.publishedAt }.take(30))
        }
    }

    fun parseMatches(raw: String?, played: Boolean): List<Match> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("events") ?: o.optJSONArray("results")
                ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val e = arr.optJSONObject(i) ?: return@mapNotNull null
                val home = e.optString("strHomeTeam"); val away = e.optString("strAwayTeam")
                if (home.isBlank() || away.isBlank()) return@mapNotNull null
                Match(
                    id = e.optString("idEvent").ifBlank { "$home-$away-${e.optString("dateEvent")}" },
                    home = home, away = away,
                    homeScore = if (e.isNull("intHomeScore")) "" else e.optString("intHomeScore"),
                    awayScore = if (e.isNull("intAwayScore")) "" else e.optString("intAwayScore"),
                    league = e.optString("strLeague"),
                    date = e.optString("dateEventLocal").ifBlank { e.optString("dateEvent") },
                    time = e.optString("strTimeLocal").ifBlank { e.optString("strTime") },
                    played = played,
                )
            }.distinctBy { it.id }
        } catch (_: Exception) { emptyList() }
    }
}

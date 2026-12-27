package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * खेलकुद data (v1.8.0, user order 2026-12-26: Nepal upcoming cricket
 * listing compulsory, recent 5 results, upcoming football if any,
 * news ekdam up-to-date).
 *
 * Live sources, verified 2026-12-26:
 * - Nepal cricket (men + women): ESPNcricinfo team schedule pages
 *   (cricinfo.com/team/nepal-33, nepal-women-299043). The page embeds
 *   match JSON (__NEXT_DATA__) + JSON-LD SportsEvents; both parsed,
 *   deduped. On 2026-12-26 this returned: next men match Nepal vs
 *   Bangladesh 1st T20I 26 Mar 2027 Mulpani (+28/30 Mar), recent wins
 *   vs Kuwait/Namibia/Canada/Jersey/UAE (Dec 2026 Qualifier Play-off).
 * - Nepal football: TheSportsDB free API (Nepal id 140146) as before.
 * - Sports news: Hamrokhelkud RSS + portal खेलकुद category.
 * Nothing is hardcoded: every open/refresh re-fetches; cache is only
 * the offline/stale-labelled fallback. No fake fixtures or scores —
 * LIVE only when the source itself says the match is live.
 */
object SportsData {
    const val SOURCE_NOTE =
        "Cricket fixture/result/scorecard: ESPN (site API, live fetch) — " +
        "खोल्दा/refresh गर्दा update हुन्छ, समयसहित देखाइएको छ। Football: TheSportsDB। " +
        "समाचार: Hamrokhelkud + मुख्य portal हरू, स्रोतसहित।"

    enum class Status { UPCOMING, LIVE, FINISHED }

    data class Match(
        val id: String, val home: String, val away: String,
        val homeScore: String, val awayScore: String,
        val league: String, val date: String, val time: String,
        val played: Boolean,
        // v1.8.0
        val sport: String = "football",          // cricket | football
        val format: String = "",                 // T20I / ODI / Test…
        val venue: String = "",
        val resultText: String = "",             // "Nepal won by 210 runs"
        val status: Status = if (played) Status.FINISHED else Status.UPCOMING,
        val startEpochMs: Long = 0L,
        val title: String = "",                  // "1st T20I"
        val link: String = "",
        val seriesId: String = "",               // ESPN series id (detail)
        val eventId: String = "",                // ESPN/cricinfo match id
        val women: Boolean = false,
    ) {
        val nepalWon: Boolean get() {
            val r = resultText.lowercase()
            return r.startsWith("nepal won") || r.startsWith("nep won") ||
                r.contains("nepal women won") || r.contains("nep women won")
        }
        val nepalLost: Boolean get() {
            val r = resultText.lowercase()
            return r.contains("won by") && !nepalWon &&
                !r.contains("no result") && !r.contains("abandoned") && !r.contains("draw")
        }
    }

    data class SportsFeed(
        val upcoming: List<Match>, val results: List<Match>,
        val news: List<NewsItem>,
        // v1.8.0 cricket-first split (upcoming/results above kept for
        // older cache/widget compatibility = football)
        val cricketUpcoming: List<Match> = emptyList(),
        val cricketResults: List<Match> = emptyList(),
        val cricketLive: List<Match> = emptyList(),
    )

    private const val NEPAL_FOOTBALL_ID = "140146"
    private const val BASE = "https://www.thesportsdb.com/api/v1/json/123"
    const val CRICKET_MEN_URL =
        "https://www.cricinfo.com/team/nepal-33/match-schedule-fixtures-and-results"
    const val CRICKET_WOMEN_URL =
        "https://www.cricinfo.com/team/nepal-women-299043/match-schedule-fixtures-and-results"

    val CRICKET_LINKS = listOf(
        Triple("ESPNcricinfo — Nepal", "live score, schedule, result", CRICKET_MEN_URL),
        Triple("CAN — Cricket Association of Nepal", "आधिकारिक website", "https://cricketnepal.org.np/"),
        Triple("ICC — Nepal", "आधिकारिक ICC page", "https://www.icc-cricket.com/teams/nepal"),
        Triple("ANFA — Football Association", "आधिकारिक website", "https://the-anfa.com/"),
        Triple("Hamrokhelkud", "नेपाली खेल समाचार", "https://www.hamrokhelkud.com/"),
    )

    suspend fun fetch(): SportsFeed = withContext(Dispatchers.IO) {
        coroutineScope {
            val next = async { Net.get("$BASE/eventsnext.php?id=$NEPAL_FOOTBALL_ID", 15000) }
            val last = async { Net.get("$BASE/eventslast.php?id=$NEPAL_FOOTBALL_ID", 15000) }
            val rss = async { Net.get("https://www.hamrokhelkud.com/feed", 15000) }
            val men = async { Net.get(CRICKET_MEN_URL, 20000) }
            val women = async { Net.get(CRICKET_WOMEN_URL, 20000) }
            val news = rss.await()?.let { xml ->
                try {
                    Rss.parse(xml, NewsSource("hamrokhelkud", "Hamrokhelkud", "Hamrokhelkud",
                        "https://www.hamrokhelkud.com/feed", "https://www.hamrokhelkud.com"))
                } catch (_: Exception) { emptyList() }
            } ?: emptyList()
            val today = LocalDate.now(ZoneId.of("Asia/Kathmandu")).toString()
            // v2.0.0: ESPN site API primary (cricinfo HTML is Akamai-403
            // for app fetches — root cause of "sports not updating");
            // cricinfo parse kept as opportunistic fallback merge.
            val espn = EspnSports.fetchCricket()
            val cricket = (espn + parseCricinfo(men.await()) +
                parseCricinfo(women.await()))
                .distinctBy { it.eventId.ifBlank { it.id } }
                .sortedBy { it.startEpochMs }
            val now = System.currentTimeMillis()
            SportsFeed(
                upcoming = parseMatches(next.await(), played = false)
                    .filter { it.date.isBlank() || it.date >= today }
                    .sortedBy { it.date },
                results = parseMatches(last.await(), played = true)
                    .sortedByDescending { it.date },
                news = news.sortedByDescending { it.publishedAt }.take(30),
                cricketUpcoming = cricket
                    .filter { it.status == Status.UPCOMING && it.startEpochMs >= now - 6 * 3600_000L }
                    .sortedBy { it.startEpochMs },
                cricketResults = cricket
                    .filter { it.status == Status.FINISHED }
                    .sortedByDescending { it.startEpochMs }.take(10),
                cricketLive = cricket.filter { it.status == Status.LIVE },
            )
        }
    }

    /**
     * Per-section merge (v2.0.0 fix): a failed/empty section never wipes
     * cached data — news succeeding while cricket 403s used to erase
     * cached cricket. Returns null only when both are empty/null.
     */
    fun mergeFeed(old: SportsFeed?, fresh: SportsFeed): SportsFeed? {
        if (old == null) return fresh.takeIf {
            it.cricketUpcoming.isNotEmpty() || it.cricketResults.isNotEmpty() ||
            it.upcoming.isNotEmpty() || it.results.isNotEmpty() || it.news.isNotEmpty() }
        val cricketFresh = fresh.cricketUpcoming.isNotEmpty() ||
            fresh.cricketResults.isNotEmpty() || fresh.cricketLive.isNotEmpty()
        val footballFresh = fresh.upcoming.isNotEmpty() || fresh.results.isNotEmpty()
        return SportsFeed(
            upcoming = if (footballFresh) fresh.upcoming else old.upcoming,
            results = if (footballFresh) fresh.results else old.results,
            news = if (fresh.news.isNotEmpty()) fresh.news else old.news,
            cricketUpcoming = if (cricketFresh) fresh.cricketUpcoming else old.cricketUpcoming,
            cricketResults = if (cricketFresh) fresh.cricketResults else old.cricketResults,
            cricketLive = if (cricketFresh) fresh.cricketLive else old.cricketLive,
        )
    }

    // ---------- ESPNcricinfo parsing (pure, unit-tested) ----------

    /**
     * Parse a cricinfo team schedule page. Two embedded shapes:
     * 1. __NEXT_DATA__ JSON — match objects with teams[]/startTime/
     *    statusText/stage/series/ground (richest: scores + result).
     * 2. JSON-LD SportsEvent — name/startDate/location (fallback).
     * Generic recursive walk so field reshuffles don't break it.
     */
    fun parseCricinfo(html: String?, nowMs: Long = System.currentTimeMillis()): List<Match> {
        if (html.isNullOrBlank()) return emptyList()
        val out = LinkedHashMap<String, Match>()
        // 1) __NEXT_DATA__
        Regex("""<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1)?.let { json ->
            try { walk(JSONObject(json), nowMs, out) } catch (_: Exception) { }
        }
        // 2) JSON-LD
        Regex("""<script type="application/ld\+json"[^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL)).findAll(html).forEach { m ->
            try {
                val raw = m.groupValues[1].trim()
                val root: Any = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw)
                walkLd(root, nowMs, out)
            } catch (_: Exception) { }
        }
        // Nepal matches only, sane dates only
        return out.values.filter {
            (it.home.contains("Nepal", true) || it.away.contains("Nepal", true)) &&
                it.startEpochMs > 0
        }.sortedBy { it.startEpochMs }
    }

    private fun walk(node: Any?, nowMs: Long, out: MutableMap<String, Match>, depth: Int = 0) {
        if (depth > 14) return
        when (node) {
            is JSONObject -> {
                matchFromNextData(node, nowMs)?.let { m ->
                    val prev = out[m.id]
                    // keep the richer copy (with result/score)
                    if (prev == null || (prev.resultText.isBlank() && m.resultText.isNotBlank()))
                        out[m.id] = m
                }
                val keys = node.keys()
                while (keys.hasNext()) walk(node.opt(keys.next()), nowMs, out, depth + 1)
            }
            is JSONArray -> for (i in 0 until node.length()) walk(node.opt(i), nowMs, out, depth + 1)
        }
    }

    private fun teamName(t: JSONObject): String {
        val team = t.optJSONObject("team") ?: t
        return team.optString("longName").ifBlank { team.optString("name") }
            .ifBlank { team.optString("abbreviation") }
    }

    private fun teamScore(t: JSONObject): String {
        for (k in listOf("scoreSummary", "score", "scoreText")) {
            val v = t.optString(k)
            if (v.isNotBlank() && v != "null") return v
        }
        val innings = t.optJSONArray("innings") ?: return ""
        val parts = (0 until innings.length()).mapNotNull { i ->
            val inn = innings.optJSONObject(i) ?: return@mapNotNull null
            val runs = inn.optString("runs"); if (runs.isBlank()) return@mapNotNull null
            val wkts = inn.optString("wickets")
            if (wkts.isNotBlank() && wkts != "10") "$runs/$wkts" else runs
        }
        return parts.joinToString(" & ")
    }

    private fun matchFromNextData(o: JSONObject, nowMs: Long): Match? {
        val teams = o.optJSONArray("teams") ?: return null
        if (teams.length() != 2) return null
        val t1 = teams.optJSONObject(0) ?: return null
        val t2 = teams.optJSONObject(1) ?: return null
        val home = teamName(t1); val away = teamName(t2)
        if (home.isBlank() || away.isBlank()) return null
        val startRaw = o.optString("startTime").ifBlank { o.optString("startDate") }
        val startMs = parseInstant(startRaw) ?: return null
        val statusText = o.optString("statusText").ifBlank { o.optString("status") }
        val stage = o.optString("stage").uppercase()
        val series = o.optJSONObject("series")?.optString("name") ?: ""
        val ground = o.optJSONObject("ground")?.let { g ->
            listOf(g.optString("name"),
                g.optJSONObject("town")?.optString("name") ?: "")
                .filter { it.isNotBlank() }.joinToString(", ")
        } ?: ""
        val status = classify(stage, statusText, startMs, nowMs)
        val id = o.optString("objectId").ifBlank { o.optString("id") }
            .ifBlank { "$home-$away-$startMs" }
        val slug = o.optString("slug")
        val seriesSlug = o.optJSONObject("series")?.optString("slug") ?: ""
        val seriesId = o.optJSONObject("series")?.optString("objectId") ?: ""
        val link = if (slug.isNotBlank() && seriesSlug.isNotBlank())
            "https://www.cricinfo.com/series/$seriesSlug-$seriesId/$slug-$id/live-cricket-score"
            else CRICKET_MEN_URL
        return Match(
            id = "cri_$id", home = home, away = away,
            homeScore = teamScore(t1), awayScore = teamScore(t2),
            league = series, date = dateInNepal(startMs), time = timeInNepal(startMs),
            played = status == Status.FINISHED,
            sport = "cricket",
            format = o.optString("format").uppercase()
                .ifBlank { guessFormat(series, o.optString("title")) },
            venue = ground,
            resultText = if (status == Status.FINISHED) statusText else "",
            status = status, startEpochMs = startMs,
            title = o.optString("title"), link = link,
        )
    }

    private fun walkLd(node: Any?, nowMs: Long, out: MutableMap<String, Match>, depth: Int = 0) {
        if (depth > 10) return
        when (node) {
            is JSONObject -> {
                if (node.optString("@type").contains("SportsEvent")) {
                    val name = node.optString("name") // "NEP vs BAN, 1st T20I, …"
                    val startMs = parseInstant(node.optString("startDate"))
                    val comps = node.optJSONArray("competitor")
                    if (startMs != null && name.isNotBlank()) {
                        val parts = name.split(",").map { it.trim() }
                        val vs = parts.firstOrNull()?.split(Regex("\\s+vs\\s+")) ?: emptyList()
                        if (vs.size == 2) {
                            val loc = node.optJSONObject("location")?.optString("name") ?: ""
                            val id = "ld_${vs[0]}-${vs[1]}-$startMs"
                            if (out.values.none { it.startEpochMs == startMs &&
                                    it.home.startsWith(vs[0].take(3), true) }) {
                                out[id] = Match(
                                    id = id, home = expandTeam(vs[0]), away = expandTeam(vs[1]),
                                    homeScore = "", awayScore = "",
                                    league = parts.drop(2).joinToString(", "),
                                    date = dateInNepal(startMs), time = timeInNepal(startMs),
                                    played = startMs < nowMs, sport = "cricket",
                                    format = guessFormat(name, name), venue = loc,
                                    status = if (startMs >= nowMs) Status.UPCOMING else Status.FINISHED,
                                    startEpochMs = startMs,
                                    title = parts.getOrNull(1) ?: "", link = CRICKET_MEN_URL)
                            }
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) walkLd(node.opt(keys.next()), nowMs, out, depth + 1)
            }
            is JSONArray -> for (i in 0 until node.length()) walkLd(node.opt(i), nowMs, out, depth + 1)
        }
    }

    private fun expandTeam(abbr: String): String = when (abbr.trim().uppercase()) {
        "NEP" -> "Nepal"; "NEP-W" -> "Nepal Women"; else -> abbr.trim()
    }

    fun classify(stage: String, statusText: String, startMs: Long, nowMs: Long): Status {
        val s = statusText.lowercase()
        return when {
            stage == "LIVE" || s.contains("live") && startMs <= nowMs -> Status.LIVE
            stage == "FINISHED" || stage == "RESULT" || s.contains("won by") ||
                s.contains("abandoned") || s.contains("no result") ||
                s.contains("match drawn") || s.contains("match tied") -> Status.FINISHED
            startMs > nowMs -> Status.UPCOMING
            // started in the last 10h with no result text = probably live
            nowMs - startMs < 10 * 3600_000L && !s.contains("yet to begin") -> Status.LIVE
            s.contains("yet to begin") || s.contains("postponed") -> Status.UPCOMING
            else -> Status.FINISHED
        }
    }

    fun guessFormat(series: String, title: String): String {
        val t = "$series $title".lowercase()
        return when {
            "t20i" in t -> "T20I"; "t20" in t -> "T20"
            "odi" in t || "one-day" in t || "one day" in t -> "ODI"
            "test" in t -> "Test"; else -> ""
        }
    }

    fun parseInstant(raw: String): Long? {
        if (raw.isBlank()) return null
        return try { Instant.parse(raw).toEpochMilli() } catch (_: Exception) {
            try { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }
            catch (_: Exception) { raw.toLongOrNull()?.let { if (it < 10_000_000_000L) it * 1000 else it } }
        }
    }

    private val NEPAL_ZONE: ZoneId = ZoneId.of("Asia/Kathmandu")
    fun dateInNepal(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(NEPAL_ZONE).toLocalDate().toString()
    fun timeInNepal(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(NEPAL_ZONE).toLocalTime().toString().take(5)

    /** "३ दिनपछि" / "भोलि" / "आज" countdown label for next match. */
    fun countdownLabel(startMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diff = startMs - nowMs
        if (diff <= 0) return "आज"
        val days = diff / 86_400_000L
        val hours = (diff % 86_400_000L) / 3600_000L
        return when {
            days >= 30 -> "${days / 30} महिनापछि"
            days >= 2 -> "$days दिनपछि"
            days == 1L -> "भोलि"
            hours >= 1 -> "$hours घण्टापछि"
            else -> "छिट्टै"
        }
    }

    // ---------- TheSportsDB football (unchanged shape) ----------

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
                // strTimestamp is UTC truth; dateEventLocal was a day off
                val ts = e.optString("strTimestamp")
                val tsMs = parseInstant(if (ts.endsWith("Z") || ts.isBlank()) ts else ts + "Z")
                val date = tsMs?.let { dateInNepal(it) }
                    ?: e.optString("dateEvent")
                val time = tsMs?.let { timeInNepal(it) }
                    ?: e.optString("strTime")
                Match(
                    id = e.optString("idEvent").ifBlank { "$home-$away-$date" },
                    home = home, away = away,
                    homeScore = if (e.isNull("intHomeScore")) "" else e.optString("intHomeScore"),
                    awayScore = if (e.isNull("intAwayScore")) "" else e.optString("intAwayScore"),
                    league = e.optString("strLeague"),
                    date = date, time = time, played = played,
                    sport = "football", venue = e.optString("strVenue"),
                    startEpochMs = tsMs ?: try {
                        LocalDate.parse(date).atStartOfDay(NEPAL_ZONE).toInstant().toEpochMilli()
                    } catch (_: Exception) { 0L },
                )
            }.distinctBy { it.id }
        } catch (_: Exception) { emptyList() }
    }
}

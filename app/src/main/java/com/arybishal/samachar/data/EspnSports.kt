package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * v2.0.0 Nepal cricket hub data — ESPN site API (live-verified
 * 2026-12-27, research-v200/sports-live.md).
 *
 * Why: cricinfo.com HTML returns Akamai 403 to app fetches (root cause
 * of "खेलकुद update भएको छैन"); ESPN site API answers with the app UA,
 * small gzip JSON, no key. v2.0.4: series discovered live via ESPN
 * search API + scoreboard calendar window (no hardcoded tours);
 * every score/status/scorecard is fetched live, never hardcoded.
 * Career stats/DOB/debut have no working live JSON source — player
 * profiles show photo/role/styles + this-series performances and link
 * out for career stats; nothing is invented.
 */
object EspnSports {
    private const val API = "https://site.api.espn.com/apis/site/v2/sports/cricket"

    data class SeriesCfg(
        val id: String, val name: String, val women: Boolean,
        val probeDates: List<String>, // YYYYMMDD match days (from live calendar)
    )


    data class Player(
        val id: String, val name: String, val role: String,
        val battingStyle: String, val bowlingStyle: String,
        val photoUrl: String, val captain: Boolean, val women: Boolean,
        val team: String,
    )

    data class BattingRow(
        val name: String, val dismissal: String, val runs: String,
        val balls: String, val fours: String, val sixes: String,
        val strikeRate: String, val batted: Boolean,
    )

    data class BowlingRow(
        val name: String, val overs: String, val maidens: String,
        val conceded: String, val wickets: String, val economy: String,
    )

    data class Innings(
        val team: String, val total: String, val extras: String,
        val batting: List<BattingRow>, val bowling: List<BowlingRow>,
        val didNotBat: List<String>,
    )

    data class MatchDetail(
        val match: SportsData.Match,
        val description: String, val toss: String,
        val playerOfMatch: String, val innings: List<Innings>,
        val players: List<Player>, val notes: List<String>,
        val sourceUrl: String,
    )

    // v2.0.4 LIVE DISCOVERY (appfulltest FAIL fix): no hardcoded series
    // or tour dates. ESPN has no Nepal team-schedule endpoint (404,
    // verified 2026-12-30), so series are discovered via ESPN search
    // API league results, then each league's scoreboard calendar is
    // window-filtered relative to today. A new Nepal tour appears
    // automatically once ESPN indexes it — no app update needed.
    private val DISCOVERY_QUERIES = listOf(
        "Nepal", "Nepal Women", "ICC Cricket World Cup Qualifier",
        "ACC Women", "Women's Premier Cup",
        "ICC Women's T20 World Cup Qualifier",
    )
    // Results need recent past; upcoming can be announced far ahead.
    private const val PAST_WINDOW_DAYS = 150L
    private const val FUTURE_WINDOW_DAYS = 400L
    private const val MAX_LEAGUES = 40
    private const val MAX_PROBE_DATES = 40

    /** League ids from ESPN search JSON (pure, unit-tested). */
    fun parseSearchLeagues(raw: String?): List<Pair<String, String>> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val out = mutableListOf<Pair<String, String>>()
            val results = JSONObject(raw).optJSONArray("results") ?: return emptyList()
            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                if (r.optString("type") != "league") continue
                val contents = r.optJSONArray("contents") ?: continue
                for (j in 0 until contents.length()) {
                    val c = contents.optJSONObject(j) ?: continue
                    val uid = c.optString("uid") // s:200~l:24792
                    val id = uid.substringAfter("~l:", "")
                    if (id.isNotBlank() && id.all { it.isDigit() })
                        out.add(id to c.optString("displayName"))
                }
            }
            out.distinctBy { it.first }
        } catch (_: Exception) { emptyList() }
    }

    fun isWomenSeries(name: String): Boolean =
        name.contains("women", true)

    /** Calendar dates (YYYYMMDD) inside the relative window (pure). */
    fun windowDates(calendar: List<String>, nowMs: Long): List<String> {
        val day = 86_400_000L
        val from = nowMs - PAST_WINDOW_DAYS * day
        val to = nowMs + FUTURE_WINDOW_DAYS * day
        return calendar.mapNotNull { iso ->
            val ms = SportsData.parseInstant(iso) ?: return@mapNotNull null
            if (ms in from..to) iso.take(10).replace("-", "") else null
        }.distinct().sorted()
    }

    /** SeriesCfg from a league scoreboard JSON, or null if its
     *  calendar has no date in window (pure, unit-tested). */
    fun seriesFromScoreboard(
        raw: String?, fallbackId: String, fallbackName: String, nowMs: Long,
    ): SeriesCfg? {
        if (raw.isNullOrBlank()) return null
        return try {
            val lg = JSONObject(raw).optJSONArray("leagues")
                ?.optJSONObject(0) ?: return null
            val cal = lg.optJSONArray("calendar") ?: return null
            val dates = windowDates(
                (0 until cal.length()).map { cal.optString(it) }, nowMs)
            if (dates.isEmpty()) return null
            val name = lg.optString("name").ifBlank { fallbackName }
            // Prefer cricinfo series id (summary endpoint + links use it)
            val cricId = lg.optJSONObject("mappings")?.optString("cricinfo")
                ?.takeIf { it.isNotBlank() && it != "0" }
            SeriesCfg(cricId ?: fallbackId, name, isWomenSeries(name),
                dates.take(MAX_PROBE_DATES))
        } catch (_: Exception) { null }
    }

    /** Discover current Nepal-relevant series live. Empty on failure
     *  (caller keeps cache — never fake fixtures). */
    suspend fun discoverSeries(nowMs: Long = System.currentTimeMillis()):
        List<SeriesCfg> = withContext(Dispatchers.IO) {
        coroutineScope {
            val perQuery = DISCOVERY_QUERIES.map { q ->
                async {
                    val enc = java.net.URLEncoder.encode(q, "UTF-8")
                    parseSearchLeagues(Net.get(
                        "https://site.web.api.espn.com/apis/search/v2" +
                            "?query=$enc&sport=cricket&limit=20&type=league",
                        20000))
                }
            }.awaitAll()
            // Round-robin across queries so one query's 20 results
            // cannot starve qualifier/women series out of the cap
            // (live 2026-12-30: flat take(24) lost Dec qualifier).
            val found = mutableListOf<Pair<String, String>>()
            var idx = 0
            while (found.size < MAX_LEAGUES &&
                perQuery.any { idx < it.size }) {
                for (list in perQuery) {
                    if (idx < list.size &&
                        found.none { it.first == list[idx].first })
                        found.add(list[idx])
                    if (found.size >= MAX_LEAGUES) break
                }
                idx++
            }
            found.map { (id, name) ->
                async {
                    var raw = Net.get("$API/$id/scoreboard", 20000)
                    if (raw == null) raw = Net.get("$API/$id/scoreboard", 20000)
                    seriesFromScoreboard(raw, id, name, nowMs)
                }
            }.awaitAll().filterNotNull().distinctBy { it.id }
        }
    }

    /** All Nepal cricket matches from live-discovered series. */
    suspend fun fetchCricket(): List<SportsData.Match> = withContext(Dispatchers.IO) {
        val series = discoverSeries()
        if (series.isEmpty()) return@withContext emptyList()
        coroutineScope {
            series.flatMap { cfg ->
                cfg.probeDates.map { date ->
                    async {
                        val url = "$API/${cfg.id}/scoreboard?dates=$date"
                        var raw = Net.get(url, 20000)
                        if (raw == null) raw = Net.get(url, 20000) // one retry (502 seen)
                        parseScoreboard(raw, cfg)
                    }
                }
            }.awaitAll().flatten()
                .distinctBy { it.eventId }
                .sortedBy { it.startEpochMs }
        }
    }

    fun parseScoreboard(raw: String?, cfg: SeriesCfg): List<SportsData.Match> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val events = JSONObject(raw).optJSONArray("events") ?: return emptyList()
            (0 until events.length()).mapNotNull { i ->
                val e = events.optJSONObject(i) ?: return@mapNotNull null
                val comp = e.optJSONArray("competitions")?.optJSONObject(0)
                    ?: return@mapNotNull null
                val comps = comp.optJSONArray("competitors") ?: return@mapNotNull null
                if (comps.length() != 2) return@mapNotNull null
                val c0 = comps.optJSONObject(0); val c1 = comps.optJSONObject(1)
                fun teamName(c: JSONObject?) =
                    c?.optJSONObject("team")?.optString("displayName") ?: ""
                val home = teamName(c0); val away = teamName(c1)
                if (!home.contains("Nepal", true) && !away.contains("Nepal", true))
                    return@mapNotNull null
                val startMs = SportsData.parseInstant(e.optString("date"))
                    ?: return@mapNotNull null
                val status = comp.optJSONObject("status")
                val state = status?.optJSONObject("type")?.optString("state") ?: ""
                val summary = status?.optString("summary") ?: ""
                val st = when (state) {
                    "in" -> SportsData.Status.LIVE
                    "post" -> SportsData.Status.FINISHED
                    else -> if (startMs > System.currentTimeMillis())
                        SportsData.Status.UPCOMING else SportsData.Status.FINISHED
                }
                val venue = comp.optJSONObject("venue")?.let { v ->
                    listOf(v.optString("fullName"),
                        v.optJSONObject("address")?.optString("city") ?: "")
                        .filter { it.isNotBlank() }.distinct().joinToString(", ")
                } ?: ""
                val eventId = e.optString("id")
                SportsData.Match(
                    id = "espn_$eventId", home = home, away = away,
                    homeScore = c0?.optString("score") ?: "",
                    awayScore = c1?.optString("score") ?: "",
                    league = cfg.name,
                    date = SportsData.dateInNepal(startMs),
                    time = SportsData.timeInNepal(startMs),
                    played = st == SportsData.Status.FINISHED,
                    sport = "cricket",
                    format = SportsData.guessFormat(cfg.name, e.optString("name")),
                    venue = venue,
                    resultText = if (st == SportsData.Status.FINISHED) summary else "",
                    status = st, startEpochMs = startMs,
                    title = e.optString("shortName").ifBlank { e.optString("name") },
                    link = "https://www.cricinfo.com/series/${cfg.id}/match-$eventId",
                    seriesId = cfg.id, eventId = eventId,
                    women = cfg.women || home.contains("Women", true) ||
                        away.contains("Women", true),
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    /** Offline cache dir (app-private), set by UI. Raw summary JSON
     *  cached per match so scorecard/players open offline. */
    @Volatile var cacheDir: java.io.File? = null

    suspend fun fetchDetail(match: SportsData.Match): MatchDetail? =
        withContext(Dispatchers.IO) {
            if (match.seriesId.isBlank() || match.eventId.isBlank()) return@withContext null
            val cacheFile = cacheDir?.let {
                java.io.File(it, "sports_detail_${match.eventId}.json") }
            val raw = Net.get("$API/${match.seriesId}/summary?event=${match.eventId}", 25000)
                ?: Net.get("$API/${match.seriesId}/summary?event=${match.eventId}", 25000)
            if (!raw.isNullOrBlank()) {
                runCatching { cacheFile?.parentFile?.mkdirs(); cacheFile?.writeText(raw) }
                parseSummary(raw, match)
            } else {
                // offline: last cached scorecard, never invented
                parseSummary(runCatching { cacheFile?.readText() }.getOrNull(), match)
            }
        }

    fun parseSummary(raw: String?, match: SportsData.Match): MatchDetail? {
        if (raw.isNullOrBlank()) return null
        return try {
            val root = JSONObject(raw)
            val header = root.optJSONObject("header")
            val comp = header?.optJSONArray("competitions")?.optJSONObject(0)
            val notesArr = root.optJSONArray("notes")
            var toss = ""; val notes = mutableListOf<String>()
            if (notesArr != null) for (i in 0 until notesArr.length()) {
                val n = notesArr.optJSONObject(i) ?: continue
                val text = n.optString("text")
                if (n.optString("type") == "toss") toss = text
                else if (n.optString("type") in listOf("matchdays", "matchnumber") &&
                    text.isNotBlank()) notes.add(text)
            }
            var potm = ""
            val featured = comp?.optJSONObject("status")?.optJSONArray("featuredAthletes")
            if (featured != null) for (i in 0 until featured.length()) {
                val f = featured.optJSONObject(i) ?: continue
                if (f.optString("name") == "playerOfTheMatch")
                    potm = f.optJSONObject("athlete")?.optString("displayName") ?: ""
            }
            val players = mutableListOf<Player>()
            val innings = mutableListOf<Innings>()
            val rosters = root.optJSONArray("rosters")
            // team totals/extras from header competitors linescores
            val totals = HashMap<String, Pair<String, String>>()
            val comps = comp?.optJSONArray("competitors")
            if (comps != null) for (i in 0 until comps.length()) {
                val c = comps.optJSONObject(i) ?: continue
                val team = c.optJSONObject("team")?.optString("displayName") ?: ""
                val ls = c.optJSONArray("linescores")?.optJSONObject(0)
                var extras = ""
                val stats = ls?.optJSONObject("statistics")
                    ?.optJSONArray("categories")?.optJSONObject(0)?.optJSONArray("stats")
                if (stats != null) for (j in 0 until stats.length()) {
                    val s = stats.optJSONObject(j) ?: continue
                    if (s.optString("name") == "extras")
                        extras = s.optString("displayValue").ifBlank { s.optString("value") }
                }
                totals[team] = (c.optString("score")) to extras
            }
            if (rosters != null) for (t in 0 until rosters.length()) {
                val teamObj = rosters.optJSONObject(t) ?: continue
                val team = teamObj.optJSONObject("team")?.optString("displayName")
                    ?: teamObj.optString("displayName")
                val roster = teamObj.optJSONArray("roster") ?: JSONArray()
                val batting = mutableListOf<BattingRow>()
                val bowling = mutableListOf<BowlingRow>()
                val dnb = mutableListOf<String>()
                for (pi in 0 until roster.length()) {
                    val entry = roster.optJSONObject(pi) ?: continue
                    val ath = entry.optJSONObject("athlete") ?: continue
                    val name = ath.optString("displayName")
                    if (name.isBlank()) continue
                    var batStyle = ""; var bowlStyle = ""
                    val styles = ath.optJSONArray("style")
                    if (styles != null) for (s in 0 until styles.length()) {
                        val st = styles.optJSONObject(s) ?: continue
                        when (st.optString("type")) {
                            "batting" -> batStyle = st.optString("description")
                            "bowling" -> bowlStyle = st.optString("description")
                        }
                    }
                    val photo = ath.optJSONObject("headshot")?.optString("href") ?: ""
                    players.add(Player(
                        id = ath.optString("id"), name = name,
                        role = ath.optJSONObject("position")?.optString("name") ?: "",
                        battingStyle = batStyle, bowlingStyle = bowlStyle,
                        photoUrl = if (photo.contains("default-player-logo")) "" else photo,
                        captain = entry.optBoolean("captain"),
                        women = match.women, team = team,
                    ))
                    // per-innings linescores: period 1 = this team's innings
                    // batting for own team; bowling figures appear on the
                    // opposing innings period in the same linescores array.
                    val lines = entry.optJSONArray("linescores")
                    if (lines != null) for (li in 0 until lines.length()) {
                        val stats = lines.optJSONObject(li)
                            ?.optJSONObject("statistics")
                            ?.optJSONArray("categories")?.optJSONObject(0)
                            ?.optJSONArray("stats") ?: continue
                        val m = HashMap<String, String>()
                        for (j in 0 until stats.length()) {
                            val s = stats.optJSONObject(j) ?: continue
                            m[s.optString("name")] =
                                s.optString("displayValue").ifBlank { s.optString("value") }
                        }
                        val batted = m["batted"] == "true" || m["batted"] == "1" ||
                            (m["runs"]?.isNotBlank() == true && m.containsKey("ballsFaced"))
                        if (batted && m.containsKey("runs")) {
                            batting.add(BattingRow(name,
                                dismissalLabel(m["dismissalCard"] ?: ""),
                                m["runs"] ?: "", m["ballsFaced"] ?: "",
                                m["fours"] ?: "", m["sixes"] ?: "",
                                m["strikeRate"] ?: "", true))
                        } else if (m.containsKey("battingPosition") &&
                            (m["battingPosition"]?.toIntOrNull() ?: 0) > 0 && li == 0) {
                            dnb.add(name)
                        }
                        if ((m["overs"]?.isNotBlank() == true) &&
                            (m["overs"] != "0" && m["overs"] != "0.0")) {
                            bowling.add(BowlingRow(name, m["overs"] ?: "",
                                m["maidens"] ?: "", m["conceded"] ?: "",
                                m["wickets"] ?: "", m["economyRate"] ?: ""))
                        }
                    }
                }
                if (batting.isNotEmpty() || bowling.isNotEmpty()) {
                    val (total, extras) = totals[team] ?: ("" to "")
                    innings.add(Innings(team, total, extras,
                        batting.distinctBy { it.name },
                        bowling.distinctBy { it.name }, dnb.distinct()))
                }
            }
            MatchDetail(
                match = match,
                description = header?.optString("description") ?: "",
                toss = toss, playerOfMatch = potm,
                innings = innings, players = players.distinctBy { it.id + it.name },
                notes = notes,
                sourceUrl = "https://www.espncricinfo.com/series/${match.seriesId}/match-${match.eventId}",
            )
        } catch (_: Exception) { null }
    }

    /** ESPN dismissalCard is only c / "" / not out — never invent names. */
    fun dismissalLabel(raw: String): String = when (raw.trim().lowercase()) {
        "c" -> "c (caught)"; "" -> "b (bowled)"; "not out" -> "not out"
        else -> raw.trim()
    }

    /**
     * Nepal squad + recent form: aggregate rosters across the latest
     * series' Nepal match summaries (live). Returns players + per-player
     * match rows for the profile screen.
     */
    data class PlayerForm(
        val player: Player, val matchLabel: String,
        val batting: String, val bowling: String,
    )

    suspend fun fetchSquadAndForm(
        matches: List<SportsData.Match>, women: Boolean,
    ): Pair<List<Player>, Map<String, List<PlayerForm>>> = withContext(Dispatchers.IO) {
        val recent = matches.filter { it.women == women && it.eventId.isNotBlank() }
            .sortedByDescending { it.startEpochMs }.take(7)
        val details = coroutineScope {
            recent.map { m -> async { fetchDetail(m) } }.awaitAll().filterNotNull()
        }
        val squad = LinkedHashMap<String, Player>()
        val form = HashMap<String, MutableList<PlayerForm>>()
        // newest match first = latest squad
        for (d in details) {
            for (pl in d.players) {
                if (!pl.team.contains("Nepal", true)) continue
                squad.putIfAbsent(pl.id.ifBlank { pl.name }, pl)
                val bat = d.innings.firstOrNull { it.team == pl.team }
                    ?.batting?.firstOrNull { it.name == pl.name }
                val bowl = d.innings.flatMap { it.bowling }
                    .firstOrNull { it.name == pl.name }
                if (bat != null || bowl != null) {
                    form.getOrPut(pl.id.ifBlank { pl.name }) { mutableListOf() }.add(
                        PlayerForm(pl,
                            "${d.match.home} vs ${d.match.away} • ${d.match.date}",
                            bat?.let { "${it.runs} (${it.balls}b, ${it.fours}×4, ${it.sixes}×6)" } ?: "",
                            bowl?.let { "${it.wickets}/${it.conceded} (${it.overs} ov)" } ?: ""))
                }
            }
        }
        squad.values.toList() to form
    }
}

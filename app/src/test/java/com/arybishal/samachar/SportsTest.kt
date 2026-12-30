package com.arybishal.samachar

import com.arybishal.samachar.data.SportsData
import org.junit.Assert.*
import org.junit.Test

/** v1.8.0 Nepal cricket/football parsing + classification. */
class SportsTest {
    private val now = SportsData.parseInstant("2026-12-26T05:00:00Z")!!

    private fun page(nextData: String, ld: String = "") = """
        <html><head><script type="application/ld+json">$ld</script></head>
        <body><script id="__NEXT_DATA__" type="application/json">$nextData</script></body></html>
    """.trimIndent()

    @Test fun parsesUpcomingAndResultFromNextData() {
        val json = """{"props":{"matches":[
          {"objectId":111,"slug":"nepal-vs-bangladesh-1st-t20i","title":"1st T20I",
           "format":"T20I","stage":"SCHEDULED","statusText":"Match yet to begin",
           "startTime":"2027-03-26T05:15:00Z",
           "series":{"name":"Bangladesh tour of Nepal","slug":"bangladesh-in-nepal","objectId":99},
           "ground":{"name":"Mulpani Cricket Ground","town":{"name":"Kathmandu"}},
           "teams":[{"team":{"longName":"Nepal"}},{"team":{"longName":"Bangladesh"}}]},
          {"objectId":112,"slug":"nepal-vs-kuwait","title":"27th Match","format":"ODI",
           "stage":"FINISHED","statusText":"Nepal won by 210 runs",
           "startTime":"2026-12-21T04:15:00Z",
           "series":{"name":"ICC Cricket World Cup Qualifier Play-off","slug":"x","objectId":98},
           "ground":{"name":"TU Ground","town":{"name":"Kirtipur"}},
           "teams":[{"team":{"longName":"Nepal"},"scoreSummary":"279/6"},
                    {"team":{"longName":"Kuwait"},"scoreSummary":"69"}]},
          {"objectId":113,"title":"Other","startTime":"2027-01-01T00:00:00Z",
           "teams":[{"team":{"longName":"India"}},{"team":{"longName":"Australia"}}]}
        ]}}"""
        val matches = SportsData.parseCricinfo(page(json), now)
        assertEquals(2, matches.size) // non-Nepal dropped
        val up = matches.first { it.status == SportsData.Status.UPCOMING }
        assertEquals("Bangladesh", up.away); assertEquals("T20I", up.format)
        assertEquals("2027-03-26", up.date); assertEquals("11:00", up.time) // Nepal time
        assertTrue(up.venue.contains("Mulpani"))
        val res = matches.first { it.status == SportsData.Status.FINISHED }
        assertEquals("279/6", res.homeScore); assertTrue(res.nepalWon); assertFalse(res.nepalLost)
    }

    @Test fun jsonLdFallbackAndDedupe() {
        val ld = """[{"@type":"SportsEvent","name":"NEP vs BAN, 1st T20I, Bangladesh tour of Nepal",
          "startDate":"2027-03-26T05:15:00Z","location":{"name":"Mulpani"}}]"""
        val matches = SportsData.parseCricinfo(page("{}", ld), now)
        assertEquals(1, matches.size)
        assertEquals("Nepal", matches[0].home)
        assertEquals(SportsData.Status.UPCOMING, matches[0].status)
    }

    @Test fun classifyLiveFinishedUpcoming() {
        assertEquals(SportsData.Status.LIVE,
            SportsData.classify("LIVE", "Nepal 100/2", now - 3600_000, now))
        assertEquals(SportsData.Status.FINISHED,
            SportsData.classify("", "Italy won by 7 wickets", now - 86400_000, now))
        assertEquals(SportsData.Status.UPCOMING,
            SportsData.classify("", "Match yet to begin", now + 86400_000, now))
        assertEquals(SportsData.Status.UPCOMING,
            SportsData.classify("", "Match postponed", now - 86400_000, now))
    }

    @Test fun countdownAndFormat() {
        assertEquals("भोलि", SportsData.countdownLabel(now + 25 * 3600_000L, now))
        assertEquals("T20I", SportsData.guessFormat("x", "1st T20I"))
        assertEquals("ODI", SportsData.guessFormat("One-Day series", ""))
    }

    @Test fun footballParseKeepsVenueAndStart() {
        val raw = """{"events":[{"idEvent":"1","strHomeTeam":"Nepal","strAwayTeam":"Bhutan",
          "strLeague":"Friendly","dateEvent":"2027-02-01","strTime":"14:00:00",
          "strVenue":"Dasharath Stadium"}]}"""
        val m = SportsData.parseMatches(raw, played = false)
        assertEquals(1, m.size); assertEquals("football", m[0].sport)
        assertEquals("Dasharath Stadium", m[0].venue); assertTrue(m[0].startEpochMs > 0)
    }
}

class EspnSportsTest {
    @Test fun parsesScoreboardNepalOnly() {
        val cfg = com.arybishal.samachar.data.EspnSports.SeriesCfg("1554981","Bangladesh tour of Nepal",false,listOf("20270326"))
        val json = """{"events":[{"id":"1554983","date":"2027-03-26T04:15Z",
          "name":"Nepal vs Bangladesh","shortName":"NEP vs BAN",
          "competitions":[{"venue":{"fullName":"TU Ground","address":{"city":"Kirtipur"}},
            "status":{"summary":"Match yet to begin","type":{"state":"pre"}},
            "competitors":[
              {"team":{"id":"33","displayName":"Nepal"},"score":""},
              {"team":{"id":"25","displayName":"Bangladesh"},"score":""}]}]},
          {"id":"1","date":"2027-03-26T04:15Z","name":"IND vs AUS",
           "competitions":[{"status":{"summary":"","type":{"state":"pre"}},
             "competitors":[{"team":{"displayName":"India"}},
                            {"team":{"displayName":"Australia"}}]}]}]}"""
        val m = com.arybishal.samachar.data.EspnSports.parseScoreboard(json, cfg)
        assertEquals(1, m.size)
        assertEquals("10:00", m[0].time) // 04:15Z = 10:00 NPT (live-verified)
        assertEquals("1554983", m[0].eventId)
        assertTrue(m[0].venue.contains("Kirtipur"))
    }
    @Test fun mergeFeedNeverWipesCricket() {
        val old = SportsData.SportsFeed(emptyList(), emptyList(), emptyList(),
            cricketResults = listOf(SportsData.Match("a","Nepal","Kuwait","279/6","69",
                "Q","2026-12-21","09:00",true,sport="cricket")))
        val fresh = SportsData.SportsFeed(emptyList(), emptyList(),
            listOf(com.arybishal.samachar.data.NewsItem(
                id="n1", title="t", summary="", body="", link="https://x",
                imageUrl=null, sourceId="s", sourceName="S",
                category="खेलकुद", publishedAt=1L)))
        val merged = SportsData.mergeFeed(old, fresh)!!
        assertEquals(1, merged.cricketResults.size) // cricket kept
        assertEquals(1, merged.news.size)           // news updated
    }
    @Test fun discoveryParsesSearchAndWindow() {
        val e = com.arybishal.samachar.data.EspnSports
        val search = """{"results":[{"type":"league","contents":[
          {"uid":"s:200~l:24792","displayName":"Bangladesh in Nepal T20I Series 2026/27"},
          {"uid":"s:200~l:24792","displayName":"dup"}]},
          {"type":"article","contents":[{"uid":"s:200~l:1","displayName":"x"}]}]}"""
        assertEquals(listOf("24792" to "Bangladesh in Nepal T20I Series 2026/27"),
            e.parseSearchLeagues(search))
        val now = java.time.Instant.parse("2026-12-30T00:00:00Z").toEpochMilli()
        // past 150d + future 400d window, relative to today — no hardcode
        assertEquals(listOf("20261221","20270326"), e.windowDates(
            listOf("2025-01-01T00:00:00Z","2026-12-21T00:00:00Z",
                "2027-03-26T00:00:00Z","2029-01-01T00:00:00Z"), now))
        val sb = """{"leagues":[{"id":"24792","name":"Bangladesh tour of Nepal 2026/27",
          "mappings":{"cricinfo":1554981},
          "calendar":["2027-03-26T00:00:00Z","2027-03-28T00:00:00Z"]}]}"""
        val cfg = e.seriesFromScoreboard(sb, "24792", "fallback", now)!!
        assertEquals("1554981", cfg.id) // cricinfo id preferred
        assertEquals(listOf("20270326","20270328"), cfg.probeDates)
        assertEquals(false, cfg.women)
        assertTrue(e.isWomenSeries("ACC Women's Premier Cup"))
        // stale series outside window -> null (honest drop)
        assertEquals(null, e.seriesFromScoreboard(
            sb.replace("2027-03","2024-03"), "24792", "f", now))
    }
    @Test fun dismissalNeverInvented() {
        assertEquals("c (caught)",
            com.arybishal.samachar.data.EspnSports.dismissalLabel("c"))
        assertEquals("not out",
            com.arybishal.samachar.data.EspnSports.dismissalLabel("not out"))
    }
}

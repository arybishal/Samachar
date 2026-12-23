package com.arybishal.samachar

import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.OfflineLimits
import com.arybishal.samachar.data.TechData
import com.arybishal.samachar.work.pickHeadlines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TechRefreshTest {
    private fun item(id: String, title: String, sourceId: String = "techpana",
                     summary: String = "", at: Long = 1000L) = NewsItem(
        id, title, summary, "", null, "https://example.com/$id",
        sourceId, sourceId, "समाज", at)

    @Test fun intervalOptionsAreUserTimings() {
        assertEquals(listOf(25, 40, 60, 120), OfflineLimits.REFRESH_INTERVALS_MIN)
        assertEquals(120, OfflineLimits.DEFAULT_REFRESH_MIN)
        // WorkManager periodic minimum is 15 min; all options are above it
        assertTrue(OfflineLimits.REFRESH_INTERVALS_MIN.all { it >= 15 })
    }

    @Test fun invalidIntervalFallsBackToTwoHours() {
        assertEquals(120, OfflineLimits.validInterval(0))
        assertEquals(120, OfflineLimits.validInterval(15))
        assertEquals(120, OfflineLimits.validInterval(999))
        assertEquals(25, OfflineLimits.validInterval(25))
        assertEquals(40, OfflineLimits.validInterval(40))
        assertEquals(60, OfflineLimits.validInterval(60))
    }

    @Test fun intervalLabelsNepali() {
        assertEquals("२५ मिनेट", OfflineLimits.intervalLabelNp(25))
        assertEquals("४० मिनेट", OfflineLimits.intervalLabelNp(40))
        assertEquals("१ घण्टा", OfflineLimits.intervalLabelNp(60))
        assertEquals("२ घण्टा", OfflineLimits.intervalLabelNp(120))
        assertEquals("२ घण्टा", OfflineLimits.intervalLabelNp(7))
    }

    @Test fun staleFollowsChosenInterval() {
        val now = 10_000_000_000L
        assertFalse(OfflineLimits.isStaleFor(now - 24 * 60_000L, 25, now))
        assertTrue(OfflineLimits.isStaleFor(now - 25 * 60_000L, 25, now))
        assertFalse(OfflineLimits.isStaleFor(now - 90 * 60_000L, 120, now))
        assertTrue(OfflineLimits.isStaleFor(0, 40, now))
    }

    @Test fun techSourcesAreHttpsAndUnique() {
        val ids = TechData.SOURCES.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(TechData.SOURCES.size >= 6)
        for (s in TechData.SOURCES) {
            assertTrue(s.feedUrl.startsWith("https://"))
            assertTrue(s.homeUrl.startsWith("https://"))
            assertTrue(s.nameNp.isNotBlank())
        }
        // outlets without a feed stay link-only, never fake feed sources
        assertTrue(TechData.LINK_ONLY.none { (name, _) ->
            TechData.SOURCES.any { it.nameEn == name } })
        assertTrue(TechData.LINK_ONLY.all { it.second.startsWith("https://") })
    }

    @Test fun gadgetFilterPicksGadgetNews() {
        val items = listOf(
            item("a", "Redmi Note launched in Nepal", at = 3000),
            item("b", "सरकारले नयाँ नीति ल्यायो", at = 2000),
            item("c", "केही समाचार", sourceId = "gadgetsinnepal", at = 1000),
            item("d", "मोबाइल मूल्य घट्यो", at = 4000),
        )
        val gadgets = TechData.gadgetsOf(items)
        assertEquals(listOf("d", "a", "c"), gadgets.map { it.id })
        assertFalse(TechData.isGadget(items[1]))
    }

    @Test fun techCategoryForced() {
        val t = TechData.asTech(item("x", "शीर्षक"))
        assertEquals(TechData.CATEGORY, t.category)
        assertEquals("ग्याजेट्स", t.category)
    }

    @Test fun headlinesPickTenFresh() {
        val items = (1..15).map { item("h$it", "शीर्षक $it", at = it * 1000L) }
        val picked = pickHeadlines(items, emptySet())
        assertEquals(10, picked.size)
        assertEquals("h15", picked.first().id) // newest first
    }

    @Test fun headlinesDedupAndNoSpam() {
        val items = (1..12).map { item("h$it", "शीर्षक $it", at = it * 1000L) }
        val seen = (1..12).map { "h$it" }.toSet()
        assertTrue(pickHeadlines(items, seen).isEmpty()) // <3 fresh: skip
        val seenSome = (4..12).map { "h$it" }.toSet()
        val picked = pickHeadlines(items, seenSome)
        assertEquals(10, picked.size) // 3 fresh + fill to 10
        assertEquals(listOf("h3", "h2", "h1"), picked.take(3).map { it.id })
    }
}

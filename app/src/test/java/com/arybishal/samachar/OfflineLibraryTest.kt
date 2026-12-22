package com.arybishal.samachar

import androidx.work.NetworkType
import com.arybishal.samachar.data.LibraryData
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.OfflineLimits
import com.arybishal.samachar.work.AutoRefreshWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineLibraryTest {
    private fun item(id: String, cat: String, at: Long) = NewsItem(
        id, "शीर्षक $id", "सार", "", null, "https://example.com/$id",
        "src", "स्रोत", cat, at)

    @Test fun staleAfterTwoHours() {
        val now = 10_000_000_000L
        assertTrue(OfflineLimits.isStale(0, now))
        assertFalse(OfflineLimits.isStale(now - 60_000, now))
        assertTrue(OfflineLimits.isStale(now - OfflineLimits.STALE_MS, now))
    }

    @Test fun prefetchCoversLatestAndCategoriesWithinCap() {
        val items = (1..300).map { item("n$it", if (it % 50 == 0) "खेलकुद" else "समाज", it * 1000L) }
        val set = OfflineLimits.prefetchSet(items)
        assertTrue(set.size <= OfflineLimits.PREFETCH_MAX)
        assertTrue(set.any { it.id == "n300" })
        assertTrue(set.any { it.category == "खेलकुद" })
        assertEquals(set.size, set.map { it.id }.distinct().size)
    }

    @Test fun evictionExpiredOldestAndProtected() {
        val now = 100L * 24 * 3600_000
        val entries = listOf(
            OfflineLimits.CacheEntry("old", 10, now - 20L * 24 * 3600_000),
            OfflineLimits.CacheEntry("keep-bookmark", 10, now - 20L * 24 * 3600_000, true),
            OfflineLimits.CacheEntry("a", 60, now - 3000),
            OfflineLimits.CacheEntry("b", 60, now - 2000),
            OfflineLimits.CacheEntry("c", 60, now - 1000),
        )
        val plan = OfflineLimits.evictionPlan(entries, now, capBytes = 130, maxCount = 10)
        assertTrue("old" in plan)
        assertFalse("keep-bookmark" in plan)
        assertTrue("a" in plan) // oldest evicted until under cap
        assertFalse("c" in plan)
    }

    @Test fun labelsNeverPresentStaleAsFresh() {
        assertTrue(OfflineLimits.offlineLabel(0).contains("Offline"))
        assertTrue(OfflineLimits.updatedLabel(0).contains("छैन"))
        assertTrue(OfflineLimits.formatBytes(2 * 1024 * 1024).contains("MB"))
    }

    @Test fun wifiOnlyMapsToUnmetered() {
        assertEquals(NetworkType.UNMETERED, AutoRefreshWorker.networkType(true))
        assertEquals(NetworkType.CONNECTED, AutoRefreshWorker.networkType(false))
        assertEquals(2L, OfflineLimits.AUTO_REFRESH_HOURS)
    }

    @Test fun catalogueIsLicensedAndComplete() {
        val ids = LibraryData.CATALOGUE.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        for (item in LibraryData.CATALOGUE) {
            assertTrue(item.title.isNotBlank())
            assertTrue(item.author.isNotBlank())
            assertTrue(item.sourceName.isNotBlank())
            assertTrue(item.licence.contains("CC BY-SA"))
            assertTrue(item.sourceUrl.startsWith("https://ne."))
            assertTrue(item.category in LibraryData.CATEGORIES)
        }
        for (cat in LibraryData.CATEGORIES) {
            assertTrue("category $cat empty", LibraryData.byCategory(cat).isNotEmpty())
        }
        // dharma must include the verified core texts
        val dharma = LibraryData.byCategory(LibraryData.CAT_DHARMA).map { it.title }
        assertTrue(dharma.any { it.contains("गीता") })
        assertTrue(dharma.any { it.contains("रामायण") })
        assertTrue(dharma.any { it.contains("महाभारत") })
        assertTrue(dharma.any { it.contains("दुर्गा") })
    }

    @Test fun extractCleaningKeepsHeadingsAndParagraphs() {
        val paras = LibraryData.cleanExtract(
            "पहिलो अनुच्छेद यहाँ छ।\n\n== अध्याय एक ==\n\nदोस्रो अनुच्छेद।\nअझै त्यही अनुच्छेद।")
        assertTrue(paras.any { it.contains("पहिलो") })
        assertTrue(paras.any { it == "अध्याय एक" })
        assertTrue(paras.any { it.contains("दोस्रो") && it.contains("अझै") })
        assertTrue(LibraryData.cleanExtract("").isEmpty())
    }

    @Test fun dailyShlokaRotatesDeterministically() {
        val a = LibraryData.shlokaForDay(20000)
        assertEquals(a, LibraryData.shlokaForDay(20000))
        assertTrue(a.verse.isNotBlank() && a.meaning.isNotBlank() && a.ref.isNotBlank())
        val week = (0..6).map { LibraryData.shlokaForDay(20000L + it).ref }.distinct()
        assertTrue(week.size > 1)
    }
}

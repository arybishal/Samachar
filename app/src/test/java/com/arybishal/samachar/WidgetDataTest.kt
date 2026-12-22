package com.arybishal.samachar

import com.arybishal.samachar.widget.FxLine
import com.arybishal.samachar.widget.WIDGET_RASHIS
import com.arybishal.samachar.widget.WidgetCache
import com.arybishal.samachar.widget.formatFxRate
import com.arybishal.samachar.widget.formatNepseChange
import com.arybishal.samachar.widget.fxRowsForHeight
import com.arybishal.samachar.widget.isValidOpenTarget
import com.arybishal.samachar.widget.newsRowsForHeight
import com.arybishal.samachar.widget.updatedLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDataTest {

    // ---------- size thresholds ----------

    @Test fun newsRowsThresholds() {
        assertEquals(1, newsRowsForHeight(0))
        assertEquals(1, newsRowsForHeight(100))
        assertEquals(1, newsRowsForHeight(169))
        assertEquals(2, newsRowsForHeight(170))
        assertEquals(2, newsRowsForHeight(259))
        assertEquals(3, newsRowsForHeight(260))
        assertEquals(3, newsRowsForHeight(339))
        assertEquals(4, newsRowsForHeight(340))
        assertEquals(4, newsRowsForHeight(600))
    }

    @Test fun fxRowsThresholds() {
        assertEquals(2, fxRowsForHeight(0))
        assertEquals(2, fxRowsForHeight(169))
        assertEquals(3, fxRowsForHeight(170))
        assertEquals(3, fxRowsForHeight(239))
        assertEquals(4, fxRowsForHeight(240))
        assertEquals(4, fxRowsForHeight(400))
    }

    // ---------- formatting (Nepali digits) ----------

    @Test fun fxRateFormatting() {
        assertEquals("३६.५०", formatFxRate(36.5))
        assertEquals("१,२३४.५६", formatFxRate(1234.56))
        assertEquals("—", formatFxRate(0.0))
        assertEquals("—", formatFxRate(-5.0))
        assertEquals("—", formatFxRate(Double.NaN))
    }

    @Test fun nepseChangeFormatting() {
        assertEquals("▲ १२.३४ (०.४५%)", formatNepseChange(12.34, 0.45))
        assertEquals("▼ ५.०० (०.१८%)", formatNepseChange(-5.0, -0.18))
        assertEquals("— ०.०० (०.००%)", formatNepseChange(0.0, 0.0))
        // no Latin digits ever leak through
        assertFalse(formatNepseChange(1234.5, 1.25).any { it in '0'..'9' })
    }

    @Test fun updatedLabelStates() {
        val now = 1_700_000_000_000L
        assertEquals("", updatedLabel(0L, now))
        assertEquals("अपडेट: भर्खरै", updatedLabel(now - 30_000L, now))
        assertEquals("अपडेट: ५ मिनेटअघि", updatedLabel(now - 5 * 60_000L, now))
        assertEquals("अपडेट: २ घण्टाअघि", updatedLabel(now - 2 * 3600_000L, now))
    }

    // ---------- cache JSON roundtrip ----------

    @Test fun cacheJsonRoundtrip() {
        val cache = WidgetCache(
            fx = listOf(
                FxLine("AED", "युएई दिराम", 36.5),
                FxLine("QAR", "कतारी रियाल", 36.8),
            ),
            goldPerTola = 152300.0,
            goldChangePct = 0.42,
            silverPerTola = 1900.0,
            tempC = 18.4,
            weatherCode = 2,
            nepseIndex = 2712.34,
            nepseChange = -5.0,
            nepseChangePct = -0.18,
            nepseTurnover = 4_500_000_000.0,
            nepseNote = "बजार बन्द • Delayed data",
            rashifalByRashi = mapOf("मेष" to "आजको दिन राम्रो छ।", "मीन" to "धैर्य राख्नुहोस्।"),
            rashifalDate = "आजको राशिफल",
            updatedAt = 1_700_000_000_000L,
        )
        assertEquals(cache, WidgetCache.fromJson(cache.toJson()))
    }

    @Test fun cacheJsonEmptyAndCorrupt() {
        assertEquals(WidgetCache(), WidgetCache.fromJson(null))
        assertEquals(WidgetCache(), WidgetCache.fromJson(""))
        assertEquals(WidgetCache(), WidgetCache.fromJson("not json"))
        assertEquals(WidgetCache(), WidgetCache.fromJson("{}"))
        assertNull(WidgetCache.fromJson("{}").tempC)
        // null temperature survives a roundtrip as null, not 0
        val noTemp = WidgetCache(tempC = null, updatedAt = 42L)
        assertNull(WidgetCache.fromJson(noTemp.toJson()).tempC)
        assertEquals(42L, WidgetCache.fromJson(noTemp.toJson()).updatedAt)
    }

    @Test fun rashiListMatchesAppOrder() {
        assertEquals(12, WIDGET_RASHIS.size)
        assertEquals("मेष", WIDGET_RASHIS.first().name)
        assertEquals("♈", WIDGET_RASHIS.first().symbol)
        assertEquals("मीन", WIDGET_RASHIS.last().name)
        assertEquals("♓", WIDGET_RASHIS.last().symbol)
    }

    // ---------- open-target whitelist ----------

    @Test fun openTargetAcceptsKnownTargets() {
        listOf(
            "home", "rashifal", "sports", "patro", "hub",
            "route:radio", "route:share", "route:goldfx", "route:weather",
            "route:emergency", "route:remittance", "route:emergency-abroad",
            "route:health-insurance", "route:patro",
            // real article id shape: "<sourceId>:<link hash>"
            "article:onlinekhabar:-123456789",
            "article:abc",
        ).forEach { assertTrue(it, isValidOpenTarget(it)) }
    }

    @Test fun openTargetRejectsUnknownAndMalicious() {
        listOf(
            "", " ", " home", "home ", "HOME", "settings", "saved",
            "route:", "route:unknown", "route:home", "route:share/extra",
            "route:../share", "article:", "article: ", "article:a b",
            "article:a/b", "article:a\\b", "article:" + "x".repeat(201),
            "https://evil.example", "samachar://widget/news/abc",
            "home\nroute:share", "route:share?x=1",
        ).forEach { assertFalse(it, isValidOpenTarget(it)) }
        // boundary: exactly 200-char article id is allowed
        assertTrue(isValidOpenTarget("article:" + "x".repeat(200)))
    }
}

package com.arybishal.samachar

import com.arybishal.samachar.ui.GlassConfig
import com.arybishal.samachar.ui.GlassLogic
import com.arybishal.samachar.ui.GlassTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassTest {
    @Test fun realBlurNeedsOnApi31AndBackdrop() {
        // v2.0.1 emergency: real blur disabled entirely (launch safety)
        assertFalse(GlassLogic.useRealBlur(true, 31, true))
        assertFalse(GlassLogic.useRealBlur(true, 35, true))
        assertFalse(GlassLogic.useRealBlur(false, 35, true)) // kill-switch
        assertFalse(GlassLogic.useRealBlur(true, 30, true))  // API<31 fallback tint
        assertFalse(GlassLogic.useRealBlur(true, 26, true))
        assertFalse(GlassLogic.useRealBlur(true, 35, false)) // in-content = tint
    }
    @Test fun lensNeedsApi33() {
        assertFalse(GlassLogic.useLens(true, 32, true))
        assertFalse(GlassLogic.useLens(true, 33, true)) // v2.0.1 lens disabled with blur
        assertFalse(GlassLogic.useLens(false, 35, true))
    }
    @Test fun intensityClamped() {
        assertEquals(0.4f, GlassLogic.clampIntensity(0.1f), 0.001f)
        assertEquals(1.6f, GlassLogic.clampIntensity(9f), 0.001f)
        assertEquals(1f, GlassLogic.clampIntensity(Float.NaN), 0.001f)
        assertEquals(1f, GlassConfig().clampedIntensity, 0.001f)
        assertTrue(GlassConfig().enabled)
    }
    @Test fun tintAlphaReadableWhenOff() {
        assertEquals(GlassTokens.CardAlpha, GlassLogic.tintAlpha(true, GlassTokens.CardAlpha), 0.001f)
        assertEquals(0.97f, GlassLogic.tintAlpha(false, GlassTokens.CardAlpha), 0.001f)
    }
    @Test fun kitTokensUnchanged() {
        assertEquals(0.62f, GlassTokens.SurfaceAlpha, 0.001f)
        assertEquals(0.94f, GlassTokens.FallbackAlpha, 0.001f)
        assertEquals(0.96f, GlassTokens.CardAlpha, 0.001f)
        assertEquals(0.92f, GlassTokens.PanelAlpha, 0.001f)
        assertEquals(0.94f, GlassTokens.ChipAlpha, 0.001f)
        assertEquals(0.97f, GlassTokens.DialogAlpha, 0.001f)
        assertEquals(10f, GlassTokens.BlurRadius.value, 0.001f)
        assertEquals(24f, GlassTokens.LensHeight.value, 0.001f)
        assertEquals(36f, GlassTokens.LensAmount.value, 0.001f)
        assertEquals(31, GlassTokens.MinBlurApi)
        assertEquals(33, GlassTokens.MinLensApi)
    }
    @Test fun blurScalesWithIntensity() {
        assertEquals(20f, GlassLogic.blurPx(10f, 1f, 2f), 0.001f)
        assertEquals(32f, GlassLogic.blurPx(10f, 1.6f, 2f), 0.001f)
        assertEquals(8f, GlassLogic.blurPx(10f, 0.4f, 2f), 0.001f)
    }
}

class MorningGateTest {
    @Test fun wifiGate() {
        val D = com.arybishal.samachar.work.MorningGate.Decision::class.java
        assertEquals(D.getField("RUN").get(null),
            com.arybishal.samachar.work.MorningGate.decide(true, 7, "", "2026-12-27", true))
        // no WiFi at 7: never delete, wait
        assertEquals(D.getField("WAIT_WIFI").get(null),
            com.arybishal.samachar.work.MorningGate.decide(true, 7, "", "2026-12-27", false))
        // already done today
        assertEquals(D.getField("SKIP_DONE_TODAY").get(null),
            com.arybishal.samachar.work.MorningGate.decide(true, 8, "2026-12-27", "2026-12-27", true))
        // outside morning window / disabled
        assertEquals(D.getField("SKIP_OUTSIDE_WINDOW").get(null),
            com.arybishal.samachar.work.MorningGate.decide(true, 15, "", "2026-12-27", true))
        assertEquals(D.getField("SKIP_DISABLED").get(null),
            com.arybishal.samachar.work.MorningGate.decide(false, 7, "", "2026-12-27", true))
    }
    @Test fun delayUntil7am() {
        val at6 = java.time.LocalDateTime.of(2026, 12, 27, 6, 0)
        assertEquals(3600_000L,
            com.arybishal.samachar.work.MorningGate.delayUntilNext7am(at6))
        val at8 = java.time.LocalDateTime.of(2026, 12, 27, 8, 0)
        assertEquals(23 * 3600_000L,
            com.arybishal.samachar.work.MorningGate.delayUntilNext7am(at8))
    }
}

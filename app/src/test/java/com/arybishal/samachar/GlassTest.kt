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
        assertFalse(GlassLogic.useRealBlur(true, 31, true)) // v1.9.1 launch fix: blur removed
        assertFalse(GlassLogic.useRealBlur(true, 35, true)) // v1.9.1 launch fix: blur removed
        assertFalse(GlassLogic.useRealBlur(false, 35, true)) // kill-switch
        assertFalse(GlassLogic.useRealBlur(true, 30, true))  // API<31 fallback tint
        assertFalse(GlassLogic.useRealBlur(true, 26, true))
        assertFalse(GlassLogic.useRealBlur(true, 35, false)) // in-content = tint
    }
    @Test fun lensNeedsApi33() {
        assertFalse(GlassLogic.useLens(true, 32, true))
        assertFalse(GlassLogic.useLens(true, 33, true)) // v1.9.1: no lens without blur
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
        assertEquals(0.42f, GlassTokens.SurfaceAlpha, 0.001f)
        assertEquals(0.78f, GlassTokens.FallbackAlpha, 0.001f)
        assertEquals(0.66f, GlassTokens.CardAlpha, 0.001f)
        assertEquals(0.72f, GlassTokens.PanelAlpha, 0.001f)
        assertEquals(0.58f, GlassTokens.ChipAlpha, 0.001f)
        assertEquals(0.94f, GlassTokens.DialogAlpha, 0.001f)
        assertEquals(10f, GlassTokens.BlurRadius.value, 0.001f)
        assertEquals(20f, GlassTokens.LensHeight.value, 0.001f)
        assertEquals(28f, GlassTokens.LensAmount.value, 0.001f)
        assertEquals(31, GlassTokens.MinBlurApi)
        assertEquals(33, GlassTokens.MinLensApi)
    }
    @Test fun blurScalesWithIntensity() {
        assertEquals(20f, GlassLogic.blurPx(10f, 1f, 2f), 0.001f)
        assertEquals(32f, GlassLogic.blurPx(10f, 1.6f, 2f), 0.001f)
        assertEquals(8f, GlassLogic.blurPx(10f, 0.4f, 2f), 0.001f)
    }
}

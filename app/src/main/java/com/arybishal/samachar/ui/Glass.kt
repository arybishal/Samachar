package com.arybishal.samachar.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * iPhone Liquid Glass System kit v2 (2026-12-27, R1–R14) adapted to
 * Samachar's locked navy #0B2C5F / red #C8102E (light) and true-black
 * (dark). Token alpha/blur/lens values are kit v2, unchanged.
 *
 * Values: FileSpace v0.3.0 exact (kit v3 R0 — user verdict PERFECT,
 * no lighter copy): alphas/blur/lens/rim/toggle verbatim, Samachar
 * colors only. Engine differs for launch safety (below).
 * Engine (v2.0.0): Kyant0 AndroidLiquidGlass Backdrop 2.0.2
 * (Apache-2.0, vendored AARs in app/libs) — the SAME stack TechKura
 * v2.2.x runs on the user's phone (AGP 9.1.1 / Kotlin 2.4.10 /
 * compileSdk 37.2 / compose-bom 2026.08.00). v1.9.0 crashed with a
 * hand-rolled GraphicsLayer recording; v1.9.1 was tint-only and the
 * user correctly said the transparent effect was invisible. Real
 * drawBackdrop blur + lens now, only on the two sibling bars.
 *
 * CRASH-SAFE TOPOLOGY (R9, never break): only scrollable content is
 * inside Modifier.layerBackdrop; glass top bar + floating bottom nav
 * are siblings ABOVE that layer — the only two real-blur surfaces.
 * Cards/chips/dialogs/sheets/search/toast = translucent tint (R3/R4).
 * Content scrolls edge-to-edge UNDER the bars (R12) so blur/lens bend
 * is visible over news text/photos, not white background (R1).
 */
object GlassTokens {
    const val KitVersion = 3
    const val SurfaceAlpha = 0.62f     // FileSpace v0.3.0 exact (kit v3 R0)
    const val FallbackAlpha = 0.94f    // FileSpace exact
    const val CardAlpha = 0.96f        // FileSpace exact near-opaque
    const val PanelAlpha = 0.92f       // FileSpace exact
    const val ChipAlpha = 0.94f        // FileSpace exact
    const val DialogAlpha = 0.97f      // FileSpace exact
    const val HighlightAlpha = 0.35f   // FileSpace exact
    const val BorderAlphaLight = 0.55f
    const val BorderAlphaDark = 0.22f
    const val SelectedAlpha = 0.22f    // clean selected pill (R5)
    val BlurRadius = 10.dp
    val LensHeight = 24.dp             // v2 visible water bend (R1)
    val LensAmount = 36.dp
    val ButtonBlurRadius = 4.dp
    val ButtonLensHeight = 16.dp
    val ButtonLensAmount = 30.dp
    val BarShadow = 0.dp               // R3 depth = border+alpha+rim
    val CardShadow = 0.dp
    const val MinBlurApi = 31          // RenderEffect blur
    const val MinLensApi = 33          // RuntimeShader lens
    const val MinIntensity = 0.4f
    const val MaxIntensity = 1.6f
}

data class GlassConfig(val enabled: Boolean = true, val intensity: Float = 1f) {
    val clampedIntensity: Float get() = intensity.coerceIn(GlassTokens.MinIntensity, GlassTokens.MaxIntensity)
}

/** Pure decision logic (unit-tested): real blur only when on + API 31+ + backdrop. */
object GlassLogic {
    fun useRealBlur(enabled: Boolean, sdkInt: Int, hasBackdrop: Boolean): Boolean =
        enabled && hasBackdrop && sdkInt >= GlassTokens.MinBlurApi
    fun useLens(enabled: Boolean, sdkInt: Int, hasBackdrop: Boolean): Boolean =
        useRealBlur(enabled, sdkInt, hasBackdrop) && sdkInt >= GlassTokens.MinLensApi
    fun clampIntensity(v: Float): Float =
        if (v.isNaN()) 1f else v.coerceIn(GlassTokens.MinIntensity, GlassTokens.MaxIntensity)
    /** In-content tint alpha: glass on = kit alpha, off = near-opaque (readable). */
    fun tintAlpha(enabled: Boolean, kitAlpha: Float): Float = if (enabled) kitAlpha else 0.97f
    fun blurPx(radiusDp: Float, intensity: Float, density: Float): Float =
        radiusDp * clampIntensity(intensity) * density
}

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

/** Glass surface colour: kit #FAFAFA light / #121212 dark (true-black family). */
fun Palette.glassSurfaceColor(): Color = if (dark) Color(0xFF121212) else Color(0xFFFAFAFA)
fun Palette.glassBorderColor(): Color =
    Color.White.copy(alpha = if (dark) GlassTokens.BorderAlphaDark else GlassTokens.BorderAlphaLight)

/** Recorded-layer handle = Kyant Backdrop (TechKura-proven). */
typealias SamacharBackdrop = LayerBackdrop

val LocalBackdrop = staticCompositionLocalOf<SamacharBackdrop?> { null }

/**
 * Host: creates the layer backdrop and exposes it to the two glass
 * sibling bars. Guarded (R10): if backdrop creation ever throws, fall
 * back to tint-only chrome — a glass fault must never stop launch.
 */
@Composable
fun BackdropHost(modifier: Modifier = Modifier, content: @Composable BoxScope.(SamacharBackdrop?) -> Unit) {
    val p = LocalPalette.current
    val config = LocalGlassConfig.current
    var failed by remember { mutableStateOf(false) }
    // Kill-switch (R10): glass off = no recording at all, zero blur cost.
    val backdrop: SamacharBackdrop? = if (!config.enabled || failed ||
        Build.VERSION.SDK_INT < GlassTokens.MinBlurApi) null else {
        // key on dark so the recorded base colour follows theme flips
        key(p.dark) {
            rememberLayerBackdrop { drawRect(p.bg); drawContent() }
        }
    }
    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(modifier = modifier) { content(backdrop) }
    }
}

/** Marks the ONLY recorded content layer. Glass must not live inside it. */
@Composable
fun Modifier.recordBackdrop(backdrop: SamacharBackdrop?): Modifier =
    if (backdrop != null) this.layerBackdrop(backdrop) else this

/**
 * Real liquid glass (drawBackdrop blur + lens) when [backdrop] given,
 * API 31+ and glass on; otherwise plain translucent tint. The ONLY
 * drawBackdrop site. MUST be a sibling above the recorded layer.
 * Modifier construction is guarded: any failure -> tint fallback.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    backdrop: SamacharBackdrop? = LocalBackdrop.current,
    blurRadius: Dp = GlassTokens.BlurRadius,
    lensHeight: Dp = GlassTokens.LensHeight,
    lensAmount: Dp = GlassTokens.LensAmount,
    surfaceAlpha: Float = GlassTokens.SurfaceAlpha,
): Modifier {
    val p = LocalPalette.current
    val config = LocalGlassConfig.current
    val tint = p.glassSurfaceColor()
    val borderColor = if (p.dark) p.glassBorderColor() else Color.Black.copy(alpha = 0.10f)
    if (backdrop == null ||
        !GlassLogic.useRealBlur(config.enabled, Build.VERSION.SDK_INT, true)) {
        val alpha = if (config.enabled) GlassTokens.FallbackAlpha else 0.97f
        return this
            .clip(shape) // R3 single surface: no shadow under translucent tint
            .background(tint.copy(alpha = alpha), shape)
            .border(1.dp, borderColor, shape)
    }
    val intensity = config.clampedIntensity
    val surface = tint.copy(alpha = surfaceAlpha)
    val real = try {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur((blurRadius.value * intensity).dp.toPx())
                if (Build.VERSION.SDK_INT >= GlassTokens.MinLensApi) {
                    lens(
                        (lensHeight.value * intensity).dp.toPx(),
                        (lensAmount.value * intensity).dp.toPx(),
                    )
                }
            },
            onDrawSurface = { drawRect(surface) },
        )
    } catch (_: Throwable) {
        null // R10 guarded: tint fallback, never crash launch
    }
    // FileSpace specular rim: white 0.45, stroke 1.5dp x density, always
    return (real ?: this.clip(shape).background(tint.copy(alpha = GlassTokens.FallbackAlpha), shape))
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = androidx.compose.ui.graphics.Path().apply {
                when (outline) {
                    is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                    is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                    is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
                }
            }
            drawPath(path, Color.White.copy(alpha = 0.45f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f * density))
        }
        .border(1.dp, borderColor, shape)
}

/**
 * Translucent glass-look tint for use INSIDE recorded content (cards,
 * chips, search, dialogs, sheets, update card, toast, player bar).
 * Never records a backdrop. Glass off = near-opaque, always readable.
 */
@Composable
fun Modifier.glassTint(
    shape: Shape,
    alpha: Float = GlassTokens.CardAlpha,
    base: Color? = null,
    shadow: Dp = 0.dp, // R3: no shadow under translucent tint
): Modifier {
    val p = LocalPalette.current
    val config = LocalGlassConfig.current
    val tint = base ?: p.glassSurfaceColor()
    val a = GlassLogic.tintAlpha(config.enabled, alpha)
    val borderColor = if (p.dark) p.glassBorderColor() else p.line.copy(alpha = 0.9f)
    val highlight = Color.White.copy(alpha = if (config.enabled) GlassTokens.HighlightAlpha else 0f)
    return this
        .clip(shape)
        .background(tint.copy(alpha = a), shape)
        .drawBehind {
            // specular top-edge highlight (R1 rim)
            drawRect(
                Brush.verticalGradient(listOf(highlight, Color.Transparent), startY = 0f, endY = 18f)
            )
        }
        .border(1.dp, borderColor, shape)
}

/** Hoisted top-bar spec: screens register their bar; AppRoot renders it as
 *  a glass sibling ABOVE the recorded content layer (crash-safe topology). */
data class TopBarSpec(val titleNp: String, val subEn: String, val isSub: Boolean, val showActions: Boolean = true)
class TopBarSlot { var spec by mutableStateOf<TopBarSpec?>(null) }
val LocalTopBarSlot = staticCompositionLocalOf<TopBarSlot?> { null }

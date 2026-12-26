package com.arybishal.samachar.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * iPhone Liquid Glass System (user's LiquidGlassKit, extracted from Luma
 * Gallery v0.2.0) adapted to Samachar's locked navy #0B2C5F / red #C8102E
 * (light) and true-black (dark). Token alpha/blur/lens values are the
 * kit's, unchanged.
 *
 * Engine note (honest): Kyant0 Backdrop 2.0.2 (Apache-2.0) needs
 * compileSdk 37.2 + Compose UI 1.13 + Kotlin 2.4.21. This build VM has
 * SDK platform 37.0 only and Samachar builds on AGP 8.7.3 / Compose 1.7,
 * so — exactly as MUVI Plus handled it — real blur here is the platform
 * recorded-layer path (GraphicsLayer + RenderEffect blur, API 31+) with
 * the same tokens and crash-safe topology. Edge lensing is approximated
 * with a scaled edge pass + specular highlight, not true refraction.
 * Credit: LiquidGlassKit (Bishal's kit); Backdrop © Kyant0, Apache-2.0.
 */
object GlassTokens {
    const val SurfaceAlpha = 0.42f     // tint rect over real blur
    const val FallbackAlpha = 0.78f    // plain translucent fallback
    const val CardAlpha = 0.66f        // in-content cards (tint, no backdrop)
    const val PanelAlpha = 0.72f       // panels / toast / player bar
    const val ChipAlpha = 0.58f        // chips / search field
    const val DialogAlpha = 0.90f      // dialogs/sheets/menus (separate windows)
    const val HighlightAlpha = 0.35f   // top edge highlight
    const val BorderAlphaLight = 0.55f
    const val BorderAlphaDark = 0.22f
    const val SelectedAlpha = 0.88f
    val BlurRadius = 10.dp
    val LensHeight = 20.dp
    val LensAmount = 28.dp
    val ButtonBlurRadius = 4.dp
    val ButtonLensHeight = 12.dp
    val ButtonLensAmount = 24.dp
    val BarShadow = 12.dp
    val CardShadow = 3.dp
    const val MinBlurApi = 31          // RenderEffect blur
    const val MinLensApi = 33          // lens edge pass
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

/**
 * Recorded content layer handle. CRASH-SAFE TOPOLOGY (never break): glass
 * elements are siblings ABOVE the recorded content, never inside it.
 * At most two real-blur surfaces per screen (Samachar: top bar + bottom
 * nav). Cards/chips/dialogs/search/toast use translucent tint.
 */
class SamacharBackdrop internal constructor(val layer: GraphicsLayer) {
    var contentPosition: IntOffset = IntOffset.Zero
}

val LocalBackdrop = staticCompositionLocalOf<SamacharBackdrop?> { null }

@Composable
fun rememberSamacharBackdrop(): SamacharBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { SamacharBackdrop(layer) }
}

@Composable
fun BackdropHost(modifier: Modifier = Modifier, content: @Composable BoxScope.(SamacharBackdrop) -> Unit) {
    val backdrop = rememberSamacharBackdrop()
    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(modifier = modifier) { content(backdrop) }
    }
}

/**
 * Marks the ONLY recorded content layer. Glass must not live inside it.
 * Kill-switch: glass off (or API < 31) = plain content, zero recording cost.
 */
@Composable
fun Modifier.recordBackdrop(backdrop: SamacharBackdrop): Modifier {
    val config = LocalGlassConfig.current
    if (!GlassLogic.useRealBlur(config.enabled, Build.VERSION.SDK_INT, true)) return this
    return this
        .onGloballyPositioned { backdrop.contentPosition = it.positionInRoot().roundOffset() }
        .drawWithContent {
            runCatching {
                backdrop.layer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                    this@drawWithContent.drawContent()
                }
            }
            drawContent()
        }
}

private fun Offset.roundOffset() = IntOffset(x.roundToInt(), y.roundToInt())

/**
 * Real liquid glass when [backdrop] is given, API 31+ and glass is on;
 * otherwise plain translucent tint (FallbackAlpha, or near-opaque when
 * glass is switched off). The only place the recorded layer is drawn.
 * MUST be used on a sibling above the recorded layer, never inside it.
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
    val borderColor = if (p.dark) p.glassBorderColor() else p.line.copy(alpha = 0.9f)
    if (!GlassLogic.useRealBlur(config.enabled, Build.VERSION.SDK_INT, backdrop != null)) {
        val alpha = if (config.enabled) GlassTokens.FallbackAlpha else 0.97f
        return this
            .shadow(GlassTokens.BarShadow, shape, clip = false)
            .clip(shape)
            .background(tint.copy(alpha = alpha), shape)
            .border(1.dp, borderColor, shape)
    }
    val bd = backdrop!!
    var glassPosition by remember { mutableStateOf(IntOffset.Zero) }
    val intensity = config.clampedIntensity
    val highlight = Color.White.copy(alpha = GlassTokens.HighlightAlpha)
    return this
        .onGloballyPositioned { glassPosition = it.positionInRoot().roundOffset() }
        .shadow(GlassTokens.BarShadow, shape, clip = false)
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = Path().apply {
                when (outline) {
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            clipPath(path) {
                runCatching {
                    bd.layer.renderEffect = androidx.compose.ui.graphics.BlurEffect(
                        blurRadius.toPx() * intensity, blurRadius.toPx() * intensity,
                        androidx.compose.ui.graphics.TileMode.Clamp,
                    )
                    val dx = (bd.contentPosition.x - glassPosition.x).toFloat()
                    val dy = (bd.contentPosition.y - glassPosition.y).toFloat()
                    withTransform({ translate(dx, dy) }) { drawLayer(bd.layer) }
                    // Edge-lensing approximation (API 33+): scaled pass bends
                    // content near the rim; lens tokens scale the bend.
                    if (GlassLogic.useLens(config.enabled, Build.VERSION.SDK_INT, true)) {
                        val bend = 1f + (lensAmount.value * intensity / 1000f)
                        withTransform({
                            translate(size.width / 2f, size.height / 2f)
                            scale(bend, bend, Offset.Zero)
                            translate(-size.width / 2f + dx, -size.height / 2f + dy)
                        }) { drawLayer(bd.layer) }
                    }
                }
                drawRect(tint.copy(alpha = surfaceAlpha))
                drawRect(
                    Brush.verticalGradient(
                        listOf(highlight, Color.Transparent),
                        startY = 0f, endY = lensHeight.toPx() * intensity,
                    )
                )
            }
            drawContent()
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
    shadow: Dp = 0.dp, // no shadow under translucent tint: avoids offset grey double-surface frame
): Modifier {
    val p = LocalPalette.current
    val config = LocalGlassConfig.current
    val tint = base ?: p.glassSurfaceColor()
    val a = GlassLogic.tintAlpha(config.enabled, alpha)
    val borderColor = if (p.dark) p.glassBorderColor() else p.line.copy(alpha = 0.9f)
    val highlight = Color.White.copy(alpha = if (config.enabled) GlassTokens.HighlightAlpha else 0f)
    return this
        .shadow(shadow, shape, clip = false)
        .clip(shape)
        .background(tint.copy(alpha = a), shape)
        .drawBehind {
            // specular top-edge highlight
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

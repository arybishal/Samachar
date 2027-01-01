package com.arybishal.samachar.ui

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn

/** v2.0.5 skills batch: one motion vocabulary for the whole app.
 *  UI animation <300ms, ease-out, transform/opacity only. */
object MotionTokens {
    const val PressMs = 120
    const val FastMs = 140
    const val StandardMs = 180
    const val SlowMs = 250
    const val PressScale = 0.97f
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    fun <T> tweenOut(ms: Int = StandardMs) = tween<T>(ms, easing = EaseOut)
    fun <T> springSettle() = spring<T>(dampingRatio = 0.85f, stiffness = 500f)
}

/** Reduced motion: system animator duration scale = 0 (developer/accessibility
 *  setting). Read once per composition tree; gentler, not broken. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) { false }
    }
}

/** Press feedback scale 0.97 on pointer-down (transform only).
 *  Pair with the same interactionSource as the clickable. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) MotionTokens.PressScale else 1f,
        animationSpec = MotionTokens.tweenOut(MotionTokens.PressMs),
        label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Clickable + press-scale + role/label semantics in one modifier.
 *  Replaces bare .clickable across the app (v2.0.5 A3/G1). */
@Composable
fun Modifier.pressClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    label: String? = null,
    selectedState: Boolean? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    var m = this.pressScale(source, enabled)
    if (label != null || role != null || selectedState != null) {
        m = m.semantics {
            if (label != null) contentDescription = label
            if (role != null) this.role = role
            if (selectedState != null) selected = selectedState
        }
    }
    return m.clickable(
        interactionSource = source, indication = ripple(),
        enabled = enabled, role = role, onClick = onClick,
    )
}

/** Minimum 48dp touch target height without changing visual size much. */
fun Modifier.minTouchHeight(): Modifier = this.heightIn(min = 48.dp)

/** Haptic commit feedback (no permission; respects system setting). */
@Composable
fun rememberHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) {
        { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {} }
    }
}

/** Tabular numbers: digits keep width while values tick (clock/NEPSE/FX). */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")

/** Nepali TalkBack labels for every icon kind. */
fun iconLabel(kind: IconKind): String = when (kind) {
    IconKind.HOME -> "गृह"
    IconKind.SUN -> "राशिफल / उज्यालो मोड"
    IconKind.GLOBE -> "वेब"
    IconKind.BOOKMARK -> "सुरक्षित"
    IconKind.SETTINGS -> "सेटिङ"
    IconKind.SEARCH -> "समाचार खोज्नुहोस्"
    IconKind.BELL -> "सूचना"
    IconKind.BACK -> "पछाडि जानुहोस्"
    IconKind.MOON -> "राति मोड"
    IconKind.SHARE -> "सेयर गर्नुहोस्"
    IconKind.LISTEN -> "समाचार सुन्नुहोस्"
    IconKind.REFRESH -> "रिफ्रेस गर्नुहोस्"
    IconKind.SHIELD -> "सुरक्षा"
    IconKind.CLOCK -> "समय"
    IconKind.CHEVRON -> "अगाडि"
    IconKind.CHECK -> "भयो"
    IconKind.STAR -> "मनपर्ने"
    IconKind.X -> "बन्द गर्नुहोस्"
    IconKind.EXTERNAL -> "Original मा खोल्नुहोस्"
    IconKind.RADIO -> "रेडियो"
    IconKind.TV -> "टिभी"
    IconKind.CALENDAR -> "पात्रो"
    IconKind.GRID -> "उपयोगी"
    IconKind.PLAY -> "चलाउनुहोस्"
    IconKind.PAUSE -> "रोक्नुहोस्"
    IconKind.HEART -> "मनपर्ने"
    IconKind.PHONE -> "फोन गर्नुहोस्"
    IconKind.CHART -> "शेयर बजार"
    IconKind.CONVERT -> "रूपान्तरण"
    IconKind.LAYERS -> "तह"
    IconKind.PLUS -> "थप्नुहोस्"
    IconKind.TRASH -> "मेटाउनुहोस्"
    IconKind.TROPHY -> "खेलकुद"
    IconKind.WALLET -> "पैसा"
    IconKind.PLANE -> "उडान"
    IconKind.DOC -> "कागजात"
    IconKind.ALERT -> "सावधानी"
}

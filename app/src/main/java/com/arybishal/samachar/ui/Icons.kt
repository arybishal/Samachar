package com.arybishal.samachar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind { HOME, SUN, GLOBE, BOOKMARK, SETTINGS, SEARCH, BELL, BACK, MOON, SHARE, LISTEN, REFRESH, SHIELD, CLOCK, CHEVRON, CHECK, STAR, X, EXTERNAL, RADIO, TV, CALENDAR, GRID, PLAY, PAUSE, HEART, PHONE, CHART, CONVERT, LAYERS, PLUS, TRASH, TROPHY, WALLET, PLANE, DOC, ALERT }

/** Prototype-style stroke line icons (24 viewBox, ~2.1 stroke, round caps). */
@Composable
fun SIcon(kind: IconKind, color: Color, size: Dp = 23.dp, filled: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val w = 2.1f * s
        val stroke = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, p(x1, y1), p(x2, y2), w, StrokeCap.Round)
        fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) {
            if (fill) drawCircle(color, r * s, p(cx, cy)) else drawCircle(color, r * s, p(cx, cy), style = stroke)
        }
        fun path(fill: Boolean = false, block: Path.() -> Unit) {
            val path = Path().apply(block)
            if (fill) drawPath(path, color) else drawPath(path, color, style = stroke)
        }
        when (kind) {
            IconKind.HOME -> path {
                moveTo(4f * s, 11f * s); lineTo(12f * s, 4f * s); lineTo(20f * s, 11f * s)
                moveTo(6f * s, 9.5f * s); lineTo(6f * s, 20f * s); lineTo(18f * s, 20f * s); lineTo(18f * s, 9.5f * s)
                moveTo(10f * s, 20f * s); lineTo(10f * s, 14.5f * s); lineTo(14f * s, 14.5f * s); lineTo(14f * s, 20f * s)
            }
            IconKind.SUN -> {
                circle(12f, 12f, 4f)
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    line(12f + 6.2f * cos(a).toFloat(), 12f + 6.2f * sin(a).toFloat(),
                        12f + 8.6f * cos(a).toFloat(), 12f + 8.6f * sin(a).toFloat())
                }
            }
            IconKind.GLOBE -> {
                circle(12f, 12f, 8.5f)
                drawArc(color, 90f, 180f, false, p(7.5f, 3.5f), Size(9f * s, 17f * s), style = stroke)
                drawArc(color, 270f, 180f, false, p(7.5f, 3.5f), Size(9f * s, 17f * s), style = stroke)
                line(3.5f, 12f, 20.5f, 12f)
            }
            IconKind.BOOKMARK -> path(fill = filled) {
                moveTo(7f * s, 4f * s); lineTo(17f * s, 4f * s); lineTo(17f * s, 20f * s)
                lineTo(12f * s, 16.2f * s); lineTo(7f * s, 20f * s); close()
            }
            IconKind.SETTINGS -> {
                circle(12f, 12f, 3.2f)
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    line(12f + 6.4f * cos(a).toFloat(), 12f + 6.4f * sin(a).toFloat(),
                        12f + 8.8f * cos(a).toFloat(), 12f + 8.8f * sin(a).toFloat())
                }
            }
            IconKind.SEARCH -> { circle(10.5f, 10.5f, 6.5f); line(15.5f, 15.5f, 20.5f, 20.5f) }
            IconKind.BELL -> path {
                moveTo(6f * s, 16f * s); lineTo(6f * s, 11f * s)
                cubicTo(6f * s, 7.5f * s, 8.5f * s, 5f * s, 12f * s, 5f * s)
                cubicTo(15.5f * s, 5f * s, 18f * s, 7.5f * s, 18f * s, 11f * s)
                lineTo(18f * s, 16f * s); lineTo(20f * s, 18.5f * s); lineTo(4f * s, 18.5f * s); close()
                moveTo(10f * s, 21f * s); quadraticBezierTo(12f * s, 22.2f * s, 14f * s, 21f * s)
            }
            IconKind.BACK -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
            IconKind.CHEVRON -> { line(9f, 5f, 16f, 12f); line(16f, 12f, 9f, 19f) }
            IconKind.MOON -> path {
                moveTo(20f * s, 14.5f * s)
                cubicTo(17.5f * s, 17f * s, 13f * s, 18f * s, 9.5f * s, 15.5f * s)
                cubicTo(6f * s, 13f * s, 5.5f * s, 8f * s, 8.5f * s, 4.5f * s)
                cubicTo(9.5f * s, 8f * s, 11f * s, 11f * s, 14f * s, 12.8f * s)
                cubicTo(16f * s, 14f * s, 18.2f * s, 14.4f * s, 20f * s, 14.5f * s)
                close()
            }
            IconKind.SHARE -> {
                circle(6f, 12f, 2.6f); circle(17.5f, 5.5f, 2.6f); circle(17.5f, 18.5f, 2.6f)
                line(8.4f, 10.8f, 15.1f, 6.7f); line(8.4f, 13.2f, 15.1f, 17.3f)
            }
            IconKind.LISTEN -> path {
                moveTo(4f * s, 10f * s); lineTo(8f * s, 10f * s); lineTo(14f * s, 5f * s)
                lineTo(14f * s, 19f * s); lineTo(8f * s, 14f * s); lineTo(4f * s, 14f * s); close()
                moveTo(17f * s, 9f * s); quadraticBezierTo(19.5f * s, 12f * s, 17f * s, 15f * s)
            }
            IconKind.REFRESH -> {
                drawArc(color, -40f, 290f, false, p(4.5f, 4.5f), Size(15f * s, 15f * s), style = stroke)
                path { moveTo(19.5f * s, 4f * s); lineTo(19.5f * s, 8.5f * s); lineTo(15f * s, 8.5f * s) }
            }
            IconKind.SHIELD -> path {
                moveTo(12f * s, 3.5f * s); lineTo(19f * s, 6f * s); lineTo(19f * s, 11f * s)
                cubicTo(19f * s, 16f * s, 16f * s, 19f * s, 12f * s, 20.5f * s)
                cubicTo(8f * s, 19f * s, 5f * s, 16f * s, 5f * s, 11f * s)
                lineTo(5f * s, 6f * s); close()
                moveTo(9f * s, 11.5f * s); lineTo(11.2f * s, 13.7f * s); lineTo(15f * s, 9.8f * s)
            }
            IconKind.CLOCK -> { circle(12f, 12f, 8.5f); line(12f, 7.5f, 12f, 12f); line(12f, 12f, 15.5f, 14f) }
            IconKind.CHECK -> path { moveTo(5f * s, 12.5f * s); lineTo(10f * s, 17.5f * s); lineTo(19f * s, 6.5f * s) }
            IconKind.X -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
            IconKind.STAR -> path(fill = filled) {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 8.6f else 3.6f
                    val a = -PI / 2 + i * PI / 5
                    val x = 12f + r * cos(a).toFloat(); val y = 12f + r * sin(a).toFloat()
                    if (i == 0) moveTo(x * s, y * s) else lineTo(x * s, y * s)
                }
                close()
            }
            IconKind.EXTERNAL -> path {
                moveTo(10f * s, 5f * s); lineTo(5f * s, 5f * s); lineTo(5f * s, 19f * s); lineTo(19f * s, 19f * s); lineTo(19f * s, 14f * s)
                moveTo(14f * s, 5f * s); lineTo(19f * s, 5f * s); lineTo(19f * s, 10f * s)
                moveTo(19f * s, 5f * s); lineTo(11f * s, 13f * s)
            }
            IconKind.RADIO -> {
                circle(12f, 13f, 2.2f, fill = true)
                drawArc(color, 180f, 90f, false, p(6.5f, 7.5f), Size(11f * s, 11f * s), style = stroke)
                drawArc(color, 270f, 90f, false, p(6.5f, 7.5f), Size(11f * s, 11f * s), style = stroke)
                drawArc(color, 180f, 90f, false, p(3.5f, 4.5f), Size(17f * s, 17f * s), style = stroke)
                drawArc(color, 270f, 90f, false, p(3.5f, 4.5f), Size(17f * s, 17f * s), style = stroke)
                line(12f, 15.5f, 12f, 20.5f); line(8f, 20.5f, 16f, 20.5f)
            }
            IconKind.TV -> {
                path { moveTo(4f * s, 7f * s); lineTo(20f * s, 7f * s); lineTo(20f * s, 18f * s); lineTo(4f * s, 18f * s); close() }
                line(8f, 3.5f, 12f, 7f); line(16f, 3.5f, 12f, 7f); line(9f, 21f, 15f, 21f)
                path(fill = true) { moveTo(10.5f * s, 10f * s); lineTo(15f * s, 12.5f * s); lineTo(10.5f * s, 15f * s); close() }
            }
            IconKind.CALENDAR -> {
                path { moveTo(4.5f * s, 6f * s); lineTo(19.5f * s, 6f * s); lineTo(19.5f * s, 20f * s); lineTo(4.5f * s, 20f * s); close() }
                line(4.5f, 10f, 19.5f, 10f); line(8f, 3.5f, 8f, 7.5f); line(16f, 3.5f, 16f, 7.5f)
                circle(8.5f, 14f, 1f, fill = true); circle(12f, 14f, 1f, fill = true); circle(15.5f, 14f, 1f, fill = true)
                circle(8.5f, 17.2f, 1f, fill = true); circle(12f, 17.2f, 1f, fill = true)
            }
            IconKind.GRID -> {
                path { moveTo(4.5f * s, 4.5f * s); lineTo(10.5f * s, 4.5f * s); lineTo(10.5f * s, 10.5f * s); lineTo(4.5f * s, 10.5f * s); close() }
                path { moveTo(13.5f * s, 4.5f * s); lineTo(19.5f * s, 4.5f * s); lineTo(19.5f * s, 10.5f * s); lineTo(13.5f * s, 10.5f * s); close() }
                path { moveTo(4.5f * s, 13.5f * s); lineTo(10.5f * s, 13.5f * s); lineTo(10.5f * s, 19.5f * s); lineTo(4.5f * s, 19.5f * s); close() }
                path { moveTo(13.5f * s, 13.5f * s); lineTo(19.5f * s, 13.5f * s); lineTo(19.5f * s, 19.5f * s); lineTo(13.5f * s, 19.5f * s); close() }
            }
            IconKind.PLAY -> path(fill = true) {
                moveTo(8f * s, 5f * s); lineTo(19f * s, 12f * s); lineTo(8f * s, 19f * s); close()
            }
            IconKind.PAUSE -> { line(8.5f, 5f, 8.5f, 19f); line(15.5f, 5f, 15.5f, 19f) }
            IconKind.HEART -> path(fill = filled) {
                moveTo(12f * s, 20f * s)
                cubicTo(5f * s, 15f * s, 3.5f * s, 11f * s, 5.5f * s, 7.5f * s)
                cubicTo(7f * s, 5f * s, 10.5f * s, 5f * s, 12f * s, 8f * s)
                cubicTo(13.5f * s, 5f * s, 17f * s, 5f * s, 18.5f * s, 7.5f * s)
                cubicTo(20.5f * s, 11f * s, 19f * s, 15f * s, 12f * s, 20f * s)
                close()
            }
            IconKind.PHONE -> path {
                moveTo(6f * s, 3.5f * s); lineTo(9.5f * s, 3.5f * s); lineTo(11f * s, 8f * s)
                lineTo(8.8f * s, 10f * s)
                cubicTo(10f * s, 13f * s, 12.5f * s, 15.5f * s, 15.5f * s, 16.7f * s)
                lineTo(17.5f * s, 14.5f * s); lineTo(20.5f * s, 16f * s); lineTo(20.5f * s, 19.5f * s)
                cubicTo(14f * s, 20.5f * s, 4.5f * s, 11f * s, 6f * s, 3.5f * s)
                close()
            }
            IconKind.CHART -> {
                line(4f, 4f, 4f, 20f); line(4f, 20f, 20.5f, 20f)
                path { moveTo(6.5f * s, 16f * s); lineTo(10f * s, 11f * s); lineTo(13f * s, 13.5f * s); lineTo(18f * s, 7f * s) }
                path { moveTo(14.5f * s, 7f * s); lineTo(18f * s, 7f * s); lineTo(18f * s, 10.5f * s) }
            }
            IconKind.CONVERT -> {
                path { moveTo(5f * s, 8f * s); lineTo(17f * s, 8f * s) }
                path { moveTo(14f * s, 5f * s); lineTo(17.5f * s, 8f * s); lineTo(14f * s, 11f * s) }
                path { moveTo(19f * s, 16f * s); lineTo(7f * s, 16f * s) }
                path { moveTo(10f * s, 13f * s); lineTo(6.5f * s, 16f * s); lineTo(10f * s, 19f * s) }
            }
            IconKind.LAYERS -> {
                path { moveTo(12f * s, 4f * s); lineTo(20.5f * s, 8.5f * s); lineTo(12f * s, 13f * s); lineTo(3.5f * s, 8.5f * s); close() }
                path { moveTo(4.5f * s, 13f * s); lineTo(12f * s, 17f * s); lineTo(19.5f * s, 13f * s) }
                path { moveTo(4.5f * s, 17f * s); lineTo(12f * s, 21f * s); lineTo(19.5f * s, 17f * s) }
            }
            IconKind.TROPHY -> {
                path { moveTo(7f * s, 4f * s); lineTo(17f * s, 4f * s); lineTo(17f * s, 9f * s)
                    cubicTo(17f * s, 13f * s, 14.8f * s, 15f * s, 12f * s, 15f * s)
                    cubicTo(9.2f * s, 15f * s, 7f * s, 13f * s, 7f * s, 9f * s); close() }
                path { moveTo(7f * s, 6f * s); cubicTo(4.5f * s, 6f * s, 4f * s, 10f * s, 7.2f * s, 11f * s) }
                path { moveTo(17f * s, 6f * s); cubicTo(19.5f * s, 6f * s, 20f * s, 10f * s, 16.8f * s, 11f * s) }
                line(12f, 15f, 12f, 18f); line(8.5f, 20.5f, 15.5f, 20.5f); line(9.5f, 18f, 14.5f, 18f)
            }
            IconKind.WALLET -> {
                path { moveTo(4f * s, 7f * s); lineTo(18f * s, 7f * s)
                    cubicTo(19.7f * s, 7f * s, 20.5f * s, 8f * s, 20.5f * s, 9.5f * s)
                    lineTo(20.5f * s, 17f * s); cubicTo(20.5f * s, 18.7f * s, 19.7f * s, 19.5f * s, 18f * s, 19.5f * s)
                    lineTo(5f * s, 19.5f * s); cubicTo(3.8f * s, 19.5f * s, 3.5f * s, 18.7f * s, 3.5f * s, 17.5f * s)
                    lineTo(3.5f * s, 6f * s); cubicTo(3.5f * s, 4.8f * s, 4.2f * s, 4.5f * s, 5.5f * s, 4.5f * s)
                    lineTo(17f * s, 4.5f * s) }
                circle(16.5f, 13.5f, 1.4f, fill = true)
            }
            IconKind.PLANE -> path {
                moveTo(3f * s, 12f * s); lineTo(21f * s, 4f * s); lineTo(15f * s, 20f * s)
                lineTo(11.5f * s, 14.5f * s); close()
                moveTo(11.5f * s, 14.5f * s); lineTo(21f * s, 4f * s)
            }
            IconKind.DOC -> path {
                moveTo(7f * s, 3.5f * s); lineTo(14f * s, 3.5f * s); lineTo(18f * s, 7.5f * s)
                lineTo(18f * s, 20.5f * s); lineTo(7f * s, 20.5f * s); close()
                moveTo(14f * s, 3.5f * s); lineTo(14f * s, 8f * s); lineTo(18f * s, 8f * s)
                moveTo(9.5f * s, 12.5f * s); lineTo(15.5f * s, 12.5f * s)
                moveTo(9.5f * s, 16f * s); lineTo(15.5f * s, 16f * s)
            }
            IconKind.ALERT -> {
                path { moveTo(12f * s, 4f * s); lineTo(21f * s, 19.5f * s); lineTo(3f * s, 19.5f * s); close() }
                line(12f, 10f, 12f, 14.5f); circle(12f, 17f, 0.9f, fill = true)
            }
            IconKind.PLUS -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            IconKind.TRASH -> {
                line(4.5f, 6.5f, 19.5f, 6.5f); line(9.5f, 6.5f, 9.5f, 4f); line(14.5f, 6.5f, 14.5f, 4f)
                line(9.5f, 4f, 14.5f, 4f)
                path { moveTo(6.5f * s, 6.5f * s); lineTo(7.5f * s, 20f * s); lineTo(16.5f * s, 20f * s); lineTo(17.5f * s, 6.5f * s) }
                line(10f, 10f, 10.4f, 16.5f); line(14f, 10f, 13.6f, 16.5f)
            }

        }
    }
}
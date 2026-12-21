package com.arybishal.samachar.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

/**
 * Patro section (user reference screenshot, own Samachar artwork, no ads):
 * Nepali-numeral wall clock with live time + today's gate/bar,
 * month calendar grid (gate, tithi, small AD date, Saturday/holiday red,
 * today highlighted), month prev/next, festival/holiday list.
 */
@Composable
fun PatroScreen(state: AppState, onBack: (() -> Unit)? = null) {
    val p = LocalPalette.current
    val today = remember { LocalDate.now(ZoneId.of("Asia/Kathmandu")) }
    val todayBsDate = remember { adToBs(today) }
    var year by remember { mutableStateOf(todayBsDate.year) }
    var month by remember { mutableStateOf(todayBsDate.month) }

    Column(Modifier.fillMaxSize()) {
        if (onBack != null) {
            SubBar("पात्रो", "PATRO", onBack)
        } else {
            AppBar(state, "पात्रो", "PATRO")
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 26.dp)) {
            item {
                // clock card
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(if (p.dark) p.soft else SamacharColors.Blue)
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("समाचार पात्रो", fontFamily = SerifDevanagari,
                        fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    NepaliClock(todayBsDate)
                    Spacer(Modifier.height(10.dp))
                    Text("${npNum(todayBsDate.year)} • ${adDateLine(today)}", fontFamily = Mukta,
                        fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.85f))
                    PatroData.tithiFor(today)?.let { t ->
                        Text(t, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp, color = Color.White)
                    }
                }
                Spacer(Modifier.height(16.dp))

                // month calendar
                Column(
                    Modifier.fillMaxWidth().border(1.5.dp, p.line, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp)).background(p.card),
                ) {
                    // red month header
                    Row(
                        Modifier.fillMaxWidth().background(SamacharColors.Red)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)).clickable {
                                if (month == 1) { month = 12; year-- } else month--
                            }, contentAlignment = Alignment.Center) {
                            Text("‹", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp, color = Color.White)
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${BS_MONTHS[month - 1]} ${npNum(year)}", fontFamily = SerifDevanagari,
                                fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, color = Color.White)
                            val firstAd = bsToAd(BsDate(year, month, 1))
                            val lastAd = bsToAd(BsDate(year, month, bsMonthLength(year, month)))
                            Text("${npDigits(adDateLine(firstAd))} – ${npDigits(adDateLine(lastAd))}",
                                fontFamily = Mukta, fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.88f))
                        }
                        Box(Modifier.size(38.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)).clickable {
                                if (month == 12) { month = 1; year++ } else month++
                            }, contentAlignment = Alignment.Center) {
                            Text("›", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp, color = Color.White)
                        }
                    }
                    // weekday header
                    Row(Modifier.fillMaxWidth().background(SamacharColors.Blue)
                        .padding(vertical = 7.dp)) {
                        listOf("आइत", "सोम", "मंगल", "बुध", "बिहि", "शुक्र", "शनि").forEachIndexed { i, d ->
                            Text(d, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp, textAlign = TextAlign.Center,
                                color = if (i == 6) Color(0xFFFFB3C0) else Color.White,
                                modifier = Modifier.weight(1f))
                        }
                    }
                    // grid
                    val firstAd = bsToAd(BsDate(year, month, 1))
                    val startOffset = weekdayIndex(firstAd)
                    val days = bsMonthLength(year, month)
                    val cells = (0 until startOffset).map { 0 } + (1..days).toList()
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val day = week.getOrNull(i) ?: 0
                                Box(Modifier.weight(1f)) {
                                    if (day > 0) {
                                        val ad = bsToAd(BsDate(year, month, day))
                                        val isToday = ad == today
                                        val holiday = PatroData.holidayFor(BsDate(year, month, day))
                                        val isSat = i == 6
                                        Column(
                                            Modifier.fillMaxWidth().heightIn(min = 58.dp)
                                                .padding(2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(when {
                                                    isToday -> SamacharColors.Red
                                                    holiday != null -> SamacharColors.BadgeSoft
                                                    else -> Color.Transparent
                                                })
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            if (isToday) {
                                                Text("आज", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.sp, color = Color.White)
                                            }
                                            Text(npNum(day), fontFamily = Mukta,
                                                fontWeight = FontWeight.ExtraBold, fontSize = 19.sp,
                                                color = when {
                                                    isToday -> Color.White
                                                    isSat || holiday != null -> SamacharColors.Red
                                                    else -> p.blue
                                                })
                                            val tithi = PatroData.tithiFor(ad)
                                            if (tithi != null) {
                                                Text(tithi.substringAfterLast(" ").take(8), fontFamily = Mukta,
                                                    fontSize = 9.5.sp, maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (isToday) Color.White else p.muted)
                                            }
                                            Text(npNum(ad.dayOfMonth), fontFamily = Mukta, fontSize = 10.sp,
                                                color = if (isToday) Color.White.copy(alpha = 0.9f)
                                                    else SamacharColors.Red.copy(alpha = 0.75f))
                                        }
                                    }
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionHead("${BS_MONTHS[month - 1]} महिनाका चाडपर्व / बिदा")
                Spacer(Modifier.height(10.dp))
                val monthEvents = PatroData.eventsInMonth(year, month)
                if (monthEvents.isEmpty()) {
                    Text("यस महिनामा सूचीबद्ध चाडपर्व/बिदा छैन।", fontFamily = Mukta, color = p.muted)
                } else {
                    monthEvents.forEach { (bs, name) ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp)).background(p.soft)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                                .background(SamacharColors.Red), contentAlignment = Alignment.Center) {
                                Text(npNum(bs.day), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp, color = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp, color = p.ink)
                                Text("${bs.formatNp()} • ${weekdayNp(bsToAd(bs))} • ${npDigits(adDateLine(bsToAd(bs)))}",
                                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(PatroData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
            }
        }
    }
}

@Composable
private fun NepaliClock(todayBsDate: BsDate) {
    var now by remember { mutableStateOf(LocalTime.now(ZoneId.of("Asia/Kathmandu"))) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalTime.now(ZoneId.of("Asia/Kathmandu")); delay(1000) }
    }
    val swing = rememberInfiniteTransition(label = "pendulum")
    val swingAngle by swing.animateFloat(-14f, 14f,
        infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "swing")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(232.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension / 2
                // rim + face (own Samachar artwork: blue rim, white face, red accents)
                drawCircle(SamacharColors.Blue2, r, c)
                drawCircle(Color(0xFFD9A441), r * 0.94f, c)
                drawCircle(Color.White, r * 0.88f, c)
                // minute ticks
                for (i in 0 until 60) {
                    val a = Math.toRadians(i * 6.0 - 90)
                    val long = i % 5 == 0
                    val r1 = r * if (long) 0.78f else 0.82f
                    val r2 = r * 0.86f
                    drawLine(
                        if (long) SamacharColors.Ink else SamacharColors.Muted,
                        Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()),
                        Offset(c.x + r2 * cos(a).toFloat(), c.y + r2 * sin(a).toFloat()),
                        strokeWidth = if (long) 3.2f else 1.6f, cap = StrokeCap.Round,
                    )
                }
                // hands
                val hourA = Math.toRadians(((now.hour % 12) + now.minute / 60.0) * 30 - 90)
                val minA = Math.toRadians((now.minute + now.second / 60.0) * 6 - 90)
                val secA = Math.toRadians(now.second * 6.0 - 90)
                drawLine(SamacharColors.Ink, c,
                    Offset(c.x + r * 0.48f * cos(hourA).toFloat(), c.y + r * 0.48f * sin(hourA).toFloat()),
                    strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(SamacharColors.Blue, c,
                    Offset(c.x + r * 0.68f * cos(minA).toFloat(), c.y + r * 0.68f * sin(minA).toFloat()),
                    strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(SamacharColors.Red, c,
                    Offset(c.x + r * 0.76f * cos(secA).toFloat(), c.y + r * 0.76f * sin(secA).toFloat()),
                    strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawCircle(SamacharColors.Red, 7f, c)
                drawCircle(Color.White, 3f, c)
            }
            // Nepali numerals १२..११
            val numerals = listOf("१२", "१", "२", "३", "४", "५", "६", "७", "८", "९", "१०", "११")
            numerals.forEachIndexed { i, n ->
                val a = Math.toRadians(i * 30.0 - 90)
                val radius = 84.dp
                Box(
                    Modifier.offset(
                        x = (radius.value * cos(a)).dp,
                        y = (radius.value * sin(a)).dp,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(n, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp, color = SamacharColors.Ink)
                }
            }
            // date pill inside clock
            Column(
                Modifier.align(Alignment.Center).offset(y = 42.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Color.White)
                    .border(1.5.dp, SamacharColors.Red, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${todayBsDate.monthName} ${npNum(todayBsDate.day)}", fontFamily = Mukta,
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = SamacharColors.Red)
                Text(weekdayNp(), fontFamily = Mukta, fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp, color = SamacharColors.Ink)
            }
        }
        // pendulum
        Canvas(Modifier.size(width = 90.dp, height = 54.dp)) {
            val top = Offset(size.width / 2, 0f)
            val a = Math.toRadians(90.0 + swingAngle)
            val len = size.height * 0.82f
            val bob = Offset(top.x + len * cos(a).toFloat(), top.y + len * sin(a).toFloat())
            drawLine(Color(0xFFD9A441), top, bob, strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFD9A441), 11f, bob)
        }
        Text(
            npDigits(String.format(java.util.Locale.US, "%d:%02d:%02d", now.hour, now.minute, now.second)) +
                " (नेपाल समय)",
            fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}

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
        LazyColumn(state = state.listState("patro"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp)) {
            item {
                // Prototype A (user-selected 2026-12-22): blue date card +
                // small Nepali analog clock right, tithi pill
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(if (p.dark) Color(0xFF111111) else SamacharColors.Blue)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(weekdayNp(today), fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.82f))
                        Text("${npNum(todayBsDate.day)} ${todayBsDate.monthName}",
                            fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                            fontSize = 40.sp, lineHeight = 44.sp, color = Color.White)
                        Text("${npNum(todayBsDate.year)} वि.सं. • ${npDigits(adDateLine(today))}",
                            fontFamily = Mukta, fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.88f))
                        PatroData.tithiFor(today)?.let { t ->
                            Spacer(Modifier.height(9.dp))
                            Box(Modifier.clip(RoundedCornerShape(999.dp))
                                .background(SamacharColors.Red)
                                .padding(horizontal = 11.dp, vertical = 4.dp)) {
                                Text(t, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp, color = Color.White)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LiveClockText()
                    }
                    Spacer(Modifier.width(12.dp))
                    SmallNepaliClock()
                }
                Spacer(Modifier.height(16.dp))

                // month calendar
                Column(
                    Modifier.fillMaxWidth()
                        .glassTint(RoundedCornerShape(20.dp), GlassTokens.CardAlpha),
                ) {
                    // red month header
                    Row(
                        Modifier.fillMaxWidth().background(p.card)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape)
                            .background(p.soft).pressClickable {
                                if (month == 1) { month = 12; year-- } else month--
                            }, contentAlignment = Alignment.Center) {
                            Text("‹", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp, color = p.blue)
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${BS_MONTHS[month - 1]} ${npNum(year)}", fontFamily = SerifDevanagari,
                                fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, color = p.blue)
                            val firstAd = bsToAd(BsDate(year, month, 1))
                            val lastAd = bsToAd(BsDate(year, month, bsMonthLength(year, month)))
                            Text("${npDigits(adDateLine(firstAd))} – ${npDigits(adDateLine(lastAd))}",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                        Box(Modifier.size(38.dp).clip(CircleShape)
                            .background(p.soft).pressClickable {
                                if (month == 12) { month = 1; year++ } else month++
                            }, contentAlignment = Alignment.Center) {
                            Text("›", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp, color = p.blue)
                        }
                    }
                    // weekday header
                    Row(Modifier.fillMaxWidth().background(p.soft)
                        .padding(vertical = 7.dp)) {
                        listOf("आइत", "सोम", "मंगल", "बुध", "बिहि", "शुक्र", "शनि").forEachIndexed { i, d ->
                            Text(d, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp, textAlign = TextAlign.Center,
                                color = if (i == 6) SamacharColors.Red else p.muted,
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
                                                .background(if (holiday != null && !isToday)
                                                    SamacharColors.BadgeSoft else Color.Transparent)
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(Modifier.size(34.dp).clip(CircleShape)
                                                .background(if (isToday) SamacharColors.Red
                                                    else Color.Transparent),
                                                contentAlignment = Alignment.Center) {
                                                Text(npNum(day), fontFamily = Mukta,
                                                    fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                                                    color = when {
                                                        isToday -> Color.White
                                                        isSat || holiday != null -> SamacharColors.Red
                                                        else -> p.ink
                                                    })
                                            }
                                            val tithi = PatroData.tithiFor(ad)
                                            if (tithi != null) {
                                                Text(tithi.substringAfterLast(" ").take(8), fontFamily = Mukta,
                                                    fontSize = 9.5.sp, maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = p.muted)
                                            }
                                            Text(npNum(ad.dayOfMonth), fontFamily = Mukta, fontSize = 10.sp,
color = SamacharColors.Red.copy(alpha = 0.75f))
                                        }
                                    }
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionHead("आउँदै गरेको बिदा — ${BS_MONTHS[month - 1]}")
                Spacer(Modifier.height(10.dp))
                val monthEvents = PatroData.eventsInMonth(year, month)
                if (monthEvents.isEmpty()) {
                    Text("यस महिनामा सूचीबद्ध चाडपर्व/बिदा छैन।", fontFamily = Mukta, color = p.muted)
                } else {
                    monthEvents.forEach { (bs, name) ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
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
private fun LiveClockText() {
    var now by remember { mutableStateOf(LocalTime.now(ZoneId.of("Asia/Kathmandu"))) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalTime.now(ZoneId.of("Asia/Kathmandu")); delay(1000) }
    }
    Text(npDigits(String.format(java.util.Locale.US, "%d:%02d:%02d", now.hour, now.minute, now.second)) +
        " नेपाल समय",
        fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp, style = TabularNumbers,
        color = Color.White.copy(alpha = 0.9f))
}

/** Small Nepali-numeral analog clock (Prototype A, right side of date card). */
@Composable
private fun SmallNepaliClock() {
    var now by remember { mutableStateOf(LocalTime.now(ZoneId.of("Asia/Kathmandu"))) }
    LaunchedEffect(Unit) {
        while (true) { now = LocalTime.now(ZoneId.of("Asia/Kathmandu")); delay(1000) }
    }
    Box(Modifier.size(104.dp).clip(CircleShape).background(Color.White),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            drawCircle(Color(0xFFEEF3FA), r * 0.96f, c)
            drawCircle(Color.White, r * 0.88f, c)
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0 - 90)
                drawLine(SamacharColors.Muted,
                    Offset(c.x + r * 0.78f * cos(a).toFloat(), c.y + r * 0.78f * sin(a).toFloat()),
                    Offset(c.x + r * 0.85f * cos(a).toFloat(), c.y + r * 0.85f * sin(a).toFloat()),
                    strokeWidth = 2.4f, cap = StrokeCap.Round)
            }
            val hourA = Math.toRadians(((now.hour % 12) + now.minute / 60.0) * 30 - 90)
            val minA = Math.toRadians((now.minute + now.second / 60.0) * 6 - 90)
            val secA = Math.toRadians(now.second * 6.0 - 90)
            drawLine(SamacharColors.Blue, c,
                Offset(c.x + r * 0.46f * cos(hourA).toFloat(), c.y + r * 0.46f * sin(hourA).toFloat()),
                strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(SamacharColors.Blue2, c,
                Offset(c.x + r * 0.66f * cos(minA).toFloat(), c.y + r * 0.66f * sin(minA).toFloat()),
                strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(SamacharColors.Red, c,
                Offset(c.x + r * 0.74f * cos(secA).toFloat(), c.y + r * 0.74f * sin(secA).toFloat()),
                strokeWidth = 2f, cap = StrokeCap.Round)
            drawCircle(SamacharColors.Red, 4.5f, c)
        }
        listOf("१२" to 0, "३" to 3, "६" to 6, "९" to 9).forEach { (n, i) ->
            val a = Math.toRadians(i * 30.0 - 90)
            Box(Modifier.offset(x = (36 * cos(a)).dp, y = (36 * sin(a)).dp),
                contentAlignment = Alignment.Center) {
                Text(n, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp, color = SamacharColors.Blue)
            }
        }
    }
}

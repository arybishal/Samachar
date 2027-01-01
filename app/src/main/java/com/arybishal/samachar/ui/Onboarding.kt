package com.arybishal.samachar.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.npNum
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class Slide(
    val icon: IconKind, val badge: String, val title: String, val body: String,
    val points: List<String>,
)

private val SLIDES = listOf(
    Slide(IconKind.HOME, "विज्ञापन छैन", "ताजा समाचार,\nविज्ञापन बिना",
        "नेपालका शीर्ष पोर्टलका समाचार एउटै app मा — पूरा समाचार app मै पढ्नुहोस्, स्रोत र Original link सहित।",
        listOf("OnlineKhabar, Setopati, BBC Nepali लगायत", "पूरा समाचार ads-free reader मा", "सुन्नुहोस् (TTS) र bookmark")),
    Slide(IconKind.TROPHY, "खेलकुद", "नेपालको खेल,\nएकै ठाउँमा",
        "Cricket, football र अन्य खेलको fixture, नतिजा र ताजा खेल समाचार — अनुमानित score कहिल्यै छैन।",
        listOf("नेपाल football fixture / result", "Hamrokhelkud + portal खेल समाचार", "Cricket live आधिकारिक link")),
    Slide(IconKind.CALENDAR, "पात्रो • राशिफल", "पात्रो र राशिफल,\nहरेक बिहान",
        "नेपाली मिति, तिथि, चाडपर्व र सरकारी बिदा सहितको पात्रो, अनि तपाईंको राशिको दैनिक राशिफल।",
        listOf("नेपाली घडी सहितको नयाँ पात्रो", "१२ राशिको दैनिक राशिफल", "बिहान ७ बजे सारांश सूचना")),
    Slide(IconKind.WALLET, "परदेशी साथी", "विदेशमा हुनेका लागि\nउपयोगी tools",
        "Remittance, तलब/overtime, खर्च र बचत, document म्याद reminder — सबै category-wise, एउटै ठाउँमा।",
        listOf("पैसा पठाउने हिसाब (fee सहित)", "Passport / visa म्याद reminder", "श्रम, भन्सार र सरकारी योजना")),
    Slide(IconKind.BELL, "सूचना • Emergency", "ठूलो घटना छुट्दैन,\nEmergency तयार",
        "Breaking र आपतकालीन समाचारको भरपर्दो सूचना, अनि विदेश र नेपालका emergency नम्बर tap गरेर call।",
        listOf("धेरै portal ले पुष्टि गरेपछि मात्र alert", "दूतावास + emergency directory", "Quiet Hours तपाईंको नियन्त्रणमा")),
)

/** First-open feature intro (item 27): 5 slides, swipe, dots, skip/next/start.
 *  Shown once; re-viewable from Settings. Samachar blue/red, no yellowish. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val p = LocalPalette.current
    val pager = rememberPagerState(pageCount = { SLIDES.size })
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    Box(Modifier.fillMaxSize().background(p.bg)) {
        // soft blue/red glow backdrop
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(SamacharColors.Blue.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.75f),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.85f, size.height * 0.08f))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(SamacharColors.Red.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.05f, size.height * 0.92f),
                    radius = size.width * 0.7f),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.05f, size.height * 0.92f))
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("समाचार", fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp, color = p.blue2)
                    Text("SAMACHAR", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp, letterSpacing = 3.sp, color = SamacharColors.Red)
                }
                if (page < SLIDES.lastIndex) {
                    Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { onDone() }
                        .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("छोड्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, color = p.muted)
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
                val slide = SLIDES[i]
                val offset = (pager.currentPage - i) + pager.currentPageOffsetFraction
                val reduced = rememberReducedMotion()
                val scale by animateFloatAsState(
                    if (reduced || abs(offset) < 0.5f) 1f else 0.92f, MotionTokens.tweenOut(MotionTokens.SlowMs), label = "slideScale")
                Column(
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale; scaleY = scale
                        alpha = 1f - abs(offset).coerceIn(0f, 1f) * 0.45f
                    }.padding(top = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    // illustration medallion
                    Box(contentAlignment = Alignment.Center) {
                        Box(Modifier.size(196.dp).clip(CircleShape)
                            .background(Brush.linearGradient(
                                listOf(SamacharColors.Blue, SamacharColors.Blue2))))
                        Box(Modifier.size(164.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f)))
                        Box(Modifier.size(126.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center) {
                            SIcon(slide.icon, SamacharColors.Blue, 62.dp)
                        }
                        Box(Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 2.dp)
                            .clip(RoundedCornerShape(999.dp)).background(SamacharColors.Red)
                            .padding(horizontal = 13.dp, vertical = 6.dp)) {
                            Text(slide.badge, fontFamily = Mukta,
                                fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp,
                                color = Color.White)
                        }
                    }
                    Spacer(Modifier.height(30.dp))
                    Text(slide.title, fontFamily = SerifDevanagari,
                        fontWeight = FontWeight.ExtraBold, fontSize = 31.sp,
                        lineHeight = 40.sp, color = p.ink, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(slide.body, fontFamily = Mukta, fontSize = 15.5.sp,
                        lineHeight = 24.sp, color = p.muted, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp))
                    Spacer(Modifier.height(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        slide.points.forEach { point ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(22.dp).clip(CircleShape)
                                    .background(SamacharColors.Green.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center) {
                                    SIcon(IconKind.CHECK, SamacharColors.Green, 13.dp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(point, fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp, color = p.ink)
                            }
                        }
                    }
                }
            }
            // progress dots
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                SLIDES.indices.forEach { i ->
                    val active = i == page
                    val dotScale by animateFloatAsState(if (active) 1f else 0.3f,
                        MotionTokens.tweenOut(MotionTokens.SlowMs), label = "dot")
                    val c by animateColorAsState(
                        if (active) SamacharColors.Red else p.line,
                        MotionTokens.tweenOut(MotionTokens.SlowMs), label = "dotC")
                    // fixed 30dp track, scaleX only (no layout animation), 48dp target
                    Box(Modifier.padding(horizontal = 3.5.dp).size(width = 30.dp, height = 48.dp)
                        .pressClickable(label = "पृष्ठ ${npNum(i + 1)}") { scope.launch { pager.animateScrollToPage(i) } },
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.width(30.dp).height(9.dp)
                            .graphicsLayer { scaleX = dotScale }
                            .clip(RoundedCornerShape(999.dp)).background(c))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(
                    listOf(SamacharColors.Blue, SamacharColors.Blue2)))
                .pressClickable {
                    if (page < SLIDES.lastIndex)
                        scope.launch { pager.animateScrollToPage(page + 1) }
                    else onDone()
                }.padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                Text(if (page < SLIDES.lastIndex) "अर्को  ›" else "सुरु गरौं",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp, color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Text("${npNum(page + 1)} / ${npNum(SLIDES.size)}", fontFamily = Mukta,
                fontSize = 12.5.sp, color = p.muted,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(22.dp))
        }
    }
}

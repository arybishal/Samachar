@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*

/**
 * v1.5.0 Gadgets + Nepal Tech (user request 2026-12-23).
 * Gadgets: gadget news/reviews from Nepali tech outlets + phone prices.
 * Nepal Tech: Nepali tech bloggers/channels, source-wise, full article
 * in the normal reader (source credit + Original link), bodies cached
 * offline by SyncEngine like all news. Outlets without a working feed
 * (GadgetByte Nepal, TechLekh) are honest link-only cards.
 */
@Composable
fun GadgetsScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit) =
    TechListScreen(state, gadgetsOnly = true, onBack, onRefresh)

@Composable
fun NepalTechScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit) =
    TechListScreen(state, gadgetsOnly = false, onBack, onRefresh)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TechListScreen(state: AppState, gadgetsOnly: Boolean,
                           onBack: () -> Unit, onRefresh: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var sourceFilter by remember { mutableStateOf("सबै") }
    val all = if (gadgetsOnly) TechData.gadgetsOf(state.techNews) else state.techNews
    val shown = if (sourceFilter == "सबै") all
        else all.filter { it.sourceName == sourceFilter }
    val sourcesPresent = remember(state.techNews) {
        TechData.SOURCES.map { it.nameNp }.filter { name ->
            state.techNews.any { it.sourceName == name }
        }
    }

    Column(Modifier.fillMaxSize()) {
        SubBar(if (gadgetsOnly) "ग्याजेट्स" else "नेपाल टेक",
            if (gadgetsOnly) "GADGETS" else "NEPAL TECH", onBack)
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = state.refreshing, onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(state = state.listState(if (gadgetsOnly) "gadgets" else "nepaltech"),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp)) {
                item {
                    Text(
                        if (gadgetsOnly)
                            "नेपाली tech स्रोतबाट gadget समाचार/review — पूरा पढ्न मिल्ने, offline पनि सुरक्षित।"
                        else
                            "नेपालका tech blogger/channel का समाचार, स्रोत अनुसार — पूरा समाचार app मै, offline पनि।",
                        fontFamily = Mukta, fontSize = 13.5.sp, lineHeight = 20.sp, color = p.muted)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(OfflineLimits.updatedLabel(TechData.cacheAt(state.prefs)),
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.clip(RoundedCornerShape(999.dp)).background(p.soft)
                            .clickable { onRefresh() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SIcon(IconKind.REFRESH, p.blue2, 15.dp)
                                Spacer(Modifier.width(5.dp))
                                Text("सबै रिफ्रेस", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp, color = p.blue2)
                            }
                        }
                    }
                    if (gadgetsOnly) {
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(p.heroCard)
                            .clickable { state.navigate("phoneprice") }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center) {
                                SIcon(IconKind.PHONE, Color.White, 24.dp)
                            }
                            Spacer(Modifier.width(13.dp))
                            Column(Modifier.weight(1f)) {
                                Text("मोबाइल मूल्य (नेपाल)", fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp,
                                    color = Color.White)
                                Text("brand/price filter, तुलना, daily update",
                                    fontFamily = Mukta, fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.85f))
                            }
                            SIcon(IconKind.CHEVRON, Color.White, 20.dp)
                        }
                    }
                    if (!gadgetsOnly && sourcesPresent.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryChip("सबै", sourceFilter == "सबै") { sourceFilter = "सबै" }
                            sourcesPresent.forEach { name ->
                                CategoryChip(name, sourceFilter == name) { sourceFilter = name }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    SectionHead(if (gadgetsOnly) "ताजा ग्याजेट समाचार" else "ताजा टेक समाचार")
                    Spacer(Modifier.height(4.dp))
                }
                if (shown.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            if (state.refreshing || state.loading) {
                                CircularProgressIndicator(color = SamacharColors.Red)
                                Spacer(Modifier.height(12.dp))
                                Text("टेक समाचार लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                            } else {
                                Text("टेक समाचार लोड हुन सकेन", fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = p.ink)
                                Text("इन्टरनेट जाँच गरेर रिफ्रेस गर्नुहोस्। एकपटक लोड भएपछि offline पनि पढ्न मिल्छ।",
                                    fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                            }
                        }
                    }
                }
                items(shown.withIndex().toList(),
                    key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                    NewsRow(item) { state.openArticle(item) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                }
                item {
                    Spacer(Modifier.height(20.dp))
                    SectionHead("स्रोतहरू")
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth()
                        .border(1.5.dp, p.line, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp)).background(p.card)
                        .padding(horizontal = 15.dp, vertical = 6.dp)) {
                        TechData.SOURCES.forEach { src ->
                            val count = state.techNews.count { it.sourceId == src.id }
                            Row(Modifier.fillMaxWidth()
                                .clickable { openOriginal(context, src.homeUrl) }
                                .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(src.nameNp, fontFamily = Mukta,
                                        fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = p.ink)
                                    Text(if (count > 0) "${npNum(count)} समाचार • offline सुरक्षित"
                                        else "समाचार लोड भएपछि यहाँ देखिन्छ",
                                        fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                                }
                                SIcon(IconKind.EXTERNAL, p.muted, 17.dp)
                            }
                        }
                        TechData.LINK_ONLY.forEach { (name, url) ->
                            Row(Modifier.fillMaxWidth()
                                .clickable { openOriginal(context, url) }
                                .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, fontFamily = Mukta,
                                        fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = p.ink)
                                    Text("feed छैन — website मा पढ्नुहोस्",
                                        fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                                }
                                SIcon(IconKind.EXTERNAL, p.muted, 17.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("हरेक समाचारमा मूल स्रोतको नाम र Original link दिइन्छ। " +
                        "TechPana को feed English मा मात्र भएकाले त्यो English मै देखिन्छ।",
                        fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
                }
            }
        }
    }
}

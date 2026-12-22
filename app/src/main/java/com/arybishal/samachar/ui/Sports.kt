@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*

/** खेलकुद tab (replaces card tab, v1.2.0): Nepal football fixtures/results,
 *  sports news with source credit, cricket live link-outs. No fake scores. */
@Composable
fun SportsScreen(state: AppState, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var feed by remember { mutableStateOf(KeyDataCache.loadSports(state.prefs)) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    LaunchedEffect(reloadKey) {
        if (reloadKey == 0) loading = true else refreshing = true
        val fresh = SportsData.fetch()
        if (fresh.upcoming.isNotEmpty() || fresh.results.isNotEmpty() || fresh.news.isNotEmpty()) {
            feed = fresh; KeyDataCache.saveSports(state.prefs, fresh)
        }
        loading = false; refreshing = false
    }
    val portalSports = remember(state.news) {
        state.news.filter { it.category == "खेलकुद" }.take(20)
    }
    val sportsNews = remember(feed, portalSports) {
        dedupe((feed?.news ?: emptyList()) + portalSports)
            .sortedByDescending { it.publishedAt }.take(40)
    }
    Column(Modifier.fillMaxSize()) {
        AppBar(state, "खेलकुद", "SPORTS")
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { reloadKey++ },
            modifier = Modifier.weight(1f)) {
            LazyColumn(state = state.listState("sports"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(p.heroCard).padding(18.dp)) {
                        Text("🇳🇵 नेपाल खेलकुद", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color.White)
                        Text("Cricket • Football • अन्य खेल — fixture, result र ताजा समाचार",
                            fontFamily = Mukta, fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.88f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "sports")),
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                            modifier = Modifier.weight(1f))
                        Box(Modifier.clip(RoundedCornerShape(999.dp)).background(p.soft)
                            .clickable { reloadKey++; onRefresh() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(if (refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                                fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 13.sp, color = p.blue2)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SamacharColors.Red,
                                modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("खेल data लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
                val upcoming = feed?.upcoming ?: emptyList()
                val results = feed?.results ?: emptyList()
                if (upcoming.isNotEmpty()) {
                    item { SectionHead("आउँदै गरेको खेल (Football)"); Spacer(Modifier.height(10.dp)) }
                    items(upcoming, key = { "up_" + it.id }) { m -> MatchCard(m) }
                    item { Spacer(Modifier.height(8.dp)) }
                }
                if (results.isNotEmpty()) {
                    item { SectionHead("पछिल्ला नतिजा (Football)"); Spacer(Modifier.height(10.dp)) }
                    items(results.take(10), key = { "re_" + it.id }) { m -> MatchCard(m) }
                    item { Spacer(Modifier.height(8.dp)) }
                }
                if (!loading && upcoming.isEmpty() && results.isEmpty()) {
                    item {
                        Text("अहिले fixture/result data उपलब्ध छैन — तल समाचार र live link हेर्नुहोस्।",
                            fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                        Spacer(Modifier.height(14.dp))
                    }
                }
                item {
                    SectionHead("Cricket Live / आधिकारिक Link")
                    Spacer(Modifier.height(10.dp))
                }
                items(SportsData.CRICKET_LINKS, key = { it.third }) { (title, sub, url) ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                        .border(1.5.dp, p.line, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp)).background(p.card)
                        .clickable { openOriginal(context, url) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(p.soft),
                            contentAlignment = Alignment.Center) {
                            SIcon(IconKind.TROPHY, p.blue2, 22.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp, color = p.ink, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(sub, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                        SIcon(IconKind.EXTERNAL, p.muted, 18.dp)
                    }
                }
                item {
                    Spacer(Modifier.height(10.dp))
                    SectionHead("खेल समाचार")
                    Spacer(Modifier.height(4.dp))
                    if (sportsNews.isEmpty() && !loading)
                        Text("खेल समाचार लोड हुन सकेन — pull गरेर refresh गर्नुहोस्।",
                            fontFamily = Mukta, color = p.muted)
                }
                items(sportsNews.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                    NewsRow(item) { state.openArticle(item) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    Text(SportsData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                }
            }
        }
    }
}

@Composable
private fun MatchCard(m: SportsData.Match) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .border(1.5.dp, p.line, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(p.card).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(m.home, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp, color = p.ink, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.clip(RoundedCornerShape(10.dp))
                .background(if (m.played) p.soft else SamacharColors.BadgeSoft)
                .padding(horizontal = 12.dp, vertical = 5.dp)) {
                Text(if (m.homeScore.isNotBlank() && m.awayScore.isNotBlank())
                        "${npDigits(m.homeScore)} – ${npDigits(m.awayScore)}" else "VS",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                    color = if (m.played) p.blue2 else SamacharColors.Red)
            }
            Text(m.away, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp, color = p.ink, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        Spacer(Modifier.height(6.dp))
        Text(listOf(m.league, npDigits(m.date), npDigits(m.time.take(5)))
            .filter { it.isNotBlank() }.joinToString(" • "),
            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
    }
}

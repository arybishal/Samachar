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
import com.arybishal.samachar.work.Notify
import java.time.LocalDate

/**
 * खेलकुद tab v1.8.0 (user order 2026-12-26): Nepal cricket FIRST —
 * upcoming only + recent 5 results, live if source says so; Nepal
 * football upcoming if any; sports news up-to-date (refresh on open
 * when >30 min old, pull refresh, updated label). Front bell icon on
 * match cards = reminder. No fake fixtures/scores.
 */
@Composable
fun SportsScreen(state: AppState, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var feed by remember { mutableStateOf(KeyDataCache.loadSports(state.prefs)) }
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    var reminders by remember { mutableStateOf(state.prefs.matchReminders) }
    LaunchedEffect(reloadKey) {
        // up-to-date rule: refetch on tab open if cache older than 30 min
        val age = System.currentTimeMillis() - KeyDataCache.at(state.prefs, "sports")
        if (reloadKey == 0 && feed != null && age in 0 until 30 * 60_000L) return@LaunchedEffect
        if (feed == null) loading = true else refreshing = true
        val fresh = SportsData.fetch()
        if (fresh.cricketUpcoming.isNotEmpty() || fresh.cricketResults.isNotEmpty() ||
            fresh.upcoming.isNotEmpty() || fresh.results.isNotEmpty() || fresh.news.isNotEmpty()) {
            feed = fresh; KeyDataCache.saveSports(state.prefs, fresh)
            Notify.checkMatchReminders(context, state.prefs)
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
    fun toggleBell(m: SportsData.Match) {
        state.prefs.toggleMatchReminder(m.id)
        reminders = state.prefs.matchReminders
        if (m.id in reminders) Notify.requestPermissionHint(context)
    }
    Column(Modifier.fillMaxSize()) {
        AppBar(state, "खेलकुद", "SPORTS")
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { reloadKey++; onRefresh() },
            modifier = Modifier.weight(1f)) {
            LazyColumn(state = state.listState("sports"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "sports")),
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                            modifier = Modifier.weight(1f))
                        Box(Modifier.clip(RoundedCornerShape(999.dp)).background(p.soft)
                            .clickable { reloadKey++; onRefresh() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SIcon(IconKind.REFRESH, p.blue2, 15.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(if (refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                                    fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp, color = p.blue2)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SamacharColors.Red,
                                modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("नेपालको खेल data लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // ---- 🏏 Nepal cricket ----
                val live = feed?.cricketLive ?: emptyList()
                val criUp = feed?.cricketUpcoming ?: emptyList()
                val criRes = (feed?.cricketResults ?: emptyList()).take(5)
                item { SectionHead("🏏 नेपाल क्रिकेट — आउँदै गरेको खेल"); Spacer(Modifier.height(10.dp)) }
                if (live.isNotEmpty()) {
                    items(live, key = { "live_" + it.id }) { m ->
                        MatchCard(m, bellOn = m.id in reminders, onBell = { toggleBell(m) })
                    }
                }
                if (criUp.isNotEmpty()) {
                    item { NextMatchHero(criUp.first(), criUp.first().id in reminders) { toggleBell(criUp.first()) } }
                    items(criUp.drop(1), key = { "cri_" + it.id }) { m ->
                        MatchCard(m, bellOn = m.id in reminders, onBell = { toggleBell(m) })
                    }
                } else if (!loading) {
                    item {
                        EmptyCard("अहिले upcoming क्रिकेट खेल छैन",
                            "नयाँ fixture घोषणा हुनेबित्तिकै यहाँ देखिन्छ — तल पछिल्ला नतिजा हेर्नुहोस्।")
                    }
                }
                item { Spacer(Modifier.height(8.dp)); SectionHead("पछिल्ला ५ नतिजा"); Spacer(Modifier.height(10.dp)) }
                if (criRes.isNotEmpty()) {
                    items(criRes, key = { "cres_" + it.id }) { m -> MatchCard(m) }
                } else if (!loading) {
                    item { EmptyCard("नतिजा data उपलब्ध छैन", "Pull गरेर refresh गर्नुहोस्।") }
                }

                // ---- ⚽ Nepal football ----
                val fbUp = feed?.upcoming ?: emptyList()
                val fbRes = (feed?.results ?: emptyList()).take(5)
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHead("⚽ नेपाल फुटबल — आउँदै गरेको खेल"); Spacer(Modifier.height(10.dp))
                }
                if (fbUp.isNotEmpty()) {
                    items(fbUp, key = { "fb_" + it.id }) { m ->
                        MatchCard(m, bellOn = m.id in reminders, onBell = { toggleBell(m) })
                    }
                } else if (!loading) {
                    item {
                        EmptyCard("अहिले upcoming फुटबल खेल छैन",
                            "राष्ट्रिय टोलीको fixture आएपछि यहाँ देखिन्छ।")
                    }
                }
                if (fbRes.isNotEmpty()) {
                    item { Spacer(Modifier.height(4.dp)); SectionHead("फुटबल — पछिल्ला नतिजा"); Spacer(Modifier.height(10.dp)) }
                    items(fbRes, key = { "fres_" + it.id }) { m -> MatchCard(m) }
                }

                // ---- links + news ----
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHead("Live / आधिकारिक Link"); Spacer(Modifier.height(10.dp))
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
                    SectionHead("खेल समाचार — ताजा")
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
private fun EmptyCard(title: String, sub: String) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .border(1.5.dp, p.line, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(p.card).padding(14.dp)) {
        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 15.5.sp, color = p.ink)
        Text(sub, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
    }
}

private fun matchDateLine(m: SportsData.Match): String {
    val ad = try { LocalDate.parse(m.date) } catch (_: Exception) { null }
    val bs = ad?.let { val b = adToBs(it); "${b.monthName} ${npDigits(b.day.toString())}" } ?: ""
    return listOf(
        ad?.let { "${weekdayNp(it)}, ${adDateLine(it)}" } ?: npDigits(m.date),
        bs, if (m.time.isNotBlank()) "नेपाल समय ${npDigits(m.time.take(5))}" else "",
    ).filter { it.isNotBlank() }.joinToString(" • ")
}

@Composable
private fun NextMatchHero(m: SportsData.Match, bellOn: Boolean, onBell: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .clip(RoundedCornerShape(20.dp)).background(p.heroCard).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(999.dp)).background(SamacharColors.Red)
                .padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("अर्को खेल • ${npDigits(SportsData.countdownLabel(m.startEpochMs))}",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp, color = Color.White)
            }
            Spacer(Modifier.weight(1f))
            // front bell icon — reminder, not buried in options
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                .background(if (bellOn) SamacharColors.Red else Color.White.copy(alpha = 0.18f))
                .clickable { onBell() }, contentAlignment = Alignment.Center) {
                SIcon(IconKind.BELL, Color.White, 21.dp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("🇳🇵 ${m.home}  vs  ${m.away}", fontFamily = Mukta,
            fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(listOf(m.title, m.format, m.league).filter { it.isNotBlank() }
            .joinToString(" • "), fontFamily = Mukta, fontSize = 13.5.sp,
            color = Color.White.copy(alpha = 0.9f))
        Text(matchDateLine(m), fontFamily = Mukta, fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp, color = Color.White)
        if (m.venue.isNotBlank())
            Text("📍 ${m.venue}", fontFamily = Mukta, fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.85f))
        Text(if (bellOn) "🔔 Reminder on — खेलअघि सूचना आउँछ" else "🔔 थिच्नुहोस् — खेलअघि reminder आउँछ",
            fontFamily = Mukta, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
private fun MatchCard(m: SportsData.Match, bellOn: Boolean = false,
                      onBell: (() -> Unit)? = null) {
    val p = LocalPalette.current
    val live = m.status == SportsData.Status.LIVE
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .border(1.5.dp, if (live) SamacharColors.Red else p.line, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(p.card).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) {
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(SamacharColors.Red)
                    .padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text("● LIVE", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp, color = Color.White)
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(listOf(m.title, m.format).filter { it.isNotBlank() }.joinToString(" • ")
                .ifBlank { if (m.sport == "cricket") "क्रिकेट" else "फुटबल" },
                fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 12.5.sp,
                color = p.blue2, modifier = Modifier.weight(1f), maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            if (m.played && m.sport == "cricket" && m.resultText.isNotBlank()) {
                val (label, bg, fg) = when {
                    m.nepalWon -> Triple("जित", SamacharColors.BadgeSoft, SamacharColors.Red)
                    m.nepalLost -> Triple("हार", p.soft, p.muted)
                    else -> Triple("—", p.soft, p.muted)
                }
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(bg)
                    .padding(horizontal = 9.dp, vertical = 3.dp)) {
                    Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp, color = fg)
                }
            }
            if (onBell != null && !m.played) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (bellOn) SamacharColors.Red else p.soft)
                    .clickable { onBell() }, contentAlignment = Alignment.Center) {
                    SIcon(IconKind.BELL, if (bellOn) Color.White else p.blue2, 19.dp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.home, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp, color = p.ink, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(m.away, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp, color = p.ink, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (m.homeScore.isNotBlank())
                    Text(npDigits(m.homeScore), fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = p.blue2)
                if (m.awayScore.isNotBlank())
                    Text(npDigits(m.awayScore), fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = p.blue2)
                if (m.homeScore.isBlank() && m.awayScore.isBlank())
                    Text("VS", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp, color = SamacharColors.Red)
            }
        }
        if (m.resultText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(m.resultText, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp, color = if (m.nepalWon) SamacharColors.Red else p.ink)
        }
        Spacer(Modifier.height(4.dp))
        Text(listOf(matchDateLine(m), m.league, m.venue)
            .filter { it.isNotBlank() }.joinToString(" • "),
            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
    }
}

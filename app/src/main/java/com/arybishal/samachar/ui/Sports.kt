@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*
import com.arybishal.samachar.work.Notify
import java.time.LocalDate

/**
 * खेलकुद hub v2.0.0 (user strong rule 2026-12-27: नेपालको खेल
 * COMPLETELY update, player profile देखि सबै, professional sports
 * app जस्तै). Tabs: Upcoming | Results | खेलाडी | News, Men/Women
 * toggle, match scorecard detail, player profiles with recent form.
 * Data: ESPN site API live (cricinfo HTML Akamai-403 root cause);
 * per-section cache merge so a failed fetch never wipes good data.
 * Refresh on tab open if >15 min old + pull refresh + updated label.
 */
private enum class SportsTab(val label: String) {
    UPCOMING("Upcoming"), RESULTS("Results"), PLAYERS("खेलाडी"), NEWS("News")
}

@Composable
fun SportsScreen(state: AppState, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    EspnSports.cacheDir = context.filesDir
    var feed by remember { mutableStateOf(KeyDataCache.loadSports(state.prefs)) }
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    var reminders by remember { mutableStateOf(state.prefs.matchReminders) }
    var tab by remember { mutableStateOf(SportsTab.UPCOMING) }
    var women by remember { mutableStateOf(false) }
    var detailMatch by remember { mutableStateOf<SportsData.Match?>(null) }
    var detailPlayer by remember { mutableStateOf<EspnSports.Player?>(null) }
    var squad by remember { mutableStateOf<List<EspnSports.Player>>(emptyList()) }
    var form by remember {
        mutableStateOf<Map<String, List<EspnSports.PlayerForm>>>(emptyMap())
    }
    var squadLoading by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        val age = System.currentTimeMillis() - KeyDataCache.at(state.prefs, "sports")
        if (reloadKey == 0 && feed != null && age in 0 until 15 * 60_000L)
            return@LaunchedEffect
        if (feed == null) loading = true else refreshing = true
        val fresh = SportsData.fetch()
        val merged = SportsData.mergeFeed(feed, fresh)
        if (merged != null) {
            feed = merged; KeyDataCache.saveSports(state.prefs, merged)
            Notify.checkMatchReminders(context, state.prefs)
        }
        loading = false; refreshing = false
    }
    // squad + form when Players tab opens (per gender)
    LaunchedEffect(tab, women, feed) {
        if (tab != SportsTab.PLAYERS || feed == null) return@LaunchedEffect
        squad = emptyList(); form = emptyMap() // gender switch: no stale squad
        squadLoading = true
        val all = (feed!!.cricketResults + feed!!.cricketUpcoming + feed!!.cricketLive)
        val (players, f) = EspnSports.fetchSquadAndForm(all, women)
        if (players.isNotEmpty()) {
            squad = players; form = f
            // v2.0.2: permanent player photos (weekly re-check)
            if (PlayerPhotos.ensure(context, players.map { it.name }))
                squad = players.toList() // recompose avatars
        }
        squadLoading = false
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

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        AppBar(state, "खेलकुद", "SPORTS")
        // Men/Women + tabs (front, single-line chips R6)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryChip("🏏 पुरुष", !women) { women = false }
            CategoryChip("🏏 महिला", women) { women = true }
            Spacer(Modifier.weight(1f))
            Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                .pressClickable { reloadKey++; onRefresh() }
                .padding(horizontal = 12.dp, vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SIcon(IconKind.REFRESH, p.blue2, 15.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(if (refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                        fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        fontSize = 13.sp, color = p.blue2, maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SportsTab.entries.forEach { t ->
                CategoryChip(t.label, tab == t) { tab = t }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "sports")) +
            " • ESPN live data",
            fontFamily = Mukta, fontSize = 12.sp, color = p.muted,
            modifier = Modifier.padding(horizontal = 16.dp))
        PullToRefreshBox(isRefreshing = refreshing,
            onRefresh = { reloadKey++; onRefresh() },
            modifier = Modifier.weight(1f)) {
            LazyColumn(state = state.listState("sports-" + tab.name + women),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
                if (loading) item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = SamacharColors.Red,
                            modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("नेपालको खेल data लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                    }
                    Spacer(Modifier.height(14.dp))
                }
                val live = (feed?.cricketLive ?: emptyList()).filter { it.women == women }
                val criUp = (feed?.cricketUpcoming ?: emptyList()).filter { it.women == women }
                val criRes = (feed?.cricketResults ?: emptyList()).filter { it.women == women }
                when (tab) {
                    SportsTab.UPCOMING -> {
                        item { SectionHead(if (women) "🏏 नेपाल महिला — आउँदै गरेको खेल"
                            else "🏏 नेपाल क्रिकेट — आउँदै गरेको खेल"); Spacer(Modifier.height(10.dp)) }
                        items(live, key = { "live_" + it.id }) { m ->
                            MatchCard(m, m.id in reminders, { toggleBell(m) }) { detailMatch = m }
                        }
                        if (criUp.isNotEmpty()) {
                            item { NextMatchHero(criUp.first(), criUp.first().id in reminders,
                                { toggleBell(criUp.first()) }) { detailMatch = criUp.first() } }
                            items(criUp.drop(1), key = { "cri_" + it.id }) { m ->
                                MatchCard(m, m.id in reminders, { toggleBell(m) }) { detailMatch = m }
                            }
                        } else if (!loading) item {
                            EmptyCard("अहिले upcoming क्रिकेट खेल छैन",
                                "नयाँ fixture घोषणा हुनेबित्तिकै यहाँ देखिन्छ — Results मा पछिल्ला नतिजा हेर्नुहोस्।")
                        }
                        if (!women) {
                            val fbUp = feed?.upcoming ?: emptyList()
                            item { Spacer(Modifier.height(8.dp))
                                SectionHead("⚽ नेपाल फुटबल — आउँदै गरेको खेल"); Spacer(Modifier.height(10.dp)) }
                            if (fbUp.isNotEmpty()) items(fbUp, key = { "fb_" + it.id }) { m ->
                                MatchCard(m, m.id in reminders, { toggleBell(m) }) { detailMatch = m }
                            } else if (!loading) item {
                                EmptyCard("अहिले upcoming फुटबल खेल छैन",
                                    "राष्ट्रिय टोलीको fixture आएपछि यहाँ देखिन्छ।")
                            }
                        }
                    }
                    SportsTab.RESULTS -> {
                        item { SectionHead(if (women) "🏏 नेपाल महिला — पछिल्ला नतिजा"
                            else "🏏 नेपाल क्रिकेट — पछिल्ला नतिजा"); Spacer(Modifier.height(10.dp)) }
                        if (criRes.isNotEmpty()) items(criRes.take(10), key = { "cres_" + it.id }) { m ->
                            MatchCard(m) { detailMatch = m }
                        } else if (!loading) item {
                            EmptyCard("नतिजा data उपलब्ध छैन", "Pull गरेर refresh गर्नुहोस्।")
                        }
                        if (!women) {
                            val fbRes = (feed?.results ?: emptyList()).take(5)
                            if (fbRes.isNotEmpty()) {
                                item { Spacer(Modifier.height(8.dp))
                                    SectionHead("⚽ फुटबल — पछिल्ला नतिजा"); Spacer(Modifier.height(10.dp)) }
                                items(fbRes, key = { "fres_" + it.id }) { m ->
                                    MatchCard(m) { detailMatch = m }
                                }
                            }
                        }
                    }
                    SportsTab.PLAYERS -> {
                        item { SectionHead(if (women) "🇳🇵 नेपाल महिला टोली" else "🇳🇵 नेपाल टोली")
                            Spacer(Modifier.height(4.dp))
                            Text("पछिल्लो series को squad • खेलाडी थिचेर profile हेर्नुहोस्",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                            Spacer(Modifier.height(10.dp)) }
                        if (squadLoading && squad.isEmpty()) item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = SamacharColors.Red,
                                    modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("खेलाडी data लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                            }
                        }
                        if (squad.isNotEmpty()) items(squad, key = { "pl_" + it.id + it.name }) { pl ->
                            PlayerRow(pl) { detailPlayer = pl }
                        } else if (!squadLoading && !loading) item {
                            EmptyCard("खेलाडी data उपलब्ध छैन",
                                "Pull गरेर refresh गर्नुहोस् — squad live source बाट आउँछ।")
                        }
                    }
                    SportsTab.NEWS -> {
                        item { SectionHead("खेल समाचार — ताजा"); Spacer(Modifier.height(10.dp))
                            if (sportsNews.isEmpty() && !loading)
                                Text("खेल समाचार लोड हुन सकेन — pull गरेर refresh गर्नुहोस्।",
                                    fontFamily = Mukta, color = p.muted) }
                        items(sportsNews.withIndex().toList(),
                            key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                            NewsRow(item) { state.openArticle(item) }
                        }
                        item { Spacer(Modifier.height(8.dp))
                            SectionHead("Live / आधिकारिक Link"); Spacer(Modifier.height(10.dp)) }
                        items(SportsData.CRICKET_LINKS, key = { it.third }) { (title, sub, url) ->
                            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                                .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                                .pressClickable { openOriginal(context, url) }.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(48.dp).glassTint(RoundedCornerShape(12.dp),
                                    GlassTokens.ChipAlpha, base = p.soft),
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
                    }
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    Text(SportsData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                }
            }
        }
    }
    // match detail overlay (scorecard inside)
    androidx.activity.compose.BackHandler(enabled = detailMatch != null || detailPlayer != null) {
        if (detailPlayer != null) detailPlayer = null else detailMatch = null
    }
    detailMatch?.let { m ->
        MatchDetailScreen(state, m) { detailMatch = null }
    }
    detailPlayer?.let { pl ->
        PlayerProfileScreen(state, pl, form[pl.id.ifBlank { pl.name }] ?: emptyList()) {
            detailPlayer = null
        }
    }
    }
}

@Composable
private fun PlayerRow(pl: EspnSports.Player, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
        .pressClickable { onClick() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlayerAvatar(pl.name, 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(pl.name + if (pl.captain) " (c)" else "", fontFamily = Mukta,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = p.ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(pl.role, pl.battingStyle, pl.bowlingStyle)
                .filter { it.isNotBlank() }.joinToString(" • "),
                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("›", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp, color = p.muted)
    }
}

@Composable
private fun MatchDetailScreen(state: AppState, m: SportsData.Match, onClose: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var detail by remember(m.id) { mutableStateOf<EspnSports.MatchDetail?>(null) }
    var loading by remember(m.id) { mutableStateOf(true) }
    var photoTick by remember(m.id) { mutableStateOf(0) }
    LaunchedEffect(m.id) {
        detail = EspnSports.fetchDetail(m)
        loading = false
        val nepalNames = detail?.players
            ?.filter { it.team.contains("Nepal", true) }?.map { it.name }
            ?: emptyList()
        if (nepalNames.isNotEmpty() &&
            PlayerPhotos.ensure(context, nepalNames)) photoTick++
    }
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Spacer(Modifier.statusBarsPadding().height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = onClose)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${m.home} vs ${m.away}", fontFamily = Mukta,
                    fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOf(m.format, m.league).filter { it.isNotBlank() }.joinToString(" • "),
                    fontFamily = Mukta, fontSize = 12.sp, color = p.muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                Column(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha)
                    .padding(16.dp)) {
                    if (m.resultText.isNotBlank()) Text(m.resultText, fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                        color = if (m.nepalWon) SamacharColors.Red else p.ink)
                    else if (!m.played) Text("अर्को खेल • ${SportsData.countdownLabel(m.startEpochMs)}",
                        fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp, color = p.blue2)
                    Spacer(Modifier.height(6.dp))
                    Text("${m.home}  ${npDigits(m.homeScore)}", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = p.ink)
                    Text("${m.away}  ${npDigits(m.awayScore)}", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = p.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(matchDateLine(m), fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                    if (m.venue.isNotBlank()) Text("📍 ${m.venue}", fontFamily = Mukta,
                        fontSize = 13.sp, color = p.muted)
                    detail?.let { d ->
                        if (d.toss.isNotBlank()) Text("Toss: ${d.toss}", fontFamily = Mukta,
                            fontSize = 13.sp, color = p.muted)
                        if (d.playerOfMatch.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlayerAvatar(d.playerOfMatch, 40.dp, photoTick)
                                Spacer(Modifier.width(10.dp))
                                Text("⭐ Player of the Match: ${d.playerOfMatch}",
                                    fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp, color = p.ink)
                            }
                        }
                        d.notes.forEach { Text(it, fontFamily = Mukta,
                            fontSize = 12.sp, color = p.muted) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (loading) Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = SamacharColors.Red,
                        modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Scorecard लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                }
                if (!loading && detail == null) EmptyCard(
                    if (m.sport == "football") "थप विवरण उपलब्ध छैन"
                    else "Scorecard लोड हुन सकेन",
                    "Pull गरेर फेरि प्रयास गर्नुहोस्, वा तलको link मा हेर्नुहोस्।")
                if (!loading && detail != null && detail!!.innings.isEmpty() && !m.played)
                    EmptyCard("Squad अझै घोषणा भएको छैन",
                        "खेलअघि squad/scorecard यहाँ देखिन्छ।")
            }
            detail?.innings?.forEach { inn ->
                item {
                    Spacer(Modifier.height(6.dp))
                    SectionHead("${inn.team} — ${npDigits(inn.total)}" +
                        if (inn.extras.isNotBlank()) " (Extras ${npDigits(inn.extras)})" else "")
                    Spacer(Modifier.height(8.dp))
                    // batting table header
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                        Text("Batter", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp, color = p.muted, modifier = Modifier.weight(1f))
                        listOf("R", "B", "4s", "6s", "SR").forEach {
                            Text(it, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp, color = p.muted,
                                modifier = Modifier.width(38.dp))
                        }
                    }
                }
                items(inn.batting, key = { inn.team + "_bat_" + it.name }) { b ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp, horizontal = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(b.name, 30.dp, photoTick)
                            Spacer(Modifier.width(8.dp))
                            Text(b.name, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 14.sp, color = p.ink,
                                modifier = Modifier.weight(1f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            listOf(b.runs, b.balls, b.fours, b.sixes, b.strikeRate).forEach {
                                Text(npDigits(it), fontFamily = Mukta, fontSize = 13.5.sp,
                                    color = p.ink, modifier = Modifier.width(38.dp))
                            }
                        }
                        if (b.dismissal.isNotBlank()) Text(b.dismissal, fontFamily = Mukta,
                            fontSize = 11.5.sp, color = p.muted)
                    }
                }
                if (inn.didNotBat.isNotEmpty()) item {
                    Text("Did not bat: ${inn.didNotBat.joinToString(", ")}",
                        fontFamily = Mukta, fontSize = 12.sp, color = p.muted,
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp))
                }
                if (inn.bowling.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            Text("Bowler", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp, color = p.muted, modifier = Modifier.weight(1f))
                            listOf("O", "M", "R", "W", "Econ").forEach {
                                Text(it, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp, color = p.muted,
                                    modifier = Modifier.width(38.dp))
                            }
                        }
                    }
                    items(inn.bowling, key = { inn.team + "_bowl_" + it.name }) { b ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(b.name, 30.dp, photoTick)
                            Spacer(Modifier.width(8.dp))
                            Text(b.name, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 14.sp, color = p.ink,
                                modifier = Modifier.weight(1f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            listOf(b.overs, b.maidens, b.conceded, b.wickets, b.economy).forEach {
                                Text(npDigits(it), fontFamily = Mukta, fontSize = 13.5.sp,
                                    color = p.ink, modifier = Modifier.width(38.dp))
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .pressClickable { openOriginal(context, detail?.sourceUrl ?: m.link) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)) {
                    Text("ESPNcricinfo मा हेर्नुहोस् ↗", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.blue2)
                }
                Spacer(Modifier.height(10.dp))
                Text("Scorecard: ESPN live data • Dismissal मा fielder/bowler नाम source ले दिएको छैन भने देखाइँदैन।",
                    fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
            }
        }
    }
}

@Composable
private fun PlayerProfileScreen(
    state: AppState, pl: EspnSports.Player,
    form: List<EspnSports.PlayerForm>, onClose: () -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val totalRuns = form.sumOf { it.batting.substringBefore(" ").toIntOrNull() ?: 0 }
    val totalWkts = form.sumOf { it.bowling.substringBefore("/").toIntOrNull() ?: 0 }
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Spacer(Modifier.statusBarsPadding().height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = onClose)
            Spacer(Modifier.width(10.dp))
            Text("खेलाडी Profile", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp, color = p.ink)
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                Column(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(20.dp), GlassTokens.CardAlpha)
                    .padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayerAvatar(pl.name, 110.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(pl.name + if (pl.captain) " (c)" else "", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = p.ink)
                    Text("🇳🇵 ${pl.team}", fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                    Spacer(Modifier.height(10.dp))
                    listOf("Role" to pl.role, "Batting" to pl.battingStyle,
                        "Bowling" to pl.bowlingStyle)
                        .filter { it.second.isNotBlank() }.forEach { (k, v) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text(k, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp, color = p.muted,
                                    modifier = Modifier.width(90.dp))
                                Text(v, fontFamily = Mukta, fontSize = 13.5.sp, color = p.ink)
                            }
                        }
                    if (form.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatBox("Series runs", npNum(totalRuns))
                            StatBox("Series wickets", npNum(totalWkts))
                            StatBox("Matches", npNum(form.size))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHead("पछिल्ला खेलमा प्रदर्शन")
                Spacer(Modifier.height(10.dp))
                if (form.isEmpty()) EmptyCard("प्रदर्शन data उपलब्ध छैन",
                    "पछिल्लो series को scorecard बाट यहाँ देखिन्छ।")
            }
            items(form, key = { it.matchLabel + it.batting + it.bowling }) { f ->
                Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp)) {
                    Text(f.matchLabel, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp, color = p.ink)
                    if (f.batting.isNotBlank()) Text("🏏 Batting: ${npDigits(f.batting)}",
                        fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                    if (f.bowling.isNotBlank()) Text("🎯 Bowling: ${npDigits(f.bowling)}",
                        fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .pressClickable {
                        openOriginal(context,
                            "https://www.cricinfo.com/cricketers/${pl.id}")
                    }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                    Text("Career stats ESPNcricinfo मा ↗", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.blue2)
                }
                Spacer(Modifier.height(10.dp))
                Text("Photo: Wikipedia/Wikimedia Commons (permanent cache, weekly update check) • Role/style/प्रदर्शन: ESPN live data • Career stats को live source उपलब्ध नभएकाले अनुमान गरिएको छैन।",
                    fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    val p = LocalPalette.current
    Column(Modifier.glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
        .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp, color = p.blue2)
        Text(label, fontFamily = Mukta, fontSize = 11.sp, color = p.muted, maxLines = 1)
    }
}

@Composable
private fun EmptyCard(title: String, sub: String) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp)) {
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
private fun NextMatchHero(m: SportsData.Match, bellOn: Boolean, onBell: () -> Unit, onClick: () -> Unit = {}) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .clip(RoundedCornerShape(20.dp)).background(p.heroCard).pressClickable { onClick() }.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(999.dp)).background(SamacharColors.Red)
                .padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("अर्को खेल • ${npDigits(SportsData.countdownLabel(m.startEpochMs))}",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp, color = Color.White)
            }
            Spacer(Modifier.weight(1f))
            // front bell icon — reminder, not buried in options
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
                .background(if (bellOn) SamacharColors.Red else Color.White.copy(alpha = 0.18f))
                .pressClickable(label = "खेल reminder") { onBell() }, contentAlignment = Alignment.Center) {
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
                      onBell: (() -> Unit)? = null, onClick: () -> Unit = {}) {
    val p = LocalPalette.current
    val live = m.status == SportsData.Status.LIVE
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        .border(1.5.dp, if (live) SamacharColors.Red else p.line, RoundedCornerShape(16.dp))
        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).pressClickable { onClick() }.padding(14.dp)) {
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
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (bellOn) SamacharColors.Red else p.soft)
                    .pressClickable(label = "खेल reminder") { onBell() }, contentAlignment = Alignment.Center) {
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
        Text(if (m.played) "थिच्नुहोस् — पूरा scorecard ›" else "थिच्नुहोस् — खेल विवरण ›",
            fontFamily = Mukta, fontWeight = FontWeight.Bold,
            fontSize = 12.sp, color = p.blue2)
    }
}

/** v2.0.2 player photo from permanent cache; initials only if the
 *  player truly has no photo in the source. */
@Composable
private fun PlayerAvatar(name: String, size: androidx.compose.ui.unit.Dp, tick: Int = 0) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val bmp = remember(name, tick) {
        PlayerPhotos.fileFor(context, name)?.let { f ->
            runCatching {
                android.graphics.BitmapFactory.decodeFile(f.absolutePath)
            }.getOrNull()
        }
    }
    if (bmp != null) {
        androidx.compose.foundation.Image(
            bmp.asImageBitmap(), contentDescription = name,
            modifier = Modifier.size(size).clip(CircleShape),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(p.blue),
            contentAlignment = Alignment.Center) {
            Text(name.take(1), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.38f).sp, color = Color.White)
        }
    }
}

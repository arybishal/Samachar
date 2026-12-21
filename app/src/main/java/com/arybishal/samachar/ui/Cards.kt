package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*

/**
 * Swipeable news cards (user reference video, Dkrop-style, ads-free):
 * full-screen vertical swipe, category chips on top, big photo,
 * overlapping rounded card with headline + summary + time/source + bookmark/share.
 * Tap card -> full article reader.
 */
@Composable
fun CardsScreen(state: AppState) {
    val p = LocalPalette.current
    var chip by remember { mutableStateOf("मुख्य") }
    val chips = listOf("मुख्य", "परदेश", "राजनीति", "समाज", "अर्थ", "खेलकुद", "मनोरञ्जन", "प्रदेश", "अन्तर्राष्ट्रिय")
    val items = remember(state.news, chip) {
        val base = if (chip == "मुख्य") state.news else state.news.filter { it.category == chip }
        // photo-first for card feel, then recency; keep order stable
        base.sortedWith(compareByDescending<NewsItem> { it.imageUrl != null }
            .thenByDescending { it.dupCount }.thenByDescending { it.publishedAt }).take(60)
    }
    Column(Modifier.fillMaxSize().background(p.bg)) {
        AppBar(state, "कार्ड समाचार", "NEWS CARDS")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(chips) { c ->
                val has = c == "मुख्य" || state.news.any { it.category == c }
                if (has) CategoryChip(c, chip == c) { chip = c }
            }
        }
        if (items.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                if (state.loading) {
                    CircularProgressIndicator(color = SamacharColors.Red)
                    Spacer(Modifier.height(12.dp))
                    Text("कार्ड समाचार लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                } else {
                    Text("यस विषयमा समाचार छैन", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.ink)
                    Text("अर्को विषय छान्नुहोस् वा गृहपृष्ठबाट रिफ्रेस गर्नुहोस्।",
                        fontFamily = Mukta, color = p.muted)
                }
            }
            return@Column
        }
        val pagerState = rememberPagerState(pageCount = { items.size })
        Box(Modifier.weight(1f)) {
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                NewsCard(state, items[page])
            }
            // page indicator pill
            Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 16.dp)
                .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                .padding(horizontal = 11.dp, vertical = 4.dp)) {
                Text("${npNum(pagerState.currentPage + 1)} / ${npNum(items.size)}",
                    fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
            }
            if (pagerState.currentPage == 0 && items.size > 1) {
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                    .padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("माथि स्वाइप गर्नुहोस् ↑", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun NewsCard(state: AppState, item: NewsItem) {
    val p = LocalPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var saved by remember(item.id, state.bookmarks) {
        mutableStateOf(state.bookmarks.any { it.id == item.id })
    }
    val fontScale = LocalFontScale.current
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        // big photo
        Box(Modifier.fillMaxWidth().weight(1.05f).clip(RoundedCornerShape(22.dp))
            .clickable { state.article = item }) {
            NewsImage(item.imageUrl, Modifier.fillMaxSize(), item.sourceName)
            Box(Modifier.align(Alignment.TopStart).padding(14.dp)) { RedChip(item.category) }
            if (item.dupCount >= 3) {
                Box(Modifier.align(Alignment.TopEnd).padding(14.dp)
                    .clip(RoundedCornerShape(999.dp)).background(Color(0x8C000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("${npNum(item.dupCount)} स्रोतमा", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                }
            }
        }
        // overlapping white card
        Column(
            Modifier.fillMaxWidth().offset(y = (-26).dp).padding(horizontal = 6.dp)
                .shadow(10.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)).background(p.card)
                .clickable { state.article = item }
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
                .weight(1f, fill = false),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(SamacharColors.Blue),
                    contentAlignment = Alignment.Center) {
                    Text(item.sourceName.take(1), fontFamily = SerifDevanagari,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                }
                Spacer(Modifier.width(9.dp))
                Text(item.sourceName, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp, color = p.blue2, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                Box(Modifier.size(38.dp).clip(CircleShape).background(p.soft).clickable {
                    saved = state.prefs.toggleBookmark(item)
                    state.bookmarks = state.prefs.bookmarks()
                    state.toast = if (saved) "समाचार सुरक्षित भयो" else "सुरक्षितबाट हटाइयो"
                }, contentAlignment = Alignment.Center) {
                    SIcon(IconKind.BOOKMARK, if (saved) SamacharColors.Red else p.ink, 19.dp, filled = saved)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(38.dp).clip(CircleShape).background(p.soft).clickable {
                    shareNews(context, item)
                }, contentAlignment = Alignment.Center) {
                    SIcon(IconKind.SHARE, p.ink, 19.dp)
                }
            }
            Spacer(Modifier.height(11.dp))
            Text(item.title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = (21f * fontScale / 17.5f).sp, lineHeight = (29f * fontScale / 17.5f).sp,
                color = p.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
            val summary = item.summary.ifBlank { item.body.take(400) }
            if (summary.isNotBlank()) {
                Spacer(Modifier.height(9.dp))
                Text(summary, fontFamily = Mukta, fontSize = fontScale.sp,
                    lineHeight = (fontScale * 1.65f).sp, color = p.ink.copy(alpha = 0.88f),
                    maxLines = 7, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.verticalScroll(rememberScrollState()))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${timeAgoNp(item.publishedAt)}  |  ${item.sourceName}", fontFamily = Mukta,
                    fontSize = 13.sp, color = p.muted)
                Spacer(Modifier.weight(1f))
                Text("पूरा पढ्नुहोस् ›", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp, color = SamacharColors.Red)
            }
        }
    }
}

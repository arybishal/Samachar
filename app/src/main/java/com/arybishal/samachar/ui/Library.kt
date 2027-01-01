@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*
import com.arybishal.samachar.voice.NepaliVoicePlayer
import com.arybishal.samachar.work.AutoRefreshWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * कथा / लेख / किताब / धर्म (v1.4.0): list, download for offline, reader with
 * chapter list, font size, bookmark + continue-reading position.
 * Only public-domain / CC BY-SA texts; source + licence on every item.
 */
@Composable
fun LibraryScreen(state: AppState, initialCategory: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(initialCategory) }
    var query by remember { mutableStateOf("") }
    var openId by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableStateOf(0) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableStateOf("") }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val openItem = openId?.let { LibraryData.item(it) }
    if (openItem != null) {
        LibraryReader(state, openItem, onBack = { openId = null; refreshTick++ })
        return
    }

    val items = LibraryData.byCategory(category).filter {
        query.isBlank() || it.title.contains(query, true) ||
            it.author.contains(query, true) || it.subCategory.contains(query, true)
    }
    Column(Modifier.fillMaxSize()) {
        SubBar("कथा / लेख / किताब / धर्म", "LIBRARY", onBack)
        LazyColumn(state = state.listState("library"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                if (category == LibraryData.CAT_DHARMA || category == "सबै") {
                    val shloka = LibraryData.shlokaForDay()
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(p.heroCard).padding(18.dp)) {
                        Text("🪔 आजको श्लोक", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Spacer(Modifier.height(8.dp))
                        SelectionContainer {
                            Column {
                                Text(shloka.verse, fontFamily = SerifDevanagari,
                                    fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 27.sp,
                                    color = Color.White)
                                Spacer(Modifier.height(8.dp))
                                Text(shloka.meaning, fontFamily = Mukta, fontSize = 14.5.sp,
                                    lineHeight = 23.sp, color = Color.White.copy(alpha = 0.92f))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(shloka.ref + " • मूल श्लोक सार्वजनिक क्षेत्र",
                            fontFamily = Mukta, fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.75f))
                    }
                    Spacer(Modifier.height(14.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf("सबै") + LibraryData.CATEGORIES).forEach { cat ->
                        CategoryChip(cat, category == cat) { category = cat }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    SIcon(IconKind.SEARCH, p.muted, 19.dp)
                    Spacer(Modifier.width(9.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("किताब / कथा खोज्नुहोस्…",
                            fontFamily = Mukta, fontSize = 15.sp, color = p.muted)
                        BasicTextField(value = query, onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                            modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("यहाँ सार्वजनिक क्षेत्रका पुराना कृति र खुला इजाजत (CC BY-SA) का पाठ मात्र छन्, " +
                    "स्रोत र इजाजतसहित। Download गरेपछि इन्टरनेट बिना पढ्न मिल्छ।",
                    fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
                if (category == LibraryData.CAT_DHARMA) {
                    Spacer(Modifier.height(6.dp))
                    Text("शिव पुराण / भागवत पुराणको पूर्ण नेपाली खुला अनुवाद verified नभेटिएकाले " +
                        "पूर्ण ग्रन्थ राखिएको छैन — “पुराण” परिचय लेखमा सबै पुराणको सार छ।",
                        fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp,
                        color = SamacharColors.Red)
                }
                Spacer(Modifier.height(14.dp))
            }
            if (items.isEmpty()) {
                item { Text("भेटिएन।", fontFamily = Mukta, color = p.muted) }
            }
            items(items, key = { it.id + refreshTick }) { item ->
                val size = LibraryData.downloadSize(context, item.id)
                val pos = LibraryData.readingPos(state.prefs, item.id)
                Column(Modifier.fillMaxWidth().padding(bottom = 11.dp)
                    
                    .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha)
                    .pressClickable { openId = item.id }.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft),
                            contentAlignment = Alignment.Center) {
                            Text(item.title.take(1), fontFamily = SerifDevanagari,
                                fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = p.blue2)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontFamily = SerifDevanagari,
                                fontWeight = FontWeight.ExtraBold, fontSize = 17.5.sp, color = p.ink,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${item.author} • ${item.category} / ${item.subCategory}",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (pos.bookmarked) SIcon(IconKind.BOOKMARK, SamacharColors.Red, 19.dp)
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(item.description, fontFamily = Mukta, fontSize = 14.sp,
                        lineHeight = 21.sp, color = p.ink)
                    Spacer(Modifier.height(7.dp))
                    Text("स्रोत: ${item.sourceName} • ${item.licence}",
                        fontFamily = Mukta, fontSize = 11.5.sp, lineHeight = 17.sp, color = p.muted)
                    Spacer(Modifier.height(11.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SmallButton(if (pos.chapter > 0 || pos.itemIndex > 0) "पढ्न जारी राख्नुहोस्" else "पढ्नुहोस्",
                            SamacharColors.Blue, Color.White) { openId = item.id }
                        when {
                            downloadingId == item.id -> {
                                CircularProgressIndicator(color = SamacharColors.Red,
                                    modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(downloadProgress, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                                SmallButton("रोक्नुहोस्", p.soft, p.ink) {
                                    downloadJob?.cancel(); downloadingId = null
                                    state.toast = "Download रोकियो"
                                }
                            }
                            size > 0 -> {
                                Text("✓ Offline • ${OfflineLimits.formatBytes(size)}",
                                    fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp, color = p.green)
                                SmallButton("हटाउनुहोस्", p.soft, SamacharColors.Red) {
                                    LibraryData.deleteDownload(context, item.id)
                                    refreshTick++; state.toast = "Download हटाइयो"
                                }
                            }
                            else -> SmallButton("⬇ Download", p.soft, p.blue2) {
                                downloadingId = item.id; downloadProgress = "सुरु हुँदैछ…"
                                downloadJob = scope.launch {
                                    val (done, total) = LibraryData.download(context, item) { d, t ->
                                        downloadProgress = "${npNum(d)}/${npNum(t)} अध्याय"
                                    }
                                    downloadingId = null; refreshTick++
                                    state.toast = if (done > 0)
                                        "${item.title}: ${npNum(done)}/${npNum(total)} अध्याय offline भयो"
                                    else "Download भएन — इन्टरनेट जाँच गर्नुहोस्"
                                }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("कुल download: ${OfflineLimits.formatBytes(LibraryData.totalDownloadBytes(context))}",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

@Composable
private fun SmallButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(bg).pressClickable { onClick() }
        .padding(horizontal = 13.dp, vertical = 8.dp)) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp, color = fg)
    }
}

@Composable
fun LibraryReader(state: AppState, item: LibraryData.Item, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloaded by remember(item.id) { mutableStateOf(LibraryData.downloaded(context, item.id)) }
    var refs by remember(item.id) { mutableStateOf<List<LibraryData.ChapterRef>>(emptyList()) }
    var chapterIdx by remember(item.id) {
        mutableStateOf(LibraryData.readingPos(state.prefs, item.id).chapter)
    }
    var bookmarked by remember(item.id) {
        mutableStateOf(LibraryData.readingPos(state.prefs, item.id).bookmarked)
    }
    var onlineParas by remember(item.id) { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(false) }
    var downloading by remember(item.id) { mutableStateOf(false) }
    var progress by remember(item.id) { mutableStateOf("") }
    var showChapters by remember(item.id) { mutableStateOf(false) }
    var showVoicePrompt by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        VoicePack.refreshInstalled(context)
        NepaliVoicePlayer.speed = state.prefs.voiceSpeed
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = LibraryData.readingPos(state.prefs, item.id).itemIndex)

    LaunchedEffect(item.id) {
        refs = downloaded?.chapters?.map {
            LibraryData.ChapterRef(it.title, it.pageTitle)
        } ?: LibraryData.chapterRefs(item)
        if (chapterIdx >= refs.size) chapterIdx = 0
    }
    val chapter = downloaded?.chapters?.getOrNull(chapterIdx)
    val ref = refs.getOrNull(chapterIdx)
    LaunchedEffect(chapterIdx, downloaded) {
        onlineParas = emptyList()
        if (downloaded == null && ref != null) {
            loading = true
            onlineParas = LibraryData.fetchChapter(item, ref.pageTitle)
            loading = false
        }
    }
    // persist continue-reading position
    LaunchedEffect(listState.firstVisibleItemIndex, chapterIdx, bookmarked) {
        LibraryData.saveReadingPos(state.prefs, item.id,
            LibraryData.ReadingPos(chapterIdx, listState.firstVisibleItemIndex, bookmarked))
    }
    val paragraphs = chapter?.paragraphs ?: onlineParas

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(0.dp), GlassTokens.PanelAlpha).statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.5.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ref?.title ?: item.subCategory, fontFamily = Mukta, fontSize = 12.sp,
                    color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ToolTextButton("A−") {
                val v = (state.fontScale - 1f).coerceAtLeast(15f)
                state.fontScale = v; state.prefs.fontScale = v
            }
            Spacer(Modifier.width(7.dp))
            ToolTextButton("A+") {
                val v = (state.fontScale + 1f).coerceAtMost(22f)
                state.fontScale = v; state.prefs.fontScale = v
            }
            Spacer(Modifier.width(7.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(if (bookmarked) SamacharColors.Red else p.soft)
                .pressClickable {
                    bookmarked = !bookmarked
                    state.toast = if (bookmarked) "Bookmark भयो" else "Bookmark हटाइयो"
                }, contentAlignment = Alignment.Center) {
                SIcon(IconKind.BOOKMARK, if (bookmarked) Color.White else p.blue, 19.dp)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 30.dp)) {
            item {
                // v1.5.0: long-press select + copy in library reader
                SelectionContainer {
                    Column {
                        Text(item.title, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                            fontSize = 25.sp, lineHeight = 36.sp, color = p.ink)
                        Spacer(Modifier.height(6.dp))
                        Text("${item.author} • ${item.category} / ${item.subCategory}",
                            fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton(
                        when {
                            NepaliVoicePlayer.activeId == "lib:" + item.id &&
                                NepaliVoicePlayer.paused -> "▶ फेरि सुन्नुहोस्"
                            NepaliVoicePlayer.activeId == "lib:" + item.id -> "⏸ रोक्नुहोस्"
                            else -> "🎙 सुन्नुहोस्"
                        },
                        SamacharColors.Red, Color.White) {
                        when {
                            NepaliVoicePlayer.activeId == "lib:" + item.id ->
                                NepaliVoicePlayer.togglePause()
                            VoicePack.isInstalled(context) && paragraphs.isNotEmpty() -> {
                                showVoicePrompt = false
                                NepaliVoicePlayer.play(context, "lib:" + item.id,
                                    item.title,
                                    TtsText.sentences(
                                        item.title + "। " + (ref?.title ?: ""), paragraphs))
                            }
                            paragraphs.isEmpty() ->
                                state.toast = "पहिला अध्याय लोड हुन दिनुहोस्"
                            else -> showVoicePrompt = true
                        }
                    }
                    SmallButton("☰ अध्यायहरू (${npNum(refs.size)})", p.soft, p.blue2) {
                        showChapters = !showChapters
                    }
                    if (downloaded == null) {
                        SmallButton(if (downloading) "Download हुँदैछ $progress" else "⬇ Offline download",
                            SamacharColors.Blue, Color.White) {
                            if (!downloading) {
                                downloading = true
                                scope.launch {
                                    val (done, total) = LibraryData.download(context, item) { d, t ->
                                        progress = "${npNum(d)}/${npNum(t)}"
                                    }
                                    downloading = false
                                    downloaded = LibraryData.downloaded(context, item.id)
                                    state.toast = if (done > 0)
                                        "${npNum(done)}/${npNum(total)} अध्याय offline भयो"
                                    else "Download भएन — इन्टरनेट जाँच गर्नुहोस्"
                                }
                            }
                        }
                    } else {
                        Text("✓ Offline • ${OfflineLimits.formatBytes(downloaded!!.bytes)}",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = p.green,
                            modifier = Modifier.padding(top = 8.dp))
                        SmallButton("हटाउनुहोस्", p.soft, SamacharColors.Red) {
                            LibraryData.deleteDownload(context, item.id)
                            downloaded = null; state.toast = "Download हटाइयो"
                        }
                    }
                }
                if (showVoicePrompt && !VoicePack.installed) {
                    Spacer(Modifier.height(12.dp))
                    VoicePromptCard(state) {
                        showVoicePrompt = false
                        state.toast = "किताबका लागि नेपाली आवाज download गर्नुहोस्"
                    }
                }
                if (NepaliVoicePlayer.activeId == "lib:" + item.id) {
                    Spacer(Modifier.height(12.dp))
                    VoicePlayerBar(state, "lib:" + item.id)
                }
                if (showChapters) {
                    Spacer(Modifier.height(12.dp))
                    refs.forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                            .background(if (i == chapterIdx) p.soft else Color.Transparent)
                            .pressClickable {
                                chapterIdx = i; showChapters = false
                                scope.launch { listState.scrollToItem(0) }
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(npNum(i + 1), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp, color = p.blue2)
                            Spacer(Modifier.width(10.dp))
                            Text(r.title, fontFamily = Mukta,
                                fontWeight = if (i == chapterIdx) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 14.5.sp, color = p.ink)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (ref != null) {
                    Text(ref.title, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp, color = p.ink)
                    Spacer(Modifier.height(12.dp))
                }
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = SamacharColors.Red,
                            modifier = Modifier.size(19.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text("${item.sourceName} बाट लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (!loading && paragraphs.isEmpty()) {
                    Text("यो अध्याय लोड हुन सकेन। इन्टरनेट जाँच गरेर फेरि खोल्नुहोस्, " +
                        "वा माथिको Download बाट offline सुरक्षित गर्नुहोस्।",
                        fontFamily = Mukta, fontSize = 14.5.sp, lineHeight = 23.sp, color = p.muted)
                    Spacer(Modifier.height(12.dp))
                }
            }
            items(paragraphs.withIndex().toList(), key = { it.index }) { (_, para) ->
                // v1.5.0: long-press select + copy (per paragraph in lazy list)
                SelectionContainer {
                    Text(para, fontFamily = Mukta, fontSize = state.fontScale.sp,
                        lineHeight = (state.fontScale * 1.85f).sp, color = p.ink)
                }
                Spacer(Modifier.height(13.dp))
            }
            item {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (chapterIdx > 0) SmallButton("← अघिल्लो अध्याय", p.soft, p.blue2) {
                        chapterIdx--; scope.launch { listState.scrollToItem(0) }
                    }
                    if (chapterIdx < refs.size - 1) SmallButton("अर्को अध्याय →",
                        SamacharColors.Blue, Color.White) {
                        chapterIdx++; scope.launch { listState.scrollToItem(0) }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Column(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(14.dp)) {
                    Text("स्रोत: ${item.sourceName}", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = p.ink)
                    Text("इजाजत: ${item.licence}", fontFamily = Mukta,
                        fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
                    Spacer(Modifier.height(8.dp))
                    SmallButton("Original मा हेर्नुहोस्", p.card, p.blue2) {
                        openOriginal(context, item.sourceUrl)
                    }
                }
            }
        }
    }
}

/** Offline Pack card — used in Settings and the hub Offline screen. */
@Composable
fun OfflinePackCard(state: AppState) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var label by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    val usage = remember(tick, busy) { StorageInfo.usage(context) }
    var job by remember { mutableStateOf<Job?>(null) }

    Column(Modifier.fillMaxWidth()
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha).padding(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                contentAlignment = Alignment.Center) {
                SIcon(IconKind.DOC, p.blue2, 21.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Offline Pack", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp, color = p.ink)
                Text(if (state.prefs.offlinePackAt > 0)
                    "अन्तिम download: ${timeAgoNp(state.prefs.offlinePackAt)}"
                else "समाचार, राशिफल, दर, पात्रो, directory सबै offline",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Pack मा: पूरा समाचार (${npNum(usage.bodyCount)} वटा सुरक्षित), फोटो, राशिफल, " +
            "विनिमय दर, सुन, मौसम, NEPSE, खेलकुद, मोबाइल मूल्य। पात्रो, directory, संविधान " +
            "सूची र tools app मै भएकाले सधैं offline छन्।",
            fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
        if (busy) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(progress = { progress }, color = SamacharColors.Red,
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(label, fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
        }
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton(if (busy) "Download हुँदैछ…" else "⬇ Offline Pack download",
                SamacharColors.Blue, Color.White) {
                if (!busy) {
                    busy = true; progress = 0f; label = "सुरु हुँदैछ…"
                    job = scope.launch {
                        val result = SyncEngine.syncAll(context, state.prefs) { d, t, l ->
                            progress = if (t > 0) d.toFloat() / t * 0.8f else 0f; label = l
                        }
                        if (result.news.isNotEmpty()) {
                            state.news = result.news
                            state.lastUpdatedAt = state.prefs.lastFetchAt
                        }
                        label = "फोटो सुरक्षित हुँदैछ…"
                        prefetchImages(result.news.mapNotNull { it.imageUrl }) { d, t ->
                            progress = 0.8f + if (t > 0) d.toFloat() / t * 0.2f else 0.2f
                        }
                        state.prefs.offlinePackAt = System.currentTimeMillis()
                        state.offlineCount = result.offlineCount
                        if (result.techNews.isNotEmpty()) state.techNews = result.techNews
                        busy = false; tick++
                        state.toast = "Offline Pack तयार भयो — " +
                            "${npNum(result.bodiesReady)}/${npNum(result.bodiesTotal)} समाचार पूरा पढ्न मिल्छ"
                    }
                }
            }
            if (busy) SmallButton("रोक्नुहोस्", p.soft, p.ink) {
                job?.cancel(); busy = false; tick++; state.toast = "Download रोकियो"
            }
            if (!busy && usage.total > 0) SmallButton("Pack हटाउनुहोस्", p.soft, SamacharColors.Red) {
                StorageInfo.clearNewsCache(context, state.prefs)
                tick++; state.toast = "Offline Pack हटाइयो (किताब download बाँकी छ)"
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Storage: समाचार ${OfflineLimits.formatBytes(usage.bodies)} • " +
            "फोटो ${OfflineLimits.formatBytes(usage.images)} • " +
            "किताब ${OfflineLimits.formatBytes(usage.library)} • " +
            "जम्मा ${OfflineLimits.formatBytes(usage.total)}",
            fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
        Text("Cache सीमा: समाचार text ${OfflineLimits.formatBytes(OfflineLimits.BODY_CAP_BYTES)} " +
            "/ ${npNum(OfflineLimits.BODY_MAX_COUNT)} वटा / १४ दिन, फोटो ४० MB — पुरानो आफैं सफा हुन्छ।",
            fontFamily = Mukta, fontSize = 12.sp, lineHeight = 18.sp, color = p.muted)
    }
}

@Composable
fun OfflineScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize()) {
        SubBar("Offline / Auto-refresh", "OFFLINE", onBack)
        LazyColumn(state = state.listState("offline"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                OfflinePackCard(state)
                Spacer(Modifier.height(14.dp))
                OfflineSettingsCard(state, onRefresh)
                Spacer(Modifier.height(14.dp))
                Text("Radio र TV Live का लागि इन्टरनेट चाहिन्छ — ती offline हुँदैनन्।",
                    fontFamily = Mukta, fontSize = 13.sp, color = SamacharColors.Red)
            }
        }
    }
}

/** Auto-refresh toggles + storage, shared by Settings and Offline screen. */
@Composable
fun OfflineSettingsCard(state: AppState, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var auto by remember { mutableStateOf(state.prefs.autoRefresh) }
    var wifiOnly by remember { mutableStateOf(state.prefs.wifiOnlyRefresh) }
    var packWifi by remember { mutableStateOf(state.prefs.offlinePackWifiSync) }
    var intervalMin by remember { mutableStateOf(state.prefs.autoRefreshMinutes) }
    var chargingOnly by remember { mutableStateOf(state.prefs.chargingOnlyRefresh) }
    var tick by remember { mutableStateOf(0) }
    val usage = remember(tick) { StorageInfo.usage(context) }

    Column(Modifier.fillMaxWidth()
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha)) {
        SettingRow(IconKind.REFRESH,
            "Auto-refresh (${OfflineLimits.intervalLabelNp(intervalMin)}मा)",
            if (state.prefs.lastAutoRefreshAt > 0)
                "अन्तिम: ${timeAgoNp(state.prefs.lastAutoRefreshAt)} • background मा आफैं offline download"
            else "समाचार + पूरा text background मा आफैं update") {
            SamacharSwitch(auto) {
                auto = it; state.prefs.autoRefresh = it
                AutoRefreshWorker.schedule(context, state.prefs, replace = true)
                state.toast = if (it) "Auto-refresh खोलियो" else "Auto-refresh बन्द गरियो"
            }
        }
        DividerLine()
        Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
            Text("कति-कतिमा auto-refresh गर्ने?", fontFamily = Mukta,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.ink)
            Spacer(Modifier.height(4.dp))
            Text("छानेको समयमा समाचार आफैं refresh भएर offline download बस्छ। " +
                "Charging मा जोडेको बेला मात्र गर्ने हो भने तलको option खोल्नुहोस्।",
                fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfflineLimits.REFRESH_INTERVALS_MIN.forEach { mins ->
                    CategoryChip(OfflineLimits.intervalLabelNp(mins), intervalMin == mins) {
                        intervalMin = mins; state.prefs.autoRefreshMinutes = mins
                        if (!auto) { auto = true; state.prefs.autoRefresh = true }
                        AutoRefreshWorker.schedule(context, state.prefs, replace = true)
                        state.toast = "Auto-refresh: ${OfflineLimits.intervalLabelNp(mins)}मा"
                    }
                }
            }
        }
        DividerLine()
        SettingRow(IconKind.SHIELD, "Charging मा मात्र auto-refresh",
            "फोन charge मा जोडेको बेला मात्र आफैं update हुने") {
            SamacharSwitch(chargingOnly) {
                chargingOnly = it; state.prefs.chargingOnlyRefresh = it
                AutoRefreshWorker.schedule(context, state.prefs, replace = true)
                state.toast = if (it) "Charging मा मात्र refresh हुन्छ"
                    else "Charging बिना पनि refresh हुन्छ"
            }
        }
        DividerLine()
        SettingRow(IconKind.GLOBE, "WiFi मा मात्र refresh",
            "Mobile data बचाउन WiFi/unmetered मा मात्र") {
            SamacharSwitch(wifiOnly) {
                wifiOnly = it; state.prefs.wifiOnlyRefresh = it
                AutoRefreshWorker.schedule(context, state.prefs, replace = true)
            }
        }
        DividerLine()
        SettingRow(IconKind.DOC, "Offline Pack WiFi auto-sync",
            "WiFi भेटिँदा pack आफैं ताजा हुने") {
            SamacharSwitch(packWifi) {
                packWifi = it; state.prefs.offlinePackWifiSync = it
                AutoRefreshWorker.schedule(context, state.prefs, replace = true)
            }
        }
        DividerLine()
        SettingRow(IconKind.REFRESH, "अहिले सबै refresh गर्नुहोस्",
            (if (state.refreshing && state.refreshLabel != null) state.refreshLabel!!
            else OfflineLimits.updatedLabel(state.lastUpdatedAt)) +
                " • 📥 ${npNum(state.offlineCount)} समाचार offline") {
            SmallButton(if (state.refreshing) "हुँदैछ…" else "सबै रिफ्रेस", p.soft, p.blue2) {
                onRefresh()
            }
        }
        DividerLine()
        Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
            Text("Storage प्रयोग", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp, color = p.ink)
            Spacer(Modifier.height(5.dp))
            Text("समाचार text ${OfflineLimits.formatBytes(usage.bodies)} " +
                "(${npNum(usage.bodyCount)} वटा) • फोटो ${OfflineLimits.formatBytes(usage.images)} • " +
                "किताब ${OfflineLimits.formatBytes(usage.library)} • " +
                "जम्मा ${OfflineLimits.formatBytes(usage.total)}",
                fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
            Spacer(Modifier.height(10.dp))
            SmallButton("Cache सफा गर्नुहोस्", p.soft, SamacharColors.Red) {
                StorageInfo.clearNewsCache(context, state.prefs)
                tick++; state.toast = "Cache सफा भयो (किताब download बाँकी छ)"
            }
        }
    }
}

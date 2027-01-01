@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout

import androidx.compose.foundation.gestures.rememberDraggableState

import androidx.compose.foundation.gestures.draggable

import androidx.compose.foundation.gestures.Orientation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.BuildConfig
import com.arybishal.samachar.data.*
import com.arybishal.samachar.update.UpdateInfo
import com.arybishal.samachar.update.Updater
import com.arybishal.samachar.voice.NepaliVoicePlayer
import com.arybishal.samachar.work.Notify
import kotlinx.coroutines.launch
import java.util.Locale

enum class Tab(val labelNp: String, val icon: IconKind) {
    HOME("गृह", IconKind.HOME), SPORTS("खेलकुद", IconKind.TROPHY), RASHIFAL("राशिफल", IconKind.SUN),
    PATRO("पात्रो", IconKind.CALENDAR), HUB("उपयोगी", IconKind.GRID), SETTINGS("सेटिङ", IconKind.SETTINGS)
}

class AppState(val prefs: Prefs) {
    var tab by mutableStateOf(Tab.HOME)
    var dark by mutableStateOf(prefs.darkMode)
    var glassEnabled by mutableStateOf(prefs.glassEnabled)
    var glassIntensity by mutableStateOf(prefs.glassIntensity)
    var fontScale by mutableStateOf(prefs.fontScale)
    var news by mutableStateOf<List<NewsItem>>(emptyList())
    var loading by mutableStateOf(true)
    var refreshing by mutableStateOf(false)
    var online by mutableStateOf(true)
    var offlineNote by mutableStateOf<String?>(null)
    var category by mutableStateOf("मुख्य")
    var article by mutableStateOf<NewsItem?>(null)
    var searchOpen by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var fx by mutableStateOf<List<Repository.FxRate>>(emptyList())
    var weather by mutableStateOf<Repository.Weather?>(null)
    var gold by mutableStateOf<Repository.Gold?>(null)
    var rashifal by mutableStateOf<Repository.Rashifal?>(null)
    var rashifalLoading by mutableStateOf(true)
    var bookmarks by mutableStateOf<List<NewsItem>>(prefs.bookmarks())
    var toast by mutableStateOf<String?>(null)
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
    var lockPreview by mutableStateOf(false)
    var showOnboarding by mutableStateOf(!prefs.onboardingSeen)
    // Navigation stack (v1.2.0): back pops exactly one step, never exits
    // the app except from the home root. routeStack holds sub-screen routes.
    var routeStack by mutableStateOf<List<String>>(emptyList())
    val route: String? get() = routeStack.lastOrNull()
    fun navigate(r: String) { if (routeStack.lastOrNull() != r) routeStack = routeStack + r }
    fun goBack(): Boolean {
        if (routeStack.isEmpty()) return false
        routeStack = routeStack.dropLast(1); return true
    }
    fun clearRoutes() { routeStack = emptyList() }
    // article history so back from a related article returns one step
    var articleHistory by mutableStateOf<List<NewsItem>>(emptyList())
    fun openArticle(item: NewsItem) {
        article?.let { if (it.id != item.id) articleHistory = articleHistory + it }
        article = item
    }
    fun closeArticle(): Boolean {
        if (article == null) return false
        article = articleHistory.lastOrNull()
        articleHistory = articleHistory.dropLast(1)
        return true
    }
    // preserved scroll positions per screen (survive uncomposition)
    val listStates = mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>()
    fun listState(key: String) = listStates.getOrPut(key) { androidx.compose.foundation.lazy.LazyListState() }
    var lastUpdatedAt by mutableStateOf(0L)
    /** Notification tap target (item 24): opens the relevant page. */
    fun applyOpenTarget(target: String?) {
        if (target.isNullOrBlank()) return
        article = null; articleHistory = emptyList(); searchOpen = false
        when {
            target == "home" -> { tab = Tab.HOME; clearRoutes() }
            target == "rashifal" -> { tab = Tab.RASHIFAL; clearRoutes() }
            target == "sports" -> { tab = Tab.SPORTS; clearRoutes() }
            target == "patro" -> { tab = Tab.PATRO; clearRoutes() }
            target == "hub" -> { tab = Tab.HUB; clearRoutes() }
            target == "headlines" -> { tab = Tab.HOME; routeStack = listOf("headlines") }
            target.startsWith("route:") -> {
                tab = Tab.HUB; routeStack = listOf(target.removePrefix("route:"))
            }
            target.startsWith("article:") -> {
                val id = target.removePrefix("article:")
                tab = Tab.HOME; clearRoutes()
                val item = news.firstOrNull { it.id == id }
                    ?: prefs.cachedNews().firstOrNull { it.id == id }
                if (item != null) article = item
            }
        }
    }
    var nepse by mutableStateOf<ShareData.Market?>(null)
    var nepseLoading by mutableStateOf(true)
    // v1.5.0: Nepal tech/gadgets + live offline count + refresh progress
    var techNews by mutableStateOf<List<NewsItem>>(emptyList())
    var offlineCount by mutableStateOf(0)
    var refreshLabel by mutableStateOf<String?>(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(state: AppState, onRefresh: () -> Unit, onCheckUpdate: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    // System back: exactly one step back (item 2). Only home root exits.
    val canGoBack = state.showOnboarding || state.lockPreview || state.searchOpen || state.article != null ||
        state.routeStack.isNotEmpty() || state.tab != Tab.HOME
    androidx.activity.compose.BackHandler(enabled = canGoBack) {
        when {
            state.showOnboarding -> {
                state.prefs.onboardingSeen = true; state.showOnboarding = false
            }
            state.lockPreview -> state.lockPreview = false
            state.searchOpen -> { state.searchOpen = false; state.searchQuery = "" }
            state.article != null -> state.closeArticle()
            state.routeStack.isNotEmpty() -> state.goBack()
            state.tab != Tab.HOME -> state.tab = Tab.HOME
        }
    }
    LaunchedEffect(state.toast) {
        if (state.toast != null) { kotlinx.coroutines.delay(2400); state.toast = null }
    }
    val topBarSlot = remember { TopBarSlot() }
    val showChrome = state.article == null && !state.searchOpen && !state.showOnboarding && !state.lockPreview
    BackdropHost(Modifier.fillMaxSize().background(p.bg)) { backdrop ->
      CompositionLocalProvider(LocalTopBarSlot provides topBarSlot) {
        // ONLY scrollable content is recorded; glass bars are siblings above.
        Column(Modifier.fillMaxSize().recordBackdrop(backdrop)) {
            if (!state.online) {
                Row(Modifier.fillMaxWidth().background(SamacharColors.Red)
                    .statusBarsPadding().padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(OfflineLimits.offlineLabel(state.lastUpdatedAt) +
                        " • Radio/TV का लागि इन्टरनेट चाहिन्छ",
                        fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp, color = Color.White)
                }
            }
            Box(Modifier.weight(1f)) {
                val route = state.route
                if (route != null) {
                    val back: () -> Unit = { state.goBack() }
                    when (route) {
                        "saved" -> SavedScreen(state, back)
                        "radio" -> RadioScreen(state, back)
                        "tv" -> TvScreen(state, back)
                        "share" -> ShareScreen(state, back, onRefresh)
                        "patro" -> PatroScreen(state, back)
                        "converter" -> ConverterScreen(state, back)
                        "age" -> AgeScreen(state, back)
                        "land" -> LandScreen(state, back)
                        "emi" -> EmiScreen(state, back)
                        "preeti" -> PreetiScreen(state, back)
                        "emergency" -> EmergencyScreen(state, back)
                        "weather" -> WeatherScreen(state, back, onRefresh)
                        "goldfx" -> GoldFxScreen(state, back, onRefresh)
                        "pardesh" -> PardeshScreen(state, back, onRefresh)
                        "remittance" -> RemittanceScreen(state, back)
                        "salary" -> SalaryScreen(state, back)
                        "expense" -> ExpenseScreen(state, back)
                        "savings" -> SavingsScreen(state, back)
                        "rentsplit" -> RentSplitScreen(state, back)
                        "expiry" -> ExpiryScreen(state, back)
                        "worldclock" -> WorldClockScreen(state, back)
                        "prayer" -> PrayerScreen(state, back)
                        "flight" -> FlightScreen(state, back)
                        "typing" -> TypingScreen(state, back)
                        "emergency-abroad" -> EmergencyAbroadScreen(state, back)
                        "nepal-emergency" -> NepalEmergencyScreen(state, back)
                        "govoffices" -> GovOfficesScreen(state, back)
                        "schemes" -> SchemesScreen(state, back)
                        "health-insurance" -> HealthInsuranceScreen(state, back)
                        "shram" -> ShramScreen(state, back)
                        "customs" -> CustomsScreen(state, back)
                        "leaders" -> LeadersScreen(state, back)
                        "constitution" -> ConstitutionScreen(state, back)
                        "law" -> LawScreen(state, back)
                        "phoneprice" -> PhonePriceScreen(state, back)
                        "gadgets" -> GadgetsScreen(state, back, onRefresh)
                        "nepaltech" -> NepalTechScreen(state, back, onRefresh)
                        "offline" -> OfflineScreen(state, back, onRefresh)
                        "headlines" -> HeadlinesScreen(state, back)
                        "library" -> LibraryScreen(state, "सबै", back)
                        "library-katha" -> LibraryScreen(state, LibraryData.CAT_KATHA, back)
                        "library-lekh" -> LibraryScreen(state, LibraryData.CAT_LEKH, back)
                        "library-kitab" -> LibraryScreen(state, LibraryData.CAT_KITAB, back)
                        "library-dharma" -> LibraryScreen(state, LibraryData.CAT_DHARMA, back)
                        else -> HubScreen(state)
                    }
                } else when (state.tab) {
                    Tab.HOME -> HomeScreen(state, onRefresh)
                    Tab.SPORTS -> SportsScreen(state, onRefresh)
                    Tab.RASHIFAL -> RashifalScreen(state, onRefresh)
                    Tab.PATRO -> PatroScreen(state)
                    Tab.HUB -> HubScreen(state)
                    Tab.SETTINGS -> SettingsScreen(state, onCheckUpdate, onRefresh)
                }
            }
            // R12: content scrolls edge-to-edge UNDER floating glass nav;
            // lists carry 110dp bottom clearance so last row never clips.
        }
        // Glass chrome: siblings ABOVE recorded layer (max 2 real-blur surfaces)
        if (showChrome) {
            topBarSlot.spec?.let { spec -> GlassTopBar(state, spec, backdrop, Modifier.align(Alignment.TopCenter)) }
            BottomNav(state, backdrop, Modifier.align(Alignment.BottomCenter))
        }
        // article reader overlay: fade+scale in 180 / out 140, never blocks input
        var lastArticle by remember { mutableStateOf<NewsItem?>(null) }
        if (state.article != null) lastArticle = state.article
        AnimatedVisibility(state.article != null,
            enter = fadeIn(MotionTokens.tweenOut(MotionTokens.StandardMs)) +
                scaleIn(MotionTokens.tweenOut(MotionTokens.StandardMs), initialScale = 0.98f),
            exit = fadeOut(MotionTokens.tweenOut(MotionTokens.FastMs)) +
                scaleOut(MotionTokens.tweenOut(MotionTokens.FastMs), targetScale = 0.98f)) {
            lastArticle?.let { item ->
                ArticleScreen(state, item, onClose = { state.closeArticle() })
            }
        }
        AnimatedVisibility(state.searchOpen,
            enter = fadeIn(MotionTokens.tweenOut(MotionTokens.StandardMs)),
            exit = fadeOut(MotionTokens.tweenOut(MotionTokens.FastMs))) {
            SearchScreen(state)
        }
        if (state.lockPreview) LockPreview(state) { state.lockPreview = false }
        if (state.showOnboarding) OnboardingScreen {
            state.prefs.onboardingSeen = true
            state.showOnboarding = false
        }
        // toast pill (prototype: Nepali dark pill)
        AnimatedVisibility(state.toast != null,
            enter = slideInVertically(MotionTokens.tweenOut(MotionTokens.StandardMs)) { -it / 2 } + fadeIn(MotionTokens.tweenOut(MotionTokens.StandardMs)),
            exit = slideOutVertically(MotionTokens.tweenOut(MotionTokens.FastMs)) { -it / 2 } + fadeOut(MotionTokens.tweenOut(MotionTokens.FastMs)),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 80.dp)) {
            var toastDrag by remember { mutableStateOf(0f) }
            Box(Modifier.graphicsLayer { translationY = toastDrag.coerceAtMost(0f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (toastDrag < -40f) state.toast = null; toastDrag = 0f },
                        onDragCancel = { toastDrag = 0f },
                    ) { _, drag -> toastDrag += drag }
                }
                .glassTint(RoundedCornerShape(999.dp), alpha = GlassTokens.PanelAlpha, base = SamacharColors.Ink)
                .padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text(state.toast ?: "", fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp, color = Color.White)
            }
        }
        // update dialog
        state.updateInfo?.let { info ->
            val context = LocalContext.current
            var downloading by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { if (!downloading) state.updateInfo = null },
                containerColor = p.glassSurfaceColor().copy(alpha = GlassTokens.DialogAlpha),
                title = { Text("नयाँ अपडेट उपलब्ध छ", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, color = p.ink) },
                text = {
                    Column {
                        Text("Samachar v${info.versionName} (हाल v${BuildConfig.VERSION_NAME})",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold, color = p.blue2)
                        Spacer(Modifier.height(8.dp))
                        info.features.forEachIndexed { i, f ->
                            Text("${npNum(i + 1)}. $f", fontFamily = Mukta, fontSize = 14.5.sp, color = p.ink)
                        }
                        if (downloading) {
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(color = SamacharColors.Red, modifier = Modifier.fillMaxWidth())
                            Text("डाउनलोड हुँदैछ…", fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !downloading, onClick = {
                        downloading = true
                        scope.launch {
                            val ok = Updater.downloadAndInstall(context, info)
                            downloading = false
                            if (ok) state.updateInfo = null
                            else state.toast = "डाउनलोड भएन, फेरि प्रयास गर्नुहोस्"
                        }
                    }) { Text("अपडेट गर्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, color = SamacharColors.Red) }
                },
                dismissButton = {
                    TextButton(enabled = !downloading, onClick = { state.updateInfo = null }) {
                        Text("पछि", fontFamily = Mukta, color = p.muted)
                    }
                },
            )
        }
      }
    }
}

@Composable
fun GlassTopBar(state: AppState, spec: TopBarSpec, backdrop: SamacharBackdrop?, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)
            .heightIn(min = 60.dp).glassSurface(RoundedCornerShape(24.dp), backdrop)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (spec.isSub) {
            IconButtonBox(IconKind.BACK, onClick = { state.goBack() })
            Spacer(Modifier.width(12.dp))
            Column {
                Text(spec.titleNp, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp, lineHeight = 23.sp, color = p.blue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(spec.subEn, fontFamily = Mukta, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp, color = p.muted, maxLines = 1)
            }
        } else {
            Wordmark(spec.titleNp, spec.subEn)
            Spacer(Modifier.weight(1f))
            if (spec.showActions) {
                IconButtonBox(IconKind.SEARCH, onClick = { state.searchOpen = true })
                Spacer(Modifier.width(9.dp))
                IconButtonBox(IconKind.BELL, onClick = { state.lockPreview = true })
            }
        }
    }
}

@Composable
fun BottomNav(state: AppState, backdrop: SamacharBackdrop? = null, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val haptic = rememberHaptic()
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    // v2.0.5 B1-B3: indicator slides 1:1 under finger (tab units),
    // rubber-band 0.3x past ends, release springs seeded with velocity,
    // flick >800dp/s commits direction even if distance short.
    var navWidthPx by remember { mutableStateOf(1f) }
    val indicator = remember { Animatable(Tab.entries.indexOf(state.tab).toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragStartTab by remember { mutableStateOf(state.tab) }
    var dragAccum by remember { mutableStateOf(0f) }
    fun commit(tab: Tab) {
        if (tab != state.tab) haptic()
        state.tab = tab; state.article = null; state.articleHistory = emptyList(); state.clearRoutes()
    }
    // keep indicator on selected tab when changed by tap/back/deep-link
    LaunchedEffect(state.tab) {
        if (!dragging) {
            val target = Tab.entries.indexOf(state.tab).toFloat()
            if (kotlin.math.abs(indicator.value - target) > 0.01f) {
                if (reduced) indicator.snapTo(target)
                else indicator.animateTo(target, MotionTokens.springSettle())
            }
        }
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .heightIn(min = 64.dp).glassSurface(RoundedCornerShape(999.dp), backdrop)
            .onSizeChanged { navWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .draggable(
                state = rememberDraggableState { delta ->
                    dragAccum += delta
                    val step = navWidthPx / Tab.entries.size
                    val raw = Tab.entries.indexOf(dragStartTab) + dragAccum / step
                    val rubber = when {
                        raw < 0f -> raw * 0.3f
                        raw > Tab.entries.lastIndex -> Tab.entries.lastIndex + (raw - Tab.entries.lastIndex) * 0.3f
                        else -> raw
                    }
                    scope.launch { indicator.snapTo(rubber) }
                },
                orientation = Orientation.Horizontal,
                onDragStarted = {
                    dragging = true; dragAccum = 0f; dragStartTab = state.tab
                    scope.launch { indicator.stop() }
                },
                onDragStopped = { velocity ->
                    dragging = false
                    val step = navWidthPx / Tab.entries.size
                    val pos = indicator.value
                    val startIdx = Tab.entries.indexOf(dragStartTab)
                    val targetIdx = when {
                        velocity > 800f -> (startIdx + 1).coerceAtMost(Tab.entries.lastIndex)
                        velocity < -800f -> (startIdx - 1).coerceAtLeast(0)
                        else -> kotlin.math.round(pos + (velocity / step) * 0.12f)
                            .toInt().coerceIn(0, Tab.entries.lastIndex)
                    }
                    commit(Tab.entries[targetIdx])
                    scope.launch {
                        if (reduced) indicator.snapTo(targetIdx.toFloat())
                        else indicator.animateTo(
                            targetIdx.toFloat(), MotionTokens.springSettle(),
                            initialVelocity = velocity / step,
                        )
                    }
                    dragAccum = 0f
                },
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        val tabWidth = (maxWidth - 12.dp) / Tab.entries.size
        // sliding indicator pill behind tabs
        Box(
            Modifier.width(tabWidth).heightIn(min = 52.dp)
                .graphicsLayer { translationX = indicator.value * tabWidth.toPx() }
                .clip(RoundedCornerShape(999.dp))
                .background(p.glassSurfaceColor().copy(alpha = 0.92f))
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Tab.entries.forEach { tab ->
                val active = state.tab == tab ||
                    Tab.entries[kotlin.math.round(indicator.value).toInt()
                        .coerceIn(0, Tab.entries.lastIndex)] == tab
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp)
                        .pressClickable(role = Role.Tab, label = tab.labelNp, selectedState = state.tab == tab) {
                            commit(tab)
                        }
                        .padding(top = 5.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        SIcon(tab.icon, if (active) p.blue else p.ink.copy(alpha = 0.78f), 23.dp)
                        if (tab == Tab.HUB && state.bookmarks.isNotEmpty()) {
                            Box(Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-5).dp)
                                .height(17.dp).widthIn(min = 17.dp).clip(RoundedCornerShape(999.dp))
                                .background(SamacharColors.Red).padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center) {
                                Text(if (state.bookmarks.size > 99) "९९+" else npNum(state.bookmarks.size), fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp, color = Color.White)
                            }
                        }
                    }
                    Text(tab.labelNp, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 11.5.sp,
                        color = if (active) p.blue else p.ink.copy(alpha = 0.78f), maxLines = 1,
                        softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun AppBar(state: AppState, titleNp: String, subEn: String, showActions: Boolean = true, clearance: Boolean = true) {
    val slot = LocalTopBarSlot.current
    val spec = TopBarSpec(titleNp, subEn, isSub = false, showActions = showActions)
    SideEffect { if (slot != null && slot.spec != spec) slot.spec = spec }
    if (slot == null) {
        // fallback (previews / no host): plain bar, never inside a recorded layer claim
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) { Wordmark(titleNp, subEn) }
    } else if (clearance) {
        Spacer(Modifier.statusBarsPadding().height(82.dp))
    } // clearance=false: list carries top padding and scrolls UNDER glass bar (R12)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: AppState, onRefresh: () -> Unit) {
    val p = LocalPalette.current
    val bs = remember { todayBs() }
    val filtered = remember(state.news, state.category) {
        if (state.category == "मुख्य") state.news
        else state.news.filter { it.category == state.category }
    }
    val hero = if (state.category == "मुख्य") topStory(state.news) else filtered.firstOrNull()
    val latest = filtered.filter { it.id != hero?.id }
    val breaking = state.news.firstOrNull { isBreaking(it) && it.id != hero?.id } // never duplicate hero
    val pardeshNews = state.news.filter { it.category == "परदेश" && it.id != hero?.id }.take(3) // no duplicate of hero story
    val aed = state.fx.firstOrNull { it.code == "AED" }

    Column(Modifier.fillMaxSize()) {
        AppBar(state, "समाचार", "SAMACHAR", clearance = false)
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = state.refreshing, onRefresh = { onRefresh() }, modifier = Modifier.fillMaxSize(),
            indicator = {
                // bottom pill indicator: never covers utility card values
                if (state.refreshing) Box(
                    Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 80.dp)
                        .glassTint(RoundedCornerShape(999.dp), GlassTokens.PanelAlpha, base = SamacharColors.Ink)
                        .padding(horizontal = 16.dp, vertical = 9.dp)) {
                    Text("⟳ ताजा समाचार लोड हुँदैछ…", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                }
            },
        ) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            LazyColumn(state = state.listState("home"), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 84.dp, bottom = 132.dp)) {
                item {
        // dateline + offline count chip (v1.5.0 user request: date ko side
        // ma kati ota news offline chha dekhine; tap -> Offline screen)
        Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${weekdayNp()}, ${bs.formatNp()} वि.सं.", fontFamily = Mukta,
                    fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.blue2)
                Spacer(Modifier.width(9.dp))
                Row(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .pressClickable { state.navigate("offline") }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("📥 ${npNum(state.offlineCount)} offline सुरक्षित",
                        fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp, color = p.blue2)
                }
            }
            Text(adDateLine() + if (state.lastUpdatedAt > 0)
                "  •  ${OfflineLimits.updatedLabel(state.lastUpdatedAt)}" else "",
                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            if (state.refreshing && state.refreshLabel != null) {
                Text(state.refreshLabel!!, fontFamily = Mukta, fontSize = 12.sp,
                    color = SamacharColors.Red)
            }
        }
                }
                item {
        // breaking strip (full-bleed, scrolls under glass top bar)
        if (breaking != null) {
            val reducedMotion = rememberReducedMotion()
            var pulseOn by remember(breaking.id) { mutableStateOf(true) }
            LaunchedEffect(breaking.id) { kotlinx.coroutines.delay(4200); pulseOn = false }
            val pulse = rememberInfiniteTransition(label = "pulse")
            val pulseAlpha by pulse.animateFloat(1f, 0.35f,
                infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulseAlpha")
            val alpha = if (reducedMotion || !pulseOn) 1f else pulseAlpha
            Row(
                Modifier.layout { measurable, constraints ->
                        val extra = 32.dp.roundToPx()
                        val placeable = measurable.measure(constraints.copy(
                            minWidth = constraints.maxWidth + extra,
                            maxWidth = constraints.maxWidth + extra))
                        layout(constraints.maxWidth, placeable.height) {
                            placeable.placeRelative(-extra / 2, 0)
                        }
                    }.padding(top = 8.dp).background(SamacharColors.Red)
                    .pressClickable { state.openArticle(breaking) }
                    .heightIn(min = 40.dp).padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).alpha(alpha).clip(CircleShape).background(Color.White))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White)
                    .padding(horizontal = 9.dp, vertical = 2.dp)) {
                    Text("BREAKING", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp, color = SamacharColors.Red)
                }
                Spacer(Modifier.width(9.dp))
                Text(breaking.title, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
                }
                item { UtilityStrip(state) }
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHead("आजको मुख्य समाचार")
                    Spacer(Modifier.height(12.dp))
                }
                if (state.loading && state.news.isEmpty()) {
                    item { HomeSkeleton() }
                } else if (state.news.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("समाचार लोड हुन सकेन", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp, color = p.ink)
                            Text("इन्टरनेट जाँच गरेर फेरि प्रयास गर्नुहोस्।", fontFamily = Mukta, color = p.muted)
                            Spacer(Modifier.height(14.dp))
                            Box(Modifier.clip(RoundedCornerShape(13.dp)).background(SamacharColors.Red)
                                .pressClickable { onRefresh() }.padding(horizontal = 22.dp, vertical = 11.dp)) {
                                Text("फेरि प्रयास", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                }
                if (hero != null) {
                    item { HeroCard(hero) { state.openArticle(hero) } }
                }
                item {
                    Spacer(Modifier.height(16.dp))
                    // wrapping category chips (prototype: wrap, not scroll)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CATEGORIES.forEach { cat ->
                            val has = cat == "मुख्य" || state.news.any { it.category == cat }
                            if (has) CategoryChip(cat, state.category == cat) { state.category = cat }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    SectionHead("ताजा समाचार") {
                        Row(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                            .pressClickable { onRefresh() }.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            SIcon(IconKind.REFRESH, p.blue2, 15.dp)
                            Spacer(Modifier.width(5.dp))
                            Text("रिफ्रेस", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 13.sp, color = p.blue2)
                        }
                    }
                    if (state.offlineNote != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.offlineNote!!, fontFamily = Mukta, fontSize = 13.sp, color = SamacharColors.Red)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                items(latest.take(60).withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                    NewsRow(item) { state.openArticle(item) }
                }
                if (pardeshNews.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(20.dp))
                        PardeshBanner(state, aed?.perUnitBuy) { state.navigate("pardesh") }
                        Spacer(Modifier.height(6.dp))
                        pardeshNews.forEach { item ->
                            NewsRow(item) { state.openArticle(item) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UtilityStrip(state: AppState) {
    val p = LocalPalette.current
    val bs = remember { todayBs() }
    val aed = state.fx.firstOrNull { it.code == "AED" }
    val nepse = state.nepse
    Box(Modifier.fillMaxWidth()) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(end = 28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        item {
            UtilityTile(Modifier.width(104.dp), "AED दर",
                if (aed != null) "रु ${npGrouped(aed.perUnitBuy, 2)}" else "—",
                if (aed != null) "नेपाल राष्ट्र बैंक" else "लोड हुँदैछ") { state.navigate("pardesh") }
        }
        item {
            UtilityTile(Modifier.width(104.dp), "सुन / तोला",
                state.gold?.let { "रु ${npGrouped(it.perTola)}" } ?: "—",
                state.gold?.let {
                    val sign = if (it.changePct >= 0) "+" else "−"
                    "$sign${npDigits(String.format(Locale.US, "%.1f", kotlin.math.abs(it.changePct)))}% आज"
                } ?: "लोड हुँदैछ") { state.navigate("goldfx") }
        }
        item {
            UtilityTile(Modifier.width(104.dp), "NEPSE",
                nepse?.let { npGrouped(it.index, 2) } ?: "—",
                nepse?.let {
                    val sign = if (it.change >= 0) "▲" else "▼"
                    "$sign ${npGrouped(kotlin.math.abs(it.change), 2)} (${npDigits(String.format(Locale.US, "%.2f", kotlin.math.abs(it.changePct)))}%)"
                } ?: if (state.nepseLoading) "लोड हुँदैछ" else "उपलब्ध छैन") { state.navigate("share") }
        }
        item {
            UtilityTile(Modifier.width(104.dp), "काठमाडौं",
                state.weather?.let { "${npDigits(String.format(Locale.US, "%.0f", it.tempC))}°C" } ?: "—",
                state.weather?.let { Repository.weatherLabelNp(it.code) } ?: "लोड हुँदैछ") {
                state.navigate("weather")
            }
        }
        item {
            UtilityTile(Modifier.width(104.dp), bs.monthName,
                "${npNum(bs.day)} गते",
                state.rashifal?.tithi?.ifBlank { weekdayNp() } ?: weekdayNp()) { state.tab = Tab.PATRO }
        }
    }
    // scroll hint: fade + chevron so cut card reads as "more →"
    Box(Modifier.align(Alignment.CenterEnd).width(30.dp).height(74.dp)
        .background(androidx.compose.ui.graphics.Brush.horizontalGradient(
            listOf(Color.Transparent, p.bg))),
        contentAlignment = Alignment.CenterEnd) {
        Text("›", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp, color = p.muted)
    }
    }
}

@Composable
fun UtilityTile(modifier: Modifier, label: String, value: String, sub: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(modifier.glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
        .pressClickable { onClick() }.padding(horizontal = 10.dp, vertical = 11.dp)) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = p.muted,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = p.blue, style = TabularNumbers,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, fontFamily = Mukta, fontSize = 11.sp, color = p.muted,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun HeroCard(item: NewsItem, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(212.dp).clip(RoundedCornerShape(20.dp)).pressClickable(label = "${item.title}, ${item.sourceName}") { onClick() }) {
        NewsImage(item.imageUrl, Modifier.fillMaxSize(), item.sourceName)
        HeroGradient()
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            RedChip(item.category)
            Spacer(Modifier.height(8.dp))
            Text(item.title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp,
                lineHeight = 28.5.sp, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Text("${item.sourceName}  •  ${timeAgoNp(item.publishedAt)}", fontFamily = Mukta,
                fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun PardeshBanner(state: AppState, aedRate: Double?, onClick: () -> Unit) {
    val p = LocalPalette.current
    val img = state.news.firstOrNull { it.category == "परदेश" && it.imageUrl != null }?.imageUrl
    Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).pressClickable { onClick() }) {
        NewsImage(img, Modifier.fillMaxSize(), "परदेश")
        Box(Modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(SamacharColors.Blue.copy(alpha = 0.92f), SamacharColors.Blue.copy(alpha = 0.35f)))))
        Column(Modifier.align(Alignment.CenterStart).padding(16.dp)) {
            Box(Modifier.clip(RoundedCornerShape(7.dp)).background(SamacharColors.Blue2)
                .padding(horizontal = 9.dp, vertical = 4.dp)) {
                Text("परदेश", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = Color.White)
            }
            Spacer(Modifier.height(7.dp))
            Text("परदेशमा रहेका नेपालीका लागि", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp, color = Color.White)
            Text("विनिमय दर, रोजगार र परदेश समाचार", fontFamily = Mukta, fontSize = 13.5.sp,
                color = Color.White.copy(alpha = 0.85f))
            if (aedRate != null) {
                Spacer(Modifier.height(9.dp))
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Text("1 AED = रु ${npGrouped(aedRate, 2)}", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = SamacharColors.Blue)
                }
            }
        }
    }
}

// ================= Article reader =================
/** List behind the headline notification — the exact 5 titles
 *  shown, each tap opens its article. Falls back to latest news. */
@Composable
fun HeadlinesScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ids = remember { state.prefs.lastHeadlineIds }
    val pool = state.news.ifEmpty { state.prefs.cachedNews() }
    val items = ids.mapNotNull { id -> pool.firstOrNull { it.id == id } }
        .ifEmpty { pool.take(5) }
    Column(Modifier.fillMaxSize()) {
        SubBar("मुख्य समाचार", "HEADLINES", onBack)
        LazyColumn(state = state.listState("headlines"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                Text("सूचनामा देखाइएका ${npNum(items.size)} शीर्षक — tap गरेर पूरा समाचार पढ्नुहोस्",
                    fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                Spacer(Modifier.height(10.dp))
            }
            items(items.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                NewsRow(item) { state.openArticle(item) }
            }
        }
    }
}

@Composable
fun ArticleScreen(state: AppState, item: NewsItem, onClose: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val fontSize = state.fontScale
    val scope = rememberCoroutineScope()
    var saved by remember(item.id) { mutableStateOf(state.bookmarks.any { it.id == item.id }) }
    var speaking by remember { mutableStateOf(false) }
    // v1.6.0 local Nepali voice
    var showVoicePrompt by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        VoicePack.refreshInstalled(context)
        NepaliVoicePlayer.speed = state.prefs.voiceSpeed
    }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val ne = engine?.setLanguage(Locale("ne", "NP"))
                if (ne == TextToSpeech.LANG_MISSING_DATA || ne == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val hi = engine?.setLanguage(Locale("hi", "IN"))
                    if (hi == TextToSpeech.LANG_MISSING_DATA || hi == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine?.setLanguage(Locale.ENGLISH)
                    }
                }
                engine?.setSpeechRate(0.92f)
            }
        }
        engine
    }
    DisposableEffect(item.id) { onDispose { tts?.stop() } }
    val related = state.news.filter { it.id != item.id && it.category == item.category }.take(4)
    val feedParagraphs = remember(item.id) {
        val text = item.body.ifBlank { item.summary }
        text.split(Regex("\\n{2,}")).map { it.trim() }.filter { it.length > 2 }
    }
    // Full-article extraction (v1.2.0 item 10): if the feed body is short,
    // fetch + extract the original page body on-device; fail soft to summary.
    var extracted by remember(item.id) { mutableStateOf<List<String>>(emptyList()) }
    var extracting by remember(item.id) { mutableStateOf(false) }
    var extractTried by remember(item.id) { mutableStateOf(false) }
    // v1.7.0: a stored/feed text counts as full only by quality — a short
    // stored description no longer blocks live full-article extraction.
    suspend fun loadFull(force: Boolean) {
        if (item.link.isBlank() || extracting) return
        extracting = true
        val fresh = try { ArticleExtract.fetchParagraphs(item.link, force) }
                    catch (_: Exception) { emptyList() }
        if (ArticleExtract.chars(fresh) > ArticleExtract.chars(extracted)) {
            extracted = fresh
            ArticleBodyStore.write(context, item, fresh)
        }
        extractTried = true
        extracting = false
    }
    LaunchedEffect(item.id) {
        val stored = ArticleBodyStore.read(context, item)
        if (stored.isNotEmpty()) extracted = stored
        val best = maxOf(ArticleExtract.chars(stored),
            feedParagraphs.sumOf { it.length })
        if (!ArticleExtract.isFullBody(
                if (ArticleExtract.chars(stored) >= feedParagraphs.sumOf { it.length })
                    stored else feedParagraphs, item.summary)) {
            loadFull(false)
        } else if (best < 1200) {
            // medium feed body may still be a padded description: verify
            loadFull(false)
        }
    }
    val paragraphs = if (extracted.isNotEmpty() &&
        extracted.sumOf { it.length } > feedParagraphs.sumOf { it.length })
        extracted else feedParagraphs
    val hasFullBody = ArticleExtract.isFullBody(paragraphs, item.summary)

    Column(Modifier.fillMaxSize().background(p.bg)) {
        // reader top bar
        Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(0.dp), GlassTokens.PanelAlpha).statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = { tts?.stop(); onClose() })
            Spacer(Modifier.width(10.dp))
            Text(item.sourceName, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
            ToolTextButton("A−") { val v = (state.fontScale - 1f).coerceAtLeast(15f); state.fontScale = v; state.prefs.fontScale = v }
            Spacer(Modifier.width(8.dp))
            ToolTextButton("A+") { val v = (state.fontScale + 1f).coerceAtMost(21f); state.fontScale = v; state.prefs.fontScale = v }
            Spacer(Modifier.width(8.dp))
            IconButtonBox(if (p.dark) IconKind.SUN else IconKind.MOON, onClick = {
                state.dark = !state.dark; state.prefs.darkMode = state.dark
            })
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(state = state.listState("article:" + item.id), modifier = Modifier.fillMaxHeight().widthIn(max = 680.dp), contentPadding = PaddingValues(bottom = 30.dp)) {
            item {
                NewsImage(item.imageUrl, Modifier.fillMaxWidth().height(222.dp), item.sourceName)
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp)) {
                    RedChip(item.category)
                    Spacer(Modifier.height(11.dp))
                    // v1.5.0: long-press select + copy headline/summary
                    SelectionContainer {
                        Column {
                            Text(item.title, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp, lineHeight = 37.sp, color = p.ink)
                            // v1.6.1: decode entities (cached items may hold
                            // literal &nbsp;) and hide a mismatched summary
                            val cleanSummary = Rss.decodeEntities(item.summary)
                                .replace(Regex("\\s+"), " ").trim()
                            if (cleanSummary.isNotBlank() && item.body.isNotBlank() &&
                                summaryBelongs(item.title, cleanSummary, item.body)) {
                                Spacer(Modifier.height(10.dp))
                                Text(cleanSummary.take(280), fontFamily = Mukta, fontSize = 17.sp,
                                    lineHeight = 28.9.sp, color = p.muted)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    // v1.6.0: TOP prominent listen button — whole article in
                    // the downloaded Nepali voice, play/pause state right here.
                    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(15.dp)).background(SamacharColors.Red)
                        .pressClickable {
                            when {
                                NepaliVoicePlayer.activeId == item.id ->
                                    NepaliVoicePlayer.togglePause()
                                speaking -> { tts?.stop(); speaking = false }
                                VoicePack.isInstalled(context) -> {
                                    showVoicePrompt = false
                                    NepaliVoicePlayer.play(context, item.id, item.title,
                                        TtsText.sentences(item.title, paragraphs))
                                }
                                else -> showVoicePrompt = true
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(when {
                                NepaliVoicePlayer.activeId == item.id &&
                                    NepaliVoicePlayer.paused -> "▶  फेरि सुन्नुहोस्"
                                NepaliVoicePlayer.activeId == item.id &&
                                    NepaliVoicePlayer.preparing -> "⏳  आवाज तयार हुँदैछ…"
                                NepaliVoicePlayer.activeId == item.id -> "⏸  रोक्नुहोस्"
                                speaking -> "⏸  रोक्नुहोस्"
                                else -> "▶  समाचार सुन्नुहोस्"
                            },
                            fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp, color = Color.White)
                        Spacer(Modifier.width(9.dp))
                        Text("नेपाली आवाज", fontFamily = Mukta,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f))
                    }
                    if (showVoicePrompt && !VoicePack.installed) {
                        Spacer(Modifier.height(13.dp))
                        VoicePromptCard(state) {
                            showVoicePrompt = false
                            val text = item.title + "। " + paragraphs.joinToString(" ")
                            tts?.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, item.id)
                            speaking = true
                        }
                    }
                    if (NepaliVoicePlayer.activeId == item.id) {
                        Spacer(Modifier.height(13.dp))
                        VoicePlayerBar(state, item.id)
                    }
                    if (NepaliVoicePlayer.errorLabel != null &&
                        NepaliVoicePlayer.activeId == null) {
                        Spacer(Modifier.height(10.dp))
                        Text(NepaliVoicePlayer.errorLabel!!, fontFamily = Mukta,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = SamacharColors.Red)
                    }
                    Spacer(Modifier.height(14.dp))
                    // source card
                    Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(SamacharColors.Blue),
                            contentAlignment = Alignment.Center) {
                            Text(item.sourceName.take(1), fontFamily = SerifDevanagari,
                                fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color.White)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("स्रोत: ${item.sourceName}", fontFamily = Mukta,
                                fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = p.ink)
                            Text(timeAgoNp(item.publishedAt), fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                        Row(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.CardAlpha)
                            .pressClickable { openOriginal(context, item.link) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Original मा पढ्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 13.sp, color = p.blue2)
                            Spacer(Modifier.width(4.dp))
                            SIcon(IconKind.EXTERNAL, p.blue2, 14.dp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    // save / share actions (listen is the top button above)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        ActionButton(Modifier.weight(1f), if (saved) "सुरक्षित भयो" else "सुरक्षित",
                            IconKind.BOOKMARK,
                            if (saved) SamacharColors.Blue else p.soft,
                            if (saved) Color.White else p.ink) {
                            saved = state.prefs.toggleBookmark(item)
                            if (saved && paragraphs.isNotEmpty())
                                ArticleBodyStore.write(context, item, paragraphs)
                            state.bookmarks = state.prefs.bookmarks()
                            state.toast = if (saved) "समाचार सुरक्षित भयो" else "सुरक्षितबाट हटाइयो"
                        }
                        ActionButton(Modifier.weight(1f), "सेयर", IconKind.SHARE, p.soft, p.ink) {
                            shareNews(context, item)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    if (extracting) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SamacharColors.Red,
                                modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(9.dp))
                            Text("पूरा समाचार ${item.sourceName} बाट लोड हुँदैछ…",
                                fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                        }
                        Spacer(Modifier.height(13.dp))
                    }
                    // v1.5.0: long-press select + copy across body paragraphs
                    SelectionContainer {
                        Column {
                            paragraphs.forEach { para ->
                                Text(para, fontFamily = Mukta, fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.85f).sp, color = p.ink)
                                Spacer(Modifier.height(13.dp))
                            }
                        }
                    }
                    if (!hasFullBody && !extracting) {
                        // v1.7.0: description-only is labelled honestly,
                        // with in-app retry before sending user outside.
                        Text(if (extractTried)
                                "अहिले विवरण मात्र देखिएको छ — पूरा समाचार लोड गर्न फेरि प्रयास गर्नुहोस्।"
                             else "पूरा समाचार लोड हुँदैछ…",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp, color = SamacharColors.Red)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ActionButton(Modifier.weight(1f), "पूरा समाचार लोड गर्नुहोस्",
                                IconKind.REFRESH, SamacharColors.Red, Color.White) {
                                scope.launch { loadFull(true) }
                            }
                            ActionButton(Modifier.weight(1f), "Original मा पढ्नुहोस्",
                                IconKind.EXTERNAL, SamacharColors.Blue, Color.White) {
                                openOriginal(context, item.link)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    // dashed no-ads box
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, SamacharColors.DashedBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        SIcon(IconKind.SHIELD, SamacharColors.Green, 24.dp)
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text("विज्ञापनरहित पठन", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp, color = p.ink)
                            Text("Samachar मा कुनै विज्ञापन छैन। समाचारको श्रेय मूल स्रोतलाई जान्छ।",
                                fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                        }
                    }
                }
            }
            if (related.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 18.dp)) {
                        Spacer(Modifier.height(22.dp))
                        SectionHead("सम्बन्धित समाचार")
                        Spacer(Modifier.height(4.dp))
                    }
                }
                items(related.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, rel) ->
                    Column(Modifier.padding(horizontal = 18.dp)) {
                        NewsRow(rel) { tts?.stop(); speaking = false; state.openArticle(rel) }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun ToolTextButton(label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(48.dp).pressClickable(label = label) { onClick() },
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
            contentAlignment = Alignment.Center) {
            Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.blue)
        }
    }
}

@Composable
fun ActionButton(modifier: Modifier, label: String, icon: IconKind, bg: Color, fg: Color, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    Row(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp)).background(bg)
        .pressClickable(label = label) { haptic(); onClick() }.padding(horizontal = 10.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        SIcon(icon, fg, 19.dp)
        Spacer(Modifier.width(7.dp))
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = fg,
            maxLines = 1)
    }
}

fun openOriginal(context: Context, url: String) {
    if (!url.startsWith("https://") && !url.startsWith("http://")) return
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build()
            .launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { }
    }
}

fun shareNews(context: Context, item: NewsItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, "${item.title}\n\nस्रोत: ${item.sourceName}\n${item.link}\n\n— Samachar app बाट")
    }
    try { context.startActivity(Intent.createChooser(intent, "समाचार सेयर गर्नुहोस्")) } catch (_: Exception) { }
}

// ================= Search =================
@Composable
fun SearchScreen(state: AppState) {
    val p = LocalPalette.current
    val q = state.searchQuery.trim()
    val searchable = remember(state.news, state.bookmarks) {
        (state.news + state.bookmarks + state.prefs.cachedNews())
            .distinctBy { it.id }
    }
    val results = if (q.isBlank()) emptyList() else searchable.filter {
        it.title.contains(q, true) || it.summary.contains(q, true) || it.sourceName.contains(q, true)
    }
    Column(Modifier.fillMaxSize().background(p.bg).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = { state.searchOpen = false; state.searchQuery = "" })
            Spacer(Modifier.width(10.dp))
            Row(Modifier.weight(1f).glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SIcon(IconKind.SEARCH, p.muted, 19.dp)
                Spacer(Modifier.width(9.dp))
                Box(Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text("समाचार खोज्नुहोस्…", fontFamily = Mukta, fontSize = 15.5.sp, color = p.muted)
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { state.searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.5.sp, color = p.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.searchQuery.isNotEmpty()) {
                    Box(Modifier.size(48.dp).pressClickable(label = "खोज मेटाउनुहोस्") { state.searchQuery = "" }, contentAlignment = Alignment.Center) { SIcon(IconKind.X, p.muted, 18.dp) }
                }
            }
        }
        if (q.isBlank()) {
            Column(Modifier.padding(18.dp)) {
                SectionHead("लोकप्रिय विषय")
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("सरकार", "क्रिकेट", "दुबई", "कतार", "शेयर बजार", "मौसम", "निर्वाचन", "फिल्म").forEach { t ->
                        CategoryChip(t, false) { state.searchQuery = t }
                    }
                }
            }
        } else if (results.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("“$q” का लागि समाचार भेटिएन", fontFamily = Mukta, fontWeight = FontWeight.Bold, color = p.ink)
                Text("अर्को शब्दले खोज्नुहोस्।", fontFamily = Mukta, color = p.muted)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                item {
                    Text("${npNum(results.size)} वटा समाचार भेटियो", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.muted)
                    Spacer(Modifier.height(6.dp))
                }
                items(results.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                    NewsRow(item) { state.searchOpen = false; state.openArticle(item) }
                }
            }
        }
    }
}

// ================= Lock-screen push preview (prototype mockup, real notification style) =================
@Composable
fun LockPreview(state: AppState, onClose: () -> Unit) {
    val breaking = state.news.firstOrNull { isBreaking(it) } ?: state.news.firstOrNull()
    val digest = state.news.take(3)
    val now = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kathmandu"))
    Box(Modifier.fillMaxSize().background(SamacharColors.Blue)) {
        NewsImage(breaking?.imageUrl, Modifier.fillMaxSize(), "")
        Box(Modifier.fillMaxSize().background(Color(0x8C06142D)))
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Samachar सूचना नमुना", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                    .size(48.dp).pressClickable(label = "बन्द गर्नुहोस्") { onClose() }.padding(8.dp), contentAlignment = Alignment.Center) {
                    SIcon(IconKind.X, Color.White, 18.dp)
                }
            }
            Spacer(Modifier.height(38.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(npDigits(String.format(Locale.US, "%d:%02d", now.hour, now.minute)),
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 66.sp, color = Color.White)
                val bs = todayBs()
                Text("${weekdayNp()}, ${bs.formatNp()}", fontFamily = Mukta, fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.9f))
            }
            Spacer(Modifier.height(34.dp))
            if (breaking != null) {
                NotifCard("BREAKING", breaking.title, "${breaking.sourceName} • ${timeAgoNp(breaking.publishedAt)}") {
                    onClose(); state.openArticle(breaking)
                }
                Spacer(Modifier.height(12.dp))
            }
            if (digest.isNotEmpty()) {
                NotifCard("बिहानको सारांश", "आजका मुख्य समाचार",
                    digest.joinToString("\n") { "• ${it.title}" }) {
                    onClose(); state.tab = Tab.HOME
                }
            }
            Spacer(Modifier.weight(1f))
            Text("वास्तविक सूचना फोनको notification मा यसरी नै देखिन्छ। सेटिङबाट बन्द/खोल्न सकिन्छ।",
                fontFamily = Mukta, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun NotifCard(tag: String, title: String, body: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(Color(0xEBF8FAFD)).pressClickable { onClick() }.padding(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(22.dp)
            Spacer(Modifier.width(8.dp))
            Text("SAMACHAR", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp,
                letterSpacing = 1.2.sp, color = SamacharColors.Muted)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(SamacharColors.Red)
                .padding(horizontal = 7.dp, vertical = 2.dp)) {
                Text(tag, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 10.5.sp, color = Color.White)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
            lineHeight = 22.sp, color = SamacharColors.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(body, fontFamily = Mukta, fontSize = 13.5.sp, lineHeight = 19.sp,
            color = SamacharColors.Muted, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row {
            Text("पढ्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp,
                color = SamacharColors.Blue2)
            Spacer(Modifier.width(22.dp))
            Text("पछि", fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.5.sp,
                color = SamacharColors.Muted)
        }
    }
}

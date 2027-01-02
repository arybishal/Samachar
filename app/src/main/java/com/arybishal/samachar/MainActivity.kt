package com.arybishal.samachar

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.arybishal.samachar.data.ArticleBodyStore
import com.arybishal.samachar.data.KeyDataCache
import com.arybishal.samachar.data.OfflineLimits
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.SyncEngine
import com.arybishal.samachar.data.TechData
import com.arybishal.samachar.ui.AppRoot
import com.arybishal.samachar.ui.AppState
import com.arybishal.samachar.ui.ImageCache
import com.arybishal.samachar.ui.SamacharTheme
import com.arybishal.samachar.update.Updater
import com.arybishal.samachar.work.AutoRefreshWorker
import com.arybishal.samachar.work.Notify
import com.arybishal.samachar.data.npNum
import kotlinx.coroutines.launch

class SamacharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Launch-path audit (AGENTS.md lesson): non-essential startup work
        // is guarded so a worker/notification failure can never crash launch.
        try { ImageCache.diskDir = java.io.File(cacheDir, "images") } catch (_: Throwable) { }
        // v2.0.6: audio (Listen/Nepali voice) removed — delete the old
        // downloaded voice pack + stale settings once, off the main thread,
        // guarded so it can never block or crash launch.
        try {
            Thread {
                try { java.io.File(filesDir, "voice").deleteRecursively() } catch (_: Throwable) { }
                try {
                    getSharedPreferences("samachar", MODE_PRIVATE).edit()
                        .remove("voiceSpeed").apply()
                } catch (_: Throwable) { }
                try {
                    getSystemService(android.app.NotificationManager::class.java)
                        ?.deleteNotificationChannel("nepali_voice")
                } catch (_: Throwable) { }
            }.start()
        } catch (_: Throwable) { }
        try { Notify.ensureChannels(this) } catch (_: Throwable) { }
        try { Notify.scheduleAll(this, Prefs(this)) } catch (_: Throwable) { }
        try { AutoRefreshWorker.schedule(this, Prefs(this)) } catch (_: Throwable) { }
        try { com.arybishal.samachar.work.MorningRefreshWorker.schedule(this, Prefs(this)) } catch (_: Throwable) { }
        // v1.3.0 widgets: keep periodic refresh scheduled if any widget placed
        try {
            val awm = android.appwidget.AppWidgetManager.getInstance(this)
            val providers = listOf(
                com.arybishal.samachar.widget.NewsWidget::class.java,
                com.arybishal.samachar.widget.PatroWidget::class.java,
                com.arybishal.samachar.widget.RashifalWidget::class.java,
                com.arybishal.samachar.widget.FxWidget::class.java,
                com.arybishal.samachar.widget.NepseWidget::class.java,
                com.arybishal.samachar.widget.ToolsWidget::class.java,
                com.arybishal.samachar.widget.WeatherGoldWidget::class.java,
            )
            val anyWidget = providers.any {
                awm.getAppWidgetIds(android.content.ComponentName(this, it)).isNotEmpty()
            }
            if (anyWidget) com.arybishal.samachar.work.WidgetUpdateWorker.schedulePeriodic(this)
        } catch (_: Throwable) { }
    }
}

class MainActivity : ComponentActivity() {
    private var pendingOpenTarget by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenTarget = intent.getStringExtra("open_target")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        pendingOpenTarget = intent?.getStringExtra("open_target")
        super.onCreate(savedInstanceState)
        // 120fps: ask for the display's highest refresh rate (item 5)
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val modes = display?.supportedModes ?: emptyArray()
                val best = modes.maxByOrNull { it.refreshRate }
                if (best != null && best.refreshRate > 60f) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = best.modeId
                        preferredRefreshRate = best.refreshRate
                    }
                }
            }
        } catch (_: Throwable) { }
        val prefs = Prefs(this)
        setContent {
            val state = remember { AppState(prefs) }
            val scope = rememberCoroutineScope()

            fun isOnline(): Boolean = try {
                val cm = getSystemService(android.net.ConnectivityManager::class.java)
                val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                caps != null && caps.hasCapability(
                    android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } catch (_: Throwable) { true }

            fun loadCachedKeyData() {
                if (state.fx.isEmpty()) state.fx = KeyDataCache.loadFx(prefs)
                if (state.weather == null) state.weather = KeyDataCache.loadWeather(prefs)
                if (state.gold == null) state.gold = KeyDataCache.loadGold(prefs)
                if (state.rashifal == null) {
                    state.rashifal = KeyDataCache.loadRashifal(prefs)
                    if (state.rashifal != null) state.rashifalLoading = false
                }
                if (state.nepse == null) {
                    state.nepse = KeyDataCache.loadNepse(prefs)
                    if (state.nepse != null) state.nepseLoading = false
                }
            }

            fun refresh(manual: Boolean) {
                if (state.refreshing) return
                state.online = isOnline()
                scope.launch {
                    state.refreshing = true
                    state.refreshLabel = "सबै update हुँदैछ…"
                    val result = try {
                        SyncEngine.syncAll(this@MainActivity, prefs,
                            onNewsReady = { fresh ->
                                state.news = fresh
                                state.lastUpdatedAt = prefs.lastFetchAt
                                state.loading = false
                                state.offlineNote = null
                            }) { _, _, label ->
                            state.refreshLabel = label
                        }
                    } catch (_: Throwable) { null }
                    state.refreshLabel = null
                    if (result != null) {
                        state.offlineCount = result.offlineCount
                        if (result.techNews.isNotEmpty()) state.techNews = result.techNews
                    }
                    if (result != null && result.fetchedFresh) {
                        state.news = result.news
                        state.lastUpdatedAt = prefs.lastFetchAt
                        state.online = true
                        state.offlineNote = if (result.failedSources.isNotEmpty())
                            "केही स्रोत लोड भएनन्: ${result.failedSources.joinToString(", ")}" else null
                        if (manual) state.toast =
                            "सबै अपडेट भयो • 📥 ${npNum(result.offlineCount)} समाचार offline तयार"
                    } else {
                        if (result != null && result.news.isNotEmpty()) state.news = result.news
                        state.online = isOnline()
                        state.offlineNote = OfflineLimits.offlineLabel(prefs.lastFetchAt) +
                            " — इन्टरनेट आएपछि आफैं update हुन्छ।"
                        if (manual) state.toast = "अपडेट हुन सकेन, इन्टरनेट जाँच गर्नुहोस्"
                    }
                    loadCachedKeyData()
                    state.loading = false
                    state.refreshing = false
                    state.rashifalLoading = false
                    state.nepseLoading = false
                }
            }

            fun checkUpdate(manual: Boolean) {
                scope.launch {
                    val info = Updater.check()
                    if (info != null) state.updateInfo = info
                    else if (manual) state.toast = "तपाईं नवीनतम संस्करणमा हुनुहुन्छ"
                }
            }

            // Notification permission only after intro explains why (item 26)
            LaunchedEffect(state.showOnboarding) {
                if (!state.showOnboarding) Notify.requestPermissionHint(this@MainActivity)
            }
            LaunchedEffect(pendingOpenTarget) {
                if (pendingOpenTarget != null) {
                    state.applyOpenTarget(pendingOpenTarget)
                    pendingOpenTarget = null
                }
            }
            LaunchedEffect(Unit) {
                // instant open from cache, then live refresh in background
                state.lastUpdatedAt = prefs.lastFetchAt
                state.online = isOnline()
                try { state.offlineCount = ArticleBodyStore.count(this@MainActivity) }
                catch (_: Throwable) { }
                try { state.techNews = TechData.loadCache(prefs) } catch (_: Throwable) { }
                loadCachedKeyData()
                val cached = prefs.cachedNews()
                if (cached.isNotEmpty()) {
                    state.news = cached
                    state.loading = false
                    state.offlineNote = if (state.online)
                        "पछिल्लो सुरक्षित समाचार — ताजा लोड हुँदैछ…"
                    else OfflineLimits.offlineLabel(prefs.lastFetchAt)
                }
                // v2.0.0: refresh on open when >30 min old (was 2h — user
                // saw stale "2 hours ago" on open); manual always works
                if (cached.isEmpty() || OfflineLimits.isStaleMinutes(prefs.lastFetchAt, 15)) {
                    refresh(manual = false)
                } else {
                    state.loading = false
                    state.rashifalLoading = false
                    state.nepseLoading = false
                    // still make sure shown news bodies are offline-ready
                    scope.launch {
                        OfflineLimits.prefetchSet(cached).forEach {
                            SyncEngine.ensureBody(this@MainActivity, it)
                        }
                        try { state.offlineCount = ArticleBodyStore.count(this@MainActivity) }
                        catch (_: Throwable) { }
                    }
                }
                checkUpdate(manual = false)
            }

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        state.online = isOnline()
                        if (OfflineLimits.isStaleMinutes(prefs.lastFetchAt, 15)) {
                            refresh(manual = false)
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            SamacharTheme(dark = state.dark, fontScale = state.fontScale, glass = com.arybishal.samachar.ui.GlassConfig(state.glassEnabled, state.glassIntensity)) {
                AppRoot(state, onRefresh = { refresh(manual = true) }, onCheckUpdate = { checkUpdate(it) })
            }
        }
    }
}

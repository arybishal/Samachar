package com.arybishal.samachar

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.Repository
import com.arybishal.samachar.data.ShareData
import com.arybishal.samachar.ui.AppRoot
import com.arybishal.samachar.ui.AppState
import com.arybishal.samachar.ui.ImageCache
import com.arybishal.samachar.ui.SamacharTheme
import com.arybishal.samachar.update.Updater
import com.arybishal.samachar.work.Notify
import kotlinx.coroutines.launch

class SamacharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ImageCache.diskDir = java.io.File(cacheDir, "images")
        Notify.ensureChannels(this)
        Notify.scheduleAll(this, Prefs(this))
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
        } catch (_: Exception) { }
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
        } catch (_: Exception) { }
        val prefs = Prefs(this)
        setContent {
            val state = remember { AppState(prefs) }
            val scope = rememberCoroutineScope()

            fun refresh(manual: Boolean) {
                if (state.refreshing) return
                scope.launch {
                    state.refreshing = true
                    val result = Repository.fetchNews(prefs.enabledSources, prefs.allSources())
                    if (result.items.isNotEmpty()) {
                        state.news = result.items
                        prefs.saveCachedNews(result.items)
                        prefs.lastFetchAt = System.currentTimeMillis()
                        state.lastUpdatedAt = prefs.lastFetchAt
                        state.offlineNote = if (result.failedSources.isNotEmpty())
                            "केही स्रोत लोड भएनन्: ${result.failedSources.joinToString(", ")}" else null
                        if (manual) state.toast = "ताजा समाचार अपडेट भयो"
                    } else {
                        state.offlineNote = "इन्टरनेट छैन — पछिल्लो सुरक्षित समाचार देखाइएको छ।"
                        if (manual) state.toast = "अपडेट हुन सकेन, इन्टरनेट जाँच गर्नुहोस्"
                    }
                    state.loading = false
                    state.refreshing = false
                }
                scope.launch { val fx = Repository.fetchFx(); if (fx.isNotEmpty()) state.fx = fx }
                scope.launch { Repository.fetchWeather()?.let { state.weather = it } }
                scope.launch { Repository.fetchGold()?.let { state.gold = it } }
                scope.launch {
                    ShareData.fetchMarket()?.let { state.nepse = it }
                    state.nepseLoading = false
                }
                scope.launch {
                    val r = Repository.fetchRashifal()
                    if (r != null) state.rashifal = r
                    state.rashifalLoading = false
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
                val cached = prefs.cachedNews()
                if (cached.isNotEmpty()) {
                    state.news = cached
                    state.loading = false
                    state.offlineNote = "पछिल्लो सुरक्षित समाचार — ताजा लोड हुँदैछ…"
                }
                refresh(manual = false)
                checkUpdate(manual = false)
            }

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                        System.currentTimeMillis() - prefs.lastFetchAt > 10 * 60_000L &&
                        prefs.lastFetchAt > 0) {
                        refresh(manual = false)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            SamacharTheme(dark = state.dark, fontScale = state.fontScale) {
                AppRoot(state, onRefresh = { refresh(manual = true) }, onCheckUpdate = { checkUpdate(it) })
            }
        }
    }
}

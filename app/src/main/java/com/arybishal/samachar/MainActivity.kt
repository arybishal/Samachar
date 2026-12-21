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
import com.arybishal.samachar.ui.SamacharTheme
import com.arybishal.samachar.update.Updater
import com.arybishal.samachar.work.Notify
import kotlinx.coroutines.launch

class SamacharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notify.ensureChannels(this)
        Notify.scheduleAll(this, Prefs(this))
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

            LaunchedEffect(Unit) {
                // instant open from cache, then live refresh in background
                val cached = prefs.cachedNews()
                if (cached.isNotEmpty()) {
                    state.news = cached
                    state.loading = false
                    state.offlineNote = "पछिल्लो सुरक्षित समाचार — ताजा लोड हुँदैछ…"
                }
                Notify.requestPermissionHint(this@MainActivity)
                refresh(manual = false)
                checkUpdate(manual = false)
            }

            SamacharTheme(dark = state.dark, fontScale = state.fontScale) {
                AppRoot(state, onRefresh = { refresh(manual = true) }, onCheckUpdate = { checkUpdate(it) })
            }
        }
    }
}

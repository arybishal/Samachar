package com.arybishal.samachar.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.Worker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arybishal.samachar.data.OfflineLimits
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.SyncEngine
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

/**
 * v1.4.0 auto-refresh: every 2 hours in background (WorkManager periodic,
 * battery-friendly — no exact alarms, no foreground service). Refreshes
 * news + full bodies + rashifal/exchange/gold/weather/NEPSE/sports and
 * phone prices (daily TTL) into the offline cache.
 * WiFi-only option maps to NetworkType.UNMETERED. The Offline Pack WiFi
 * auto-sync option uses the same worker with an unmetered constraint and
 * also stamps the pack time after a successful sync.
 */
class AutoRefreshWorker(context: Context, params: WorkerParameters) :
    Worker(context, params) {

    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.autoRefresh && !prefs.offlinePackWifiSync) return Result.success()
        return try {
            val result = runBlocking { SyncEngine.syncAll(applicationContext, prefs) }
            if (result.news.isEmpty()) Result.retry()
            else {
                prefs.lastAutoRefreshAt = System.currentTimeMillis()
                if (prefs.offlinePackWifiSync) prefs.offlinePackAt = System.currentTimeMillis()
                Result.success()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val NAME = "samachar-auto-refresh"

        /** Pure constraint choice (unit-tested). */
        fun networkType(wifiOnly: Boolean): NetworkType =
            if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED

        fun schedule(context: Context, prefs: Prefs, replace: Boolean = false) {
            val wm = WorkManager.getInstance(context)
            if (!prefs.autoRefresh && !prefs.offlinePackWifiSync) {
                wm.cancelUniqueWork(NAME)
                return
            }
            val wifiOnly = prefs.wifiOnlyRefresh || prefs.offlinePackWifiSync
            val req = PeriodicWorkRequest.Builder(
                AutoRefreshWorker::class.java,
                OfflineLimits.AUTO_REFRESH_HOURS, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(networkType(wifiOnly))
                    .setRequiresBatteryNotLow(true)
                    .build())
                .build()
            // KEEP on app start (don't reset the 2h clock); REPLACE when the
            // user toggles a setting so WiFi-only takes effect immediately.
            wm.enqueueUniquePeriodicWork(NAME,
                if (replace) ExistingPeriodicWorkPolicy.REPLACE
                else ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}

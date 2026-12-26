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
 * Auto-refresh in background (WorkManager periodic, battery-friendly —
 * no exact alarms, no foreground service). v1.4.0: every 2 hours.
 * v1.5.0: user timing 25/40/60/120 minutes, optional charging-only
 * (Constraints.setRequiresCharging) and WiFi-only (UNMETERED), in any
 * combination the user picks in Settings. Each run refreshes news +
 * Nepal tech/gadgets + full bodies + rashifal/exchange/gold/weather/
 * NEPSE/sports and phone prices (daily TTL) into the offline cache, so
 * everything shown stays readable offline within the existing caps.
 * The Offline Pack WiFi auto-sync option uses the same worker with an
 * unmetered constraint and stamps the pack time after a successful sync.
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
                Notify.checkMatchReminders(applicationContext, prefs)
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
            val minutes = OfflineLimits.validInterval(prefs.autoRefreshMinutes)
            val req = PeriodicWorkRequest.Builder(
                AutoRefreshWorker::class.java,
                minutes.toLong(), TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(networkType(wifiOnly))
                    .setRequiresCharging(prefs.chargingOnlyRefresh)
                    .setRequiresBatteryNotLow(true)
                    .build())
                .build()
            // KEEP on app start (don't reset the clock); REPLACE when the
            // user changes timing/WiFi/charging so it takes effect at once.
            wm.enqueueUniquePeriodicWork(NAME,
                if (replace) ExistingPeriodicWorkPolicy.REPLACE
                else ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}

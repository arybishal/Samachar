package com.arybishal.samachar.work

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.SyncEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

/**
 * v2.0.0 user order 2026-12-27: बिहान ७ बजे पुरानो news delete + नयाँ
 * update — WiFi भए मात्र। WiFi छैन भने delete हुँदैन (पुरानो पढिरहने),
 * WiFi आएपछि त्यही बिहान (७–१२) retry हुन्छ। Mobile data/offline मा
 * कहिल्यै delete हुँदैन। Fetch पहिला सफल भएपछि मात्र old bodies
 * delete (bookmarks/saved, notified history, voice pack, library
 * downloads कहिल्यै delete हुँदैनन्)।
 */
object MorningGate {
    enum class Decision { RUN, SKIP_DISABLED, SKIP_DONE_TODAY, SKIP_OUTSIDE_WINDOW, WAIT_WIFI }

    /** Pure WiFi-gate logic (unit-tested). Window 07:00–12:00 local. */
    fun decide(enabled: Boolean, hour: Int, lastRunDay: String,
               today: String, unmetered: Boolean): Decision = when {
        !enabled -> Decision.SKIP_DISABLED
        lastRunDay == today -> Decision.SKIP_DONE_TODAY
        hour < 7 || hour >= 12 -> Decision.SKIP_OUTSIDE_WINDOW
        !unmetered -> Decision.WAIT_WIFI
        else -> Decision.RUN
    }

    /** Delay ms until next 07:00 local (today if before 7, else tomorrow). */
    fun delayUntilNext7am(now: LocalDateTime): Long {
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(7, 0))
        if (!now.isBefore(target)) target = target.plusDays(1)
        return java.time.Duration.between(now, target).toMillis().coerceAtLeast(0)
    }
}

class MorningRefreshWorker(context: Context, params: WorkerParameters) :
    Worker(context, params) {

    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val today = LocalDate.now().toString()
        val decision = MorningGate.decide(
            enabled = prefs.morningRefresh,
            hour = LocalDateTime.now().hour,
            lastRunDay = prefs.morningLastRunDay,
            today = today,
            unmetered = isUnmetered(applicationContext),
        )
        return try {
            when (decision) {
                MorningGate.Decision.RUN -> {
                    val result = runBlocking {
                        SyncEngine.syncAll(applicationContext, prefs,
                            replaceOldNews = true)
                    }
                    if (result.fetchedFresh) {
                        prefs.morningLastRunDay = today
                        prefs.morningLastStatus =
                            "आज बिहान WiFi मा नयाँ समाचार update भयो"
                        scheduleNext(applicationContext, prefs)
                        Result.success()
                    } else {
                        // fetch failed: old news kept untouched, retry on WiFi
                        prefs.morningLastStatus =
                            "WiFi मा update हुन सकेन — पुरानो समाचार सुरक्षित छ, फेरि प्रयास हुन्छ"
                        Result.retry()
                    }
                }
                MorningGate.Decision.WAIT_WIFI -> {
                    prefs.morningLastStatus =
                        "WiFi छैन — पुरानो समाचार delete भएको छैन, WiFi आएपछि update हुन्छ"
                    Result.retry() // UNMETERED constraint gates the retry
                }
                else -> {
                    scheduleNext(applicationContext, prefs)
                    Result.success()
                }
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val NAME = "samachar-morning-refresh"

        fun isUnmetered(context: Context): Boolean = try {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        } catch (_: Exception) { false }

        fun schedule(context: Context, prefs: Prefs, replace: Boolean = false) {
            val wm = WorkManager.getInstance(context)
            if (!prefs.morningRefresh) { wm.cancelUniqueWork(NAME); return }
            // If already past 7 and not run today, run soon (WiFi-gated by
            // constraint + gate window); else wait until next 7:00.
            val now = LocalDateTime.now()
            val dueToday = now.hour in 7..11 &&
                prefs.morningLastRunDay != LocalDate.now().toString()
            val delay = if (dueToday) 0L else MorningGate.delayUntilNext7am(now)
            val req = OneTimeWorkRequest.Builder(MorningRefreshWorker::class.java)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED) // WiFi only
                    .build())
                .build()
            wm.enqueueUniqueWork(NAME,
                if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
        }

        private fun scheduleNext(context: Context, prefs: Prefs) {
            // chain: tomorrow 7:00 (replace the finished one-time work)
            if (!prefs.morningRefresh) return
            val delay = MorningGate.delayUntilNext7am(LocalDateTime.now())
            val req = OneTimeWorkRequest.Builder(MorningRefreshWorker::class.java)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, req)
        }
    }
}

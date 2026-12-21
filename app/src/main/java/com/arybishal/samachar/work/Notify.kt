package com.arybishal.samachar.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.arybishal.samachar.MainActivity
import com.arybishal.samachar.R
import com.arybishal.samachar.data.*
import kotlinx.coroutines.runBlocking
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Real on-device notifications (no server needed):
 * - Periodic WorkManager RSS check (~30 min) -> breaking / multi-portal story alert
 * - Morning 7am digest (Nepal time) with top headlines + rashifal reminder
 * True server FCM push needs the user's Firebase project (next step, not faked).
 */
object Notify {
    const val CHANNEL_BREAKING = "breaking"
    const val CHANNEL_DIGEST = "digest"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_BREAKING, "Breaking समाचार", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "ठूलो / breaking समाचारको सूचना"
        })
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_DIGEST, "बिहानको सारांश र राशिफल", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "बिहान ७ बजे मुख्य समाचार र राशिफल"
        })
    }

    fun requestPermissionHint(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 && context is android.app.Activity) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(context,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    fun scheduleAll(context: Context, prefs: Prefs) {
        ensureChannels(context)
        val wm = WorkManager.getInstance(context)
        if (prefs.breakingPush) {
            val req = PeriodicWorkRequest.Builder(BreakingWorker::class.java, 30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork("samachar-breaking", ExistingPeriodicWorkPolicy.KEEP, req)
        } else {
            wm.cancelUniqueWork("samachar-breaking")
        }
        if (prefs.digestPush || prefs.rashifalPush || prefs.ipoAlert) {
            val delay = minutesUntilNext7amNepal()
            val req = OneTimeWorkRequest.Builder(DigestWorker::class.java)
                .setInitialDelay(delay, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniqueWork("samachar-digest", ExistingWorkPolicy.REPLACE, req)
        } else {
            wm.cancelUniqueWork("samachar-digest")
        }
    }

    fun minutesUntilNext7amNepal(): Long {
        val zone = ZoneId.of("Asia/Kathmandu")
        val now = java.time.ZonedDateTime.now(zone)
        var target = now.toLocalDate().atTime(7, 0).atZone(zone)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return java.time.Duration.between(now, target).toMinutes().coerceAtLeast(1)
    }

    fun inQuietHours(prefs: Prefs): Boolean {
        if (!prefs.quietHours) return false
        val t = LocalTime.now(ZoneId.of("Asia/Kathmandu"))
        return t.hour >= 22 || t.hour < 6
    }

    fun post(context: Context, channel: String, id: Int, title: String, body: String, tag: String) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", if (channel == CHANNEL_DIGEST) "home" else "home")
        }
        val pending = PendingIntent.getActivity(context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_samachar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText(tag)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(if (channel == CHANNEL_BREAKING)
                NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, notif) } catch (_: SecurityException) { }
    }
}

class BreakingWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.breakingPush || Notify.inQuietHours(prefs)) return Result.success()
        val result = runBlocking { Repository.fetchNews(prefs.enabledSources, prefs.allSources()) }
        if (result.items.isEmpty()) return Result.retry()
        prefs.saveCachedNews(result.items)
        val seen = prefs.seenBreakingIds.toMutableSet()
        val cutoff = System.currentTimeMillis() - 3 * 3600_000L
        val candidates = result.items.filter { item ->
            isBreaking(item) && item.publishedAt > cutoff && item.id !in seen &&
                (item.category in prefs.pushCategories || "मुख्य" in prefs.pushCategories)
        }.take(2)
        for (item in candidates) {
            Notify.post(applicationContext, Notify.CHANNEL_BREAKING, item.id.hashCode(),
                "🔴 ${item.title}", "${item.sourceName} • ${timeAgoNp(item.publishedAt)}", "BREAKING")
            seen.add(item.id)
        }
        // also mark current breaking as seen so first run doesn't spam old news
        result.items.filter { isBreaking(it) }.forEach { seen.add(it.id) }
        prefs.seenBreakingIds = seen
        return Result.success()
    }
}

class DigestWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        try {
            if (prefs.digestPush) {
                val result = runBlocking { Repository.fetchNews(prefs.enabledSources, prefs.allSources()) }
                val top = result.items.sortedByDescending { it.dupCount * 10 - (System.currentTimeMillis() - it.publishedAt) / 3600000 }
                    .take(5)
                if (top.isNotEmpty()) {
                    prefs.saveCachedNews(result.items)
                    val body = top.mapIndexed { i, n -> "${npNum(i + 1)}. ${n.title}" }.joinToString("\n")
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST, 7001,
                        "☀️ आजका मुख्य समाचार", body, "बिहानको सारांश")
                }
            }
            if (prefs.rashifalPush && prefs.myRashi >= 0) {
                val rashi = runBlocking { Repository.fetchRashifal() }
                val name = Repository.RASHI_NAMES.getOrNull(prefs.myRashi)
                val text = if (name != null) rashi?.byRashi?.get(name) else null
                if (name != null && !text.isNullOrBlank()) {
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST, 7002,
                        "🔮 आजको राशिफल: $name", text, "राशिफल")
                }
            }
            if (prefs.ipoAlert) {
                // daily IPO check piggybacks on the 7am worker
                val detail = runBlocking { ShareData.fetchDetail() }
                val seen = prefs.seenIpoCompanies.toMutableSet()
                val fresh = detail.ipos.filter { it.company !in seen }
                for (ipo in fresh.take(3)) {
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST,
                        7100 + (ipo.company.hashCode() and 0xFF),
                        "📈 नयाँ IPO: ${ipo.company}",
                        listOf(ipo.dateRange, ipo.units).filter { it.isNotBlank() }
                            .joinToString(" • ").ifBlank { "शेयर बजार section मा हेर्नुहोस्" },
                        "IPO")
                }
                detail.ipos.forEach { seen.add(it.company) }
                prefs.seenIpoCompanies = seen
            }
        } finally {
            Notify.scheduleAll(applicationContext, prefs) // reschedule for tomorrow 7am
        }
        return Result.success()
    }
}

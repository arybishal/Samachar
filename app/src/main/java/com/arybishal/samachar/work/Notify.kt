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
    const val CHANNEL_EMERGENCY = "emergency"
    const val CHANNEL_HEADLINES = "headlines"
    const val CHANNEL_SPORTS = "sports"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_BREAKING, "Breaking समाचार", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "ठूलो / breaking समाचारको सूचना"
        })
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_EMERGENCY, "आपतकालीन / ठूलो घटना", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "भूकम्प, दुर्घटना जस्ता ठूला घटनाको सूचना (धेरै portal ले पुष्टि गरेपछि मात्र)"
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_DIGEST, "बिहानको सारांश र राशिफल", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "बिहान ७ बजे मुख्य समाचार र राशिफल"
        })
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_SPORTS, "खेलकुद — नेपालको खेल", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "तपाईंले 🔔 थिचेको नेपालको खेल सुरु हुनुअघि सूचना"
        })
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL_HEADLINES, "मुख्य समाचार (२–३ घण्टा)", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "हरेक २ वा ३ घण्टामा ५ मुख्य समाचार, पूरा शीर्षक सहित"
        })
    }

    /**
     * v1.8.0 match reminder: bell-toggled matches starting within 24h
     * notify once (never repeat), respecting quiet hours + daily cap.
     * Called after auto-refresh sync and sports tab fetch.
     */
    fun checkMatchReminders(context: Context, prefs: Prefs) {
        try {
            if (prefs.matchReminders.isEmpty() || inQuietHours(prefs)) return
            val feed = KeyDataCache.loadSports(prefs) ?: return
            val now = System.currentTimeMillis()
            val due = (feed.cricketUpcoming + feed.upcoming).filter { m ->
                m.id in prefs.matchReminders && m.id !in prefs.matchReminderSent &&
                    m.startEpochMs in now..(now + 24 * 3600_000L)
            }
            for (m in due) {
                if (prefs.notifyRemainingToday(now) <= 0) return
                post(context, CHANNEL_SPORTS, 7000 + (m.id.hashCode() and 0x3FF),
                    "🏏 ${m.home} vs ${m.away}",
                    listOf(m.title, m.format, m.league, m.venue,
                        "नेपाल समय ${m.time} • ${SportsData.countdownLabel(m.startEpochMs, now)}")
                        .filter { it.isNotBlank() }.joinToString(" • "),
                    "खेलकुद", openTarget = "sports")
                prefs.matchReminderSent = prefs.matchReminderSent + m.id
                prefs.addNotifySentToday(1, now)
            }
        } catch (_: Exception) { }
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
            val req = PeriodicWorkRequest.Builder(BreakingWorker::class.java, 60, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork("samachar-breaking", ExistingPeriodicWorkPolicy.KEEP, req)
        } else {
            wm.cancelUniqueWork("samachar-breaking")
        }
        // v1.5.0: headline notification every 2/3 hours (user setting)
        if (prefs.headlinePush) {
            val req = PeriodicWorkRequest.Builder(
                HeadlineWorker::class.java, prefs.headlineIntervalHours.toLong(), TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork("samachar-headlines",
                ExistingPeriodicWorkPolicy.REPLACE, req)
        } else {
            wm.cancelUniqueWork("samachar-headlines")
        }
        if (prefs.digestPush || prefs.rashifalPush || prefs.ipoAlert || prefs.docExpiries().isNotEmpty()) {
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

    /** openTarget: "home" | "rashifal" | "sports" | "route:share" |
     *  "route:expiry" | "article:<id>" — tap opens the relevant page. */
    fun post(context: Context, channel: String, id: Int, title: String, body: String,
             tag: String, openTarget: String = "home") {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_target", openTarget)
            data = android.net.Uri.parse("samachar://open/" + id)
        }
        val pending = PendingIntent.getActivity(context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_samachar)
            .setLargeIcon(largeIcon(context))
            .setColor(0xFF0B2C5F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText(tag)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(if (channel == CHANNEL_DIGEST)
                NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (channel == CHANNEL_EMERGENCY)
                NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_EVENT)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, notif) } catch (_: SecurityException) { }
    }

    /**
     * v1.7.0 (user order): exactly 5 news, each its OWN grouped
     * notification so the FULL title is readable expanded (BigTextStyle
     * carries title + summary, never pre-truncated) and tapping it opens
     * that article's full reader. A group summary lists all 5 titles.
     */
    fun postNewsGroup(context: Context, items: List<NewsItem>, channel: String,
                      groupKey: String, groupTitle: String) {
        ensureChannels(context)
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        val nm = NotificationManagerCompat.from(context)
        val summaryStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(groupTitle)
            .setSummaryText("Samachar • ${npNum(items.size)} समाचार")
        items.forEachIndexed { i, n ->
            summaryStyle.addLine("${npNum(i + 1)}. ${n.title}")
            val id = 7600 + (n.id.hashCode() and 0x3FF)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_target", "article:" + n.id)
                data = android.net.Uri.parse("samachar://open/" + id)
            }
            val pending = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val body = listOf(n.title, n.summary.trim(),
                "${n.sourceName} • ${timeAgoNp(n.publishedAt)}")
                .filter { it.isNotBlank() }.joinToString("\n\n")
            val notif = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_samachar)
                .setLargeIcon(largeIcon(context))
                .setColor(0xFF0B2C5F.toInt())
                .setContentTitle(n.title)
                .setContentText(n.summary.ifBlank { n.sourceName })
                .setStyle(NotificationCompat.BigTextStyle()
                    .setBigContentTitle(n.title).bigText(body))
                .setSubText(n.sourceName)
                .setGroup(groupKey)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .build()
            try { nm.notify(id, notif) } catch (_: SecurityException) { }
        }
        val summaryId = 7500 + (groupKey.hashCode() and 0x3F)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_target", "headlines")
            data = android.net.Uri.parse("samachar://open/headlines")
        }
        val pending = PendingIntent.getActivity(context, summaryId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val summary = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_samachar)
            .setLargeIcon(largeIcon(context))
            .setColor(0xFF0B2C5F.toInt())
            .setContentTitle(groupTitle)
            .setContentText(items.first().title)
            .setStyle(summaryStyle)
            .setGroup(groupKey)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()
        try { nm.notify(summaryId, summary) } catch (_: SecurityException) { }
    }

    private var cachedLarge: android.graphics.Bitmap? = null
    private fun largeIcon(context: Context): android.graphics.Bitmap? {
        cachedLarge?.let { return it }
        return try {
            val d = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_notif_large)
                ?: return null
            val bmp = android.graphics.Bitmap.createBitmap(192, 192,
                android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            cachedLarge = bmp
            bmp
        } catch (_: Exception) { null }
    }
}

class BreakingWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.breakingPush) return Result.success()
        val quiet = Notify.inQuietHours(prefs)
        val result = runBlocking { Repository.fetchNews(prefs.enabledSources, prefs.allSources()) }
        if (result.items.isEmpty()) return Result.retry()
        prefs.saveCachedNews(result.items)
        prefs.lastFetchAt = System.currentTimeMillis()
        runBlocking {
            OfflineLimits.prefetchSet(result.items).take(40).forEach {
                SyncEngine.ensureBody(applicationContext, it)
            }
        }
        // v1.7.0: one unified history — a story notified by ANY type
        // (breaking/digest/morning, any portal) never repeats. Breaking
        // means confirmed by 3+ portals (or emergency), not a keyword.
        val history = prefs.notifiedHistory()
        val cutoff = System.currentTimeMillis() - 3 * 3600_000L
        val candidates = NotifyHistory.freshOnly(result.items, history).filter { item ->
            val emergency = isEmergency(item)
            (emergency || item.dupCount >= 3) && item.publishedAt > cutoff &&
                (emergency || !quiet) &&
                (item.category in prefs.pushCategories || "मुख्य" in prefs.pushCategories || emergency)
        }.sortedWith(compareByDescending<NewsItem> { isEmergency(it) }
            .thenByDescending { it.publishedAt })
        val emergency = candidates.filter { isEmergency(it) }.take(2)
        val normal = candidates.filter { !isEmergency(it) }
            .take(minOf(1, prefs.notifyRemainingToday()))
        val toPost = emergency + normal
        for (item in toPost) {
            val em = isEmergency(item)
            Notify.post(applicationContext,
                if (em) Notify.CHANNEL_EMERGENCY else Notify.CHANNEL_BREAKING,
                item.id.hashCode(),
                (if (em) "🚨 " else "🔴 ") + item.title,
                listOf(item.title, item.summary.trim(),
                    "${item.sourceName} • ${timeAgoNp(item.publishedAt)}")
                    .filter { it.isNotBlank() }.joinToString("\n\n"),
                if (em) "आपतकालीन" else "BREAKING",
                openTarget = "article:" + item.id)
        }
        prefs.markNotified(toPost)
        return Result.success()
    }
}

class DigestWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        try {
            if (prefs.digestPush) {
                val result = runBlocking { Repository.fetchNews(prefs.enabledSources, prefs.allSources()) }
                if (result.items.isNotEmpty()) {
                    prefs.saveCachedNews(result.items)
                    prefs.lastFetchAt = System.currentTimeMillis()
                    runBlocking {
                        OfflineLimits.prefetchSet(result.items).take(40).forEach {
                            SyncEngine.ensureBody(applicationContext, it)
                        }
                    }
                    // v1.7.0: 5 fresh only, never repeats, daily cap applies
                    val picked = NotifyHistory.pickDigest(
                        result.items, prefs.notifiedHistory())
                        .take(prefs.notifyRemainingToday())
                    if (picked.isNotEmpty()) {
                        prefs.lastHeadlineIds = picked.map { it.id }
                        Notify.postNewsGroup(applicationContext, picked,
                            Notify.CHANNEL_DIGEST, "samachar-morning",
                            "☀️ आजका मुख्य समाचार")
                        prefs.markNotified(picked)
                    }
                }
            }
            if (prefs.rashifalPush && prefs.myRashi >= 0) {
                val rashi = runBlocking { Repository.fetchRashifal() }
                KeyDataCache.saveRashifal(prefs, rashi)
                val name = Repository.RASHI_NAMES.getOrNull(prefs.myRashi)
                val text = if (name != null) rashi?.byRashi?.get(name) else null
                if (name != null && !text.isNullOrBlank()) {
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST, 7002,
                        "🔮 आजको राशिफल: $name", text, "राशिफल", openTarget = "rashifal")
                }
            }
            if (prefs.ipoAlert) {
                // daily IPO check piggybacks on the 7am worker
                val detail = runBlocking { ShareData.fetchDetail() }
                val seen = prefs.seenIpoCompanies.toMutableSet()
                val firstRun = seen.isEmpty()
                val fresh = if (firstRun) emptyList()
                    else detail.ipos.filter { it.company !in seen }
                for (ipo in fresh.take(3)) {
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST,
                        7100 + (ipo.company.hashCode() and 0xFF),
                        "📈 नयाँ IPO: ${ipo.company}",
                        listOf(ipo.dateRange, ipo.units).filter { it.isNotBlank() }
                            .joinToString(" • ").ifBlank { "शेयर बजार section मा हेर्नुहोस्" },
                        "IPO", openTarget = "route:share")
                }
                detail.ipos.forEach { seen.add(it.company) }
                prefs.seenIpoCompanies = seen
            }
            // document expiry reminders (passport/visa/ID) — local data only
            val today = java.time.LocalDate.now()
            for (doc in prefs.docExpiries()) {
                val days = AbroadTools.daysUntil(
                    java.time.LocalDate.ofEpochDay(doc.expiryEpochDay), today)
                if (days in listOf(180L, 90L, 60L, 30L, 14L, 7L, 3L, 1L, 0L, -1L)) {
                    Notify.post(applicationContext, Notify.CHANNEL_DIGEST,
                        7200 + (doc.name.hashCode() and 0xFF),
                        if (days < 0) "⚠️ ${doc.name} को म्याद सकियो"
                        else "🛂 ${doc.name} — ${npNum(days)} दिन बाँकी",
                        "म्याद सकिने मिति: ${doc.expiryEpochDay.let {
                            java.time.LocalDate.ofEpochDay(it).toString() }}। समयमै renew गर्नुहोस्।",
                        "Document reminder", openTarget = "route:expiry")
                }
            }
            // Nepal match: upcoming within 2 days / fresh result, once per match
            try {
                val feed = runBlocking { SportsData.fetch() }
                val seenM = prefs.seenMatchIds.toMutableSet()
                val firstRunM = seenM.isEmpty()
                val today = java.time.LocalDate.now()
                if (!firstRunM) {
                    for (m in feed.upcoming) {
                        val d = try { java.time.LocalDate.parse(m.date) } catch (_: Exception) { null }
                        if (d != null && !d.isBefore(today) && !d.isAfter(today.plusDays(2)) &&
                            ("up:" + m.id) !in seenM) {
                            Notify.post(applicationContext, Notify.CHANNEL_DIGEST,
                                7300 + (m.id.hashCode() and 0xFF),
                                "⚽ नेपालको खेल आउँदैछ",
                                "${m.home} vs ${m.away} • ${m.date} ${m.time.take(5)}",
                                "खेलकुद", openTarget = "sports")
                            seenM.add("up:" + m.id)
                        }
                    }
                    for (m in feed.results.take(3)) {
                        val d = try { java.time.LocalDate.parse(m.date) } catch (_: Exception) { null }
                        if (d != null && !d.isBefore(today.minusDays(2)) && !d.isAfter(today) &&
                            ("re:" + m.id) !in seenM &&
                            m.homeScore.isNotBlank() && m.awayScore.isNotBlank()) {
                            Notify.post(applicationContext, Notify.CHANNEL_DIGEST,
                                7400 + (m.id.hashCode() and 0xFF),
                                "⚽ नेपालको नतिजा",
                                "${m.home} ${m.homeScore} – ${m.awayScore} ${m.away} • ${m.date}",
                                "खेलकुद", openTarget = "sports")
                            seenM.add("re:" + m.id)
                        }
                    }
                }
                feed.upcoming.forEach { seenM.add("up:" + it.id) }
                feed.results.forEach { seenM.add("re:" + it.id) }
                prefs.seenMatchIds = seenM
            } catch (_: Exception) { }
        } finally {
            Notify.scheduleAll(applicationContext, prefs) // reschedule for tomorrow 7am
        }
        return Result.success()
    }
}

/**
 * Digest selection (unit-tested): exactly 5 fresh news (user order
 * 2026-12-25), never filled with already-notified repeats, empty when
 * nothing new so no notification is sent at all.
 */
fun pickHeadlines(items: List<NewsItem>, history: Map<String, Long>): List<NewsItem> =
    NotifyHistory.pickDigest(items, history)

/** Every 2/3 hours: 5 fresh headlines, full titles, tap opens article.
 *  Quiet hours + daily cap + unified no-repeat history apply. */
class HeadlineWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.headlinePush) return Result.success()
        if (Notify.inQuietHours(prefs)) return Result.success()
        if (prefs.notifyRemainingToday() <= 0) return Result.success()
        val result = runBlocking { Repository.fetchNews(prefs.enabledSources, prefs.allSources()) }
        if (result.items.isEmpty()) return Result.retry()
        prefs.saveCachedNews(result.items)
        prefs.lastFetchAt = System.currentTimeMillis()
        val picked = pickHeadlines(result.items, prefs.notifiedHistory())
            .take(prefs.notifyRemainingToday())
        if (picked.isEmpty()) return Result.success() // nothing new: send nothing
        prefs.lastHeadlineIds = picked.map { it.id }
        Notify.postNewsGroup(applicationContext, picked,
            Notify.CHANNEL_HEADLINES, "samachar-headlines", "📰 मुख्य समाचार")
        prefs.markNotified(picked)
        return Result.success()
    }
}

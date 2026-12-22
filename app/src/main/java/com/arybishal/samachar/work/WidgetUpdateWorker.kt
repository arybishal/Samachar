package com.arybishal.samachar.work

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.work.Constraints
import androidx.work.Worker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arybishal.samachar.data.ArticleExtract
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.Repository
import com.arybishal.samachar.data.ShareData
import com.arybishal.samachar.data.topStory
import com.arybishal.samachar.widget.FxLine
import com.arybishal.samachar.widget.WidgetCache
import com.arybishal.samachar.widget.WidgetRenderer
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Refreshes home-screen widget data (v1.3.0).
 *
 * Battery-friendly: one 30-minute periodic job (network-connected only)
 * while any widget is placed, plus a one-time run when a widget is added
 * or the system asks for an update. Every source fails soft — a failed
 * fetch keeps the previous cached value instead of blanking the widget,
 * and no placeholder/fake numbers are ever written.
 */
// Plain Worker + runBlocking (existing app pattern; no work-runtime-ktx dep).
class WidgetUpdateWorker(context: Context, params: WorkerParameters) :
    Worker(context, params) {

    override fun doWork(): Result = runBlocking { doWorkSuspend() }

    private suspend fun doWorkSuspend(): Result {
        val context = applicationContext
        val prefs = Prefs(context)
        val previous = WidgetCache.fromJson(prefs.getString("widgetCache"))
        var merged = previous
        var anySuccess = false
        var freshNews: List<NewsItem> = emptyList()

        try {
            coroutineScope {
                val newsDeferred = async {
                    try {
                        Repository.fetchNews(prefs.enabledSources, prefs.allSources())
                    } catch (_: Exception) { null }
                }
                val fxDeferred = async {
                    try { Repository.fetchFx() } catch (_: Exception) { emptyList() }
                }
                val weatherDeferred = async {
                    try { Repository.fetchWeather() } catch (_: Exception) { null }
                }
                val goldDeferred = async {
                    try { Repository.fetchGold() } catch (_: Exception) { null }
                }
                val nepseDeferred = async {
                    try { ShareData.fetchMarket() } catch (_: Exception) { null }
                }
                val rashifalDeferred = async {
                    try { Repository.fetchRashifal() } catch (_: Exception) { null }
                }

                val news = newsDeferred.await()
                if (news != null && news.items.isNotEmpty()) {
                    freshNews = news.items
                    prefs.saveCachedNews(news.items)
                    prefs.lastFetchAt = System.currentTimeMillis()
                    anySuccess = true
                }

                val fx = fxDeferred.await()
                if (fx.isNotEmpty()) {
                    // AED/QAR/SAR/MYR/USD first (app order), rest as fetched.
                    val order = Repository.FX_CODES
                    val lines = fx
                        .filter { it.code.isNotBlank() && it.perUnitBuy > 0.0 && it.perUnitBuy.isFinite() }
                        .distinctBy { it.code.uppercase() }
                        .sortedBy { rate ->
                            order.indexOf(rate.code.uppercase()).let { if (it < 0) order.size else it }
                        }
                        .map { FxLine(it.code.uppercase(), it.nameNp, it.perUnitBuy) }
                    if (lines.isNotEmpty()) {
                        merged = merged.copy(fx = lines)
                        anySuccess = true
                    }
                }

                val weather = weatherDeferred.await()
                if (weather != null && weather.tempC.isFinite()) {
                    merged = merged.copy(tempC = weather.tempC, weatherCode = weather.code)
                    anySuccess = true
                }

                val gold = goldDeferred.await()
                if (gold != null && gold.perTola > 0.0 && gold.perTola.isFinite()) {
                    merged = merged.copy(
                        goldPerTola = gold.perTola,
                        goldChangePct = if (gold.changePct.isFinite()) gold.changePct else 0.0,
                        silverPerTola = if (gold.silverPerTola > 0.0) gold.silverPerTola
                            else merged.silverPerTola,
                    )
                    anySuccess = true
                }

                val market = nepseDeferred.await()
                if (market != null && market.index > 0.0 && market.index.isFinite()) {
                    val note = buildString {
                        append(
                            when (market.marketOpen) {
                                true -> "बजार खुला • Delayed data"
                                false -> "बजार बन्द • Delayed data"
                                null -> "Delayed data"
                            }
                        )
                        append(" — करिब १ घण्टासम्म पुरानो हुन सक्छ")
                    }
                    merged = merged.copy(
                        nepseIndex = market.index,
                        nepseChange = if (market.change.isFinite()) market.change else 0.0,
                        nepseChangePct = if (market.changePct.isFinite()) market.changePct else 0.0,
                        nepseTurnover = if (market.turnover.isFinite() && market.turnover > 0.0)
                            market.turnover else merged.nepseTurnover,
                        nepseNote = note,
                    )
                    anySuccess = true
                }

                val rashifal = rashifalDeferred.await()
                if (rashifal != null && rashifal.byRashi.isNotEmpty()) {
                    merged = merged.copy(
                        rashifalByRashi = rashifal.byRashi,
                        rashifalDate = rashifal.dateLabel,
                    )
                    anySuccess = true
                }
            }

            if (anySuccess) {
                merged = merged.copy(updatedAt = System.currentTimeMillis())
            }
            prefs.saveString("widgetCache", merged.toJson())

            // Hero image for the news widget (top story, fresh or cached).
            val heroSource = if (freshNews.isNotEmpty()) freshNews else prefs.cachedNews()
            topStory(heroSource)?.imageUrl?.let { downloadHeroImage(context, it) }
        } catch (_: Exception) {
            // Keep whatever cache already exists; widgets still re-render
            // below so patro date / updated labels stay correct offline.
        }

        WidgetRenderer.updateAllWidgets(context)
        // Never Result.retry(): the 30-min periodic job is the retry, and
        // retrying a partially-offline refresh only costs battery.
        return Result.success()
    }

    /**
     * Downloads the hero image to cacheDir/widget_hero.jpg.
     * Security: https only, ArticleExtract.isSafePublicUrl on the URL and
     * on every redirect hop (no downgrade to http / private hosts),
     * 2 MB hard cap while streaming, decoded downsampled to <= 900 px.
     * The previous image is replaced only after a fully successful decode.
     */
    private fun downloadHeroImage(context: Context, rawUrl: String) {
        var url = rawUrl.trim()
        if (!url.startsWith("https://") || !ArticleExtract.isSafePublicUrl(url)) return

        var bytes: ByteArray? = null
        var redirects = 0
        while (true) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 12000
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) Samachar/1.3.0 (+https://github.com/arybishal/Samachar)",
                    )
                    setRequestProperty("Accept", "image/*")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    redirects++
                    if (redirects > 3 || !location.startsWith("https://") ||
                        !ArticleExtract.isSafePublicUrl(location)
                    ) return
                    url = location
                    continue
                }
                if (code !in 200..299) return
                val contentType = conn.contentType?.lowercase().orEmpty()
                if (contentType.isNotEmpty() && !contentType.startsWith("image/")) return
                if (conn.contentLengthLong > MAX_HERO_BYTES) return
                val out = ByteArrayOutputStream()
                conn.inputStream.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_HERO_BYTES) return
                        out.write(buffer, 0, read)
                    }
                }
                bytes = out.toByteArray()
                break
            } catch (_: Exception) {
                return
            } finally {
                conn?.disconnect()
            }
        }
        val imageBytes = bytes ?: return
        if (imageBytes.isEmpty()) return

        // Downsample at decode time so a huge portal image never OOMs.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_HERO_PX ||
            bounds.outHeight / (sample * 2) >= MAX_HERO_PX
        ) {
            sample *= 2
        }
        val decoded = try {
            BitmapFactory.decodeByteArray(
                imageBytes, 0, imageBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        } catch (_: Exception) { null } ?: return

        val scaled = if (decoded.width > MAX_HERO_PX || decoded.height > MAX_HERO_PX) {
            val scale = MAX_HERO_PX.toFloat() / maxOf(decoded.width, decoded.height)
            try {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } catch (_: Exception) { decoded }
        } else decoded

        val target = File(context.cacheDir, "widget_hero.jpg")
        val temp = File(context.cacheDir, "widget_hero.jpg.tmp")
        try {
            FileOutputStream(temp).use { stream ->
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)) return
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (_: Exception) {
            try { temp.delete() } catch (_: Exception) { }
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
    }

    companion object {
        private const val UNIQUE_NOW = "samachar-widget-now"
        private const val UNIQUE_PERIODIC = "samachar-widget-periodic"
        private const val MAX_HERO_BYTES = 2 * 1024 * 1024
        private const val MAX_HERO_PX = 900

        /**
         * One-time refresh with no network constraint, so widgets render
         * (from cache / patro date) even offline; fetches fail soft.
         */
        fun enqueueNow(context: Context) {
            val request = OneTimeWorkRequest.Builder(WidgetUpdateWorker::class.java).build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.REPLACE, request)
        }

        /** 30-minute periodic refresh, only while network is connected. */
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequest.Builder(WidgetUpdateWorker::class.java, 30, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }

        fun cancelPeriodic(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC)
        }
    }
}

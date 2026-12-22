package com.arybishal.samachar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.arybishal.samachar.MainActivity
import com.arybishal.samachar.R
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.PatroData
import com.arybishal.samachar.data.Prefs
import com.arybishal.samachar.data.Repository
import com.arybishal.samachar.data.adDateLine
import com.arybishal.samachar.data.npDigits
import com.arybishal.samachar.data.npGrouped
import com.arybishal.samachar.data.npNum
import com.arybishal.samachar.data.timeAgoNp
import com.arybishal.samachar.data.todayBs
import com.arybishal.samachar.data.topStory
import com.arybishal.samachar.data.weekdayNp
import com.arybishal.samachar.work.WidgetUpdateWorker
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Home-screen widgets (v1.3.0), classic RemoteViews — no Glance, no new
 * dependencies. Layouts/drawables come from res/ (separate contract); this
 * file only binds cached data, palette colours and tap targets.
 *
 * Security: providers receive only the system APPWIDGET_UPDATE broadcast
 * (declared in the manifest), every tap is an immutable PendingIntent to
 * MainActivity carrying a whitelist-validated "open_target" extra, and no
 * custom broadcast actions are used anywhere.
 */

enum class WidgetType(val layoutRes: Int, val providerClass: Class<out AppWidgetProvider>) {
    NEWS(R.layout.widget_news, NewsWidget::class.java),
    PATRO(R.layout.widget_patro, PatroWidget::class.java),
    RASHIFAL(R.layout.widget_rashifal, RashifalWidget::class.java),
    FX(R.layout.widget_fx, FxWidget::class.java),
    NEPSE(R.layout.widget_nepse, NepseWidget::class.java),
    TOOLS(R.layout.widget_tools, ToolsWidget::class.java),
    WEATHER_GOLD(R.layout.widget_weather_gold, WeatherGoldWidget::class.java),
}

abstract class SamacharWidgetProvider(private val type: WidgetType) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // Render instantly from cache, then refresh data in the background.
        appWidgetIds.forEach { WidgetRenderer.render(context, type, it) }
        WidgetUpdateWorker.enqueueNow(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        // Size changed: re-render this one widget so row counts adapt.
        WidgetRenderer.render(context, type, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateWorker.schedulePeriodic(context)
    }

    override fun onDisabled(context: Context) {
        // Last widget of this type removed; stop periodic work only when
        // no Samachar widget of any type remains on the home screen.
        if (!WidgetRenderer.hasAnyWidget(context)) {
            WidgetUpdateWorker.cancelPeriodic(context)
        }
    }
}

class NewsWidget : SamacharWidgetProvider(WidgetType.NEWS)
class PatroWidget : SamacharWidgetProvider(WidgetType.PATRO)
class RashifalWidget : SamacharWidgetProvider(WidgetType.RASHIFAL)
class FxWidget : SamacharWidgetProvider(WidgetType.FX)
class NepseWidget : SamacharWidgetProvider(WidgetType.NEPSE)
class ToolsWidget : SamacharWidgetProvider(WidgetType.TOOLS)
class WeatherGoldWidget : SamacharWidgetProvider(WidgetType.WEATHER_GOLD)

/** Palette from DESIGN.md (locked). Dark = true black, user-directed. */
private data class WidgetPalette(
    val dark: Boolean,
    val ink: Int,
    val muted: Int,
    val accent: Int,
    val red: Int,
    val green: Int,
    val cardRes: Int,
    val softRes: Int,
    val line: Int,
)

private fun paletteFor(context: Context, prefs: Prefs): WidgetPalette {
    val systemNight = (context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val dark = prefs.darkMode || systemNight
    return if (dark) WidgetPalette(
        dark = true,
        ink = 0xFFF2F2F2.toInt(), muted = 0xFFA3A3A3.toInt(),
        accent = 0xFF7FB0F5.toInt(), red = 0xFFC8102E.toInt(),
        green = 0xFF0E7A4F.toInt(),
        cardRes = R.drawable.widget_card_dark, softRes = R.drawable.widget_soft_dark,
        line = 0xFF262626.toInt(),
    ) else WidgetPalette(
        dark = false,
        ink = 0xFF16233A.toInt(), muted = 0xFF64748F.toInt(),
        accent = 0xFF14479C.toInt(), red = 0xFFC8102E.toInt(),
        green = 0xFF0E7A4F.toInt(),
        cardRes = R.drawable.widget_card_light, softRes = R.drawable.widget_soft_light,
        line = 0xFFE3E9F2.toInt(),
    )
}

object WidgetRenderer {

    /** True when at least one widget of any of the 7 types is placed. */
    fun hasAnyWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return WidgetType.values().any { type ->
            manager.getAppWidgetIds(ComponentName(context, type.providerClass)).isNotEmpty()
        }
    }

    /** Re-render every placed widget of all 7 types from current cache. */
    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        WidgetType.values().forEach { type ->
            manager.getAppWidgetIds(ComponentName(context, type.providerClass))
                .forEach { render(context, type, it) }
        }
    }

    /** Build + push RemoteViews for one widget instance. Never throws. */
    fun render(context: Context, type: WidgetType, appWidgetId: Int) {
        try {
            val prefs = Prefs(context)
            val cache = WidgetCache.fromJson(prefs.getString("widgetCache"))
            val palette = paletteFor(context, prefs)
            val views = RemoteViews(context.packageName, type.layoutRes)
            when (type) {
                WidgetType.NEWS -> bindNews(context, views, appWidgetId, prefs, cache, palette)
                WidgetType.PATRO -> bindPatro(context, views, appWidgetId, palette)
                WidgetType.RASHIFAL -> bindRashifal(context, views, appWidgetId, prefs, cache, palette)
                WidgetType.FX -> bindFx(context, views, appWidgetId, cache, palette)
                WidgetType.NEPSE -> bindNepse(context, views, appWidgetId, cache, palette)
                WidgetType.TOOLS -> bindTools(context, views, appWidgetId, palette)
                WidgetType.WEATHER_GOLD -> bindWeatherGold(context, views, appWidgetId, cache, palette)
            }
            AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
        } catch (_: Exception) {
            // A launcher-side RemoteViews failure must never crash the app
            // process from a broadcast; the next update retries.
        }
    }

    // ---------------- shared binding helpers ----------------

    private fun RemoteViews.text(viewId: Int, value: String, color: Int) {
        setTextViewText(viewId, value)
        setTextColor(viewId, color)
    }

    private fun RemoteViews.background(viewId: Int, drawableRes: Int) {
        setInt(viewId, "setBackgroundResource", drawableRes)
    }

    private fun RemoteViews.header(
        context: Context, appWidgetId: Int, type: WidgetType,
        title: String, updatedAt: Long, palette: WidgetPalette, target: String,
    ) {
        text(R.id.w_title, title, palette.ink)
        text(R.id.w_updated, updatedLabel(updatedAt), palette.muted)
        click(context, appWidgetId, type, R.id.w_title, target)
        click(context, appWidgetId, type, R.id.w_updated, target)
    }

    /**
     * Immutable tap PendingIntent to MainActivity. The target is
     * whitelist-validated (invalid -> "home"), and requestCode + data URI
     * are unique per widget instance + target so intents never collide.
     */
    private fun RemoteViews.click(
        context: Context, appWidgetId: Int, type: WidgetType, viewId: Int, target: String,
    ) {
        val safeTarget = if (isValidOpenTarget(target)) target else "home"
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_target", safeTarget)
            data = Uri.parse(
                "samachar://widget/${type.name.lowercase()}/" +
                    Integer.toHexString(safeTarget.hashCode())
            )
        }
        val requestCode = appWidgetId * 31 + safeTarget.hashCode()
        val pending = PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        setOnClickPendingIntent(viewId, pending)
    }

    /** Widget height in dp from launcher options; [fallback] when unknown. */
    private fun heightDp(context: Context, appWidgetId: Int, fallback: Int): Int {
        val options = try {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        } catch (_: Exception) { null }
        val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        return if (height > 0) height else fallback
    }

    private fun metaLine(item: NewsItem): String {
        val ago = timeAgoNp(item.publishedAt)
        return if (ago.isBlank()) item.sourceName else "${item.sourceName} • $ago"
    }

    // ---------------- news ----------------

    private fun bindNews(
        context: Context, views: RemoteViews, appWidgetId: Int,
        prefs: Prefs, cache: WidgetCache, palette: WidgetPalette,
    ) {
        val type = WidgetType.NEWS
        views.background(R.id.w_root, palette.cardRes)
        views.header(
            context, appWidgetId, type, "ताजा समाचार",
            maxOf(cache.updatedAt, prefs.lastFetchAt), palette, "home",
        )
        views.click(context, appWidgetId, type, R.id.w_root, "home")

        val cached = prefs.cachedNews()
        val hero = topStory(cached)
        val rest = cached.filter { it.id != hero?.id }
            .sortedByDescending { it.publishedAt }
        val items = listOfNotNull(hero) + rest

        listOf(R.id.w_div2, R.id.w_div3, R.id.w_div4).forEach {
            views.setInt(it, "setBackgroundColor", palette.line)
        }
        val rowIds = listOf(R.id.w_row2, R.id.w_row3, R.id.w_row4)
        val rowTitleIds = listOf(R.id.w_row2_title, R.id.w_row3_title, R.id.w_row4_title)
        val rowMetaIds = listOf(R.id.w_row2_meta, R.id.w_row3_meta, R.id.w_row4_meta)

        if (items.isEmpty()) {
            views.setViewVisibility(R.id.w_empty, View.VISIBLE)
            views.text(R.id.w_empty, "समाचार लोड हुँदैछ…", palette.muted)
            views.click(context, appWidgetId, type, R.id.w_empty, "home")
            views.setViewVisibility(R.id.w_hero_img, View.GONE)
            views.setViewVisibility(R.id.w_cat, View.GONE)
            views.setViewVisibility(R.id.w_headline, View.GONE)
            views.setViewVisibility(R.id.w_meta, View.GONE)
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            return
        }

        views.setViewVisibility(R.id.w_empty, View.GONE)
        val top = items.first()
        val heroTarget = "article:${top.id}"

        views.setViewVisibility(R.id.w_hero_img, View.VISIBLE)
        val heroBitmap = loadHeroBitmap(context)
        if (heroBitmap != null) {
            views.setImageViewBitmap(R.id.w_hero_img, heroBitmap)
        } else {
            views.setImageViewResource(R.id.w_hero_img, R.drawable.widget_news_placeholder)
        }
        views.click(context, appWidgetId, type, R.id.w_hero_img, heroTarget)

        views.setViewVisibility(R.id.w_cat, View.VISIBLE)
        views.text(R.id.w_cat, top.category, palette.red)
        views.click(context, appWidgetId, type, R.id.w_cat, heroTarget)
        views.setViewVisibility(R.id.w_headline, View.VISIBLE)
        views.text(R.id.w_headline, top.title, palette.ink)
        views.click(context, appWidgetId, type, R.id.w_headline, heroTarget)
        views.setViewVisibility(R.id.w_meta, View.VISIBLE)
        views.text(R.id.w_meta, metaLine(top), palette.muted)
        views.click(context, appWidgetId, type, R.id.w_meta, heroTarget)

        // Total items (hero + rows) by widget height: 1..4.
        val total = newsRowsForHeight(heightDp(context, appWidgetId, fallback = 280))
        rowIds.forEachIndexed { index, rowId ->
            val item = items.getOrNull(index + 1)
            if (item == null || index + 2 > total) {
                views.setViewVisibility(rowId, View.GONE)
            } else {
                views.setViewVisibility(rowId, View.VISIBLE)
                views.background(rowId, palette.softRes)
                views.text(rowTitleIds[index], item.title, palette.ink)
                views.text(rowMetaIds[index], metaLine(item), palette.muted)
                val target = "article:${item.id}"
                views.click(context, appWidgetId, type, rowId, target)
                views.click(context, appWidgetId, type, rowTitleIds[index], target)
                views.click(context, appWidgetId, type, rowMetaIds[index], target)
            }
        }
    }

    /** Hero image saved by WidgetUpdateWorker, with rounded corners. */
    private fun loadHeroBitmap(context: Context): Bitmap? {
        val file = File(context.cacheDir, "widget_hero.jpg")
        if (!file.isFile || file.length() == 0L) return null
        val decoded = try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) { null } ?: return null
        return try {
            val radiusPx = 14f * context.resources.displayMetrics.density
            val out = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, decoded.width.toFloat(), decoded.height.toFloat())
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(decoded, 0f, 0f, paint)
            if (out !== decoded) decoded.recycle()
            out
        } catch (_: Exception) {
            decoded
        }
    }

    // ---------------- patro ----------------

    private fun bindPatro(
        context: Context, views: RemoteViews, appWidgetId: Int, palette: WidgetPalette,
    ) {
        val type = WidgetType.PATRO
        // Blue date card (Prototype A); dark mode uses the dark hero card.
        views.background(
            R.id.w_root,
            if (palette.dark) R.drawable.widget_dark_hero_card else R.drawable.widget_blue_card,
        )
        val today = LocalDate.now(ZoneId.of("Asia/Kathmandu"))
        val bs = todayBs()
        val white = 0xFFFFFFFF.toInt()
        val softWhite = 0xFFD6E6FA.toInt()

        views.text(R.id.w_weekday, weekdayNp(today), softWhite)
        views.text(R.id.w_gate, "${npNum(bs.day)} ${bs.monthName}", white)
        views.text(
            R.id.w_date_line,
            "वि.सं. ${npNum(bs.year)} • ${npDigits(adDateLine(today))}",
            softWhite,
        )

        val tithi = PatroData.tithiFor(today)
        if (tithi.isNullOrBlank()) {
            views.setViewVisibility(R.id.w_tithi, View.GONE)
        } else {
            views.setViewVisibility(R.id.w_tithi, View.VISIBLE)
            views.background(R.id.w_tithi, R.drawable.widget_red_pill)
            views.text(R.id.w_tithi, tithi, white)
        }

        val holiday = PatroData.holidayFor(bs)
        val holidayText = when {
            !holiday.isNullOrBlank() -> "🎉 $holiday"
            else -> nextEventLine(bs.year, bs.month, bs.day)
                ?: "बिदा जानकारी उपलब्ध छैन"
        }
        views.text(R.id.w_holiday, holidayText, white)

        listOf(R.id.w_root, R.id.w_weekday, R.id.w_gate, R.id.w_date_line, R.id.w_tithi, R.id.w_holiday)
            .forEach { views.click(context, appWidgetId, type, it, "patro") }
    }

    /** Next listed festival/holiday after today (2083 dataset), or null. */
    private fun nextEventLine(year: Int, month: Int, day: Int): String? {
        for (m in month..12) {
            val next = PatroData.eventsInMonth(year, m)
                .firstOrNull { it.first.day > day || m > month }
            if (next != null) {
                val (date, name) = next
                return "आगामी: $name — ${npNum(date.day)} ${date.monthName}"
            }
        }
        return null
    }

    // ---------------- rashifal ----------------

    private fun bindRashifal(
        context: Context, views: RemoteViews, appWidgetId: Int,
        prefs: Prefs, cache: WidgetCache, palette: WidgetPalette,
    ) {
        val type = WidgetType.RASHIFAL
        views.background(R.id.w_root, palette.cardRes)
        views.header(
            context, appWidgetId, type, "आजको राशिफल",
            cache.updatedAt, palette, "rashifal",
        )
        views.click(context, appWidgetId, type, R.id.w_root, "rashifal")
        views.background(R.id.w_symbol, palette.softRes)

        val rashi = WIDGET_RASHIS.getOrNull(prefs.myRashi)
        if (rashi == null) {
            views.text(R.id.w_symbol, "☀", palette.accent)
            views.text(R.id.w_rashi_name, "राशि छान्नुहोस्", palette.ink)
            views.text(
                R.id.w_text,
                "एपमा आफ्नो राशि छान्नुहोस्, यहाँ दैनिक राशिफल देखिन्छ।",
                palette.muted,
            )
            views.text(R.id.w_meta, "", palette.muted)
        } else {
            views.text(R.id.w_symbol, rashi.symbol, palette.accent)
            views.text(R.id.w_rashi_name, "${rashi.name} राशि", palette.ink)
            val body = cache.rashifalByRashi[rashi.name]
            if (body.isNullOrBlank()) {
                views.text(R.id.w_text, "लोड हुँदैछ…", palette.muted)
                views.text(R.id.w_meta, updatedLabel(cache.updatedAt), palette.muted)
            } else {
                views.text(R.id.w_text, body, palette.ink)
                views.text(
                    R.id.w_meta,
                    cache.rashifalDate.ifBlank { updatedLabel(cache.updatedAt) },
                    palette.muted,
                )
            }
        }
        listOf(R.id.w_symbol, R.id.w_rashi_name, R.id.w_text, R.id.w_meta)
            .forEach { views.click(context, appWidgetId, type, it, "rashifal") }
    }

    // ---------------- forex ----------------

    // Display labels only (NRB names); rates themselves come from cache.
    private val FX_WIDGET_CODES = listOf("AED", "QAR", "SAR", "MYR")
    private val FX_FALLBACK_NAMES = mapOf(
        "AED" to "युएई दिराम", "QAR" to "कतारी रियाल",
        "SAR" to "साउदी रियाल", "MYR" to "मलेसियन रिङ्गिट",
    )

    private fun bindFx(
        context: Context, views: RemoteViews, appWidgetId: Int,
        cache: WidgetCache, palette: WidgetPalette,
    ) {
        listOf(R.id.w_fxdiv2, R.id.w_fxdiv3, R.id.w_fxdiv4).forEach {
            views.setInt(it, "setBackgroundColor", palette.line)
        }
        val type = WidgetType.FX
        views.background(R.id.w_root, palette.cardRes)
        views.header(
            context, appWidgetId, type, "विदेशी मुद्रा (रु)",
            cache.updatedAt, palette, "route:goldfx",
        )
        views.click(context, appWidgetId, type, R.id.w_root, "route:goldfx")

        val rowIds = listOf(R.id.w_fx1_row, R.id.w_fx2_row, R.id.w_fx3_row, R.id.w_fx4_row)
        val codeIds = listOf(R.id.w_fx1_code, R.id.w_fx2_code, R.id.w_fx3_code, R.id.w_fx4_code)
        val nameIds = listOf(R.id.w_fx1_name, R.id.w_fx2_name, R.id.w_fx3_name, R.id.w_fx4_name)
        val rateIds = listOf(R.id.w_fx1_rate, R.id.w_fx2_rate, R.id.w_fx3_rate, R.id.w_fx4_rate)

        if (cache.fx.isEmpty()) {
            views.setViewVisibility(R.id.w_empty, View.VISIBLE)
            views.text(R.id.w_empty, "लोड हुँदैछ…", palette.muted)
            views.click(context, appWidgetId, type, R.id.w_empty, "route:goldfx")
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            return
        }
        views.setViewVisibility(R.id.w_empty, View.GONE)

        val byCode = cache.fx.associateBy { it.code.uppercase() }
        val visibleRows = fxRowsForHeight(heightDp(context, appWidgetId, fallback = 250))
        FX_WIDGET_CODES.forEachIndexed { index, code ->
            if (index >= visibleRows) {
                views.setViewVisibility(rowIds[index], View.GONE)
            } else {
                val line = byCode[code]
                views.setViewVisibility(rowIds[index], View.VISIBLE)
                views.background(rowIds[index], palette.softRes)
                views.text(codeIds[index], code, palette.accent)
                views.text(
                    nameIds[index],
                    line?.nameNp?.ifBlank { FX_FALLBACK_NAMES[code].orEmpty() }
                        ?: FX_FALLBACK_NAMES[code].orEmpty(),
                    palette.muted,
                )
                views.text(rateIds[index], formatFxRate(line?.rate ?: 0.0), palette.ink)
                views.click(context, appWidgetId, type, rowIds[index], "route:goldfx")
                views.click(context, appWidgetId, type, rateIds[index], "route:goldfx")
            }
        }
    }

    // ---------------- nepse ----------------

    private fun bindNepse(
        context: Context, views: RemoteViews, appWidgetId: Int,
        cache: WidgetCache, palette: WidgetPalette,
    ) {
        val type = WidgetType.NEPSE
        views.background(R.id.w_root, palette.cardRes)
        views.header(
            context, appWidgetId, type, "नेप्से (NEPSE)",
            cache.updatedAt, palette, "route:share",
        )
        views.click(context, appWidgetId, type, R.id.w_root, "route:share")

        if (cache.nepseIndex > 0.0) {
            views.text(R.id.w_index, npGrouped(cache.nepseIndex, 2), palette.ink)
            val changeColor = when {
                cache.nepseChange > 0.0 -> palette.green
                cache.nepseChange < 0.0 -> palette.red
                else -> palette.muted
            }
            views.text(
                R.id.w_change,
                formatNepseChange(cache.nepseChange, cache.nepseChangePct),
                changeColor,
            )
            views.text(
                R.id.w_turnover,
                if (cache.nepseTurnover > 0.0) "कारोबार: रु ${npGrouped(cache.nepseTurnover)}"
                else "कारोबार: —",
                palette.muted,
            )
        } else {
            views.text(R.id.w_index, "—", palette.ink)
            views.text(R.id.w_change, "लोड हुँदैछ…", palette.muted)
            views.text(R.id.w_turnover, "कारोबार: —", palette.muted)
        }
        views.text(
            R.id.w_note,
            cache.nepseNote.ifBlank {
                "Delayed data — बजार समयमा करिब १ घण्टासम्म पुरानो हुन सक्छ"
            },
            palette.muted,
        )
        listOf(R.id.w_index, R.id.w_change, R.id.w_turnover, R.id.w_note)
            .forEach { views.click(context, appWidgetId, type, it, "route:share") }
    }

    // ---------------- tools ----------------

    private fun bindTools(
        context: Context, views: RemoteViews, appWidgetId: Int, palette: WidgetPalette,
    ) {
        val type = WidgetType.TOOLS
        views.background(R.id.w_root, palette.cardRes)
        views.text(R.id.w_title, "उपयोगी टुलहरू", palette.ink)
        views.click(context, appWidgetId, type, R.id.w_title, "hub")
        views.click(context, appWidgetId, type, R.id.w_root, "hub")

        // Tile labels are static in the layout; here only surface + taps.
        val tiles = listOf(
            R.id.w_tool_radio to "route:radio",
            R.id.w_tool_sports to "sports",
            R.id.w_tool_emergency to "route:emergency",
            R.id.w_tool_remittance to "route:remittance",
        )
        tiles.forEach { (viewId, target) ->
            views.background(viewId, palette.softRes)
            views.click(context, appWidgetId, type, viewId, target)
        }
        listOf(
            R.id.w_tool_radio_label, R.id.w_tool_sports_label,
            R.id.w_tool_emergency_label, R.id.w_tool_remittance_label,
        ).forEach { views.setTextColor(it, palette.ink) }
        listOf(
            R.id.w_tool_radio_icon, R.id.w_tool_sports_icon,
            R.id.w_tool_emergency_icon, R.id.w_tool_remittance_icon,
        ).forEach { views.setInt(it, "setColorFilter", palette.accent) }
    }

    // ---------------- weather + gold ----------------

    private fun bindWeatherGold(
        context: Context, views: RemoteViews, appWidgetId: Int,
        cache: WidgetCache, palette: WidgetPalette,
    ) {
        val type = WidgetType.WEATHER_GOLD
        views.background(R.id.w_root, palette.cardRes)
        views.header(
            context, appWidgetId, type, "मौसम र सुन",
            cache.updatedAt, palette, "route:weather",
        )
        views.click(context, appWidgetId, type, R.id.w_root, "route:weather")

        val temp = cache.tempC
        if (temp != null && temp.isFinite()) {
            views.text(R.id.w_temp, "${npDigits(temp.roundToInt().toString())}°C", palette.ink)
            views.text(
                R.id.w_weather_label,
                Repository.weatherLabelNp(cache.weatherCode),
                palette.muted,
            )
        } else {
            views.text(R.id.w_temp, "—", palette.ink)
            views.text(R.id.w_weather_label, "लोड हुँदैछ…", palette.muted)
        }
        views.text(R.id.w_place, "काठमाडौं", palette.muted)
        listOf(R.id.w_temp, R.id.w_weather_label, R.id.w_place)
            .forEach { views.click(context, appWidgetId, type, it, "route:weather") }

        views.text(R.id.w_gold_label, "सुन (प्रति तोला)", palette.muted)
        if (cache.goldPerTola > 0.0) {
            views.text(R.id.w_gold, "रु ${npGrouped(cache.goldPerTola)}", palette.ink)
            val pct = cache.goldChangePct
            val arrow = when {
                pct > 0.0 -> "▲"
                pct < 0.0 -> "▼"
                else -> "—"
            }
            val color = when {
                pct > 0.0 -> palette.green
                pct < 0.0 -> palette.red
                else -> palette.muted
            }
            views.text(
                R.id.w_gold_change,
                "$arrow ${npGrouped(kotlin.math.abs(pct), 2)}%",
                color,
            )
        } else {
            views.text(R.id.w_gold, "रु —", palette.ink)
            views.text(R.id.w_gold_change, "लोड हुँदैछ…", palette.muted)
        }
        listOf(R.id.w_gold_label, R.id.w_gold, R.id.w_gold_change)
            .forEach { views.click(context, appWidgetId, type, it, "route:goldfx") }
    }
}

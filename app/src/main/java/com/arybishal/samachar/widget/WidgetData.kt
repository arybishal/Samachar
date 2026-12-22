package com.arybishal.samachar.widget

import com.arybishal.samachar.data.npGrouped
import com.arybishal.samachar.data.timeAgoNp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure widget cache model + helpers (v1.3.0 home-screen widgets).
 *
 * No Android imports: everything here is JVM unit-testable. The cache is
 * written by WidgetUpdateWorker into Prefs ("widgetCache" JSON string) and
 * read by WidgetRenderer. Empty/zero values mean "not loaded yet" — the
 * renderer shows loading / "—" labels for them, never invented numbers.
 */

/** One forex line shown in the FX widget (rate = NPR per 1 unit, NRB buy). */
data class FxLine(val code: String, val nameNp: String, val rate: Double)

data class WidgetCache(
    val fx: List<FxLine> = emptyList(),
    val goldPerTola: Double = 0.0,
    val goldChangePct: Double = 0.0,
    val silverPerTola: Double = 0.0,
    val tempC: Double? = null,
    val weatherCode: Int = -1,
    val nepseIndex: Double = 0.0,
    val nepseChange: Double = 0.0,
    val nepseChangePct: Double = 0.0,
    val nepseTurnover: Double = 0.0,
    val nepseNote: String = "",
    val rashifalByRashi: Map<String, String> = emptyMap(),
    val rashifalDate: String = "",
    val updatedAt: Long = 0L,
) {
    fun toJson(): String {
        val o = JSONObject()
        val fxArr = JSONArray()
        fx.forEach { line ->
            fxArr.put(JSONObject().apply {
                put("code", line.code)
                put("nameNp", line.nameNp)
                put("rate", finiteOrZero(line.rate))
            })
        }
        o.put("fx", fxArr)
        o.put("goldPerTola", finiteOrZero(goldPerTola))
        o.put("goldChangePct", finiteOrZero(goldChangePct))
        o.put("silverPerTola", finiteOrZero(silverPerTola))
        // org.json rejects NaN/Infinity; a missing temperature stays null.
        if (tempC != null && tempC.isFinite()) o.put("tempC", tempC) else o.put("tempC", JSONObject.NULL)
        o.put("weatherCode", weatherCode)
        o.put("nepseIndex", finiteOrZero(nepseIndex))
        o.put("nepseChange", finiteOrZero(nepseChange))
        o.put("nepseChangePct", finiteOrZero(nepseChangePct))
        o.put("nepseTurnover", finiteOrZero(nepseTurnover))
        o.put("nepseNote", nepseNote)
        val rashiObj = JSONObject()
        rashifalByRashi.forEach { (name, text) -> rashiObj.put(name, text) }
        o.put("rashifalByRashi", rashiObj)
        o.put("rashifalDate", rashifalDate)
        o.put("updatedAt", updatedAt)
        return o.toString()
    }

    companion object {
        /** Parses a cached JSON string; null/blank/corrupt input -> empty cache. */
        fun fromJson(raw: String?): WidgetCache {
            if (raw.isNullOrBlank()) return WidgetCache()
            return try {
                val o = JSONObject(raw)
                val fx = mutableListOf<FxLine>()
                val fxArr = o.optJSONArray("fx")
                if (fxArr != null) {
                    for (i in 0 until fxArr.length()) {
                        val line = fxArr.optJSONObject(i) ?: continue
                        val code = line.optString("code").trim()
                        if (code.isEmpty()) continue
                        fx.add(FxLine(code, line.optString("nameNp"), finiteOrZero(line.optDouble("rate", 0.0))))
                    }
                }
                val rashifal = mutableMapOf<String, String>()
                val rashiObj = o.optJSONObject("rashifalByRashi")
                if (rashiObj != null) {
                    val keys = rashiObj.keys()
                    while (keys.hasNext()) {
                        val name = keys.next()
                        val text = rashiObj.optString(name)
                        if (name.isNotBlank() && text.isNotBlank()) rashifal[name] = text
                    }
                }
                WidgetCache(
                    fx = fx,
                    goldPerTola = finiteOrZero(o.optDouble("goldPerTola", 0.0)),
                    goldChangePct = finiteOrZero(o.optDouble("goldChangePct", 0.0)),
                    silverPerTola = finiteOrZero(o.optDouble("silverPerTola", 0.0)),
                    tempC = if (o.isNull("tempC")) null
                        else o.optDouble("tempC", Double.NaN).takeIf { it.isFinite() },
                    weatherCode = o.optInt("weatherCode", -1),
                    nepseIndex = finiteOrZero(o.optDouble("nepseIndex", 0.0)),
                    nepseChange = finiteOrZero(o.optDouble("nepseChange", 0.0)),
                    nepseChangePct = finiteOrZero(o.optDouble("nepseChangePct", 0.0)),
                    nepseTurnover = finiteOrZero(o.optDouble("nepseTurnover", 0.0)),
                    nepseNote = o.optString("nepseNote"),
                    rashifalByRashi = rashifal,
                    rashifalDate = o.optString("rashifalDate"),
                    updatedAt = o.optLong("updatedAt", 0L),
                )
            } catch (_: Exception) {
                WidgetCache()
            }
        }

        private fun finiteOrZero(v: Double): Double = if (v.isFinite()) v else 0.0
    }
}

/** Rashi name + symbol, copied from ui/Screens.kt RASHIS (same order = prefs.myRashi index). */
data class WidgetRashi(val name: String, val symbol: String)

val WIDGET_RASHIS: List<WidgetRashi> = listOf(
    WidgetRashi("मेष", "♈"),
    WidgetRashi("वृष", "♉"),
    WidgetRashi("मिथुन", "♊"),
    WidgetRashi("कर्कट", "♋"),
    WidgetRashi("सिंह", "♌"),
    WidgetRashi("कन्या", "♍"),
    WidgetRashi("तुला", "♎"),
    WidgetRashi("वृश्चिक", "♏"),
    WidgetRashi("धनु", "♐"),
    WidgetRashi("मकर", "♑"),
    WidgetRashi("कुम्भ", "♒"),
    WidgetRashi("मीन", "♓"),
)

/**
 * How many news items (hero + rows) fit a widget of [heightDp]:
 * <170 -> 1 (hero only), <260 -> 2, <340 -> 3, else 4.
 */
fun newsRowsForHeight(heightDp: Int): Int = when {
    heightDp < 170 -> 1
    heightDp < 260 -> 2
    heightDp < 340 -> 3
    else -> 4
}

/**
 * How many FX rows fit a widget of [heightDp] (2..4 of AED/QAR/SAR/MYR):
 * <170 -> 2, <240 -> 3, else 4.
 */
fun fxRowsForHeight(heightDp: Int): Int = when {
    heightDp < 170 -> 2
    heightDp < 240 -> 3
    else -> 4
}

/** NPR rate with Indian grouping, 2 decimals, Nepali digits; "—" when unknown. */
fun formatFxRate(rate: Double): String =
    if (!rate.isFinite() || rate <= 0.0) "—" else npGrouped(rate, 2)

/**
 * NEPSE change line, e.g. "▲ १२.३४ (०.४५%)" / "▼ ५.०० (०.१८%)".
 * Zero change uses "—" instead of an arrow. Nepali digits throughout.
 */
fun formatNepseChange(change: Double, changePct: Double): String {
    val safeChange = if (change.isFinite()) change else 0.0
    val safePct = if (changePct.isFinite()) changePct else 0.0
    val arrow = when {
        safeChange > 0.0 -> "▲"
        safeChange < 0.0 -> "▼"
        else -> "—"
    }
    return "$arrow ${npGrouped(kotlin.math.abs(safeChange), 2)} (${npGrouped(kotlin.math.abs(safePct), 2)}%)"
}

/** "अपडेट: ५ मिनेटअघि" style label; empty when never updated. */
fun updatedLabel(updatedAt: Long, now: Long = System.currentTimeMillis()): String {
    if (updatedAt <= 0L) return ""
    val ago = timeAgoNp(updatedAt, now)
    return if (ago.isBlank()) "" else "अपडेट: $ago"
}

/** Sub-screen routes handled by App.kt's route when-branch (route:<name>). */
val WIDGET_KNOWN_ROUTES: Set<String> = setOf(
    "saved", "radio", "tv", "share", "patro", "converter", "age", "land",
    "emi", "preeti", "emergency", "weather", "goldfx", "pardesh",
    "remittance", "salary", "expense", "savings", "rentsplit", "expiry",
    "worldclock", "prayer", "flight", "typing", "emergency-abroad",
    "nepal-emergency", "govoffices", "schemes", "health-insurance",
    "shram", "customs", "leaders", "constitution", "law",
)

private val WIDGET_TAB_TARGETS: Set<String> = setOf("home", "rashifal", "sports", "patro", "hub")

/**
 * Deep-link whitelist for widget taps (extra "open_target" read by
 * MainActivity -> AppState.applyOpenTarget). Anything outside the known
 * tabs, known routes and a sane article id is rejected, so a tampered
 * PendingIntent extra can never drive navigation anywhere unexpected.
 */
fun isValidOpenTarget(target: String): Boolean {
    if (target.isEmpty() || target.length > 220) return false
    if (target != target.trim()) return false
    if (target.any { it.isWhitespace() || it.isISOControl() }) return false
    if (target in WIDGET_TAB_TARGETS) return true
    if (target.startsWith("route:")) {
        return target.removePrefix("route:") in WIDGET_KNOWN_ROUTES
    }
    if (target.startsWith("article:")) {
        val id = target.removePrefix("article:")
        return id.isNotBlank() && id.length <= 200 &&
            id.none { it == '/' || it == '\\' }
    }
    return false
}

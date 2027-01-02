package com.arybishal.samachar.data

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.sin

/**
 * Patro data.
 *
 * Holidays/festivals: BS 2083 government holidays transcribed from the
 * Ministry of Home Affairs (MoHA) Nepal Rajpatra notice, via the Patrobar
 * dataset (datasetVersion 2083.2, released 2026-11-07,
 * patrobar.sarthaksharma.com.np/dataset.json, verified 2026-12-22).
 * Only 2083 is published; 2084 holidays arrive with the next gazette
 * (~Falgun 2083) and need an app update. Eid/Sirua/Bhoto Jatra dates are
 * fixed later by moon sighting/announcement, so they are not listed with
 * invented dates.
 *
 * Tithi: CALCULATED astronomically (Moon−Sun ecliptic longitude at
 * Kathmandu sunrise, low-precision Meeus formulae). Validated 2026-12-22
 * against known 2083 festival tithis (Buddha Jayanti पूर्णिमा,
 * Ghatasthapana प्रतिपदा, Fulpati सप्तमी, Vijaya Dashami दशमी,
 * Bhai Tika द्वितीया all match). Observance rules (tithi beginning/ending
 * mid-day, kshaya/vriddhi) mean the official panchanga can differ by a
 * day — labelled as calculated in-app, never presented as official.
 */
object PatroData {

    const val SOURCE_NOTE =
        "बिदा/चाडपर्व: गृह मन्त्रालयको २०८३ को राजपत्र सूचना (Patrobar dataset बाट, २०८३ मात्र)। " +
        "तिथि: सूर्य–चन्द्रको स्थितिबाट गणना गरिएको हो — आधिकारिक पञ्चाङ्गसँग कहिलेकाहीँ एक दिन फरक पर्न सक्छ। " +
        "ईद लगायत चन्द्रदर्शनमा भर पर्ने बिदाको मिति पछि तोकिन्छ।"

    private data class Ev(val month: Int, val day: Int, val name: String,
                          val holiday: Boolean, val showInList: Boolean = true)

    // BS 2083 events (month, day) from MoHA gazette transcription.
    private val EVENTS_2083 = listOf(
        Ev(1, 1, "नव वर्ष", true),
        Ev(1, 18, "चण्डी पूर्णिमा, बुद्ध जयन्ती, उभौली पर्व", true),
        Ev(1, 18, "विश्व मजदुर दिवस", true),
        Ev(2, 15, "गणतन्त्र दिवस", true),
        Ev(2, 21, "जातीय भेदभाव तथा छुवाछुत उन्मूलन राष्ट्रिय दिवस", false),
        Ev(5, 12, "रक्षाबन्धन (जनै पूर्णिमा)", true),
        Ev(5, 13, "गाईजात्रा", true),
        Ev(5, 19, "श्रीकृष्ण जन्माष्टमी", true),
        Ev(5, 19, "गौरा पर्व", true),
        Ev(5, 22, "निजामती सेवा दिवस", false),
        Ev(5, 23, "जेनजी सहिद दिवस", false),
        Ev(5, 29, "हरितालिका (तीज) व्रत — महिला बिदा", true),
        Ev(6, 3, "संविधान दिवस (राष्ट्रिय दिवस)", true),
        Ev(6, 9, "इन्द्रजात्रा (काठमाडौं उपत्यका)", true),
        Ev(6, 18, "जितिया पर्व — महिला बिदा", true),
        Ev(6, 25, "घटस्थापना", true),
        Ev(6, 31, "फूलपाती — दशैं बिदा सुरु", true),
        Ev(7, 1, "महाअष्टमी", true),
        Ev(7, 2, "दशैं बिदा", true, showInList = false),
        Ev(7, 3, "महानवमी", true),
        Ev(7, 4, "विजया दशमी", true),
        Ev(7, 5, "दशैं बिदा", true, showInList = false),
        Ev(7, 6, "दशैं बिदा (द्वादशी)", true, showInList = false),
        Ev(7, 8, "कोजाग्रत पूर्णिमा", false),
        Ev(7, 20, "धनत्रयोदशी (धन्तेरस)", false),
        Ev(7, 21, "काग तिहार", false),
        Ev(7, 22, "लक्ष्मीपूजा, कुकुर तिहार — तिहार बिदा सुरु", true),
        Ev(7, 23, "गाई पूजा (गाई तिहार)", true),
        Ev(7, 24, "गोवर्द्धन पूजा, म्हपूजा, नेपाल संवत् ११४७ आरम्भ", true),
        Ev(7, 25, "भाइटीका, फाल्गुनन्द जयन्ती", true),
        Ev(7, 26, "तिहार बिदा (भाइटिकाको भोलिपल्ट)", true, showInList = false),
        Ev(7, 29, "छठ पर्व", true),
        Ev(8, 17, "अन्तर्राष्ट्रिय अपाङ्गता दिवस", true),
        Ev(9, 9, "धान्य पूर्णिमा, उधौली पर्व, योमरी पुन्हि, ज्यापू दिवस", true),
        Ev(9, 10, "क्रिसमस डे", true),
        Ev(9, 15, "तमू ल्होछार", true),
        Ev(9, 27, "पृथ्वी जयन्ती (राष्ट्रिय एकता दिवस)", true),
        Ev(10, 1, "माघी पर्व / माघे सङ्क्रान्ति", true),
        Ev(10, 16, "सहिद दिवस", true),
        Ev(10, 24, "सोनम ल्होछार", true),
        Ev(10, 28, "वसन्त पञ्चमी (शिक्षण संस्था बिदा)", true),
        Ev(11, 7, "राष्ट्रिय प्रजातन्त्र दिवस", true),
        Ev(11, 22, "महाशिवरात्री", true),
        Ev(11, 24, "अन्तर्राष्ट्रिय महिला दिवस", true),
        Ev(11, 25, "ग्याल्पो ल्होसार", true),
        Ev(12, 7, "फागुपूर्णिमा (हिमाली/पहाडी जिल्ला)", true),
        Ev(12, 8, "फागुपूर्णिमा (तराईका जिल्ला)", true),
        Ev(12, 23, "घोडेजात्रा (काठमाडौं उपत्यका)", true),
    )

    /** Holiday name for a BS date (2083 dataset only), or null. */
    fun holidayFor(bs: BsDate): String? {
        if (bs.year != 2083) return null
        return EVENTS_2083.firstOrNull { it.month == bs.month && it.day == bs.day && it.holiday }?.name
    }

    /** Any listed event/festival name(s) for a BS date (2083 dataset). */
    fun eventFor(bs: BsDate): String? {
        if (bs.year != 2083) return null
        val names = EVENTS_2083.filter { it.month == bs.month && it.day == bs.day }
            .map { it.name }.distinct()
        return if (names.isEmpty()) null else names.joinToString(" • ")
    }

    /** Festival/holiday list for a BS month (2083 dataset only). */
    fun eventsInMonth(year: Int, month: Int): List<Pair<BsDate, String>> {
        if (year != 2083) return emptyList()
        return EVENTS_2083.filter { it.month == month && it.showInList }
            .sortedBy { it.day }
            .map { BsDate(year, it.month, it.day) to it.name }
    }

    // ---------------- Calculated tithi ----------------
    private val TITHI_NAMES = listOf(
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी", "षष्ठी", "सप्तमी",
        "अष्टमी", "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा",
    )

    /**
     * Calculated tithi at Kathmandu sunrise (~06:45 NPT = 01:00 UTC),
     * e.g. "शुक्ल पक्ष त्रयोदशी". See class doc for accuracy limits.
     */
    fun tithiFor(date: LocalDate): String? {
        val jd = date.toEpochDay() + 2440587.5 + 1.0 / 24.0 // 01:00 UTC
        val diff = norm360(moonLongitude(jd) - sunLongitude(jd))
        val idx = floor(diff / 12.0).toInt().coerceIn(0, 29)
        return when {
            idx < 15 -> "शुक्ल पक्ष ${TITHI_NAMES[idx]}"
            idx < 29 -> "कृष्ण पक्ष ${TITHI_NAMES[idx - 15]}"
            else -> "कृष्ण पक्ष औँसी"
        }
    }

    private fun norm360(x: Double): Double {
        var v = x % 360.0
        if (v < 0) v += 360.0
        return v
    }

    private fun rad(deg: Double) = Math.toRadians(deg)

    /** Apparent ecliptic longitude of the Sun (Meeus low precision, ~0.01°). */
    private fun sunLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = norm360(280.46646 + t * (36000.76983 + 0.0003032 * t))
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val mr = rad(m)
        val c = (1.914602 - t * (0.004817 + 0.000014 * t)) * sin(mr) +
            (0.019993 - 0.000101 * t) * sin(2 * mr) + 0.000289 * sin(3 * mr)
        return norm360(l0 + c)
    }

    /** Geocentric ecliptic longitude of the Moon (Meeus truncated series, ~0.3°). */
    private fun moonLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val lp = norm360(218.3164477 + 481267.88123421 * t)
        val d = rad(norm360(297.8501921 + 445267.1114034 * t))
        val m = rad(norm360(357.5291092 + 35999.0502909 * t))
        val mp = rad(norm360(134.9633964 + 477198.8675055 * t))
        val f = rad(norm360(93.2720950 + 483202.0175233 * t))
        val lon = lp + 6.289 * sin(mp) + 1.274 * sin(2 * d - mp) + 0.658 * sin(2 * d) +
            0.214 * sin(2 * mp) - 0.186 * sin(m) - 0.114 * sin(2 * f)
        return norm360(lon)
    }
}

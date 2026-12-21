package com.arybishal.samachar.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class BsDate(val year: Int, val month: Int, val day: Int) // month 1..12
{
    val monthName: String get() = BS_MONTHS[month - 1]
    fun formatNp(): String = "${npNum(day)} $monthName ${npNum(year)}"
}

val BS_MONTHS = listOf("बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज", "कात्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत")
val BS_WEEKDAYS = listOf("आइतबार", "सोमबार", "मङ्गलबार", "बुधबार", "बिहीबार", "शुक्रबार", "शनिबार")

// Month lengths per BS year. 2083 verified against published 2083 calendar
// (1 Baisakh 2083 = 14 Apr 2026; Poush 1 = 16 Dec 2026; 21 Dec 2026 = 6 Poush 2083).
// 2084+ are provisional published-table values and may shift by a day when the
// official calendar is announced.
private val BS_TABLE: Map<Int, IntArray> = mapOf(
    2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
    2081 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2082 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    2084 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30),
    2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 30, 30),
    2086 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2087 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 30, 29, 30, 30, 30),
    2088 to intArrayOf(30, 31, 32, 32, 30, 31, 30, 30, 29, 30, 30, 30),
    2089 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
    2090 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30),
)

// Anchor: 1 Baisakh 2080 BS = 14 April 2023 AD.
private val ANCHOR_AD: LocalDate = LocalDate.of(2023, 4, 14)
private const val ANCHOR_BS_YEAR = 2080

fun adToBs(date: LocalDate): BsDate {
    var remaining = ChronoUnit.DAYS.between(ANCHOR_AD, date)
    var year = ANCHOR_BS_YEAR
    if (remaining >= 0) {
        while (true) {
            val daysInYear = BS_TABLE[year]?.sum() ?: 365
            if (remaining < daysInYear) break
            remaining -= daysInYear; year++
        }
    } else {
        while (remaining < 0) {
            year--
            remaining += BS_TABLE[year]?.sum() ?: 365
        }
    }
    val months = BS_TABLE[year] ?: intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30)
    var month = 1
    while (month <= 12 && remaining >= months[month - 1]) {
        remaining -= months[month - 1]; month++
    }
    return BsDate(year, month.coerceAtMost(12), (remaining + 1).toInt())
}

fun todayBs(zone: ZoneId = ZoneId.of("Asia/Kathmandu")): BsDate = adToBs(LocalDate.now(zone))

fun weekdayNp(date: LocalDate = LocalDate.now(ZoneId.of("Asia/Kathmandu"))): String =
    BS_WEEKDAYS[date.dayOfWeek.value % 7]

fun adDateLine(date: LocalDate = LocalDate.now(ZoneId.of("Asia/Kathmandu"))): String {
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return "${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year}"
}

/** Days in a BS month (table-backed; 2080–2090). */
fun bsMonthLength(year: Int, month: Int): Int =
    (BS_TABLE[year] ?: intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30))[month - 1]

fun bsYearLength(year: Int): Int = BS_TABLE[year]?.sum() ?: 365

/** BS -> AD. Inverse of adToBs over the table range. */
fun bsToAd(bs: BsDate): LocalDate {
    var days = 0L
    if (bs.year >= ANCHOR_BS_YEAR) {
        for (y in ANCHOR_BS_YEAR until bs.year) days += bsYearLength(y)
    } else {
        for (y in bs.year until ANCHOR_BS_YEAR) days -= bsYearLength(y)
    }
    for (m in 1 until bs.month) days += bsMonthLength(bs.year, m)
    days += (bs.day - 1)
    return ANCHOR_AD.plusDays(days)
}

/** Weekday index 0=Sunday..6=Saturday for an AD date. */
fun weekdayIndex(date: LocalDate): Int = date.dayOfWeek.value % 7

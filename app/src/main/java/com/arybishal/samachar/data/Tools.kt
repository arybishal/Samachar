package com.arybishal.samachar.data

import java.time.LocalDate
import java.time.Period
import kotlin.math.pow

/** Offline calculators for the उपयोगी hub. Pure Kotlin, unit-tested. */
object Tools {

    // ---- Land: hill system (ropani) + terai system (bigha), via square feet ----
    // 1 ropani = 16 aana = 5476 sq ft; 1 aana = 4 paisa = 342.25; 1 paisa = 4 daam.
    // 1 bigha = 20 kattha = 72900 sq ft; 1 kattha = 20 dhur = 3645; 1 dhur = 182.25.
    const val SQFT_PER_ROPANI = 5476.0
    const val SQFT_PER_BIGHA = 72900.0
    const val SQM_PER_SQFT = 0.09290304

    data class LandResult(
        val sqFt: Double, val sqM: Double,
        val ropani: Double, val aana: Double, val paisa: Double, val daam: Double,
        val bigha: Double, val kattha: Double, val dhur: Double,
    )

    fun landFromSqFt(sqFt: Double): LandResult {
        val ropaniTotal = sqFt / SQFT_PER_ROPANI
        val aanaTotal = ropaniTotal * 16
        val paisaTotal = aanaTotal * 4
        val bighaTotal = sqFt / SQFT_PER_BIGHA
        val katthaTotal = bighaTotal * 20
        return LandResult(
            sqFt = sqFt, sqM = sqFt * SQM_PER_SQFT,
            ropani = ropaniTotal, aana = aanaTotal, paisa = paisaTotal, daam = paisaTotal * 4,
            bigha = bighaTotal, kattha = katthaTotal, dhur = katthaTotal * 20,
        )
    }

    /** Hill input: ropani-aana-paisa-daam -> sq ft. */
    fun hillToSqFt(ropani: Double, aana: Double, paisa: Double, daam: Double): Double =
        (ropani + aana / 16 + paisa / 64 + daam / 256) * SQFT_PER_ROPANI

    /** Terai input: bigha-kattha-dhur -> sq ft. */
    fun teraiToSqFt(bigha: Double, kattha: Double, dhur: Double): Double =
        (bigha + kattha / 20 + dhur / 400) * SQFT_PER_BIGHA

    // ---- EMI / loan ----
    data class EmiResult(val monthly: Double, val totalPaid: Double, val totalInterest: Double)

    fun emi(principal: Double, annualRatePct: Double, years: Double): EmiResult? {
        if (principal <= 0 || years <= 0 || annualRatePct < 0) return null
        val n = (years * 12).toInt().coerceAtLeast(1)
        val r = annualRatePct / 1200.0
        val monthly = if (r == 0.0) principal / n
            else principal * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val total = monthly * n
        return EmiResult(monthly, total, total - principal)
    }

    // ---- Age ----
    data class AgeResult(val years: Int, val months: Int, val days: Int, val totalDays: Long)

    fun age(dob: LocalDate, today: LocalDate = LocalDate.now()): AgeResult? {
        if (dob.isAfter(today)) return null
        val p = Period.between(dob, today)
        return AgeResult(p.years, p.months, p.days,
            java.time.temporal.ChronoUnit.DAYS.between(dob, today))
    }
}

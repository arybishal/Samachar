package com.arybishal.samachar.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.pow

/**
 * Pardesi worker calculators (v1.2.0 items 7/16/19). Pure Kotlin,
 * unit-tested, offline. No return guarantees anywhere — savings math is
 * plain arithmetic with an optional user-entered interest assumption.
 */
object AbroadTools {

    // ---- Remittance: fee-aware ----
    data class RemittanceResult(
        val sendForeign: Double, val feeForeign: Double,
        val convertedForeign: Double, val receiveNpr: Double,
        val effectiveRate: Double,
    )

    /** fee deducted from the sent amount before conversion. */
    fun remittance(amountForeign: Double, rateNprPerUnit: Double, feeForeign: Double): RemittanceResult? {
        if (amountForeign <= 0 || rateNprPerUnit <= 0 || feeForeign < 0 || feeForeign >= amountForeign) return null
        val converted = amountForeign - feeForeign
        val receive = converted * rateNprPerUnit
        return RemittanceResult(amountForeign, feeForeign, converted, receive,
            receive / amountForeign)
    }

    /** How much foreign currency to send so family receives [targetNpr]. */
    fun remittanceForTarget(targetNpr: Double, rateNprPerUnit: Double, feeForeign: Double): Double? {
        if (targetNpr <= 0 || rateNprPerUnit <= 0 || feeForeign < 0) return null
        return targetNpr / rateNprPerUnit + feeForeign
    }

    // ---- Salary / overtime ----
    data class SalaryResult(
        val monthlyBase: Double, val daily: Double, val hourly: Double,
        val overtimePay: Double, val totalMonthly: Double,
    )

    fun salary(monthlyBase: Double, workDaysPerMonth: Double, hoursPerDay: Double,
               overtimeHours: Double, overtimeMultiplier: Double): SalaryResult? {
        if (monthlyBase <= 0 || workDaysPerMonth <= 0 || hoursPerDay <= 0 ||
            overtimeHours < 0 || overtimeMultiplier < 0) return null
        val daily = monthlyBase / workDaysPerMonth
        val hourly = daily / hoursPerDay
        val ot = hourly * overtimeMultiplier * overtimeHours
        return SalaryResult(monthlyBase, daily, hourly, ot, monthlyBase + ot)
    }

    // ---- Rent / bill split ----
    fun splitEqually(total: Double, people: Int): Double? =
        if (total < 0 || people <= 0) null else total / people

    // ---- Savings goal (item 19) ----
    data class SavingsResult(
        val monthsNeeded: Int, val totalSaved: Double,
        val interestEarned: Double, val monthlyNeededForDeadline: Double?,
    )

    /**
     * Months to reach [target] saving [monthly] (plus [alreadySaved]),
     * with optional annual interest % assumption (0 = no interest).
     * Also monthly amount needed to hit target within [deadlineMonths].
     */
    fun savingsGoal(target: Double, monthly: Double, alreadySaved: Double = 0.0,
                    annualInterestPct: Double = 0.0, deadlineMonths: Int = 0): SavingsResult? {
        if (target <= 0 || monthly < 0 || alreadySaved < 0 || annualInterestPct < 0) return null
        if (alreadySaved >= target) return SavingsResult(0, alreadySaved, 0.0, 0.0)
        if (monthly <= 0 && annualInterestPct <= 0) return null
        val r = annualInterestPct / 1200.0
        var balance = alreadySaved
        var months = 0
        while (balance < target && months < 1200) {
            balance = balance * (1 + r) + monthly
            months++
        }
        if (balance < target) return null
        val contributed = alreadySaved + monthly * months
        val monthlyForDeadline = if (deadlineMonths > 0) {
            val n = deadlineMonths
            val fvExisting = alreadySaved * (1 + r).pow(n)
            val remaining = (target - fvExisting).coerceAtLeast(0.0)
            if (r == 0.0) remaining / n
            else remaining * r / ((1 + r).pow(n) - 1)
        } else null
        return SavingsResult(months, balance, (balance - contributed).coerceAtLeast(0.0),
            monthlyForDeadline)
    }

    fun yearsMonthsLabel(months: Int): String {
        val y = months / 12; val m = months % 12
        return when {
            y == 0 -> "${npNum(m)} महिना"
            m == 0 -> "${npNum(y)} वर्ष"
            else -> "${npNum(y)} वर्ष ${npNum(m)} महिना"
        }
    }

    // ---- Document expiry ----
    fun daysUntil(expiry: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, expiry)

    enum class ExpiryLevel { EXPIRED, URGENT, SOON, OK }
    fun expiryLevel(days: Long): ExpiryLevel = when {
        days < 0 -> ExpiryLevel.EXPIRED
        days <= 30 -> ExpiryLevel.URGENT
        days <= 180 -> ExpiryLevel.SOON   // passport usually needs 6+ months validity
        else -> ExpiryLevel.OK
    }

    // ---- Expense tracker model ----
    data class Expense(val id: Long, val title: String, val amount: Double,
                       val category: String, val dateEpochDay: Long)

    val EXPENSE_CATEGORIES = listOf(
        "खाना", "भाडा/बसाइ", "यातायात", "मोबाइल/इन्टरनेट", "घर पठाएको",
        "लुगा/किनमेल", "स्वास्थ्य", "मनोरञ्जन", "अन्य",
    )

    fun monthTotal(expenses: List<Expense>, year: Int, month: Int): Double =
        expenses.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == year && d.monthValue == month
        }.sumOf { it.amount }

    fun categoryTotals(expenses: List<Expense>, year: Int, month: Int): List<Pair<String, Double>> =
        expenses.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == year && d.monthValue == month
        }.groupBy { it.category }
            .map { it.key to it.value.sumOf { e -> e.amount } }
            .sortedByDescending { it.second }

    /** Suggested monthly saving = income - expenses (never negative display). */
    fun suggestedSaving(income: Double, expenses: Double): Double =
        (income - expenses).coerceAtLeast(0.0)

    fun ceilMonths(value: Double): Int = ceil(value).toInt()
}

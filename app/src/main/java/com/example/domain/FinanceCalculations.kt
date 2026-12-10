package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

object FinanceFormatter {
    private val serbianSymbols = DecimalFormatSymbols(Locale("sr", "RS")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val rsdFormat = DecimalFormat("#,##0", serbianSymbols)
    private val eurFormat = DecimalFormat("#,##0.00", serbianSymbols)
    private val rateFormat = DecimalFormat("#,##0.00", serbianSymbols)

    fun formatRsd(amount: Double): String = "${rsdFormat.format(amount.roundToInt())} RSD"

    fun formatSignedRsd(amount: Double, isPositive: Boolean): String {
        val sign = if (isPositive) "+" else "-"
        return "$sign${rsdFormat.format(kotlin.math.abs(amount).roundToInt())} RSD"
    }

    fun formatEur(amount: Double): String = "${eurFormat.format(amount)} €"

    fun formatRate(rate: Double): String = rateFormat.format(rate)

    fun rsdToEur(rsd: Double, exchangeRate: Double): Double {
        if (exchangeRate <= 0.0) return 0.0
        return rsd / exchangeRate
    }

    fun eurToRsd(eur: Double, exchangeRate: Double): Double {
        if (exchangeRate <= 0.0) return 0.0
        return eur * exchangeRate
    }

    private val monthsFull = listOf(
        "Januar", "Februar", "Mart", "April", "Maj", "Jun",
        "Jul", "Avgust", "Septembar", "Oktobar", "Novembar", "Decembar"
    )

    private val monthsShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "Maj", "Jun",
        "Jul", "Avg", "Sep", "Okt", "Nov", "Dec"
    )

    fun monthName(month: Int): String = monthsFull.getOrElse(month - 1) { "Mesec $month" }

    fun monthShort(month: Int): String = monthsShort.getOrElse(month - 1) { "M$month" }

    fun formatDateSr(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return dateIso
        return "${parts[2]}.${parts[1]}.${parts[0]}."
    }

    fun formatDayMonthSr(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return dateIso
        return "${parts[2]}.${parts[1]}."
    }

    fun buildIsoDate(year: Int, month: Int, day: Int): String {
        val m = month.coerceIn(1, 12).toString().padStart(2, '0')
        val d = day.coerceIn(1, 31).toString().padStart(2, '0')
        return "$year-$m-$d"
    }

    fun parseIsoDate(dateIso: String): Triple<Int, Int, Int>? {
        val parts = dateIso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull()?.coerceIn(1, 12) ?: return null
        val d = parts[2].toIntOrNull()?.coerceIn(1, 31) ?: return null
        return Triple(y, m, d)
    }

    fun todayTriple(): Triple<Int, Int, Int> {
        val cal = java.util.Calendar.getInstance()
        return Triple(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun todayIso(): String {
        val (y, m, d) = todayTriple()
        return buildIsoDate(y, m, d)
    }

    fun isoToUtcMillis(dateIso: String): Long {
        val (y, m, d) = parseIsoDate(dateIso) ?: todayTriple()
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(y, m - 1, d, 12, 0, 0)
        return cal.timeInMillis
    }

    fun utcMillisToIso(millis: Long): String {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = millis
        return buildIsoDate(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }
}

data class MonthlyBarPoint(
    val month: Int,
    val label: String,
    val incomeRsd: Double,
    val expenseRsd: Double,
    val savingsRsd: Double,
    val availableRsd: Double
)

data class YearlyComparisonPoint(
    val year: Int,
    val incomeRsd: Double,
    val expenseRsd: Double,
    val savingsRsd: Double,
    val availableRsd: Double
)

data class CategorySlice(
    val category: String,
    val amountRsd: Double,
    val percentage: Float
)

data class RecentTransactionItem(
    val id: Long,
    val dateIso: String,
    val title: String,
    val category: String,
    val amountRsd: Double,
    val isIncome: Boolean,
    val createdAt: Long
)

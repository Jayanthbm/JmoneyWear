package com.jayanth.jmoney.wear.presentation.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Computes the active [startDate, endDate] inclusive range for a budget given its
 * interval ("Day", "Week", "Month", "Year", "Once") and start date.
 * Matches jayledger and jmoney-mac period math so Wear OS budgets and Tiles stay accurate.
 */
object BudgetPeriodCalculator {
    data class PeriodRange(val startDate: LocalDate, val endDate: LocalDate)

    fun activePeriod(
        interval: String,
        startDateStr: String,
        today: LocalDate = LocalDate.now()
    ): PeriodRange {
        val parsedStart = runCatching { LocalDate.parse(startDateStr.take(10)) }.getOrNull()
        return when (interval.lowercase()) {
            "day", "daily" -> PeriodRange(today, today)
            "week", "weekly" -> {
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                PeriodRange(start, start.plusDays(6))
            }
            "year", "yearly" -> {
                val start = LocalDate.of(today.year, 1, 1)
                val end = LocalDate.of(today.year, 12, 31)
                PeriodRange(start, end)
            }
            "once" -> {
                val start = parsedStart ?: today.withDayOfMonth(1)
                PeriodRange(start, today)
            }
            else -> { // "Month" / "Monthly" / default
                val start = today.withDayOfMonth(1)
                val end = today.withDayOfMonth(today.lengthOfMonth())
                PeriodRange(start, end)
            }
        }
    }
}

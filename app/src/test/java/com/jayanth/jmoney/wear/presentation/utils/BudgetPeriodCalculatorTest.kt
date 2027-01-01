package com.jayanth.jmoney.wear.presentation.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BudgetPeriodCalculatorTest {
    private val wednesday = LocalDate.of(2026, 6, 17)

    @Test
    fun dailyReturnsTodayOnly() {
        val range = BudgetPeriodCalculator.activePeriod("Day", "2026-01-01", wednesday)
        assertEquals(wednesday, range.startDate)
        assertEquals(wednesday, range.endDate)
    }

    @Test
    fun weeklyReturnsMondayThroughSunday() {
        val range = BudgetPeriodCalculator.activePeriod("Week", "2026-01-01", wednesday)
        assertEquals(LocalDate.of(2026, 6, 15), range.startDate)
        assertEquals(LocalDate.of(2026, 6, 21), range.endDate)
    }

    @Test
    fun monthlyReturnsCalendarMonth() {
        val range = BudgetPeriodCalculator.activePeriod("Month", "2026-01-01", wednesday)
        assertEquals(LocalDate.of(2026, 6, 1), range.startDate)
        assertEquals(LocalDate.of(2026, 6, 30), range.endDate)
    }

    @Test
    fun yearlyReturnsCalendarYear() {
        val range = BudgetPeriodCalculator.activePeriod("Year", "2026-01-01", wednesday)
        assertEquals(LocalDate.of(2026, 1, 1), range.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), range.endDate)
    }

    @Test
    fun onceUsesParsedStartDate() {
        val range = BudgetPeriodCalculator.activePeriod("Once", "2026-03-10", wednesday)
        assertEquals(LocalDate.of(2026, 3, 10), range.startDate)
        assertEquals(wednesday, range.endDate)
    }
}

package com.example.mimeproductivity.model

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceTest {
    private val today = LocalDate.of(2026, 12, 12)

    private fun entry(daysAgo: Long, amount: Long, type: TransactionType = TransactionType.SALE) =
        Transaction("t$daysAgo$amount", "Uji", today.minusDays(daysAgo).atTime(10, 0), amount, "Tunai", type)

    @Test
    fun summary_comparesWithThePeriodBefore() {
        val all = listOf(
            entry(0, 100), entry(6, 50), entry(7, 30), entry(13, 20), entry(14, 999),
            entry(1, 40, TransactionType.PURCHASE),
        )
        assertEquals(FinanceSummary(150, 40, 50, 0), FinanceSummary.of(all, 7, today))
    }

    @Test
    fun change_isNullWithoutAComparison() {
        assertNull(FinanceSummary.change(100, 0))
        assertEquals(50, FinanceSummary.change(150, 100))
        assertEquals(-50, FinanceSummary.change(50, 100))
    }

    @Test
    fun lastDays_keepsEmptyDaysAndIgnoresExpenses() {
        val days = DailySales.lastDays(
            listOf(entry(0, 10), entry(2, 30), entry(1, 5, TransactionType.PURCHASE)), 3, today
        )
        assertEquals(listOf(30L, 0L, 10L), days.map { it.amount })
    }

    @Test
    fun tip_namesTheBusyDay() {
        val days = DailySales.lastDays(listOf(entry(0, 300)), 3, today)
        assertEquals(SalesTip.BusyDay(DayOfWeek.SATURDAY, 200), SalesTip.of(days))
        assertEquals(SalesTip.NoSales, SalesTip.of(DailySales.lastDays(emptyList(), 3, today)))
    }
}

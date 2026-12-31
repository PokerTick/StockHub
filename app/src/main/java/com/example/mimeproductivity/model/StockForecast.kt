package com.example.mimeproductivity.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

// The PRD's moving average: units sold over the last 4 to 8 weeks, divided by those days.
sealed interface StockForecast {
    data object NotEnoughData : StockForecast
    data object NoRecentSales : StockForecast
    data object SoldOut : StockForecast
    data class DaysLeft(val days: Int) : StockForecast

    companion object {
        private const val MIN_DAYS = 28L
        private const val MAX_DAYS = 56L

        fun of(sales: List<Sale>, productId: String, stock: Int, today: LocalDate): StockForecast {
            if (stock <= 0) return SoldOut
            val own = sales.filter { it.productId == productId }
            val first = own.minOfOrNull { it.date } ?: return NotEnoughData
            val history = ChronoUnit.DAYS.between(first, today) + 1
            if (history < MIN_DAYS) return NotEnoughData
            val window = minOf(history, MAX_DAYS)
            val sold = own.filter { it.date > today.minusDays(window) }.sumOf { it.quantity }
            if (sold == 0) return NoRecentSales
            return DaysLeft((stock * window / sold).toInt())
        }
    }
}

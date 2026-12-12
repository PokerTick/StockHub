package com.example.mimeproductivity.model

import java.time.DayOfWeek

sealed interface SalesTip {
    data object NoSales : SalesTip
    data object Steady : SalesTip
    data class BusyDay(val day: DayOfWeek, val percentAboveAverage: Int) : SalesTip

    companion object {
        fun of(days: List<DailySales>): SalesTip {
            val total = days.sumOf { it.amount }
            if (total == 0L) return NoSales
            val peak = days.maxBy { it.amount }
            // Multiplying before dividing avoids rounding the average first.
            val percent = ((peak.amount * days.size - total) * 100 / total).toInt()
            return if (percent == 0) Steady else BusyDay(peak.date.dayOfWeek, percent)
        }
    }
}

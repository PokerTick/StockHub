package com.example.mimeproductivity.model

import java.time.LocalDate

data class DailySales(val date: LocalDate, val amount: Long) {
    companion object {
        // One entry per day, oldest first, so days without sales still show as 0 on the chart.
        fun lastDays(transactions: List<Transaction>, days: Int, today: LocalDate): List<DailySales> =
            (days - 1 downTo 0).map { back ->
                val date = today.minusDays(back.toLong())
                DailySales(
                    date,
                    transactions
                        .filter { it.isIncome && it.dateTime.toLocalDate() == date }
                        .sumOf { it.amount },
                )
            }
    }
}

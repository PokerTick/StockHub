package com.example.mimeproductivity.model

import java.time.LocalDate

data class FinanceSummary(
    val income: Long,
    val expense: Long,
    val previousIncome: Long,
    val previousExpense: Long,
) {
    val net get() = income - expense
    val previousNet get() = previousIncome - previousExpense

    companion object {
        // Compares the last [days] days (today included) with the [days] days before them.
        fun of(transactions: List<Transaction>, days: Int, today: LocalDate): FinanceSummary {
            val start = today.minusDays(days - 1L)
            val previousStart = start.minusDays(days.toLong())
            fun sum(from: LocalDate, to: LocalDate, income: Boolean) = transactions
                .filter { it.isIncome == income && it.dateTime.toLocalDate() in from..to }
                .sumOf { it.amount }
            val previousEnd = start.minusDays(1)
            return FinanceSummary(
                income = sum(start, today, income = true),
                expense = sum(start, today, income = false),
                previousIncome = sum(previousStart, previousEnd, income = true),
                previousExpense = sum(previousStart, previousEnd, income = false),
            )
        }

        // Null when there is nothing to compare against, so the UI does not show a fake 0% or 100%.
        fun change(current: Long, previous: Long): Int? =
            if (previous == 0L) null else ((current - previous) * 100 / kotlin.math.abs(previous)).toInt()
    }
}

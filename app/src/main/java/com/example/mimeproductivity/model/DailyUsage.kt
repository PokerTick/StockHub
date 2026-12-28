package com.example.mimeproductivity.model

import java.time.LocalDate

// The free plan counts what was recorded today, so backdating a transaction does not avoid it.
data class DailyUsage(val used: Int, val limit: Int) {
    val reached get() = used >= limit

    companion object {
        const val FREE_LIMIT = 150

        fun of(transactions: List<Transaction>, limit: Int, today: LocalDate) =
            DailyUsage(transactions.count { it.createdOn == today }, limit)
    }
}

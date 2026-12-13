package com.example.mimeproductivity.data

import java.time.LocalDateTime
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.TopProduct
import com.example.mimeproductivity.model.Transaction

interface FinanceRepository : Loadable {
    val transactions: StateFlow<List<Transaction>>
    val topProducts: StateFlow<List<TopProduct>>

    // Throws DailyLimitException once a free account has used up today's entries.
    fun ensureWithinDailyLimit()

    suspend fun add(
        title: String,
        dateTime: LocalDateTime,
        amount: Long,
        method: String,
        income: Boolean,
        category: String,
        note: String,
    )
}

package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// One copy for the whole app process, so a saved transaction shows up in the finance report.
// TODO: back this with Room + POST /transactions; data is lost when the process ends.
object FinanceRepository {
    private val _transactions = MutableStateFlow(DummyFinanceData.transactions)
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    fun add(title: String, time: String, amount: Long, method: String, income: Boolean) {
        val type = if (income) TransactionType.SALE else TransactionType.PURCHASE
        val item = Transaction("t${System.currentTimeMillis()}", title, time, amount, method, type)
        // Newest first, matching the order of the dummy list.
        _transactions.update { listOf(item) + it }
    }
}

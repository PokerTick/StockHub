package com.example.mimeproductivity.data.remote.dto

data class TransactionRequest(
    val type: String,
    val category: String,
    val amount: Long,
    val date: String,
    val note: String,
)

data class TransactionDto(
    val id: String?,
    val type: String?,
    val category: String?,
    val amount: Long?,
    val note: String?,
    val transactionDate: String?,
    val isAutoFromSale: Boolean?,
)

data class TransactionList(
    val totalIncome: Long?,
    val totalExpense: Long?,
    val grossProfit: Long?,
    val items: List<TransactionDto>?,
)

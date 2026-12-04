package com.example.mimeproductivity.model

enum class TransactionType { SALE, PURCHASE, CATERING }

data class Transaction(
    val title: String,
    val time: String,
    val amount: String,
    val method: String,
    val type: TransactionType,
) {
    val isIncome get() = type != TransactionType.PURCHASE
}

package com.example.mimeproductivity.model

enum class TransactionType { SALE, PURCHASE, CATERING }

data class Transaction(
    val id: String,
    val title: String,
    val time: String,
    val amount: Long,
    val method: String,
    val type: TransactionType,
) {
    val isIncome get() = type != TransactionType.PURCHASE
    val signedAmount get() = if (isIncome) amount else -amount
}

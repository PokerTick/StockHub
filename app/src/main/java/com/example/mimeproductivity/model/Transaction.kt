package com.example.mimeproductivity.model

import java.time.LocalDate
import java.time.LocalDateTime

enum class TransactionType { SALE, PURCHASE, CATERING }

data class Transaction(
    val id: String,
    val title: String,
    val dateTime: LocalDateTime,
    val amount: Long,
    val method: String,
    val type: TransactionType,
    val category: String = "",
    val note: String = "",
    val createdOn: LocalDate = dateTime.toLocalDate(),
) {
    val isIncome get() = type != TransactionType.PURCHASE
    val signedAmount get() = if (isIncome) amount else -amount
}

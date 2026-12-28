package com.example.mimeproductivity.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ExpiryLevel { DANGER, WARNING, SAFE }

data class ProductBatch(
    val id: String,
    val productId: String,
    val code: String,
    val quantity: Int,
    val expiry: LocalDate?,
) {
    fun daysLeft(today: LocalDate) = expiry?.let { ChronoUnit.DAYS.between(today, it) }

    // Thresholds follow the PRD: red at 3 days or less (or expired), yellow at 14 days or less.
    fun expiryLevel(today: LocalDate): ExpiryLevel? {
        val days = daysLeft(today) ?: return null
        return when {
            days <= DANGER_DAYS -> ExpiryLevel.DANGER
            days <= WARNING_DAYS -> ExpiryLevel.WARNING
            else -> ExpiryLevel.SAFE
        }
    }

    private companion object {
        const val DANGER_DAYS = 3
        const val WARNING_DAYS = 14
    }
}

// FEFO: the soonest expiry leaves first and undated batches last. The sort is stable, so batches
// with the same date keep their arrival order.
fun List<ProductBatch>.sellFefo(productId: String, quantity: Int): List<ProductBatch> {
    val own = filter { it.productId == productId }
    require(quantity in 1..own.sumOf { it.quantity }) { "Not enough stock" }
    var left = quantity
    val remaining = own.sortedWith(compareBy(nullsLast<LocalDate>()) { it.expiry }).associate {
        val taken = minOf(left, it.quantity)
        left -= taken
        it.id to it.quantity - taken
    }
    return map { batch -> remaining[batch.id]?.let { batch.copy(quantity = it) } ?: batch }
}

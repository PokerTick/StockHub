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

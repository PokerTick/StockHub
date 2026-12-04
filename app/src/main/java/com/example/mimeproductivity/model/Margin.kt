package com.example.mimeproductivity.model

import kotlin.math.roundToInt

// Percent is measured against the cost price.
data class Margin(val amount: Long, val percent: Int) {
    companion object {
        fun of(cost: Long, price: Long): Margin {
            if (cost <= 0 || price <= 0) return Margin(0, 0)
            val amount = price - cost
            return Margin(amount, (amount * 100.0 / cost).roundToInt())
        }
    }
}

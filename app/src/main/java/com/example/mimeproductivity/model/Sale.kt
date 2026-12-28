package com.example.mimeproductivity.model

import java.time.LocalDate

// One product leaving stock, like a SALE row in the PRD's stock_movements.
data class Sale(val productId: String, val quantity: Int, val date: LocalDate)

// Units sold per product in the last `days` days, today included.
fun List<Sale>.soldPerProduct(days: Long, today: LocalDate): Map<String, Int> =
    filter { it.date > today.minusDays(days) && it.date <= today }
        .groupBy { it.productId }
        .mapValues { (_, sales) -> sales.sumOf { it.quantity } }

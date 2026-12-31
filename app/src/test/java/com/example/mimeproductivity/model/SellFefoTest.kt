package com.example.mimeproductivity.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SellFefoTest {
    private val today = LocalDate.of(2026, 1, 1)
    private val batches = listOf(
        batch("undated", "p1", 5, null),
        batch("late", "p1", 5, today.plusDays(30)),
        batch("soon", "p1", 5, today.plusDays(2)),
        batch("other", "p2", 5, today),
    )

    private fun batch(id: String, productId: String, quantity: Int, expiry: LocalDate?) =
        ProductBatch(id, productId, id, quantity, expiry)

    private fun List<ProductBatch>.quantities() = associate { it.id to it.quantity }

    @Test
    fun soonestExpiryLeavesFirstAndUndatedLast() {
        assertEquals(
            mapOf("undated" to 5, "late" to 3, "soon" to 0, "other" to 5),
            batches.sellFefo("p1", 7).quantities(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun cannotSellMoreThanTheProductHas() {
        batches.sellFefo("p1", 16)
    }
}

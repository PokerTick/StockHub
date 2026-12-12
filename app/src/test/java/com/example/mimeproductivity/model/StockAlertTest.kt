package com.example.mimeproductivity.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StockAlertTest {
    private val today = LocalDate.of(2026, 12, 12)

    private fun product(id: String) =
        Product(id, id, "", setOf(Category.FOOD), "Pcs", 2000, 1000, 0, "pcs", 5, "")

    private fun batch(productId: String, quantity: Int, daysLeft: Long?) = ProductBatch(
        "b$productId$daysLeft", productId, "K", quantity, daysLeft?.let(today::plusDays)
    )

    @Test
    fun expiryLevels_followTheThresholds() {
        val levels = listOf(3L, 4L, 14L, 15L).map { batch("a", 1, it).expiryLevel(today) }
        assertEquals(
            listOf(ExpiryLevel.DANGER, ExpiryLevel.WARNING, ExpiryLevel.WARNING, ExpiryLevel.SAFE),
            levels,
        )
    }

    @Test
    fun alerts_putUrgentExpiryThenOutThenLowThenWarning() {
        val alerts = StockAlert.of(
            listOf(product("low"), product("out"), product("warn"), product("urgent")),
            listOf(batch("low", 2, null), batch("warn", 20, 10), batch("urgent", 20, 1)),
            today,
        )
        assertEquals(listOf("urgent", "out", "low", "warn"), alerts.map { it.product.id })
    }
}

package com.example.mimeproductivity.model

import org.junit.Assert.assertNotEquals
import org.junit.Test

class StockAlertKeyTest {
    private fun product(stock: Int) = Product(
        "p1", "Teh", "Minuman", setOf(Category.DRINK), "Pcs", 3000, 2000,
        stock = stock, stockUnit = "pcs", minStock = 5, supplier = "",
    )

    @Test
    fun runningOut_isAnnouncedAgain() {
        assertNotEquals(
            StockAlert.LowStock(product(3)).key,
            StockAlert.LowStock(product(0)).key,
        )
    }
}

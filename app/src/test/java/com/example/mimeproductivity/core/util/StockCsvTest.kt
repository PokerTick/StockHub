package com.example.mimeproductivity.core.util

import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import org.junit.Assert.assertTrue
import org.junit.Test

class StockCsvTest {
    @Test
    fun barcode_followsTheName() {
        val product = Product(
            "p1", "Teh", "Minuman", setOf(Category.DRINK), "Pcs", 3000, 2000,
            stock = 10, stockUnit = "pcs", minStock = 2, supplier = "", barcode = "8991234567890",
        )
        val csv = StockCsv.build(listOf(product))
        assertTrue("Nama;Barcode;Kategori" in csv)
        assertTrue("\"Teh\";\"8991234567890\";\"Minuman\"" in csv)
    }
}

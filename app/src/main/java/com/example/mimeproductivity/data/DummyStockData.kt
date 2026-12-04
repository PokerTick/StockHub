package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Category.DRINK
import com.example.mimeproductivity.model.Category.FOOD
import com.example.mimeproductivity.model.Category.GROCERY
import com.example.mimeproductivity.model.Product

// TODO: replace with API data.
object DummyStockData {
    const val TOTAL_PRODUCTS = 142

    val products = listOf(
        Product("Aqua Botol 600ml", "Sembako • Minuman", setOf(GROCERY, DRINK), "Botol", "Rp 3.500", "Rp 2.800", "48 pcs"),
        Product("Indomie Goreng Spesial", "Makanan Instan • Mie", setOf(FOOD), "Bks", "Rp 3.000", "Rp 2.400", "12 pcs"),
        Product("Beras Ramos Premium 5kg", "Sembako Pokok", setOf(GROCERY), "Sak", "Rp 68.000", "Rp 61.500", "3 sak", isLowStock = true),
        Product("Kecap Bango Pouch 220ml", "Bumbu Dapur • Saus", setOf(GROCERY), "Pouch", "Rp 11.500", "Rp 9.800", "18 pcs"),
        Product("Minyak Goreng Filma 2L", "Sembako • Minyak", setOf(GROCERY), "Pouch", "Rp 34.000", "Rp 30.500", "24 pouch"),
    )
}

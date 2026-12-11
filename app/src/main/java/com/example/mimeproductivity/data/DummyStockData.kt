package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Category.DRINK
import com.example.mimeproductivity.model.Category.FOOD
import com.example.mimeproductivity.model.Category.GROCERY
import com.example.mimeproductivity.model.Product

// TODO: replace with API data.
object DummyStockData {
    private const val MIN_STOCK = 5

    val products = listOf(
        Product("p1", "Aqua Botol 600ml", "Sembako • Minuman", setOf(GROCERY, DRINK), "Botol", 3_500, 2_800, 48, "pcs", MIN_STOCK, "Agen Air Sejahtera"),
        Product("p2", "Indomie Goreng Spesial", "Makanan Instan • Mie", setOf(FOOD), "Bks", 3_000, 2_400, 12, "pcs", MIN_STOCK, "Grosir Makmur"),
        Product("p3", "Beras Ramos Premium 5kg", "Sembako Pokok", setOf(GROCERY), "Sak", 68_000, 61_500, 3, "sak", MIN_STOCK, "Grosir Makmur"),
        Product("p4", "Kecap Bango Pouch 220ml", "Bumbu Dapur • Saus", setOf(GROCERY), "Pouch", 11_500, 9_800, 18, "pcs", MIN_STOCK, "Grosir Makmur"),
        Product("p5", "Minyak Goreng Filma 2L", "Sembako • Minyak", setOf(GROCERY), "Pouch", 34_000, 30_500, 24, "pouch", MIN_STOCK, "Distributor Sinar"),
        Product("p6", "Gula Pasir Gulaku 1kg", "Sembako Pokok", setOf(GROCERY), "Bks", 18_500, 16_000, 0, "bks", MIN_STOCK, "Grosir Makmur"),
    )
}

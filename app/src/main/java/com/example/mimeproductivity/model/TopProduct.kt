package com.example.mimeproductivity.model

data class TopProduct(
    val productId: String,
    val name: String,
    val sold: Int,
    val soldUnit: String,
    val total: Long,
) {
    companion object {
        const val DAYS = 30L

        fun of(products: List<Product>, sold: Map<String, Int>, count: Int): List<TopProduct> =
            products.mapNotNull { product ->
                val units = sold[product.id] ?: return@mapNotNull null
                TopProduct(product.id, product.name, units, product.stockUnit, units * product.price)
            }.sortedByDescending { it.sold }.take(count)
    }
}

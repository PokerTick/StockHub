package com.example.mimeproductivity.model

enum class Category { GROCERY, FOOD, DRINK }

enum class StockStatus { OUT, LOW, SAFE }

data class Product(
    val id: String,
    val name: String,
    val label: String,
    val categories: Set<Category>,
    val unit: String,
    val price: Long,
    val cost: Long,
    val stock: Int,
    val stockUnit: String,
    val minStock: Int,
    val supplier: String,
    val photoUri: String? = null,
    val barcode: String = "",
) {
    val isLowStock get() = stock <= minStock

    val status
        get() = when {
            stock <= 0 -> StockStatus.OUT
            isLowStock -> StockStatus.LOW
            else -> StockStatus.SAFE
        }
}

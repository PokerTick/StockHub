package com.example.mimeproductivity.model

enum class Category { GROCERY, FOOD, DRINK }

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
) {
    val isLowStock get() = stock <= minStock
}

package com.example.mimeproductivity.model

enum class Category { GROCERY, FOOD, DRINK }

data class Product(
    val name: String,
    val label: String,
    val categories: Set<Category>,
    val unit: String,
    val price: String,
    val cost: String,
    val stock: String,
    val isLowStock: Boolean = false,
)

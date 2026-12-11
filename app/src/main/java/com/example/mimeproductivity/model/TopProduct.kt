package com.example.mimeproductivity.model

data class TopProduct(
    val productId: String,
    val name: String,
    val sold: Int,
    val soldUnit: String,
    val total: Long,
)

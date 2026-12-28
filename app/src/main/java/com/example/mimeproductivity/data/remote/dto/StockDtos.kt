package com.example.mimeproductivity.data.remote.dto

data class ProductRequest(
    val name: String,
    val category: String?,
    val supplierName: String,
    val buyPrice: Long,
    val sellPrice: Long,
    val lowStockThreshold: Int,
    // Only for a new product: PATCH rejects unknown fields, and null ones are left out of the JSON.
    val initialStock: Int? = null,
    val initialExpiryDate: String? = null,
    val initialBatchCode: String? = null,
)

data class RestockRequest(val quantity: Int, val expiryDate: String?, val batchCode: String?)

data class SaleRequest(val productId: String, val quantity: Int, val note: String?)

data class ProductDto(
    val id: String?,
    val name: String?,
    val description: String?,
    val category: String?,
    val supplierName: String?,
    val buyPrice: Long?,
    val sellPrice: Long?,
    val lowStockThreshold: Int?,
    val cachedTotalStock: Int?,
    val unitMargin: Long?,
    val stockStatus: String?,
    val nearestExpiryDate: String?,
)

data class BatchDto(
    val id: String?,
    val productId: String?,
    val batchCode: String?,
    val qtyInitial: Int?,
    val qtyRemaining: Int?,
    val expiryDate: String?,
    val receivedAt: String?,
)

data class MovementDto(val productId: String?, val qtyChange: Int?, val createdAt: String?)

data class SaleData(
    val transactionId: String?,
    val revenueRecorded: Long?,
    val remainingProductStock: Int?,
    val lowStockTriggered: Boolean?,
    val batchesDeducted: List<DeductedBatch>?,
)

data class DeductedBatch(val batchCode: String?, val expiryDate: String?, val qtyDeducted: Int?)

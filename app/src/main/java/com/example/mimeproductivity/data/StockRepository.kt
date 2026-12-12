package com.example.mimeproductivity.data

import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch

interface StockRepository : Loadable {
    val products: StateFlow<List<Product>>
    val batches: StateFlow<List<ProductBatch>>

    suspend fun addProduct(
        name: String,
        label: String,
        category: Category,
        unit: String,
        quantity: Int,
        minStock: Int,
        cost: Long,
        price: Long,
        supplier: String,
        expiry: LocalDate?,
        code: String,
        photoUri: String?,
    )

    suspend fun updateProduct(product: Product)

    // Removes the batches too, so no stock is left behind without a product.
    suspend fun deleteProduct(id: String)

    suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String)
}

package com.example.mimeproductivity.data

import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale

interface StockRepository : Loadable {
    val products: StateFlow<List<Product>>
    val batches: StateFlow<List<ProductBatch>>
    val sales: StateFlow<List<Sale>>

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
        barcode: String,
    )

    suspend fun updateProduct(product: Product)

    // Removes the batches too, so no stock is left behind without a product.
    suspend fun deleteProduct(id: String)

    suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String)

    // Also records the income, like POST /sales, so the user never enters a sale twice.
    suspend fun sell(productId: String, quantity: Int, title: String, category: String, method: String)
}

package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// One copy for the whole app process, so every screen sees the same products and batches.
// TODO: back this with Room + the inventory API; data is lost when the process ends.
object StockRepository {
    private val _products = MutableStateFlow(DummyStockData.products)
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _batches = MutableStateFlow(DummyBatchData.batches())
    val batches: StateFlow<List<ProductBatch>> = _batches.asStateFlow()

    fun addProduct(
        name: String,
        label: String,
        category: Category,
        unit: String,
        quantity: Int,
        minStock: Int,
        cost: Long,
        price: Long,
    ) {
        val id = "p${System.currentTimeMillis()}"
        _products.update {
            it + Product(
                id, name, label, setOf(category), unit, price, cost,
                stock = 0, stockUnit = unit.lowercase(), minStock = minStock, supplier = "",
            )
        }
        if (quantity > 0) restock(id, quantity, expiry = null, code = "")
    }

    fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        _batches.update { all ->
            all + ProductBatch("b${all.size + 1}", productId, code, quantity, expiry)
        }
    }
}

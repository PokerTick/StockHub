package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale
import com.example.mimeproductivity.model.sellFefo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// TODO: replace with Room + the inventory API; data is lost when the process ends.
class InMemoryStockRepository(private val finance: FinanceRepository) : StockRepository, Loadable by InMemoryLoadable() {
    private val _products = MutableStateFlow(DummyStockData.products)
    override val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _batches = MutableStateFlow(DummyBatchData.batches())
    override val batches: StateFlow<List<ProductBatch>> = _batches.asStateFlow()

    private val _sales = MutableStateFlow(DummyHomeData.sales())
    override val sales: StateFlow<List<Sale>> = _sales.asStateFlow()

    override suspend fun addProduct(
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
    ) {
        val id = "p${System.currentTimeMillis()}"
        _products.update {
            it + Product(
                id, name, label, setOf(category), unit, price, cost,
                stock = 0, stockUnit = unit.lowercase(), minStock = minStock, supplier = supplier,
                photoUri = photoUri, barcode = barcode,
            )
        }
        if (quantity > 0) restock(id, quantity, expiry, code)
    }

    override suspend fun updateProduct(product: Product) {
        _products.update { all -> all.map { if (it.id == product.id) product else it } }
    }

    override suspend fun deleteProduct(id: String) {
        _products.update { all -> all.filterNot { it.id == id } }
        _batches.update { all -> all.filterNot { it.productId == id } }
    }

    override suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        _batches.update { all ->
            val batchCode = code.trim().ifEmpty {
                "R-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
            }
            all + ProductBatch("b${System.nanoTime()}", productId, batchCode, quantity, expiry)
        }
    }

    override suspend fun sell(
        productId: String,
        quantity: Int,
        title: String,
        category: String,
        method: String,
    ) {
        val product = _products.value.first { it.id == productId }
        finance.ensureWithinDailyLimit()
        _batches.update { it.sellFefo(productId, quantity) }
        _sales.update { it + Sale(productId, quantity, LocalDate.now()) }
        finance.add(
            title, LocalDateTime.now(), product.price * quantity, method,
            income = true, category = category, note = "",
        )
    }
}

package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.CachedTable
import com.example.mimeproductivity.data.FinanceRepository
import com.example.mimeproductivity.data.Loadable
import com.example.mimeproductivity.data.StockRepository
import com.example.mimeproductivity.data.remote.dto.ProductRequest
import com.example.mimeproductivity.data.remote.dto.RestockRequest
import com.example.mimeproductivity.data.remote.dto.SaleRequest
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.Sale
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private class RemoteStock {
    val products = MutableStateFlow(emptyList<Product>())
    val batches = MutableStateFlow(emptyList<ProductBatch>())
    val sales = MutableStateFlow(emptyList<Sale>())
}

// The most the server returns in one call.
private const val MAX_MOVEMENTS = 100

class ApiStockRepository private constructor(
    private val api: StockHubApi,
    private val finance: FinanceRepository,
    private val cache: RemoteStock,
    private val table: CachedTable,
) : StockRepository, Loadable by table {
    constructor(api: StockHubApi, finance: FinanceRepository) : this(api, finance, RemoteStock())

    private constructor(api: StockHubApi, finance: FinanceRepository, cache: RemoteStock) :
        this(api, finance, cache, CachedTable {
            coroutineScope {
                val products = async { apiCall { api.products() }.getOrThrow().items.orEmpty() }
                val batches = async { apiCall { api.batches() }.getOrThrow().items.orEmpty() }
                val sales = async { apiCall { api.movements("SALE", MAX_MOVEMENTS) }.getOrThrow().items.orEmpty() }
                // Mapped before the first assignment, so a failure leaves the old lists together.
                val newProducts = products.await().map { it.toModel() }
                val newBatches = batches.await().map { it.toModel() }
                val newSales = sales.await().map { it.toSale() }
                cache.products.value = newProducts
                cache.batches.value = newBatches
                cache.sales.value = newSales
            }
        })

    override val products: StateFlow<List<Product>> = cache.products.asStateFlow()
    override val batches: StateFlow<List<ProductBatch>> = cache.batches.asStateFlow()

    // TODO: only the last 100 sales; a busy shop needs /analytics for its ranking and forecast.
    override val sales: StateFlow<List<Sale>> = cache.sales.asStateFlow()

    // unit, label, photo and barcode have no field in the API.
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
        val request = ProductRequest(
            name, category.toApi(), supplier, cost, price, minStock,
            initialStock = quantity,
            initialExpiryDate = expiry?.toString(),
            initialBatchCode = code.trim().ifEmpty { null },
        )
        table.write { apiAction { api.createProduct(request) }.getOrThrow() }
    }

    override suspend fun updateProduct(product: Product) {
        // Null leaves a category this app does not know unchanged on the server.
        val category = product.categories.firstOrNull()?.toApi()
        val request = ProductRequest(
            product.name, category, product.supplier, product.cost, product.price, product.minStock,
        )
        table.write { apiAction { api.updateProduct(product.id, request) }.getOrThrow() }
    }

    override suspend fun deleteProduct(id: String) {
        table.write { apiAction { api.deleteProduct(id) }.getOrThrow() }
    }

    override suspend fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) {
        val request = RestockRequest(quantity, expiry?.toString(), code.trim().ifEmpty { null })
        table.write { apiAction { api.restock(productId, request) }.getOrThrow() }
    }

    // The server picks the batches and records the income itself.
    override suspend fun sell(
        productId: String,
        quantity: Int,
        title: String,
        category: String,
        method: String,
    ) {
        val request = SaleRequest(productId, quantity, title)
        table.write(alsoReload = finance::refresh) { apiAction { api.createSale(request) }.getOrThrow() }
    }
}

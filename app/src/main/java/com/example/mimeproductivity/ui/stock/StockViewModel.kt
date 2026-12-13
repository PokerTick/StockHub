package com.example.mimeproductivity.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.StockForecast
import com.example.mimeproductivity.model.StockStatus
import com.example.mimeproductivity.model.TopProduct
import com.example.mimeproductivity.model.soldPerProduct
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// showCost lives on each item so the list redraws through DiffUtil when the role changes.
data class StockItem(
    val product: Product,
    val nearestBatch: ProductBatch?,
    val showCost: Boolean = true,
    val sold: Int = 0,
)

enum class StockSort { POPULAR, NAME, STOCK_LOW, PRICE_HIGH }

data class StockState(
    val items: List<StockItem>,
    val filterActive: Boolean,
    val sort: StockSort,
    val hasProducts: Boolean = true,
)

data class StockSummary(val total: Int, val lowStock: Int)

class StockViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val query = state.getStateFlow(KEY_QUERY, "")
    private val category = state.getStateFlow<Category?>(KEY_CATEGORY, null)
    private val sort = state.getStateFlow(KEY_SORT, StockSort.POPULAR)
    val deleting = SaveAction(viewModelScope)

    // A scan result waits here until the screen, possibly a recreated one, can act on it.
    val scanned = state.getStateFlow<String?>(KEY_SCANNED, null)

    fun onScanned(code: String?) {
        state[KEY_SCANNED] = code
    }

    fun findByBarcode(code: String) = Repositories.stock.products.value.find { it.barcode == code }

    val isOwner = Repositories.session.isOwner
    val businessName = Repositories.session.profile.map { it.businessName }
    val loadState = Repositories.stock.loadState
    val restocking = SaveAction(viewModelScope)
    val selling = SaveAction(viewModelScope)

    val status = state.getStateFlow<StockStatus?>(KEY_STATUS, null)
    val supplier = state.getStateFlow<String?>(KEY_SUPPLIER, null)

    private val batches: StateFlow<List<ProductBatch>> = Repositories.stock.batches

    // Total stock is the sum of batch quantities, like cached_total_stock in the PRD.
    private val items: Flow<List<StockItem>> =
        combine(
            Repositories.stock.products, batches, Repositories.session.isOwner, Repositories.stock.sales,
        ) { products, all, owner, sales ->
            val today = LocalDate.now()
            val sold = sales.soldPerProduct(TopProduct.DAYS, today)
            products.map { product ->
                val own = all.filter { it.productId == product.id && it.quantity > 0 }
                StockItem(
                    product.copy(stock = own.sumOf { it.quantity }),
                    own.filter { it.expiry != null }.minByOrNull { it.expiry!! }
                        ?.takeIf { it.expiryLevel(today) != null },
                    showCost = owner,
                    sold = sold[product.id] ?: 0,
                )
            }
        }

    // Read once: the filter sheet builds its chips from this list when it opens.
    val suppliers: List<String>
        get() = Repositories.stock.products.value.map { it.supplier }
            .filter { it.isNotBlank() }.distinct().sorted()

    val summary: Flow<StockSummary> = items.map { all ->
        StockSummary(all.size, all.count { it.product.isLowStock })
    }

    val uiState: Flow<StockState> =
        combine(items, query, category, status, supplier) { all, text, selected, wanted, from ->
            val matches = all.filter { (product) ->
                (selected == null || selected in product.categories) &&
                    (wanted == null || product.status == wanted) &&
                    (from == null || product.supplier == from) &&
                    (product.name.contains(text.trim(), ignoreCase = true) ||
                        product.barcode.contains(text.trim(), ignoreCase = true))
            }
            StockState(matches, wanted != null || from != null, StockSort.POPULAR, all.isNotEmpty())
        }.combine(sort) { shown, by -> shown.copy(items = shown.items.sortedFor(by), sort = by) }

    private fun List<StockItem>.sortedFor(by: StockSort) = when (by) {
        StockSort.POPULAR -> sortedByDescending { it.sold }
        StockSort.NAME -> sortedBy { it.product.name.lowercase() }
        StockSort.STOCK_LOW -> sortedBy { it.product.stock }
        StockSort.PRICE_HIGH -> sortedByDescending { it.product.price }
    }

    fun product(id: String): Flow<StockItem?> = items.map { all -> all.find { it.product.id == id } }

    fun forecast(id: String): Flow<StockForecast> =
        combine(product(id), Repositories.stock.sales) { item, sales ->
            StockForecast.of(sales, id, item?.product?.stock ?: 0, LocalDate.now())
        }

    fun batchesOf(id: String): Flow<List<ProductBatch>> = batches.map { all ->
        all.filter { it.productId == id && it.quantity > 0 }
            .sortedWith(compareBy(nullsLast<LocalDate>()) { it.expiry })
    }

    fun retry() {
        viewModelScope.launch { Repositories.stock.refresh() }
    }

    fun search(text: String) {
        state[KEY_QUERY] = text
    }

    fun select(selected: Category?) {
        state[KEY_CATEGORY] = selected
    }

    fun applyFilter(wanted: StockStatus?, from: String?) {
        state[KEY_STATUS] = wanted
        state[KEY_SUPPLIER] = from
    }

    fun sortBy(by: StockSort) {
        state[KEY_SORT] = by
    }

    private var deletingId: String? = null

    fun delete(productId: String) {
        deletingId = productId
        deleting.run { Repositories.stock.deleteProduct(productId) }
    }

    fun retryDelete() {
        deletingId?.let(::delete)
    }

    fun restock(productId: String, quantity: Int, expiry: LocalDate?, code: String) =
        restocking.run { Repositories.stock.restock(productId, quantity, expiry, code) }

    fun exportProducts(): List<Product> = Repositories.stock.products.value.map { product ->
        product.copy(stock = batches.value.filter { it.productId == product.id }.sumOf { it.quantity })
    }

    fun sell(productId: String, quantity: Int, title: String, category: String, method: String) =
        selling.run { Repositories.stock.sell(productId, quantity, title, category, method) }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_SCANNED = "scanned"
        const val KEY_SORT = "sort"
        const val KEY_CATEGORY = "category"
        const val KEY_STATUS = "status"
        const val KEY_SUPPLIER = "supplier"
    }
}

package com.example.mimeproductivity.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyStockData
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class StockState(val products: List<Product>)

data class StockSummary(val total: Int, val lowStock: Int)

class StockViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val query = state.getStateFlow(KEY_QUERY, "")
    private val category = state.getStateFlow<Category?>(KEY_CATEGORY, null)

    val summary = DummyStockData.products.let { all ->
        StockSummary(all.size, all.count { it.isLowStock })
    }

    val uiState: Flow<StockState> = combine(query, category) { text, selected ->
        val matches = DummyStockData.products.filter {
            (selected == null || selected in it.categories) &&
                it.name.contains(text.trim(), ignoreCase = true)
        }
        StockState(matches)
    }

    fun search(text: String) {
        state[KEY_QUERY] = text
    }

    fun select(selected: Category?) {
        state[KEY_CATEGORY] = selected
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CATEGORY = "category"
    }
}

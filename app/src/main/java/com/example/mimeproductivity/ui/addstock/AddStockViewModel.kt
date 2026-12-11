package com.example.mimeproductivity.ui.addstock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.SessionRepository
import com.example.mimeproductivity.data.StockRepository
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Margin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AddStockViewModel(private val state: SavedStateHandle) : ViewModel() {
    val quantity = state.getStateFlow(KEY_QUANTITY, DEFAULT_QUANTITY)
    val isOwner = SessionRepository.isOwner

    private val _margin = MutableStateFlow(Margin(0, 0))
    val margin = _margin.asStateFlow()

    fun changeQuantity(delta: Int) {
        state[KEY_QUANTITY] = (quantity.value + delta).coerceIn(0, MAX_QUANTITY)
    }

    fun updatePrices(cost: String, price: String) {
        _margin.value = Margin.of(cost.toLongOrNull() ?: 0, price.toLongOrNull() ?: 0)
    }

    // TODO: send to the inventory API once the backend exists; kept in memory for now.
    fun save(
        name: String,
        label: String,
        category: Category,
        unit: String,
        minStock: Int?,
        cost: Long,
        price: Long,
    ) = StockRepository.addProduct(
        name.trim(), label, category, unit, quantity.value,
        minStock ?: DEFAULT_MIN_STOCK, cost, price,
    )

    private companion object {
        const val DEFAULT_MIN_STOCK = 5
        const val KEY_QUANTITY = "quantity"
        const val DEFAULT_QUANTITY = 10
        const val MAX_QUANTITY = 999_999
    }
}

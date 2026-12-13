package com.example.mimeproductivity.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.FinanceSummary
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.model.TopProduct
import com.example.mimeproductivity.model.soldPerProduct
import java.time.LocalDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class HomeViewModel(private val state: SavedStateHandle) : ViewModel() {
    val balanceVisible = state.getStateFlow(KEY_BALANCE_VISIBLE, true)
    val topProducts = combine(Repositories.stock.products, Repositories.stock.sales) { products, sales ->
        val sold = sales.soldPerProduct(TopProduct.DAYS, LocalDate.now())
        TopProduct.of(products, sold, SHOWN_PRODUCTS)
    }

    val loadState = combine(Repositories.finance.loadState, Repositories.guide.loadState) { a, b ->
        listOf(a, b).minBy { if (it == LoadState.ERROR) 0 else if (it == LoadState.LOADING) 1 else 2 }
    }
    val guideProgress = Repositories.guide.progress
    val isOwner = Repositories.session.isOwner
    val businessName = Repositories.session.profile.map { it.businessName }

    // Balance is the last 30 days' net (income minus spending), compared with the 30 days before.
    val balance = Repositories.finance.transactions.map {
        FinanceSummary.of(it, BALANCE_DAYS, LocalDate.now())
    }

    fun retry() {
        viewModelScope.launch { Repositories.finance.refresh() }
        viewModelScope.launch { Repositories.guide.refresh() }
    }

    // The list is newest first, so this is when the balance last changed.
    val updatedAt = Repositories.finance.transactions.map { it.firstOrNull()?.dateTime }

    // What can be sold right now; buying prices never leave the app this way.
    fun catalogProducts(): List<Product> {
        val inStock = Repositories.stock.batches.value.filter { it.quantity > 0 }.map { it.productId }.toSet()
        return Repositories.stock.products.value.filter { it.id in inStock }
    }

    val storeName get() = Repositories.session.profile.value.businessName

    fun toggleBalance() {
        state[KEY_BALANCE_VISIBLE] = !balanceVisible.value
    }

    private companion object {
        const val KEY_BALANCE_VISIBLE = "balanceVisible"
        const val BALANCE_DAYS = 30
        const val SHOWN_PRODUCTS = 2
    }
}

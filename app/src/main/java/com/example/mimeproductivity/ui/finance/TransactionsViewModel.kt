package com.example.mimeproductivity.ui.finance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.Transaction

enum class TransactionFilter { ALL, INCOME, EXPENSE }

class TransactionsViewModel(private val state: SavedStateHandle) : ViewModel() {
    private val filter = state.getStateFlow(KEY_FILTER, TransactionFilter.ALL)

    val loadState = Repositories.finance.loadState

    val transactions: Flow<List<Transaction>> =
        combine(Repositories.finance.transactions, filter) { all, selected ->
            all.filter {
                selected == TransactionFilter.ALL ||
                    it.isIncome == (selected == TransactionFilter.INCOME)
            }
        }

    fun select(selected: TransactionFilter) {
        state[KEY_FILTER] = selected
    }

    fun retry() {
        viewModelScope.launch { Repositories.finance.refresh() }
    }

    private companion object {
        const val KEY_FILTER = "filter"
    }
}

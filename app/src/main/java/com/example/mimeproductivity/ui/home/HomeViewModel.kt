package com.example.mimeproductivity.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyHomeData
import com.example.mimeproductivity.data.FinanceRepository
import com.example.mimeproductivity.data.GuideRepository
import com.example.mimeproductivity.data.SessionRepository
import com.example.mimeproductivity.model.FinanceSummary
import java.time.LocalDate
import kotlinx.coroutines.flow.map

class HomeViewModel(private val state: SavedStateHandle) : ViewModel() {
    val balanceVisible = state.getStateFlow(KEY_BALANCE_VISIBLE, true)
    val topProducts = DummyHomeData.topProducts
    val guideProgress = GuideRepository.progress
    val isOwner = SessionRepository.isOwner

    // Balance is the last 30 days' net (income minus spending), compared with the 30 days before.
    val balance = FinanceRepository.transactions.map {
        FinanceSummary.of(it, BALANCE_DAYS, LocalDate.now())
    }

    fun toggleBalance() {
        state[KEY_BALANCE_VISIBLE] = !balanceVisible.value
    }

    private companion object {
        const val KEY_BALANCE_VISIBLE = "balanceVisible"
        const val BALANCE_DAYS = 30
    }
}

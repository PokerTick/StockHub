package com.example.mimeproductivity.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.DummyHomeData
import com.example.mimeproductivity.data.GuideRepository

class HomeViewModel(private val state: SavedStateHandle) : ViewModel() {
    val balanceVisible = state.getStateFlow(KEY_BALANCE_VISIBLE, true)
    val topProducts = DummyHomeData.topProducts
    val guideProgress = GuideRepository.progress

    fun toggleBalance() {
        state[KEY_BALANCE_VISIBLE] = !balanceVisible.value
    }

    private companion object {
        const val KEY_BALANCE_VISIBLE = "balanceVisible"
    }
}

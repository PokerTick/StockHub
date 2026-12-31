package com.example.mimeproductivity.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.BusinessType
import kotlinx.coroutines.flow.StateFlow

class OnboardingViewModel(private val state: SavedStateHandle) : ViewModel() {
    val hasBusiness: StateFlow<Boolean?> = state.getStateFlow(KEY_HAS_BUSINESS, null)
    val businessType: StateFlow<BusinessType?> = state.getStateFlow(KEY_TYPE, null)

    val isComplete get() = hasBusiness.value != null && businessType.value != null

    val saving = SaveAction(viewModelScope)

    fun save(typeLabel: String) {
        val running = hasBusiness.value ?: return
        saving.run { Repositories.session.saveOnboarding(running, typeLabel) }
    }

    fun selectHasBusiness(value: Boolean?) {
        state[KEY_HAS_BUSINESS] = value
    }

    fun selectType(value: BusinessType?) {
        state[KEY_TYPE] = value
    }

    private companion object {
        const val KEY_HAS_BUSINESS = "hasBusiness"
        const val KEY_TYPE = "businessType"
    }
}

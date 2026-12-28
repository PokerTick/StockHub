package com.example.mimeproductivity.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.data.alerts

class NotificationsViewModel : ViewModel() {
    val alerts = Repositories.stock.alerts
    val loadState = Repositories.stock.loadState

    fun retry() {
        viewModelScope.launch { Repositories.stock.refresh() }
    }
}

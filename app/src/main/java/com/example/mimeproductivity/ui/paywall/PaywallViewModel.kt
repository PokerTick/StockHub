package com.example.mimeproductivity.ui.paywall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories

class PaywallViewModel : ViewModel() {
    private val session = Repositories.session
    val canUpgrade = session.canUpgrade
    val upgrading = SaveAction(viewModelScope)

    fun upgrade() = upgrading.run { session.upgradeToPremium() }
}

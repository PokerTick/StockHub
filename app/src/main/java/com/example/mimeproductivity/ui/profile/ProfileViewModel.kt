package com.example.mimeproductivity.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {
    val deleting = SaveAction(viewModelScope)
    val deletesAccount = Repositories.session.deletesAccount
    val profile: StateFlow<UserProfile> = Repositories.session.profile

    // Null on Premium, which has no limit to show.
    val usage = combine(Repositories.finance.transactions, profile) { all, user ->
        if (user.isPremium) null else DailyUsage.of(all, user.dailyLimit, LocalDate.now())
    }

    val notifications = Repositories.alertStore.enabled

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { Repositories.alertStore.setEnabled(enabled) }
    }

    suspend fun logout() {
        Repositories.alertStore.setEnabled(false)
        Repositories.session.logout()
    }

    fun requestDeletion() = deleting.run { Repositories.session.requestDeletion() }

    fun limitForDemo(enabled: Boolean) = Repositories.session.setDemoLimit(enabled)

    fun previewAsStaff(staff: Boolean) =
        Repositories.session.setRole(if (staff) Role.STAFF else Role.OWNER)
}

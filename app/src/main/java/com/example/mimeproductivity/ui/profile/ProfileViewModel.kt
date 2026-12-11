package com.example.mimeproductivity.ui.profile

import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.SessionRepository
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel : ViewModel() {
    val profile: StateFlow<UserProfile> = SessionRepository.profile

    fun previewAsStaff(staff: Boolean) =
        SessionRepository.setRole(if (staff) Role.STAFF else Role.OWNER)
}

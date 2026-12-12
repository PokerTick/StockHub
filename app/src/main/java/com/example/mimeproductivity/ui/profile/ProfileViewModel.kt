package com.example.mimeproductivity.ui.profile

import androidx.lifecycle.ViewModel
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel : ViewModel() {
    val profile: StateFlow<UserProfile> = Repositories.session.profile

    fun previewAsStaff(staff: Boolean) =
        Repositories.session.setRole(if (staff) Role.STAFF else Role.OWNER)
}

package com.example.mimeproductivity.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.UserProfile

class EditProfileViewModel : ViewModel() {
    val current: UserProfile = Repositories.session.profile.value
    val saving = SaveAction(viewModelScope)

    fun save(ownerName: String, businessName: String, businessType: String, hasBusiness: Boolean?) = saving.run {
        Repositories.session.updateProfile(ownerName.trim(), businessName.trim(), businessType, hasBusiness)
    }
}

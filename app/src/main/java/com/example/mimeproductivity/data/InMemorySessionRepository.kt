package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// TODO: read the role from DataStore after login; the backend must still enforce it (403 for STAFF).
class InMemorySessionRepository : SessionRepository {
    private val _profile = MutableStateFlow(DummyProfileData.profile)
    override val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    override val isOwner: Flow<Boolean> = profile.map { it.role == Role.OWNER }

    override suspend fun updateProfile(ownerName: String, businessName: String, businessType: String) {
        _profile.update {
            it.copy(ownerName = ownerName, businessName = businessName, businessType = businessType)
        }
    }

    override fun setRole(role: Role) {
        _profile.update { it.copy(role = role) }
    }
}

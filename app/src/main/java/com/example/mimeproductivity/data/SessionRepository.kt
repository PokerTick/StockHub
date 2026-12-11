package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// The signed-in user, shared by every screen that changes with the role.
// TODO: read the role from DataStore after login; the backend must still enforce it (403 for STAFF).
object SessionRepository {
    private val _profile = MutableStateFlow(DummyProfileData.profile)
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    val isOwner: Flow<Boolean> = profile.map { it.role == Role.OWNER }

    // Demo only: lets the owner preview what a staff account sees.
    fun setRole(role: Role) {
        _profile.update { it.copy(role = role) }
    }
}

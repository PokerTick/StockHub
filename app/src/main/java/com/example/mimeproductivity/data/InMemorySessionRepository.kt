package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.DailyUsage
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

    // TODO: call POST /auth/login and /auth/register; every valid form is accepted until then.
    override suspend fun login(phone: String, password: String) = Unit

    override suspend fun register(name: String, phone: String, password: String) = Unit

    override suspend fun updateProfile(
        ownerName: String,
        businessName: String,
        businessType: String,
        hasBusiness: Boolean?,
    ) {
        _profile.update {
            it.copy(
                ownerName = ownerName,
                businessName = businessName,
                businessType = businessType,
                hasBusiness = hasBusiness,
            )
        }
    }

    // TODO: send PATCH /profile/onboarding and keep the answers in DataStore.
    override suspend fun saveOnboarding(hasBusiness: Boolean, businessType: String) {
        _profile.update { it.copy(hasBusiness = hasBusiness, businessType = businessType) }
    }

    // TODO: call the account deletion endpoint; nothing is stored on a server yet.
    override suspend fun requestDeletion() = Unit

    override fun setRole(role: Role) {
        _profile.update { it.copy(role = role) }
    }

    override fun setDemoLimit(enabled: Boolean) {
        _profile.update { it.copy(dailyLimit = if (enabled) DEMO_LIMIT else DailyUsage.FREE_LIMIT) }
    }

    private companion object {
        const val DEMO_LIMIT = 5
    }
}

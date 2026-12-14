package com.example.mimeproductivity.data

import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.StaffMember
import com.example.mimeproductivity.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// TODO: the role should come from the signed-in account; the backend must still enforce it (403 for STAFF).
class InMemorySessionRepository(
    private val store: SessionStore,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    private val now: () -> Long = System::currentTimeMillis,
) : SessionRepository {
    private val _profile = MutableStateFlow(DummyProfileData.profile)
    override val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    override val isOwner: Flow<Boolean> = profile.map { it.role == Role.OWNER }

    // Restored here, not on the login screen: Android may recreate any screen after killing the app.
    private val restore = scope.launch {
        val saved = store.read()
        _profile.update {
            it.copy(
                ownerName = saved.ownerName ?: it.ownerName,
                businessName = saved.businessName ?: it.businessName,
                businessType = saved.businessType ?: it.businessType,
                hasBusiness = saved.hasBusiness,
            )
        }
    }

    override suspend fun isSignedIn(): Boolean {
        restore.join()
        return store.read().signedIn
    }

    override suspend fun logout() {
        store.clear()
        _profile.value = DummyProfileData.profile
        _staff.value = emptyList()
    }

    private val _staff = MutableStateFlow(emptyList<StaffMember>())
    override val staff: StateFlow<List<StaffMember>> = _staff.asStateFlow()

    // TODO: call POST /business/staff. The password goes to the server and is never kept here.
    override suspend fun addStaff(name: String, phone: String, password: String) {
        _staff.update { it + StaffMember(name, phone) }
    }

    // TODO: call DELETE /business/staff, which also ends that account's sessions.
    override suspend fun removeStaff(phone: String) {
        _staff.update { staff -> staff.filterNot { it.phone == phone } }
    }

    // TODO: call POST /auth/login and /auth/register; every valid form is accepted until then.
    override suspend fun login(phone: String, password: String) = store.save(profile.value)

    override val consent = store.consent

    // Reached only after the form has checked the consent box.
    override suspend fun register(name: String, phone: String, password: String) {
        _profile.update { it.copy(ownerName = name) }
        store.saveRegistration(profile.value, now())
    }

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
        store.save(profile.value)
    }

    // TODO: send PATCH /profile/onboarding.
    override suspend fun saveOnboarding(hasBusiness: Boolean, businessType: String) {
        _profile.update { it.copy(hasBusiness = hasBusiness, businessType = businessType) }
        store.save(profile.value)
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

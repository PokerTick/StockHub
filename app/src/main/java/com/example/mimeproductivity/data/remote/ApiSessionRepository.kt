package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.AuthTokens
import com.example.mimeproductivity.data.SessionRepository
import com.example.mimeproductivity.data.SessionStore
import com.example.mimeproductivity.data.TokenStore
import com.example.mimeproductivity.data.remote.dto.AuthData
import com.example.mimeproductivity.data.remote.dto.LoginRequest
import com.example.mimeproductivity.data.remote.dto.OnboardingRequest
import com.example.mimeproductivity.data.remote.dto.RegisterRequest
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

private val SIGNED_OUT = UserProfile("", "", "", "", "", Role.STAFF)

class ApiSessionRepository(
    private val api: StockHubApi,
    private val store: SessionStore,
    private val tokens: TokenStore,
    private val types: BusinessTypeCodes,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    private val now: () -> Long = System::currentTimeMillis,
) : SessionRepository {
    private val _profile = MutableStateFlow(SIGNED_OUT)
    override val profile: StateFlow<UserProfile> = _profile.asStateFlow()
    override val isOwner: Flow<Boolean> = profile.map { it.role == Role.OWNER }
    override val consent = store.consent

    // The PRD has no endpoint that lists staff.
    override val staff: StateFlow<List<StaffMember>> = MutableStateFlow(emptyList<StaffMember>())

    private val restore = scope.launch {
        val saved = store.read()
        if (!saved.signedIn) return@launch
        _profile.value = SIGNED_OUT.copy(
            ownerName = saved.ownerName.orEmpty(),
            businessName = saved.businessName.orEmpty(),
            businessType = saved.businessType.orEmpty(),
            role = Role.entries.find { it.name == saved.role } ?: Role.STAFF,
            hasBusiness = saved.hasBusiness,
        )
    }

    override suspend fun isSignedIn(): Boolean {
        restore.join()
        return store.read().signedIn && tokens.read() != null
    }

    override suspend fun logout() {
        store.clear()
        _profile.value = SIGNED_OUT
    }

    override suspend fun login(phone: String, password: String) {
        signIn(apiCall { api.login(LoginRequest(phone, password)) }.getOrThrow())
        store.save(profile.value)
    }

    // The form has no business name yet, and only calls this after the consent box is checked.
    override suspend fun register(name: String, phone: String, password: String) {
        val request = RegisterRequest(phone, password, name, businessName = "", pdpConsent = true)
        signIn(apiCall { api.register(request) }.getOrThrow())
        store.saveRegistration(profile.value, now())
    }

    private suspend fun signIn(data: AuthData) {
        val access = data.accessToken ?: throw ApiException("Missing field: accessToken")
        val user = data.user ?: throw ApiException("Missing field: user")
        val signedIn = user.toProfile(data.business, types)
        tokens.save(AuthTokens(access, data.refreshToken))
        _profile.value = signedIn
    }

    // Only the onboarding answers have an endpoint; names stay on this phone.
    override suspend fun updateProfile(
        ownerName: String,
        businessName: String,
        businessType: String,
        hasBusiness: Boolean?,
    ) {
        if (hasBusiness != null) sendOnboarding(hasBusiness, businessType)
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

    override suspend fun saveOnboarding(hasBusiness: Boolean, businessType: String) {
        sendOnboarding(hasBusiness, businessType)
        _profile.update { it.copy(hasBusiness = hasBusiness, businessType = businessType) }
        store.save(profile.value)
    }

    private suspend fun sendOnboarding(hasBusiness: Boolean, businessType: String) {
        val request = OnboardingRequest(hasBusiness, types.code(businessType))
        apiAction { api.onboarding(request) }.getOrThrow()
    }

    // TODO: POST /business/staff needs an email, but the form collects a phone number.
    override suspend fun addStaff(name: String, phone: String, password: String): Unit =
        throw ApiException("Adding staff is not supported by the API yet")

    // TODO: the PRD has no endpoint to remove staff.
    override suspend fun removeStaff(phone: String): Unit =
        throw ApiException("Removing staff is not supported by the API yet")

    // TODO: the PRD has no account deletion endpoint.
    override suspend fun requestDeletion(): Unit =
        throw ApiException("Account deletion is not supported by the API yet")

    // The role and the limit come from the server, so the demo switches do nothing here.
    override fun setRole(role: Role) = Unit

    override fun setDemoLimit(enabled: Boolean) = Unit
}

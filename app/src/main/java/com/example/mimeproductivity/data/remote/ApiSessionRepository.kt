package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.AuthTokens
import com.example.mimeproductivity.data.SessionRepository
import com.example.mimeproductivity.data.SessionStore
import com.example.mimeproductivity.data.TokenStore
import com.example.mimeproductivity.data.finishWrite
import com.example.mimeproductivity.data.remote.dto.AuthData
import com.example.mimeproductivity.data.remote.dto.BusinessDto
import com.example.mimeproductivity.data.remote.dto.LoginRequest
import com.example.mimeproductivity.data.remote.dto.OnboardingRequest
import com.example.mimeproductivity.data.remote.dto.ProfileRequest
import com.example.mimeproductivity.data.remote.dto.RegisterRequest
import com.example.mimeproductivity.data.remote.dto.StaffRequest
import com.example.mimeproductivity.data.remote.dto.UpgradeRequest
import com.example.mimeproductivity.data.remote.dto.UserDto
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
import kotlinx.coroutines.withTimeoutOrNull

private val SIGNED_OUT = UserProfile("", "", "", "", "", Role.STAFF)
private const val PREMIUM_PLAN = "PREMIUM_MONTHLY"
private const val LOGOUT_TIMEOUT_MS = 3_000L

class ApiSessionRepository(
    private val api: StockHubApi,
    private val store: SessionStore,
    private val tokens: TokenStore,
    private val types: BusinessTypeCodes,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    private val now: () -> Long = System::currentTimeMillis,
    private val onAccountOpened: () -> Unit = {},
) : SessionRepository {
    private val _profile = MutableStateFlow(SIGNED_OUT)
    override val profile: StateFlow<UserProfile> = _profile.asStateFlow()
    override val isOwner: Flow<Boolean> = profile.map { it.role == Role.OWNER }
    override val consent = store.consent

    private val _staff = MutableStateFlow(emptyList<StaffMember>())
    override val staff: StateFlow<List<StaffMember>> = _staff.asStateFlow()
    private var staffIds = emptyMap<String, String>()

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
        // Not awaited, so the app also opens without a connection.
        scope.launch { syncProfile() }
    }

    // Phone, plan and daily limit are not saved on the phone, so they come from the server.
    private suspend fun syncProfile() {
        val data = (apiCall { api.profile() } as? ApiResult.Success)?.data ?: return
        // The owner may have signed out while this was loading.
        if (data.user == null || tokens.read() == null) return
        openAccount(data.user, data.business)
        store.save(profile.value)
    }

    private suspend fun openAccount(user: UserDto, business: BusinessDto?) {
        _profile.value = user.toProfile(business, types)
        loadStaff()
    }

    // A failed load keeps the old list; it never blocks signing in.
    private suspend fun loadStaff() {
        if (profile.value.role != Role.OWNER) return
        val users = (apiCall { api.staff() } as? ApiResult.Success)?.data?.items ?: return
        val members = users.mapNotNull { user ->
            val id = user.id ?: return@mapNotNull null
            user.toStaff()?.let { it to id }
        }
        staffIds = members.associate { (member, id) -> member.phone to id }
        _staff.value = members.map { it.first }
    }

    override suspend fun isSignedIn(): Boolean {
        restore.join()
        return store.read().signedIn && tokens.read() != null
    }

    override suspend fun logout() {
        // Signing out must also work offline; the token then simply expires on the server.
        withTimeoutOrNull(LOGOUT_TIMEOUT_MS) { apiAction { api.logout() } }
        store.clear()
        _profile.value = SIGNED_OUT
        _staff.value = emptyList()
        staffIds = emptyMap()
    }

    override suspend fun login(phone: String, password: String) {
        signIn(apiCall { api.login(LoginRequest(phone, password)) }.getOrThrow())
        store.save(profile.value)
    }

    // The form has no business name yet, and only calls this after the consent box is checked.
    override suspend fun register(name: String, phone: String, password: String) {
        val request = RegisterRequest(phone, password, name, businessName = null, pdpConsent = true)
        signIn(apiCall { api.register(request) }.getOrThrow())
        store.saveRegistration(profile.value, now())
    }

    private suspend fun signIn(data: AuthData) {
        val access = data.accessToken ?: throw ApiException("Missing field: accessToken")
        if (data.user == null) throw ApiException("Missing field: user")
        tokens.save(AuthTokens(access, data.refreshToken))
        openAccount(data.user, data.business)
        onAccountOpened()
    }

    override suspend fun updateProfile(
        ownerName: String,
        businessName: String,
        businessType: String,
        hasBusiness: Boolean?,
    ) = finishWrite {
        // The server refuses business details from staff.
        val isOwner = profile.value.role == Role.OWNER
        val request = ProfileRequest(ownerName, businessName.takeIf { isOwner && it.isNotBlank() })
        apiAction { api.updateProfile(request) }.getOrThrow()
        if (isOwner && hasBusiness != null) sendOnboarding(hasBusiness, businessType)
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

    override suspend fun saveOnboarding(hasBusiness: Boolean, businessType: String) = finishWrite {
        sendOnboarding(hasBusiness, businessType)
        _profile.update { it.copy(hasBusiness = hasBusiness, businessType = businessType) }
        store.save(profile.value)
    }

    private suspend fun sendOnboarding(hasBusiness: Boolean, businessType: String) {
        val request = OnboardingRequest(hasBusiness, types.code(businessType))
        apiAction { api.onboarding(request) }.getOrThrow()
    }

    override suspend fun addStaff(name: String, phone: String, password: String) = finishWrite {
        apiAction { api.addStaff(StaffRequest(name, phone, password)) }.getOrThrow()
        loadStaff()
    }

    override suspend fun removeStaff(phone: String) = finishWrite {
        val id = staffIds[phone] ?: throw ApiException("Unknown staff member")
        apiAction { api.removeStaff(id) }.getOrThrow()
        _staff.update { staff -> staff.filterNot { it.phone == phone } }
        staffIds = staffIds - phone
    }

    override val deletesAccount = true

    // The server deletes the business and its staff accounts at once.
    override suspend fun requestDeletion() {
        apiAction { api.deleteAccount() }.getOrThrow()
    }

    override val canUpgrade = true

    override suspend fun upgradeToPremium() = finishWrite {
        val data = apiCall { api.upgrade(UpgradeRequest(PREMIUM_PLAN)) }.getOrThrow()
        if (data.business?.tier != PREMIUM_TIER) throw ApiException("Plan was not changed")
        _profile.update { it.copy(isPremium = true) }
    }

    // The role and the limit come from the server, so the demo switches do nothing here.
    override fun setRole(role: Role) = Unit

    override fun setDemoLimit(enabled: Boolean) = Unit
}

package com.example.mimeproductivity.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.PdpConsent
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.StaffMember
import com.example.mimeproductivity.model.UserProfile

interface SessionRepository {
    val profile: StateFlow<UserProfile>
    val isOwner: Flow<Boolean>
    val staff: StateFlow<List<StaffMember>>

    // UU PDP audit record of the consent given at registration.
    val consent: Flow<PdpConsent>

    // True when an earlier sign-in is still saved on this phone.
    suspend fun isSignedIn(): Boolean

    suspend fun logout()

    suspend fun login(phone: String, password: String)

    suspend fun register(name: String, phone: String, password: String)

    // The phone number is the login identity, so it is not editable here.
    suspend fun updateProfile(
        ownerName: String,
        businessName: String,
        businessType: String,
        hasBusiness: Boolean?,
    )

    suspend fun saveOnboarding(hasBusiness: Boolean, businessType: String)

    suspend fun addStaff(name: String, phone: String, password: String)

    suspend fun removeStaff(phone: String)

    // False without a server: the request then has nobody to carry it out.
    val deletesAccount: Boolean

    // Right to erasure under UU PDP; the server does the deleting.
    suspend fun requestDeletion()

    // False without a server: there is no plan to change.
    val canUpgrade: Boolean

    // Simulated payment: the server turns the plan to Premium without charging anyone.
    suspend fun upgradeToPremium()

    // Demo only: lets the owner preview what a staff account sees.
    fun setRole(role: Role)

    // Demo only: a tiny limit lets the paywall be shown without 150 entries.
    fun setDemoLimit(enabled: Boolean)
}

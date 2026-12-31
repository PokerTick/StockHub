package com.example.mimeproductivity.data.remote.dto

data class RegisterRequest(
    val phone: String,
    val password: String,
    val fullName: String,
    // Null is left out of the JSON; the server rejects an empty name but fills in a missing one.
    val businessName: String?,
    val pdpConsent: Boolean,
)

data class LoginRequest(val identifier: String, val password: String)

data class OnboardingRequest(val hasExistingBusiness: Boolean, val businessType: String)

data class RefreshRequest(val refreshToken: String)

data class ProfileRequest(val fullName: String, val businessName: String?)

data class StaffRequest(val fullName: String, val phone: String, val tempPassword: String)

data class UpgradeRequest(val plan: String)

data class AuthData(
    val accessToken: String?,
    val refreshToken: String?,
    val user: UserDto?,
    val business: BusinessDto?,
)

data class ProfileData(val user: UserDto?, val business: BusinessDto?)

// Onboarding and upgrade answer with the changed business inside an object.
data class BusinessData(val business: BusinessDto?)

data class UserDto(
    val id: String?,
    val fullName: String?,
    val email: String?,
    val phone: String?,
    val avatarUrl: String?,
    val role: String?,
    val pdpConsentAt: String?,
)

data class BusinessDto(
    val id: String?,
    val name: String?,
    val businessType: String?,
    val hasExistingBusiness: Boolean?,
    val tier: String?,
    val dailyTxLimit: Int?,
)

package com.example.mimeproductivity.model

enum class Role { OWNER, STAFF }

data class UserProfile(
    val id: String,
    val ownerName: String,
    val businessName: String,
    val businessType: String,
    val phone: String,
    val role: Role,
    // Null until the owner answers, in onboarding or in the profile form.
    val hasBusiness: Boolean? = null,
    val isPremium: Boolean = false,
    val dailyLimit: Int = DailyUsage.FREE_LIMIT,
)

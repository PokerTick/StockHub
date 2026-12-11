package com.example.mimeproductivity.model

enum class Role { OWNER, STAFF }

data class UserProfile(
    val id: String,
    val ownerName: String,
    val businessName: String,
    val businessType: String,
    val phone: String,
    val role: Role,
)

package com.example.mimeproductivity.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile

interface SessionRepository {
    val profile: StateFlow<UserProfile>
    val isOwner: Flow<Boolean>

    // Demo only: lets the owner preview what a staff account sees.
    fun setRole(role: Role)
}

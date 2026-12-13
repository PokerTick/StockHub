package com.example.mimeproductivity.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.mimeproductivity.model.UserProfile
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore by preferencesDataStore(name = "session")

data class SavedSession(
    val signedIn: Boolean = false,
    val ownerName: String? = null,
    val businessName: String? = null,
    val businessType: String? = null,
    val hasBusiness: Boolean? = null,
)

// Keeps only what the app needs to reopen where the owner left off: no password, no phone number.
class SessionStore(context: Context) {
    private val store = context.applicationContext.sessionDataStore

    suspend fun read(): SavedSession {
        // An unreadable file means signing in again, not a crash on every start.
        val saved = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.first()
        return SavedSession(
            saved[SIGNED_IN] ?: false, saved[OWNER_NAME], saved[BUSINESS_NAME],
            saved[BUSINESS_TYPE], saved[HAS_BUSINESS],
        )
    }

    suspend fun save(profile: UserProfile) {
        store.edit {
            it[SIGNED_IN] = true
            it[OWNER_NAME] = profile.ownerName
            it[BUSINESS_NAME] = profile.businessName
            it[BUSINESS_TYPE] = profile.businessType
            profile.hasBusiness?.let { answer -> it[HAS_BUSINESS] = answer }
        }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private companion object {
        val SIGNED_IN = booleanPreferencesKey("signedIn")
        val OWNER_NAME = stringPreferencesKey("ownerName")
        val BUSINESS_NAME = stringPreferencesKey("businessName")
        val BUSINESS_TYPE = stringPreferencesKey("businessType")
        val HAS_BUSINESS = booleanPreferencesKey("hasBusiness")
    }
}

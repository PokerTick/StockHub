package com.example.mimeproductivity.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.mimeproductivity.model.PdpConsent
import com.example.mimeproductivity.model.UserProfile
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.sessionDataStore by preferencesDataStore(name = "session")

data class SavedSession(
    val signedIn: Boolean = false,
    val ownerName: String? = null,
    val businessName: String? = null,
    val businessType: String? = null,
    val hasBusiness: Boolean? = null,
    val role: String? = null,
)

// Keeps only what the app needs to reopen where the owner left off: no password, no phone number.
class SessionStore(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.sessionDataStore)

    // An unreadable file means signing in again, not a crash on every start.
    private val data = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val consent: Flow<PdpConsent> = data.map { PdpConsent(it[PDP_CONSENT] ?: false, it[PDP_CONSENT_AT]) }

    suspend fun read(): SavedSession {
        val saved = data.first()
        return SavedSession(
            saved[SIGNED_IN] ?: false, saved[OWNER_NAME], saved[BUSINESS_NAME],
            saved[BUSINESS_TYPE], saved[HAS_BUSINESS], saved[ROLE],
        )
    }

    suspend fun save(profile: UserProfile) {
        store.edit { it.put(profile) }
    }

    // One write, so a new account is never saved without its consent record.
    suspend fun saveRegistration(profile: UserProfile, consentAt: Long) {
        store.edit {
            it.put(profile)
            it[PDP_CONSENT] = true
            it[PDP_CONSENT_AT] = consentAt
        }
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private fun MutablePreferences.put(profile: UserProfile) {
        this[SIGNED_IN] = true
        this[OWNER_NAME] = profile.ownerName
        this[BUSINESS_NAME] = profile.businessName
        this[BUSINESS_TYPE] = profile.businessType
        this[ROLE] = profile.role.name
        profile.hasBusiness?.let { this[HAS_BUSINESS] = it }
    }

    private companion object {
        val SIGNED_IN = booleanPreferencesKey("signedIn")
        val OWNER_NAME = stringPreferencesKey("ownerName")
        val BUSINESS_NAME = stringPreferencesKey("businessName")
        val BUSINESS_TYPE = stringPreferencesKey("businessType")
        val HAS_BUSINESS = booleanPreferencesKey("hasBusiness")
        val ROLE = stringPreferencesKey("role")
        val PDP_CONSENT = booleanPreferencesKey("pdpConsent")
        val PDP_CONSENT_AT = longPreferencesKey("pdpConsentAt")
    }
}

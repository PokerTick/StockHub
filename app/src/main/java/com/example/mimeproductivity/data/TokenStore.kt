package com.example.mimeproductivity.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

data class AuthTokens(val access: String, val refresh: String?)

// Shares the session file, so signing out (SessionStore.clear) also removes the tokens.
class TokenStore(private val store: DataStore<Preferences>, private val cipher: TokenCipher) {
    suspend fun read(): AuthTokens? {
        val saved = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.first()
        val access = saved[ACCESS]?.let(cipher::decrypt) ?: return null
        return AuthTokens(access, saved[REFRESH]?.let(cipher::decrypt))
    }

    suspend fun save(tokens: AuthTokens) {
        store.edit {
            it[ACCESS] = cipher.encrypt(tokens.access)
            val refresh = tokens.refresh
            if (refresh == null) it.remove(REFRESH) else it[REFRESH] = cipher.encrypt(refresh)
        }
    }

    private companion object {
        val ACCESS = stringPreferencesKey("accessToken")
        val REFRESH = stringPreferencesKey("refreshToken")
    }
}

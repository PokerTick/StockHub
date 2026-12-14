package com.example.mimeproductivity.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alertDataStore by preferencesDataStore(name = "alerts")

// The notification switch and what was already announced, so a warning is not repeated every run.
class AlertStore(context: Context) {
    private val store = context.applicationContext.alertDataStore
    private val saved
        get() = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val enabled: Flow<Boolean> = saved.map { it[ENABLED] ?: false }

    suspend fun notified(): Set<String> = saved.first()[NOTIFIED].orEmpty()

    suspend fun setEnabled(enabled: Boolean) {
        store.edit {
            it[ENABLED] = enabled
            // Turning it on again should report what is wrong right now.
            it.remove(NOTIFIED)
        }
    }

    suspend fun setNotified(keys: Set<String>) {
        store.edit { it[NOTIFIED] = keys }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
        val NOTIFIED = stringSetPreferencesKey("notified")
    }
}

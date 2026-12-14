package com.example.mimeproductivity.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.mimeproductivity.model.PdpConsent
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ConsentTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() = scope.cancel()

    private fun repository(): InMemorySessionRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            File(folder.root, "session.preferences_pb")
        }
        return InMemorySessionRepository(
            SessionStore(dataStore),
            scope = CoroutineScope(Dispatchers.Unconfined),
            now = { 1_700_000_000_000 },
        )
    }

    @Test
    fun noConsentBeforeRegistration() = runBlocking {
        assertEquals(PdpConsent(false, null), repository().consent.first())
    }

    @Test
    fun registrationSavesConsentWithTime() = runBlocking {
        val repository = repository()

        repository.register("Sari", "81234567890", "rahasia123")

        assertEquals(PdpConsent(true, 1_700_000_000_000), repository.consent.first())
    }
}

package com.example.mimeproductivity.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.mimeproductivity.data.remote.ApiClient
import com.example.mimeproductivity.data.remote.ApiResult
import com.example.mimeproductivity.data.remote.apiCall
import com.example.mimeproductivity.data.remote.toModel
import com.example.mimeproductivity.model.Category
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApiLayerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        server.shutdown()
        scope.cancel()
    }

    private val file by lazy { File(folder.root, "tokens.preferences_pb") }

    private val tokens by lazy {
        val reversed = object : TokenCipher {
            override fun encrypt(plain: String) = plain.reversed()
            override fun decrypt(stored: String) = stored.reversed()
        }
        TokenStore(PreferenceDataStoreFactory.create(scope = scope) { file }, reversed)
    }

    private fun api() = ApiClient.create(tokens, server.url("/api/v1/").toString())

    @Test
    fun successSendsTokenAndMapsProducts() = runBlocking {
        tokens.save(AuthTokens("abc", null))
        server.enqueue(
            MockResponse().setBody(
                """{"success":true,"data":{"items":[{"id":"p1","name":"Beras","category":"Sembako",
                "supplierName":"UD Maju","buyPrice":10000,"sellPrice":12000,
                "lowStockThreshold":5,"cachedTotalStock":8}],"total":1}}""",
            ),
        )

        val result = apiCall { api().products() }

        val product = (result as ApiResult.Success).data.items!!.single().toModel()
        assertEquals("Beras", product.name)
        assertEquals(setOf(Category.GROCERY), product.categories)
        assertEquals(12_000L, product.price)
        assertEquals(8, product.stock)
        val request = server.takeRequest()
        assertEquals("/api/v1/products", request.path)
        assertEquals("Bearer abc", request.getHeader("Authorization"))
    }

    @Test
    fun noTokenMeansNoAuthorizationHeader() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"success":true,"data":{"items":[]}}"""))

        apiCall { api().products() }

        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun unauthorizedBecomesError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"success":false,"error":{"code":"UNAUTHORIZED","message":"Sesi berakhir"}}""",
            ),
        )

        val result = apiCall { api().products() }

        assertEquals(ApiResult.Error(401, "UNAUTHORIZED", "Sesi berakhir"), result)
    }

    @Test
    fun droppedConnectionBecomesNetworkError() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val result = apiCall { api().products() }

        assertTrue(result is ApiResult.NetworkError)
    }

    @Test
    fun tokensAreSavedEncryptedAndReadBack() = runBlocking {
        tokens.save(AuthTokens("secret-value", "other-value"))

        assertEquals(AuthTokens("secret-value", "other-value"), tokens.read())
        assertTrue("secret-value" !in file.readText())
    }
}

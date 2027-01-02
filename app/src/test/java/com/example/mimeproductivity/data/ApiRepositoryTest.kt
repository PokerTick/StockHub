package com.example.mimeproductivity.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.mimeproductivity.core.state.LoadState
import com.example.mimeproductivity.core.state.SaveAction
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.data.remote.ApiClient
import com.example.mimeproductivity.data.remote.ApiFinanceRepository
import com.example.mimeproductivity.data.remote.ApiGuideRepository
import com.example.mimeproductivity.data.remote.ApiSessionRepository
import com.example.mimeproductivity.data.remote.ApiStockRepository
import com.example.mimeproductivity.data.remote.BusinessTypeCodes
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.time.LocalDateTime
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// Response bodies follow the services on the backend branch.
class ApiRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private class Call(val route: String, val token: String?, val query: String?, body: String) {
        val json: JsonObject by lazy { JsonParser.parseString(body).asJsonObject }
    }

    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val calls = CopyOnWriteArrayList<Call>()
    private val answers = mutableMapOf<String, (Call) -> MockResponse>()

    private val plainCipher = object : TokenCipher {
        override fun encrypt(plain: String) = plain
        override fun decrypt(stored: String) = stored
    }
    // In memory, because DataStore cannot replace an existing file on Windows and tokens are saved twice.
    private val tokenData = object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
            transform(data.value).also { data.value = it }
    }
    private val tokens = TokenStore(tokenData, plainCipher)
    private val api by lazy { ApiClient.create(tokens, server.url("/api/v1/").toString()) }
    private val labels = listOf("Kuliner", "Kelontong", "Fashion", "Jasa", "Lainnya")

    private fun dataStore(name: String) =
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "$name.preferences_pb") }

    private fun ok(data: String) = MockResponse().setBody("""{"success":true,"message":"ok","data":$data}""")

    private fun on(route: String, answer: (Call) -> MockResponse) {
        answers[route] = answer
    }

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                val route = "${request.method} ${url.encodedPath.removePrefix("/api/v1/")}"
                val call = Call(route, request.getHeader("Authorization"), url.query, request.body.readUtf8())
                calls += call
                return answers[route]?.invoke(call) ?: MockResponse().setResponseCode(404)
            }
        }
    }

    @After
    fun tearDown() {
        server.shutdown()
        scope.cancel()
    }

    private fun owner(role: Role = Role.OWNER) =
        MutableStateFlow(UserProfile("u1", "Budi", "Toko", "", "", role))

    private fun stubStock() {
        on("GET products") {
            ok("""{"items":[{"id":"p1","name":"Beras","category":"Sembako","buyPrice":10000,
                "sellPrice":12000,"lowStockThreshold":5,"cachedTotalStock":8}],"total":1}""")
        }
        on("GET inventory/batches") {
            ok("""{"items":[{"id":"b1","productId":"p1","batchCode":"A","qtyRemaining":8,
                "expiryDate":"2027-01-05"}],"total":1}""")
        }
        on("GET inventory/movements") {
            ok("""{"items":[{"productId":"p1","qtyChange":-3,
                "createdAt":"2026-12-20T18:30:00.000Z"}],"total":1}""")
        }
    }

    @Test
    fun registerLeavesOutBusinessNameAndReadsBusinessType() = runBlocking {
        on("POST auth/register") {
            ok("""{"accessToken":"a1","refreshToken":"r1","user":{"id":"u1","fullName":"Budi",
                "phone":"+6281234567890","role":"OWNER"},"business":{"id":"b1","name":"Usaha Budi",
                "businessType":"FASHION","hasExistingBusiness":null,"tier":"FREE","dailyTxLimit":150}}""")
        }
        on("GET business/staff") {
            ok("""{"items":[{"id":"s1","fullName":"Sari","phone":"+6281298765432","role":"STAFF"}]}""")
        }
        on("DELETE business/staff/s1") { ok("""{"deletedId":"s1"}""") }
        val session = ApiSessionRepository(
            api, SessionStore(dataStore("session")), tokens, BusinessTypeCodes(labels), scope,
        )

        session.register("Budi", "81234567890", "password1")

        assertFalse(calls.first { it.route == "POST auth/register" }.json.has("businessName"))
        assertEquals("Fashion", session.profile.value.businessType)
        assertEquals("81298765432", session.staff.value.single().phone)
        assertEquals("a1", tokens.read()?.access)

        session.removeStaff("81298765432")

        assertTrue(session.staff.value.isEmpty())
    }

    @Test
    fun takenPhoneNumberReportsTheServerMessage() = runBlocking {
        on("POST auth/register") {
            MockResponse().setResponseCode(409).setBody(
                """{"success":false,"error":{"code":"ACCOUNT_ALREADY_EXISTS",
                "message":"Nomor HP atau email sudah terdaftar."}}""",
            )
        }
        val session = ApiSessionRepository(
            api, SessionStore(dataStore("session")), tokens, BusinessTypeCodes(labels), scope,
        )
        val saving = SaveAction(scope)

        saving.run { session.register("Budi", "81234567890", "password1") }

        saving.state.first { it == SaveState.FAILED }
        assertEquals("Nomor HP atau email sudah terdaftar.", saving.errorMessage)
    }

    @Test
    fun upgradeTurnsTheAccountPremium() = runBlocking {
        on("POST billing/upgrade-sandbox") {
            ok("""{"plan":"PREMIUM_MONTHLY","sandboxVerified":true,"business":{"id":"b1","name":"Toko",
                "businessType":"OTHER","tier":"PREMIUM","dailyTxLimit":150}}""")
        }
        val session = ApiSessionRepository(
            api, SessionStore(dataStore("session")), tokens, BusinessTypeCodes(labels), scope,
        )

        session.upgradeToPremium()

        assertTrue(session.profile.value.isPremium)
        assertEquals("PREMIUM_MONTHLY", calls.single().json["plan"].asString)
    }

    @Test
    fun rejectedUpgradeKeepsTheFreePlan() = runBlocking {
        on("POST billing/upgrade-sandbox") {
            MockResponse().setResponseCode(403).setBody(
                """{"success":false,"error":{"code":"FORBIDDEN","message":"Khusus pemilik."}}""",
            )
        }
        val session = ApiSessionRepository(
            api, SessionStore(dataStore("session")), tokens, BusinessTypeCodes(labels), scope,
        )
        val saving = SaveAction(scope)

        saving.run { session.upgradeToPremium() }

        saving.state.first { it == SaveState.FAILED }
        assertEquals("Khusus pemilik.", saving.errorMessage)
        assertFalse(session.profile.value.isPremium)
    }

    @Test
    fun businessTypeCodesMatchTheServerEnum() {
        val codes = BusinessTypeCodes(labels)

        assertEquals("FASHION", codes.code("Fashion"))
        assertEquals("OTHER", codes.code(""))
        labels.forEach { assertEquals(it, codes.label(codes.code(it))) }
    }

    @Test
    fun stockLoadsWrappedListsAndSales() = runBlocking {
        stubStock()
        val stock = ApiStockRepository(api, ApiFinanceRepository(api, owner()))

        stock.refresh()

        assertEquals(LoadState.READY, stock.loadState.value)
        assertEquals("p1", stock.batches.value.single().productId)
        val sale = stock.sales.value.single()
        assertEquals(3, sale.quantity)
        // 18:30 UTC is already the next day in Jakarta.
        assertEquals("2026-12-21", sale.date.toString())
    }

    @Test
    fun newProductSendsItsFirstStockInOneCallAndEditsDoNot() = runBlocking {
        stubStock()
        on("POST products") { ok("""{"id":"p1","name":"Beras","sellPrice":12000}""") }
        on("PATCH products/p1") { ok("""{"id":"p1","name":"Beras","sellPrice":12000}""") }
        val stock = ApiStockRepository(api, ApiFinanceRepository(api, owner()))

        stock.addProduct("Beras", "", Category.GROCERY, "", 8, 5, 10_000, 12_000, "", null, " ", null, "")
        stock.updateProduct(stock.products.value.single())

        val created = calls.first { it.route == "POST products" }.json
        assertEquals("Sembako", created["category"].asString)
        assertEquals(8, created["initialStock"].asInt)
        assertFalse(created.has("initialBatchCode"))
        assertFalse(calls.first { it.route == "PATCH products/p1" }.json.has("initialStock"))
        assertTrue(calls.none { it.route.endsWith("/restock") })
    }

    @Test
    fun financeLoadsEveryPage() = runBlocking {
        on("GET transactions") { call ->
            val page = if ("page=2" in call.query!!) 2 else 1
            ok("""{"totalIncome":0,"pagination":{"page":$page,"totalPages":2},"items":[{"id":"t$page",
                "type":"INCOME","category":"Penjualan","amount":5000,"note":null,
                "transactionDate":"2026-12-0${page}T03:00:00.000Z",
                "createdAt":"2026-12-10T03:00:00.000Z"}]}""")
        }
        val finance = ApiFinanceRepository(api, owner())

        finance.refresh()

        assertEquals(listOf("t2", "t1"), finance.transactions.value.map { it.id })
        assertEquals("2026-12-10", finance.transactions.value.first().createdOn.toString())
        assertTrue("startDate=" in calls.first().query!!)
    }

    @Test
    fun titleAndNoteShareTheServerNote() = runBlocking {
        var sent = ""
        on("POST transactions") { call -> sent = call.json["note"].asString; ok("{}") }
        on("GET transactions") {
            ok("""{"items":[{"id":"t1","type":"EXPENSE","category":"Lain","amount":1,
                "note":"Plastik\nUkuran besar","transactionDate":"2026-12-01T03:00:00.000Z"},
                {"id":"t2","type":"INCOME","category":"Penjualan","amount":1,
                "note":"Penjualan Beras","transactionDate":"2026-12-01T02:00:00.000Z"}]}""")
        }
        val finance = ApiFinanceRepository(api, owner())

        finance.add("Plastik", LocalDateTime.of(2026, 12, 1, 10, 0), 1, "Tunai", false, "Lain", "Ukuran besar")

        assertEquals("Plastik\nUkuran besar", sent)
        assertEquals(
            listOf("Plastik" to "Ukuran besar", "Penjualan Beras" to ""),
            finance.transactions.value.map { it.title to it.note },
        )
    }

    @Test
    fun staffNeverAsksForTransactions() = runBlocking {
        val finance = ApiFinanceRepository(api, owner(Role.STAFF))

        finance.refresh()

        assertEquals(LoadState.READY, finance.loadState.value)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun guideLoadsStepsModulesAndArticles() = runBlocking {
        on("GET guides/steps") {
            ok("""{"steps":[{"id":"s1","title":"Ide","summary":"x","status":"SEDANG","tasks":[
                {"id":"s1-t1","title":"A","status":"SELESAI","isCompleted":true},
                {"id":"s1-t2","title":"B","status":"BELUM","isCompleted":false}]}]}""")
        }
        on("GET knowledge/modules") {
            ok("""{"modules":[{"id":"g1","title":"NIB","info":"4 menit","category":"LEGAL",
                "note":"OFFICIAL","noteText":"Resmi","progress":100,
                "sections":[{"heading":"H","body":"B"}]}]}""")
        }
        val guide = ApiGuideRepository(api)

        guide.refresh()

        assertEquals(LoadState.READY, guide.loadState.value)
        assertEquals(setOf("s1-t1"), guide.doneTasks.value)
        assertEquals(50, guide.progress.first().percent)
        assertEquals(100, guide.modules.first().single().progress)
        assertEquals("H", guide.article("g1")?.sections?.single()?.heading)
    }

    @Test
    fun expiredTokenIsRefreshedAndTheCallRepeated() = runBlocking {
        tokens.save(AuthTokens("old", "r1"))
        stubStock()
        val products = answers.getValue("GET products")
        on("GET products") { if (it.token == "Bearer new") products(it) else MockResponse().setResponseCode(401) }
        on("POST auth/refresh") { ok("""{"accessToken":"new","refreshToken":"r2","expiresAt":null}""") }
        val stock = ApiStockRepository(api, ApiFinanceRepository(api, owner()))

        stock.refresh()

        assertEquals(1, stock.products.value.size)
        assertEquals(AuthTokens("new", "r2"), tokens.read())
        assertEquals("r1", calls.single { it.route == "POST auth/refresh" }.json["refreshToken"].asString)
    }

    @Test
    fun rejectedRefreshStopsAfterOneTry() = runBlocking {
        tokens.save(AuthTokens("old", "r1"))
        on("GET products") { MockResponse().setResponseCode(401) }
        on("POST auth/refresh") { MockResponse().setResponseCode(401) }
        val stock = ApiStockRepository(api, ApiFinanceRepository(api, owner()))

        stock.refresh()

        assertEquals(LoadState.ERROR, stock.loadState.value)
        assertEquals(1, calls.count { it.route == "GET products" })
        assertEquals(1, calls.count { it.route == "POST auth/refresh" })
    }

    @Test
    fun stockListsLoadAtTheSameTime() = runBlocking {
        stubStock()
        // Each answer waits for the other two requests, so loading one by one would time out.
        val arrived = CountDownLatch(3)
        listOf("GET products", "GET inventory/batches", "GET inventory/movements").forEach { route ->
            val answer = answers.getValue(route)
            on(route) {
                arrived.countDown()
                if (arrived.await(5, TimeUnit.SECONDS)) answer(it) else MockResponse().setResponseCode(504)
            }
        }
        val stock = ApiStockRepository(api, ApiFinanceRepository(api, owner()))

        stock.refresh()

        assertEquals(LoadState.READY, stock.loadState.value)
    }
}

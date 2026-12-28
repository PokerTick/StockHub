package com.example.mimeproductivity.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.example.mimeproductivity.BuildConfig
import com.example.mimeproductivity.R
import com.example.mimeproductivity.data.db.StockHubDatabase
import com.example.mimeproductivity.data.db.seedSampleData
import com.example.mimeproductivity.data.remote.ApiClient
import com.example.mimeproductivity.data.remote.ApiSessionRepository
import com.example.mimeproductivity.data.remote.BusinessTypeCodes
import com.example.mimeproductivity.data.remote.RemoteData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

// The one place that picks implementations: the phone's own database, or a server when API_URL is set.
object Repositories {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var sessionStore: SessionStore
    private lateinit var database: StockHubDatabase
    private var remote: RemoteData? = null
    lateinit var session: SessionRepository
        private set
    lateinit var alertStore: AlertStore
        private set

    private val localFinance by lazy { RoomFinanceRepository(database.financeDao(), session.profile) }
    private val localStock by lazy {
        RoomStockRepository(database.stockDao(), localFinance) { block -> database.withTransaction { block() } }
    }
    private val localGuide by lazy { RoomGuideRepository(database.guideDao()) }

    val finance: FinanceRepository get() = remote?.finance ?: localFinance
    val stock: StockRepository get() = remote?.stock ?: localStock
    val guide: GuideRepository get() = remote?.guide ?: localGuide

    fun init(context: Context) {
        sessionStore = SessionStore(context)
        alertStore = AlertStore(context)
        if (BuildConfig.API_URL.isEmpty()) initLocal(context) else initRemote(context, BuildConfig.API_URL)
    }

    private fun initLocal(context: Context) {
        session = InMemorySessionRepository(sessionStore)
        database = Room.databaseBuilder(context, StockHubDatabase::class.java, "stockhub.db").build()
        // Any screen may be the first one after Android restarts the app, and it reads current
        // values at once, so the small local database is loaded before the first screen.
        runBlocking {
            database.seedSampleData()
            finance.refresh()
            stock.refresh()
            guide.refresh()
        }
    }

    private fun initRemote(context: Context, url: String) {
        val tokens = TokenStore(context.applicationContext.sessionDataStore, KeystoreCipher())
        val api = ApiClient.create(tokens, url)
        val types = BusinessTypeCodes(context.resources.getStringArray(R.array.business_types).toList())
        fun open() = RemoteData(api, session.profile).also { remote = it }
        session = ApiSessionRepository(
            api, sessionStore, tokens, types, scope,
            onAccountOpened = { open().let { scope.launch { it.refresh() } } },
        )
        val restored = open()
        // The network must not hold up the first screen; the screens show their loading state.
        scope.launch { if (session.isSignedIn()) restored.refresh() }
    }
}

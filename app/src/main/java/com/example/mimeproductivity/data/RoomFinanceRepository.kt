package com.example.mimeproductivity.data

import com.example.mimeproductivity.core.state.DailyLimitException
import com.example.mimeproductivity.data.db.FinanceDao
import com.example.mimeproductivity.data.db.toEntity
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import com.example.mimeproductivity.model.UserProfile
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// TODO: sync with POST /transactions once the API is ready.
class RoomFinanceRepository private constructor(
    private val dao: FinanceDao,
    private val profile: StateFlow<UserProfile>,
    private val cache: MutableStateFlow<List<Transaction>>,
    private val table: CachedTable,
) : FinanceRepository, Loadable by table {
    constructor(dao: FinanceDao, profile: StateFlow<UserProfile>) :
        this(dao, profile, MutableStateFlow(emptyList()))

    private constructor(
        dao: FinanceDao,
        profile: StateFlow<UserProfile>,
        cache: MutableStateFlow<List<Transaction>>,
    ) : this(dao, profile, cache, CachedTable {
        cache.value = dao.transactions().map { it.toModel() }.sortedByDescending { it.dateTime }
    })

    override val transactions: StateFlow<List<Transaction>> = cache.asStateFlow()

    override fun ensureWithinDailyLimit() {
        val user = profile.value
        if (user.isPremium) return
        val usage = DailyUsage.of(cache.value, user.dailyLimit, LocalDate.now())
        if (usage.reached) throw DailyLimitException()
    }

    override suspend fun add(
        title: String,
        dateTime: LocalDateTime,
        amount: Long,
        method: String,
        income: Boolean,
        category: String,
        note: String,
    ) {
        ensureWithinDailyLimit()
        val type = if (income) TransactionType.SALE else TransactionType.PURCHASE
        val item = Transaction(
            "t${System.currentTimeMillis()}", title, dateTime, amount, method, type, category, note,
            createdOn = LocalDate.now(),
        )
        table.write { dao.save(listOf(item.toEntity())) }
    }
}

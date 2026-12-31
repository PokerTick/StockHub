package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.core.state.DailyLimitException
import com.example.mimeproductivity.data.CachedTable
import com.example.mimeproductivity.data.FinanceRepository
import com.example.mimeproductivity.data.Loadable
import com.example.mimeproductivity.data.remote.dto.TransactionRequest
import com.example.mimeproductivity.data.remote.dto.TransactionDto
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.UserProfile
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PAGE_SIZE = 100
private const val HISTORY_MONTHS = 12L

private suspend fun StockHubApi.allTransactions(): List<TransactionDto> {
    val start = LocalDate.now(BUSINESS_ZONE).minusMonths(HISTORY_MONTHS).toString()
    val all = mutableListOf<TransactionDto>()
    var page = 1
    do {
        val list = apiCall { transactions(start, page, PAGE_SIZE) }.getOrThrow()
        all += list.items.orEmpty()
    } while (page++ < (list.pagination?.totalPages ?: 1))
    return all
}

class ApiFinanceRepository private constructor(
    private val api: StockHubApi,
    private val profile: StateFlow<UserProfile>,
    private val cache: MutableStateFlow<List<Transaction>>,
    private val table: CachedTable,
) : FinanceRepository, Loadable by table {
    constructor(api: StockHubApi, profile: StateFlow<UserProfile>) :
        this(api, profile, MutableStateFlow(emptyList()))

    private constructor(
        api: StockHubApi,
        profile: StateFlow<UserProfile>,
        cache: MutableStateFlow<List<Transaction>>,
    ) : this(api, profile, cache, CachedTable {
        val all = if (profile.value.role == Role.OWNER) api.allTransactions() else emptyList()
        cache.value = all.map { it.toModel() }.distinctBy { it.id }.sortedByDescending { it.dateTime }
    })

    override val transactions: StateFlow<List<Transaction>> = cache.asStateFlow()

    // Only an early warning; the server rejects with 402.
    override fun ensureWithinDailyLimit() {
        val user = profile.value
        if (user.isPremium) return
        if (DailyUsage.of(cache.value, user.dailyLimit, LocalDate.now()).reached) throw DailyLimitException()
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
        val request = TransactionRequest(
            type = if (income) "INCOME" else "EXPENSE",
            category = category,
            amount = amount,
            date = dateTime.atZone(BUSINESS_ZONE).toOffsetDateTime().toString(),
            note = listOf(title, note).filter { it.isNotBlank() }.joinToString("\n"),
        )
        table.write { apiAction { api.createTransaction(request) }.getOrThrow() }
    }
}

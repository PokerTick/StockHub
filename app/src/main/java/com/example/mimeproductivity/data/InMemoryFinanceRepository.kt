package com.example.mimeproductivity.data

import com.example.mimeproductivity.core.state.DailyLimitException
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.TopProduct
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// TODO: replace with Room + POST /transactions; data is lost when the process ends.
class InMemoryFinanceRepository(private val session: SessionRepository) : FinanceRepository, Loadable by InMemoryLoadable() {
    private val _transactions = MutableStateFlow(DummyFinanceData.transactions())
    override val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    override val topProducts: StateFlow<List<TopProduct>> = MutableStateFlow(DummyHomeData.topProducts).asStateFlow()

    override fun ensureWithinDailyLimit() {
        val profile = session.profile.value
        if (profile.isPremium) return
        val usage = DailyUsage.of(_transactions.value, profile.dailyLimit, LocalDate.now())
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
        val item = Transaction("t${System.currentTimeMillis()}", title, dateTime, amount, method, type, category, note, createdOn = LocalDate.now())
        _transactions.update { all -> (all + item).sortedByDescending { it.dateTime } }
    }
}

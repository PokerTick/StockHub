package com.example.mimeproductivity.ui.finance

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityTransactionsBinding
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import kotlinx.coroutines.launch

class TransactionsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTransactionsBinding
    private val viewModel: TransactionsViewModel by viewModels()
    private val adapter = TransactionAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityTransactionsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.transactions_title)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.listTransactions.adapter = adapter
        binding.chipsType.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.select(
                when (checkedIds.firstOrNull()) {
                    R.id.chip_income -> TransactionFilter.INCOME
                    R.id.chip_expense -> TransactionFilter.EXPENSE
                    else -> TransactionFilter.ALL
                }
            )
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.loadState.collect {
                        binding.load.show(it, binding.content, viewModel::retry)
                    }
                }
                viewModel.transactions.collect {
                    adapter.submitList(it)
                    binding.textEmpty.isVisible = it.isEmpty()
                }
            }
        }
    }
}

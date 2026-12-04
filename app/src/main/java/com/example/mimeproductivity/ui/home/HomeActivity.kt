package com.example.mimeproductivity.ui.home

import android.os.Bundle
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityHomeBinding
import com.example.mimeproductivity.databinding.ViewProductRowBinding
import com.example.mimeproductivity.model.TopProduct
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        binding.nav.bottomNav.selectedItemId = R.id.nav_home
        // Other tabs have no screen yet, so keep Beranda selected.
        binding.nav.bottomNav.setOnItemSelectedListener { it.itemId == R.id.nav_home }

        val (first, second) = viewModel.topProducts
        binding.products.productFirst.show(first)
        binding.products.productSecond.show(second)

        binding.status.switchOpen.setOnCheckedChangeListener { button, isOpen ->
            button.setText(if (isOpen) R.string.home_open else R.string.home_closed)
        }
        binding.buttonToggleBalance.setOnClickListener { viewModel.toggleBalance() }
        observeBalance()
        // TODO: remaining buttons and navigation to other screens.
    }

    // BottomNavigationView already pads itself for the bottom system bar.
    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            insets
        }
    }

    private fun observeBalance() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.balanceVisible.collect(::showBalance)
            }
        }
    }

    private fun showBalance(visible: Boolean) {
        val balance = getString(
            if (visible) R.string.home_balance_amount else R.string.home_balance_hidden
        )
        binding.balance.textBalance.text = SpannableString(balance).apply {
            setSpan(RelativeSizeSpan(CURRENCY_SCALE), 0, balance.indexOf(' '), 0)
        }
        binding.buttonToggleBalance.setImageResource(
            if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off
        )
        binding.buttonToggleBalance.contentDescription = getString(
            if (visible) R.string.action_hide_balance else R.string.action_show_balance
        )
    }

    private fun ViewProductRowBinding.show(product: TopProduct) {
        textName.text = product.name
        textSold.text = product.sold
        textTotal.text = product.total
    }

    private companion object {
        const val CURRENCY_SCALE = 0.65f
    }
}

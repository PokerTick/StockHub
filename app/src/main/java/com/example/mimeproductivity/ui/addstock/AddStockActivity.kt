package com.example.mimeproductivity.ui.addstock

import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityAddStockBinding
import com.example.mimeproductivity.model.Margin
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.google.android.material.textfield.TextInputLayout
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

class AddStockActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddStockBinding
    private val viewModel: AddStockViewModel by viewModels()
    private val numberFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAddStockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()

        binding.header.textSubtitle.setText(R.string.add_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.buttonMinus.setOnClickListener { viewModel.changeQuantity(-1) }
        binding.buttonPlus.setOnClickListener { viewModel.changeQuantity(1) }
        binding.inputCost.doAfterTextChanged { updatePrices() }
        binding.inputPrice.doAfterTextChanged { updatePrices() }
        binding.inputUnit.doAfterTextChanged { showMargin(viewModel.margin.value) }
        binding.inputName.doAfterTextChanged { binding.layoutName.isErrorEnabled = false }
        binding.buttonSave.setOnClickListener { save() }
        observeState()
        // TODO: photo picker and barcode scan (need permission discussion).
    }

    // The view system restores typed text after onCreate, so recalculate here.
    override fun onResume() {
        super.onResume()
        // Restoring the selected text also filters the list; rebuild it with every option.
        binding.inputCategory.setSimpleItems(R.array.add_categories)
        binding.inputUnit.setSimpleItems(R.array.add_units)
        updatePrices()
    }

    private fun updatePrices() {
        binding.layoutCost.isErrorEnabled = false
        binding.layoutPrice.isErrorEnabled = false
        viewModel.updatePrices(
            binding.inputCost.text.toString(), binding.inputPrice.text.toString()
        )
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.quantity.collect { binding.textQuantity.text = it.toString() }
                }
                launch { viewModel.margin.collect(::showMargin) }
            }
        }
    }

    private fun showMargin(margin: Margin) {
        val loss = margin.amount < 0
        val sign = if (loss) "-" else ""
        val amount = "${sign}Rp ${numberFormat.format(abs(margin.amount))}"
        val unit = binding.inputUnit.text.toString().lowercase()
        binding.textMargin.text =
            getString(R.string.add_margin_value, amount, unit, margin.percent)
        binding.textMarginLabel.setText(
            if (loss) R.string.add_loss_label else R.string.add_margin_label
        )
        val color = getColor(if (loss) R.color.error else R.color.secondary)
        binding.textMargin.setTextColor(color)
        binding.textMarginLabel.setTextColor(color)
        binding.iconMargin.imageTintList = ColorStateList.valueOf(color)
        val background = getColor(
            if (loss) R.color.error_container else R.color.margin_ok_background
        )
        binding.boxMargin.backgroundTintList = ColorStateList.valueOf(background)
        binding.iconMargin.backgroundTintList = ColorStateList.valueOf(
            getColor(if (loss) R.color.surface_container_lowest else R.color.secondary_container)
        )
    }

    private fun save() {
        val nameOk = require(binding.layoutName, R.string.add_error_name) {
            !binding.inputName.text.isNullOrBlank()
        }
        val costOk = require(binding.layoutCost, R.string.add_error_cost) {
            (binding.inputCost.text.toString().toLongOrNull() ?: 0) > 0
        }
        val priceOk = require(binding.layoutPrice, R.string.add_error_price) {
            (binding.inputPrice.text.toString().toLongOrNull() ?: 0) > 0
        }
        if (nameOk && costOk && priceOk) {
            // TODO: send to the API once the backend exists.
            Toast.makeText(this, R.string.add_saved_dummy, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun require(layout: TextInputLayout, message: Int, valid: () -> Boolean): Boolean {
        val ok = valid()
        layout.isErrorEnabled = !ok
        if (!ok) layout.error = getString(message)
        return ok
    }
}

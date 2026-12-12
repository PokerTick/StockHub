package com.example.mimeproductivity.ui.addstock

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.core.util.formatRupiah
import com.example.mimeproductivity.databinding.ActivityAddStockBinding
import com.example.mimeproductivity.model.Category
import com.example.mimeproductivity.model.Margin
import com.example.mimeproductivity.model.Product
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class AddStockActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddStockBinding
    private val viewModel: AddStockViewModel by viewModels()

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
        viewModel.editing?.let { showEditing(it, fill = savedInstanceState == null) }
        // TODO: photo picker and barcode scan (need permission discussion).
    }

    // Stock is changed through restock batches, so the quantity stepper is hidden here.
    private fun showEditing(product: Product, fill: Boolean) {
        binding.textFormTitle.setText(R.string.edit_title)
        binding.buttonSave.setText(R.string.edit_save)
        binding.boxQuantity.isVisible = false
        binding.spaceColumns.isVisible = false
        if (!fill) return
        binding.inputName.setText(product.name)
        val categories = resources.getStringArray(R.array.add_categories)
        binding.inputCategory.setText(categories[product.categories.first().ordinal], false)
        binding.inputUnit.setText(product.unit, false)
        binding.inputMinimum.setText(product.minStock.toString())
        binding.inputCost.setText(product.cost.toString())
        binding.inputPrice.setText(product.price.toString())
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
                launch {
                    viewModel.saving.state.collect { state ->
                        binding.buttonSave.isEnabled = state != SaveState.SAVING
                        when (state) {
                            SaveState.SAVED -> {
                                viewModel.saving.reset()
                                Toast.makeText(
                                    this@AddStockActivity,
                                    if (viewModel.editing == null) R.string.add_saved
                                    else R.string.edit_saved,
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                            SaveState.FAILED -> {
                                viewModel.saving.reset()
                                showSaveFailed()
                            }
                            else -> Unit
                        }
                    }
                }
                launch { viewModel.margin.collect(::showMargin) }
                launch { viewModel.isOwner.collect { binding.boxMargin.isVisible = it } }
            }
        }
    }

    private fun showMargin(margin: Margin) {
        val loss = margin.amount < 0
        val amount = formatRupiah(margin.amount)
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
            val categories = resources.getStringArray(R.array.add_categories)
            val categoryText = binding.inputCategory.text.toString()
            // The dropdown order matches Category, so its position picks the enum value.
            val category = Category.entries
                .getOrElse(categories.indexOf(categoryText).coerceAtLeast(0)) { Category.GROCERY }
            viewModel.save(
                name = binding.inputName.text.toString(),
                label = categoryText.ifBlank { categories.first() },
                category = category,
                unit = binding.inputUnit.text.toString().ifBlank { getString(R.string.unit_pcs) },
                minStock = binding.inputMinimum.text.toString().toIntOrNull(),
                cost = binding.inputCost.text.toString().toLong(),
                price = binding.inputPrice.text.toString().toLong(),
            )
        }
    }

    private fun require(layout: TextInputLayout, message: Int, valid: () -> Boolean): Boolean {
        val ok = valid()
        layout.isErrorEnabled = !ok
        if (!ok) layout.error = getString(message)
        return ok
    }

    companion object {
        const val EXTRA_PRODUCT_ID = "productId"

        fun editIntent(context: Context, productId: String) =
            Intent(context, AddStockActivity::class.java).putExtra(EXTRA_PRODUCT_ID, productId)
    }
}

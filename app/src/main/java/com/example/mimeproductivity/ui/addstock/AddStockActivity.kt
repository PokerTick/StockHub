package com.example.mimeproductivity.ui.addstock

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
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
import com.example.mimeproductivity.ui.common.TakePhoto
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.expiryPicker
import com.example.mimeproductivity.ui.common.keepPhoto
import com.example.mimeproductivity.ui.common.newPhotoUri
import com.example.mimeproductivity.ui.common.onDatePicked
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.scanBarcode
import com.example.mimeproductivity.ui.common.showScanFailed
import com.example.mimeproductivity.ui.common.showExpiry
import com.example.mimeproductivity.ui.common.showPhoto
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import java.time.LocalDate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class AddStockActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddStockBinding
    private val viewModel: AddStockViewModel by viewModels()

    // The system photo picker shares only the chosen picture, so no storage permission is needed.
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) lifecycleScope.launch {
            val kept = keepPhoto(it)
            if (kept != null) viewModel.selectPhoto(kept)
            else Toast.makeText(this@AddStockActivity, R.string.add_photo_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // The camera app takes the picture and writes it for us, so no camera permission is needed.
    private val takePhoto = registerForActivityResult(TakePhoto()) {
        viewModel.finishCapture(it)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityAddStockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()

        if (resources.configuration.screenWidthDp < MIN_TWO_COLUMN_WIDTH) stackFieldColumns()
        binding.header.textSubtitle.setText(R.string.add_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.buttonScan.setOnClickListener {
            val model = viewModel
            scanBarcode(model::onScanned) { binding.root.showScanFailed() }
        }
        binding.inputBarcode.doAfterTextChanged { binding.layoutBarcode.isErrorEnabled = false }
        // Only on first creation: afterwards the field restores itself.
        if (savedInstanceState == null) {
            binding.inputBarcode.setText(intent.getStringExtra(EXTRA_BARCODE))
        }
        binding.areaPhoto.setOnClickListener { choosePhotoSource() }
        binding.buttonMinus.setOnClickListener { viewModel.changeQuantity(-1) }
        binding.buttonPlus.setOnClickListener { viewModel.changeQuantity(1) }
        binding.inputCost.doAfterTextChanged { updatePrices() }
        binding.inputPrice.doAfterTextChanged { updatePrices() }
        binding.inputUnit.doAfterTextChanged { showMargin(viewModel.margin.value) }
        binding.inputName.doAfterTextChanged { binding.layoutName.isErrorEnabled = false }
        binding.buttonSave.setOnClickListener { save() }
        binding.inputExpiry.setOnClickListener { openDatePicker() }
        binding.layoutExpiry.setEndIconOnClickListener {
            if (viewModel.expiry.value == null) openDatePicker() else viewModel.selectExpiry(null)
        }
        // A picker left open survives rotation without its listener; attach it again.
        (supportFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<*>)
            ?.onDatePicked(viewModel::selectExpiry)
        observeState()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.photo.collect(::showPreview)
            }
        }
        viewModel.editing?.let { showEditing(it, fill = savedInstanceState == null) }
    }

    // Stock is changed through restock batches, so the quantity stepper is hidden here.
    private fun showEditing(product: Product, fill: Boolean) {
        binding.textFormTitle.setText(R.string.edit_title)
        binding.header.textSubtitle.setText(R.string.edit_title)
        binding.buttonSave.setText(R.string.edit_save)
        binding.boxQuantity.isVisible = false
        binding.boxBatch.isVisible = false
        binding.spaceColumns.isVisible = false
        if (!fill) return
        binding.inputName.setText(product.name)
        binding.inputBarcode.setText(product.barcode)
        val categories = resources.getStringArray(R.array.add_categories)
        binding.inputCategory.setText(categories[product.categories.first().ordinal], false)
        binding.inputUnit.setText(product.unit, false)
        binding.inputMinimum.setText(product.minStock.toString())
        binding.inputCost.setText(product.cost.toString())
        binding.inputPrice.setText(product.price.toString())
        binding.inputSupplier.setText(product.supplier, false)
    }

    // The view system restores typed text after onCreate, so recalculate here.
    override fun onResume() {
        super.onResume()
        // Restoring the selected text also filters the list; rebuild it with every option.
        binding.inputCategory.setSimpleItems(R.array.add_categories)
        binding.inputUnit.setSimpleItems(R.array.add_units)
        binding.inputSupplier.setSimpleItems(viewModel.suppliers.toTypedArray())
        updatePrices()
    }

    // A chosen photo takes the full width so it can be checked before saving.
    private fun showPreview(uri: String?) = with(binding.imagePreview) {
        if (!showPhoto(uri)) return@with
        updateLayoutParams {
            width = ViewGroup.LayoutParams.MATCH_PARENT
            height = resources.getDimensionPixelSize(R.dimen.photo_preview_height)
        }
        setBackgroundResource(R.drawable.bg_info)
    }

    private fun openDatePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_DATE) != null) return
        val picker = expiryPicker(viewModel.expiry.value?.let(LocalDate::ofEpochDay))
        picker.onDatePicked(viewModel::selectExpiry)
        picker.show(supportFragmentManager, TAG_DATE)
    }

    private fun choosePhotoSource() {
        val sources = arrayOf(getString(R.string.add_photo_camera), getString(R.string.add_photo_gallery))
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.add_photo_title)
            .setItems(sources) { _, which ->
                if (which == 0) openCamera()
                else pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            .show()
    }

    private fun openCamera() {
        val uri = newPhotoUri()
        viewModel.startCapture(uri.toString())
        try {
            takePhoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.add_photo_no_camera, Toast.LENGTH_SHORT).show()
        }
    }

    // Side by side, narrow screens clip the dropdown values and hide the stepper number.
    private fun stackFieldColumns() {
        listOf(binding.layoutCategory, binding.layoutMinimum).forEach { field ->
            val row = field.parent.parent as LinearLayout
            row.orientation = LinearLayout.VERTICAL
            row.children.filterIsInstance<ViewGroup>().forEach { column ->
                column.updateLayoutParams<LinearLayout.LayoutParams> {
                    width = LinearLayout.LayoutParams.MATCH_PARENT
                    weight = 0f
                }
            }
        }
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
                        binding.buttonSave.showSaving(state == SaveState.SAVING)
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
                                binding.root.showSaveFailed(message = viewModel.saving.errorMessage) { save() }
                            }
                            else -> Unit
                        }
                    }
                }
                launch { viewModel.margin.collect(::showMargin) }
                launch {
                    viewModel.scanned.filterNotNull().collect {
                        binding.inputBarcode.setText(it)
                        viewModel.onScanned(null)
                    }
                }
                launch {
                    viewModel.expiry.collect {
                        binding.layoutExpiry.showExpiry(
                            binding.inputExpiry, it?.let(LocalDate::ofEpochDay)
                        )
                    }
                }
                // Without incoming stock there is no batch to date or label.
                launch {
                    viewModel.quantity.collect {
                        binding.boxBatch.isVisible = viewModel.editing == null && it > 0
                    }
                }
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
        val barcode = binding.inputBarcode.text.toString()
        val owner = viewModel.barcodeOwner(barcode)
        binding.layoutBarcode.isErrorEnabled = owner != null
        if (owner != null) binding.layoutBarcode.error = getString(R.string.add_error_barcode, owner.name)
        if (nameOk && costOk && priceOk && owner == null) {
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
                supplier = binding.inputSupplier.text.toString(),
                code = binding.inputCode.text.toString(),
                barcode = barcode,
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
        const val EXTRA_BARCODE = "barcode"
        private const val TAG_DATE = "expiryPicker"
        private const val MIN_TWO_COLUMN_WIDTH = 320

        fun editIntent(context: Context, productId: String) =
            Intent(context, AddStockActivity::class.java).putExtra(EXTRA_PRODUCT_ID, productId)
    }
}

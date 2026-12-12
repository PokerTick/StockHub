package com.example.mimeproductivity.ui.stock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.BottomSheetProductDetailBinding
import com.example.mimeproductivity.databinding.ViewBatchRowBinding
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

class ProductDetailSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetProductDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel by lazy { ViewModelProvider(requireActivity())[StockViewModel::class.java] }
    private val productId by lazy { requireArguments().getString(ARG_PRODUCT_ID).orEmpty() }
    private var stockUnit = ""

    // Kept in the fragment's saved state so a chosen date survives rotation.
    private var expiry: LocalDate? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = BottomSheetProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        expiry = savedInstanceState?.getLong(STATE_EXPIRY, NO_DATE)
            ?.takeIf { it != NO_DATE }?.let(LocalDate::ofEpochDay)
        showExpiry()
        if (savedInstanceState == null) viewModel.restocking.reset()
        binding.inputExpiry.setOnClickListener { openDatePicker() }
        binding.layoutExpiry.setEndIconOnClickListener {
            if (expiry == null) openDatePicker() else setExpiry(null)
        }
        binding.inputQuantity.doAfterTextChanged { binding.layoutQuantity.isErrorEnabled = false }
        binding.buttonRestock.setOnClickListener { save() }
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<*>)
            ?.let(::listenToPicker)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.product(productId).collect { item ->
                        if (item == null) return@collect dismiss()
                        stockUnit = item.product.stockUnit
                        binding.textName.text = item.product.name
                        binding.textStock.text = getString(
                            R.string.detail_stock,
                            getString(R.string.stock_quantity, item.product.stock, stockUnit),
                        )
                    }
                }
                launch { viewModel.batchesOf(productId).collect(::showBatches) }
                launch { viewModel.restocking.state.collect(::showRestockState) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_EXPIRY, expiry?.toEpochDay() ?: NO_DATE)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showBatches(batches: List<ProductBatch>) {
        binding.listBatches.removeAllViews()
        binding.textNoBatch.isVisible = batches.isEmpty()
        batches.forEach { batch ->
            ViewBatchRowBinding.inflate(layoutInflater, binding.listBatches, true).apply {
                textCode.text = batch.code
                textQuantity.text = getString(R.string.stock_quantity, batch.quantity, stockUnit)
                textExpiryDate.text = batch.expiry?.let {
                    getString(R.string.detail_expiry_on, formatExpiryDate(it))
                } ?: getString(R.string.detail_no_expiry)
                textTag.showExpiryTag(batch)
            }
        }
    }

    private fun openDatePicker() {
        if (childFragmentManager.findFragmentByTag(TAG_DATE) != null) return
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.detail_label_expiry)
            .setSelection(
                (expiry ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            .setCalendarConstraints(
                CalendarConstraints.Builder().setValidator(DateValidatorPointForward.now()).build()
            )
            .build()
        listenToPicker(picker)
        picker.show(childFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<*>) {
        picker.addOnPositiveButtonClickListener { selection ->
            (selection as? Long)?.let {
                setExpiry(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
            }
        }
    }

    private fun setExpiry(date: LocalDate?) {
        expiry = date
        showExpiry()
    }

    private fun showExpiry() {
        val date = expiry
        binding.inputExpiry.setText(date?.let(::formatExpiryDate).orEmpty())
        binding.layoutExpiry.setEndIconDrawable(
            if (date == null) R.drawable.ic_calendar else R.drawable.ic_remove
        )
        binding.layoutExpiry.endIconContentDescription = getString(
            if (date == null) R.string.detail_pick_expiry else R.string.detail_clear_expiry
        )
    }

    private fun save() {
        val quantity = binding.inputQuantity.text.toString().toIntOrNull() ?: 0
        if (quantity <= 0) {
            binding.layoutQuantity.error = getString(R.string.detail_error_quantity)
            return
        }
        val code = binding.inputCode.text.toString().trim().ifEmpty {
            "R-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        }
        viewModel.restock(productId, quantity, expiry, code)
    }

    private fun showRestockState(state: SaveState) {
        binding.buttonRestock.isEnabled = state != SaveState.SAVING
        when (state) {
            SaveState.SAVED -> {
                viewModel.restocking.reset()
                val quantity = binding.inputQuantity.text.toString().toIntOrNull() ?: 0
                val added = getString(R.string.stock_quantity, quantity, stockUnit)
                Toast.makeText(
                    requireContext(), getString(R.string.detail_restocked, added), Toast.LENGTH_SHORT
                ).show()
                dismiss()
            }
            SaveState.FAILED -> {
                viewModel.restocking.reset()
                requireContext().showSaveFailed()
            }
            else -> Unit
        }
    }

    companion object {
        const val TAG = "ProductDetailSheet"
        private const val ARG_PRODUCT_ID = "productId"
        private const val TAG_DATE = "expiryPicker"
        private const val STATE_EXPIRY = "expiry"
        private const val NO_DATE = Long.MIN_VALUE

        fun newInstance(productId: String) = ProductDetailSheet().apply {
            arguments = bundleOf(ARG_PRODUCT_ID to productId)
        }
    }
}

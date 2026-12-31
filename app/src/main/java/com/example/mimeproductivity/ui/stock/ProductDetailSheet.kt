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
import com.example.mimeproductivity.core.util.formatRupiah
import com.example.mimeproductivity.databinding.BottomSheetProductDetailBinding
import com.example.mimeproductivity.databinding.ViewBatchRowBinding
import com.example.mimeproductivity.model.ProductBatch
import com.example.mimeproductivity.model.StockForecast
import com.example.mimeproductivity.ui.common.expiryPicker
import com.example.mimeproductivity.ui.common.onDatePicked
import com.example.mimeproductivity.ui.common.showExpiry
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.example.mimeproductivity.ui.paywall.showDailyLimit
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.MaterialDatePicker
import java.time.LocalDate
import kotlinx.coroutines.launch

class ProductDetailSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetProductDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel by lazy { ViewModelProvider(requireActivity())[StockViewModel::class.java] }
    private val productId by lazy { requireArguments().getString(ARG_PRODUCT_ID).orEmpty() }
    private var stockUnit = ""
    private var productName = ""
    private var price = 0L
    private var stock = 0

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
        if (savedInstanceState == null) {
            viewModel.restocking.reset()
            viewModel.selling.reset()
        }
        binding.inputSaleQuantity.doAfterTextChanged {
            binding.layoutSaleQuantity.isErrorEnabled = false
            showSaleTotal()
        }
        binding.buttonSell.setOnClickListener { sell() }
        binding.inputExpiry.setOnClickListener { openDatePicker() }
        binding.layoutExpiry.setEndIconOnClickListener {
            if (expiry == null) openDatePicker() else setExpiry(null)
        }
        binding.inputQuantity.doAfterTextChanged { binding.layoutQuantity.isErrorEnabled = false }
        binding.buttonRestock.setOnClickListener { save() }
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<*>)
            ?.onDatePicked(::setExpiry)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.product(productId).collect { item ->
                        if (item == null) return@collect dismiss()
                        stockUnit = item.product.stockUnit
                        productName = item.product.name
                        price = item.product.price
                        stock = item.product.stock
                        binding.textName.text = productName
                        binding.groupSale.isVisible = stock > 0
                        binding.textSaleEmpty.isVisible = stock <= 0
                        showSaleTotal()
                        binding.textStock.text = getString(
                            R.string.detail_stock,
                            getString(R.string.stock_quantity, item.product.stock, stockUnit),
                        )
                    }
                }
                launch { viewModel.batchesOf(productId).collect(::showBatches) }
                launch { viewModel.forecast(productId).collect(::showForecast) }
                launch { viewModel.restocking.state.collect(::showRestockState) }
                launch { viewModel.selling.state.collect(::showSaleState) }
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

    // The view system restores the chosen method first; the list is set again so it stays complete.
    override fun onResume() {
        super.onResume()
        binding.inputSaleMethod.setSimpleItems(R.array.transaction_methods)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_EXPIRY, expiry?.toEpochDay() ?: NO_DATE)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showForecast(forecast: StockForecast) {
        binding.textForecast.text = when (forecast) {
            StockForecast.NotEnoughData -> getString(R.string.forecast_not_enough)
            StockForecast.NoRecentSales -> getString(R.string.forecast_no_sales)
            StockForecast.SoldOut -> getString(R.string.forecast_sold_out)
            is StockForecast.DaysLeft ->
                resources.getQuantityString(R.plurals.forecast_days, forecast.days, forecast.days)
        }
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

    private fun saleQuantity() = binding.inputSaleQuantity.text.toString().toIntOrNull() ?: 0

    private fun showSaleTotal() {
        binding.textSaleTotal.text =
            getString(R.string.detail_sale_total, formatRupiah(price * saleQuantity()))
    }

    private fun sell() {
        val quantity = saleQuantity()
        val error = when {
            quantity <= 0 -> getString(R.string.detail_error_sale_quantity)
            quantity > stock -> getString(
                R.string.detail_error_sale_stock,
                getString(R.string.stock_quantity, stock, stockUnit),
            )
            else -> null
        }
        if (error != null) {
            binding.layoutSaleQuantity.error = error
            return
        }
        viewModel.sell(
            productId,
            quantity,
            title = getString(R.string.detail_sale_title, productName),
            category = resources.getStringArray(R.array.transaction_income_categories).first(),
            method = binding.inputSaleMethod.text.toString(),
        )
    }

    private fun showSaleState(state: SaveState) {
        binding.buttonSell.showSaving(state == SaveState.SAVING)
        when (state) {
            SaveState.SAVED -> {
                viewModel.selling.reset()
                val total = formatRupiah(price * saleQuantity())
                Toast.makeText(
                    requireContext(), getString(R.string.detail_sold, total), Toast.LENGTH_SHORT
                ).show()
                dismiss()
            }
            SaveState.FAILED -> {
                viewModel.selling.reset()
                binding.root.showSaveFailed(message = viewModel.selling.errorMessage) { sell() }
            }
            SaveState.LIMIT_REACHED -> {
                viewModel.selling.reset()
                requireActivity().showDailyLimit(binding.root)
            }
            else -> Unit
        }
    }

    private fun openDatePicker() {
        if (childFragmentManager.findFragmentByTag(TAG_DATE) != null) return
        val picker = expiryPicker(expiry)
        picker.onDatePicked(::setExpiry)
        picker.show(childFragmentManager, TAG_DATE)
    }

    private fun setExpiry(date: LocalDate?) {
        expiry = date
        showExpiry()
    }

    private fun showExpiry() = binding.layoutExpiry.showExpiry(binding.inputExpiry, expiry)

    private fun save() {
        val quantity = binding.inputQuantity.text.toString().toIntOrNull() ?: 0
        if (quantity <= 0) {
            binding.layoutQuantity.error = getString(R.string.detail_error_quantity)
            return
        }
        val code = binding.inputCode.text.toString()
        viewModel.restock(productId, quantity, expiry, code)
    }

    private fun showRestockState(state: SaveState) {
        binding.buttonRestock.showSaving(state == SaveState.SAVING)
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
                binding.root.showSaveFailed(message = viewModel.restocking.errorMessage) { save() }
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

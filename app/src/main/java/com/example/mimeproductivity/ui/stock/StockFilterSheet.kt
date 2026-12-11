package com.example.mimeproductivity.ui.stock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.BottomSheetStockFilterBinding
import com.example.mimeproductivity.model.StockStatus
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip

// Shares StockViewModel with StockActivity; changes apply only when the user taps "Terapkan".
class StockFilterSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetStockFilterBinding? = null
    private val binding get() = _binding!!
    private val viewModel by lazy { ViewModelProvider(requireActivity())[StockViewModel::class.java] }

    private val statusChips = mapOf(
        R.id.status_out to StockStatus.OUT,
        R.id.status_low to StockStatus.LOW,
        R.id.status_safe to StockStatus.SAFE,
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = BottomSheetStockFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.suppliers.forEachIndexed { index, name ->
            val chip = layoutInflater.inflate(
                R.layout.view_filter_chip, binding.groupSupplier, false
            ) as Chip
            // Stable ids let the ChipGroup restore the user's unapplied choice after rotation.
            chip.id = SUPPLIER_ID_BASE + index
            chip.text = name
            binding.groupSupplier.addView(chip)
        }
        // On first open, start from the applied filter; afterwards the views restore themselves.
        if (savedInstanceState == null) {
            val status = viewModel.status.value
            binding.groupStatus.check(
                statusChips.entries.find { it.value == status }?.key ?: R.id.status_all
            )
            val index = viewModel.suppliers.indexOf(viewModel.supplier.value)
            binding.groupSupplier.check(
                if (index >= 0) SUPPLIER_ID_BASE + index else R.id.supplier_all
            )
        }
        binding.buttonReset.setOnClickListener {
            binding.groupStatus.check(R.id.status_all)
            binding.groupSupplier.check(R.id.supplier_all)
        }
        binding.buttonApply.setOnClickListener {
            val supplierIndex = binding.groupSupplier.checkedChipId - SUPPLIER_ID_BASE
            viewModel.applyFilter(
                statusChips[binding.groupStatus.checkedChipId],
                viewModel.suppliers.getOrNull(supplierIndex),
            )
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "StockFilterSheet"
        private const val SUPPLIER_ID_BASE = 1000
    }
}

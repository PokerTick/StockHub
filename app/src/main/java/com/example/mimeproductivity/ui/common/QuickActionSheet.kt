package com.example.mimeproductivity.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.BottomSheetQuickActionBinding
import com.example.mimeproductivity.databinding.ViewQuickActionBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class QuickActionSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetQuickActionBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = BottomSheetQuickActionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.actionSale.show(
            R.drawable.ic_cashier, R.drawable.bg_tile_secondary, R.color.secondary,
            R.string.quick_action_sale, R.string.quick_action_sale_subtitle,
        ) {
            // TODO: open the transaction form once AddTransactionActivity exists.
            Toast.makeText(requireContext(), R.string.quick_action_sale_soon, Toast.LENGTH_SHORT)
                .show()
        }
        binding.actionProduct.show(
            R.drawable.ic_stock, R.drawable.bg_tile_primary, R.color.primary,
            R.string.quick_action_product, R.string.quick_action_product_subtitle,
        ) {
            requireActivity().openAddStock()
            dismiss()
        }
    }

    // On short screens (landscape) the default peek height hides the options; open fully instead.
    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    // A fragment can outlive its view; drop the binding so the old views are not leaked.
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun ViewQuickActionBinding.show(
        @DrawableRes icon: Int,
        @DrawableRes background: Int,
        color: Int,
        @StringRes title: Int,
        @StringRes subtitle: Int,
        onClick: () -> Unit,
    ) {
        this.icon.setImageResource(icon)
        this.icon.setBackgroundResource(background)
        this.icon.setColorFilter(requireContext().getColor(color))
        textTitle.setText(title)
        textSubtitle.setText(subtitle)
        root.setOnClickListener { onClick() }
    }

    companion object {
        const val TAG = "QuickActionSheet"
    }
}

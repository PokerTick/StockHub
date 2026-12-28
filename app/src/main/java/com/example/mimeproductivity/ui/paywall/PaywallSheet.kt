package com.example.mimeproductivity.ui.paywall

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.BottomSheetPaywallBinding
import com.example.mimeproductivity.databinding.ViewPlanRowBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar

class PaywallSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetPaywallBinding? = null
    private val binding get() = _binding!!

    private data class PlanRow(
        @StringRes val feature: Int,
        @StringRes val free: Int,
        @StringRes val premium: Int,
    )

    private val rows = listOf(
        PlanRow(R.string.paywall_row_transactions, R.string.paywall_free_transactions, R.string.paywall_unlimited),
        PlanRow(R.string.paywall_row_history, R.string.paywall_free_history, R.string.paywall_full_history),
        PlanRow(R.string.paywall_row_forecast, R.string.paywall_free_forecast, R.string.paywall_fast_forecast),
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = BottomSheetPaywallBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val limitReached = arguments?.getBoolean(ARG_LIMIT_REACHED) == true
        binding.textReason.text = if (limitReached) {
            getString(R.string.paywall_reason_limit, arguments?.getInt(ARG_LIMIT))
        } else {
            getString(R.string.paywall_reason_default)
        }
        rows.forEach { row ->
            ViewPlanRowBinding.inflate(layoutInflater, binding.listPlans, true).apply {
                textFeature.setText(row.feature)
                textFree.setText(row.free)
                textPremium.setText(row.premium)
                root.contentDescription = getString(
                    R.string.paywall_row_description,
                    getString(row.feature), getString(row.free), getString(row.premium),
                )
            }
        }
        binding.buttonUpgrade.setOnClickListener {
            // TODO: call POST /billing/upgrade-sandbox, then open the Midtrans sandbox checkout link.
            Snackbar.make(binding.root, R.string.paywall_unavailable, Snackbar.LENGTH_LONG).show()
        }
        binding.buttonLater.setOnClickListener { dismiss() }
    }

    // On short screens (landscape) the default peek height hides the buttons; open fully instead.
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
        const val TAG = "PaywallSheet"
        private const val ARG_LIMIT_REACHED = "limitReached"
        private const val ARG_LIMIT = "limit"

        fun newInstance(limitReached: Boolean, limit: Int = 0) = PaywallSheet().apply {
            arguments = bundleOf(ARG_LIMIT_REACHED to limitReached, ARG_LIMIT to limit)
        }
    }
}

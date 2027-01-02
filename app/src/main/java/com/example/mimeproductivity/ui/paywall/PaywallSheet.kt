package com.example.mimeproductivity.ui.paywall

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.BottomSheetPaywallBinding
import com.example.mimeproductivity.databinding.ViewPlanRowBinding
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class PaywallSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetPaywallBinding? = null
    private val binding get() = _binding!!
    private val viewModel by lazy { ViewModelProvider(this)[PaywallViewModel::class.java] }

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
        binding.textSandbox.isVisible = viewModel.canUpgrade
        binding.buttonUpgrade.setOnClickListener {
            if (viewModel.canUpgrade) viewModel.upgrade()
            else Snackbar.make(binding.root, R.string.paywall_unavailable, Snackbar.LENGTH_LONG).show()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.upgrading.state.collect(::showUpgradeState)
            }
        }
        binding.buttonLater.setOnClickListener { dismiss() }
    }

    private fun showUpgradeState(state: SaveState) {
        binding.buttonUpgrade.showSaving(state == SaveState.SAVING)
        if (state == SaveState.SAVED) {
            viewModel.upgrading.reset()
            Toast.makeText(requireContext(), R.string.paywall_upgraded, Toast.LENGTH_LONG).show()
            dismiss()
        } else if (state == SaveState.FAILED) {
            viewModel.upgrading.reset()
            val message = viewModel.upgrading.errorMessage ?: getString(R.string.paywall_failed)
            binding.root.showSaveFailed(message = message) { viewModel.upgrade() }
        }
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

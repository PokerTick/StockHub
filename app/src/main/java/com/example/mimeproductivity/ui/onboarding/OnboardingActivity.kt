package com.example.mimeproductivity.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityOnboardingBinding
import com.example.mimeproductivity.model.BusinessType
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.home.HomeActivity
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OnboardingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOnboardingBinding
    private val viewModel: OnboardingViewModel by viewModels()

    private val typeChips = mapOf(
        R.id.type_food to BusinessType.FOOD,
        R.id.type_grocery to BusinessType.GROCERY,
        R.id.type_fashion to BusinessType.FASHION,
        R.id.type_service to BusinessType.SERVICE,
        R.id.type_other to BusinessType.OTHER,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.register_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }

        binding.groupStage.addOnButtonCheckedListener { group, _, _ ->
            viewModel.selectHasBusiness(
                when (group.checkedButtonId) {
                    R.id.stage_running -> true
                    R.id.stage_new -> false
                    else -> null
                }
            )
        }
        binding.groupType.setOnCheckedStateChangeListener { _, ids ->
            viewModel.selectType(ids.firstOrNull()?.let(typeChips::get))
        }
        binding.buttonFinish.setOnClickListener { openHome() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.hasBusiness, viewModel.businessType) { _, _ -> }
                    .collect { if (viewModel.isComplete) binding.textError.isVisible = false }
            }
        }
    }

    // Clear the sign-up screens so Back from Home leaves the app instead of reopening the forms.
    private fun openHome() {
        if (!viewModel.isComplete) {
            binding.textError.isVisible = true
            return
        }
        // TODO: send PATCH /profile/onboarding and store the answers in DataStore.
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}

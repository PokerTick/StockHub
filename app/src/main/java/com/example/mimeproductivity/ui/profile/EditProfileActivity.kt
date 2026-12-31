package com.example.mimeproductivity.ui.profile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.core.util.FieldError
import com.example.mimeproductivity.databinding.ActivityEditProfileBinding
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import kotlinx.coroutines.launch

class EditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private val viewModel: EditProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.edit_profile_title)
        binding.header.buttonBack.setOnClickListener { finish() }

        val profile = viewModel.current
        // Staff may change their own name, not the business (PRD Feature J).
        binding.groupBusiness.isVisible = profile.role == Role.OWNER
        if (savedInstanceState == null) {
            binding.inputName.setText(profile.ownerName)
            binding.inputBusiness.setText(profile.businessName)
            binding.inputType.setText(profile.businessType, false)
            val stages = resources.getStringArray(R.array.business_stages)
            profile.hasBusiness?.let { binding.inputStage.setText(stages[if (it) 0 else 1], false) }
        }
        binding.layoutName.clearErrorWhenTyping()
        binding.layoutBusiness.clearErrorWhenTyping()
        binding.buttonSave.setOnClickListener { save() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.saving.state.collect(::showSaveState)
            }
        }
    }

    // Restoring the selected text also filters the list; rebuild it with every option.
    override fun onResume() {
        super.onResume()
        binding.inputType.setSimpleItems(R.array.business_types)
        binding.inputStage.setSimpleItems(R.array.business_stages)
    }

    private fun save() {
        val nameOk = binding.layoutName.showFieldError(
            AuthValidator.name(binding.inputName.text.toString()), R.string.auth_error_name_required
        )
        val business = binding.inputBusiness.text.toString()
        val businessOk = binding.layoutBusiness.showFieldError(
            FieldError.REQUIRED.takeIf { business.isBlank() }, R.string.edit_profile_error_business
        )
        if (!nameOk || !businessOk) return
        viewModel.save(
            binding.inputName.text.toString(), business, binding.inputType.text.toString(),
            selectedStage(),
        )
    }

    // The stages are listed as running first, then new.
    private fun selectedStage(): Boolean? {
        val stages = resources.getStringArray(R.array.business_stages)
        return when (stages.indexOf(binding.inputStage.text.toString())) {
            0 -> true
            1 -> false
            else -> null
        }
    }

    private fun showSaveState(state: SaveState) {
        binding.buttonSave.showSaving(state == SaveState.SAVING)
        if (state == SaveState.SAVED) {
            viewModel.saving.reset()
            Toast.makeText(this, R.string.edit_saved, Toast.LENGTH_SHORT).show()
            finish()
        } else if (state == SaveState.FAILED) {
            viewModel.saving.reset()
            binding.root.showSaveFailed { save() }
        }
    }
}

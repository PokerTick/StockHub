package com.example.mimeproductivity.ui.staff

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
import com.example.mimeproductivity.databinding.ActivityStaffBinding
import com.example.mimeproductivity.databinding.ItemStaffBinding
import com.example.mimeproductivity.model.StaffMember
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class StaffActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStaffBinding
    private val viewModel: StaffViewModel by viewModels()
    private var lastRemoved: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityStaffBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.staff_title)
        binding.header.buttonBack.setOnClickListener { finish() }
        listOf(binding.layoutName, binding.layoutPhone, binding.layoutPassword)
            .forEach { it.clearErrorWhenTyping() }
        binding.buttonAdd.setOnClickListener { add() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.staff.collect(::showStaff) }
                launch { viewModel.removing.state.collect(::showRemoveState) }
                viewModel.saving.state.collect(::showSaveState)
            }
        }
    }

    private fun add() {
        val errors = viewModel.submit(
            binding.inputName.text.toString(),
            binding.inputPhone.text.toString(),
            binding.inputPassword.text.toString(),
        )
        binding.layoutName.showFieldError(errors.name, R.string.auth_error_name_required)
        binding.layoutPhone.showFieldError(errors.phone, R.string.auth_error_phone_required)
        binding.layoutPassword.showFieldError(errors.password, R.string.auth_error_password_required)
        if (errors.phone == null && errors.phoneTaken) {
            binding.layoutPhone.error = getString(R.string.staff_error_phone_taken)
        }
    }

    private fun showStaff(staff: List<StaffMember>) {
        binding.textEmpty.isVisible = staff.isEmpty()
        binding.listStaff.removeAllViews()
        staff.forEach { member ->
            ItemStaffBinding.inflate(layoutInflater, binding.listStaff, true).apply {
                textName.text = member.name
                textPhone.text = getString(R.string.staff_phone, member.phone)
                buttonRemove.contentDescription = getString(R.string.staff_remove_description, member.name)
                buttonRemove.setOnClickListener { confirmRemoval(member) }
            }
        }
    }

    private fun confirmRemoval(member: StaffMember) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.staff_remove_title, member.name))
            .setMessage(R.string.staff_remove_message)
            .setNegativeButton(R.string.staff_remove_cancel, null)
            .setPositiveButton(R.string.staff_remove_confirm) { _, _ ->
                lastRemoved = member.phone
                viewModel.remove(member.phone)
            }
            .show()
    }

    private fun showRemoveState(state: SaveState) {
        if (state == SaveState.SAVED) {
            viewModel.removing.reset()
            Toast.makeText(this, R.string.staff_removed, Toast.LENGTH_SHORT).show()
        } else if (state == SaveState.FAILED) {
            viewModel.removing.reset()
            binding.root.showSaveFailed { lastRemoved?.let(viewModel::remove) }
        }
    }

    private fun showSaveState(state: SaveState) {
        binding.buttonAdd.showSaving(state == SaveState.SAVING)
        if (state == SaveState.SAVED) {
            viewModel.saving.reset()
            listOf(binding.inputName, binding.inputPhone, binding.inputPassword).forEach { it.text = null }
            Toast.makeText(this, R.string.staff_added, Toast.LENGTH_SHORT).show()
        } else if (state == SaveState.FAILED) {
            viewModel.saving.reset()
            binding.root.showSaveFailed(message = viewModel.saving.errorMessage) { add() }
        }
    }
}

package com.example.mimeproductivity.ui.addtransaction

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.ActivityAddTransactionBinding
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.example.mimeproductivity.ui.paywall.showDailyLimit
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch

class AddTransactionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddTransactionBinding
    private val viewModel: AddTransactionViewModel by viewModels()

    // The picker works in UTC; formatting in UTC keeps the chosen day from shifting.
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        .apply { timeZone = TimeZone.getTimeZone("UTC") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityAddTransactionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()

        binding.header.textSubtitle.setText(R.string.transaction_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.groupType.check(
            if (viewModel.isIncome.value) R.id.type_income else R.id.type_expense
        )
        binding.groupType.addOnButtonCheckedListener { _, id, checked ->
            if (checked) changeType(id == R.id.type_income)
        }
        binding.inputDate.setOnClickListener { openDatePicker() }
        binding.inputAmount.doAfterTextChanged { binding.layoutAmount.isErrorEnabled = false }
        binding.inputTitle.doAfterTextChanged { binding.layoutTitle.isErrorEnabled = false }
        binding.buttonSave.setOnClickListener { save() }
        // A picker left open survives rotation without its listener; attach it again.
        (supportFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<*>)
            ?.let(::listenToPicker)
        observeState()
    }

    // The view system restores typed text after onCreate; rebuild the lists with every option.
    override fun onResume() {
        super.onResume()
        showCategories(viewModel.isIncome.value, keepSelection = true)
        binding.inputMethod.setSimpleItems(R.array.transaction_methods)
    }

    private fun changeType(income: Boolean) {
        if (income == viewModel.isIncome.value) return
        viewModel.selectType(income)
        showCategories(income, keepSelection = false)
    }

    private fun showCategories(income: Boolean, keepSelection: Boolean) {
        val items = resources.getStringArray(
            if (income) R.array.transaction_income_categories
            else R.array.transaction_expense_categories
        )
        val current = binding.inputCategory.text.toString()
        binding.inputCategory.setSimpleItems(items)
        if (!keepSelection || current !in items) binding.inputCategory.setText(items.first(), false)
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.saving.state.collect { state ->
                        binding.buttonSave.showSaving(state == SaveState.SAVING)
                        when (state) {
                            SaveState.SAVED -> {
                                viewModel.saving.reset()
                                Toast.makeText(
                                    this@AddTransactionActivity, R.string.transaction_saved, Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }
                            SaveState.FAILED -> {
                                viewModel.saving.reset()
                                binding.root.showSaveFailed(message = viewModel.saving.errorMessage) { save() }
                            }
                            SaveState.LIMIT_REACHED -> {
                                viewModel.saving.reset()
                                showDailyLimit(binding.root)
                            }
                            else -> Unit
                        }
                    }
                }
                launch {
                    viewModel.date.collect {
                        binding.inputDate.setText(dateFormat.format(Date(it)))
                    }
                }
                launch {
                    viewModel.isIncome.collect { income ->
                        binding.buttonSave.setText(
                            if (income) R.string.transaction_save_income
                            else R.string.transaction_save_expense
                        )
                    }
                }
            }
        }
    }

    private fun openDatePicker() {
        if (supportFragmentManager.findFragmentByTag(TAG_DATE) != null) return
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.transaction_label_date)
            .setSelection(viewModel.date.value)
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointBackward.now())
                    .build()
            )
            .build()
        listenToPicker(picker)
        picker.show(supportFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<*>) {
        picker.addOnPositiveButtonClickListener { selection ->
            (selection as? Long)?.let(viewModel::selectDate)
        }
    }

    private fun save() {
        val amountOk = require(binding.layoutAmount, R.string.transaction_error_amount) {
            (binding.inputAmount.text.toString().toLongOrNull() ?: 0) > 0
        }
        val titleOk = require(binding.layoutTitle, R.string.transaction_error_title) {
            !binding.inputTitle.text.isNullOrBlank()
        }
        if (amountOk && titleOk) {
            viewModel.save(
                title = binding.inputTitle.text.toString(),
                amount = binding.inputAmount.text.toString().toLong(),
                method = binding.inputMethod.text.toString(),
                category = binding.inputCategory.text.toString(),
                note = binding.inputNote.text.toString(),
            )
        }
    }

    private fun require(layout: TextInputLayout, message: Int, valid: () -> Boolean): Boolean {
        val ok = valid()
        layout.isErrorEnabled = !ok
        if (!ok) layout.error = getString(message)
        return ok
    }

    private companion object {
        const val TAG_DATE = "datePicker"
    }
}

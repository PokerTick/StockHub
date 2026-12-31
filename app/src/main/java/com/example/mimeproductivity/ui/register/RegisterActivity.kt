package com.example.mimeproductivity.ui.register

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.StyleSpan
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.ActivityRegisterBinding
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.common.showLegalDialog
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.common.showSaving
import com.example.mimeproductivity.ui.onboarding.OnboardingActivity
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: RegisterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()

        binding.header.textSubtitle.setText(R.string.register_subtitle)
        binding.divider.textDivider.setText(R.string.register_divider)
        styleDivider()
        highlightTermsLinks()
        // Decorative icons: a null listener keeps TalkBack from stopping on it.
        binding.layoutName.setStartIconOnClickListener(null)
        binding.layoutPassword.setStartIconOnClickListener(null)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.buttonLogin.setOnClickListener { finish() }
        binding.checkTerms.setOnCheckedChangeListener { _, _ -> binding.textTermsError.isVisible = false }
        listOf(binding.layoutName, binding.layoutPhone, binding.layoutPassword)
            .forEach { it.clearErrorWhenTyping() }
        binding.buttonRegister.setOnClickListener { register() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.registering.state.collect { state ->
                    binding.buttonRegister.showSaving(state == SaveState.SAVING)
                    if (state == SaveState.SAVED) {
                        viewModel.registering.reset()
                        startActivity(Intent(this@RegisterActivity, OnboardingActivity::class.java))
                    } else if (state == SaveState.FAILED) {
                        viewModel.registering.reset()
                        binding.root.showSaveFailed(message = viewModel.registering.errorMessage) { register() }
                    }
                }
            }
        }
        binding.buttonGoogle.markUnavailable()
        // TODO: Google sign-in, country picker, official terms and privacy text.
    }

    private fun register() {
        val errors = viewModel.submit(
            binding.inputName.text.toString(),
            binding.inputPhone.text.toString(),
            binding.inputPassword.text.toString(),
            binding.checkTerms.isChecked,
        )
        binding.layoutName.showFieldError(errors.name, R.string.auth_error_name_required)
        binding.layoutPhone.showFieldError(errors.phone, R.string.auth_error_phone_required)
        binding.layoutPassword.showFieldError(errors.password, R.string.auth_error_password_required)
        binding.textTermsError.isVisible = errors.missingConsent
    }

    private fun styleDivider() = with(binding.divider) {
        textDivider.setTextAppearance(R.style.TextAppearance_StockHub_FieldLabel)
        textDivider.setTextColor(getColor(R.color.hint))
        lineStart.setBackgroundColor(getColor(R.color.outline_variant))
        lineEnd.setBackgroundColor(getColor(R.color.outline_variant))
    }

    private fun highlightTermsLinks() {
        val full = getString(R.string.terms_full)
        val text = SpannableString(full)
        listOf(
            Triple(R.string.terms_link, R.string.terms_link, R.string.terms_text),
            Triple(R.string.privacy_link, R.string.privacy_link, R.string.profile_privacy_text),
        ).forEach { (link, title, body) ->
            val label = getString(link)
            val start = full.indexOf(label)
            if (start >= 0) {
                listOf(
                    StyleSpan(Typeface.BOLD),
                    legalLink { showLegalDialog(title, body) },
                ).forEach {
                    text.setSpan(it, start, start + label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        binding.checkTerms.text = text
        binding.checkTerms.movementMethod = LinkMovementMethod.getInstance()
    }

    private fun legalLink(open: () -> Unit) = object : ClickableSpan() {
        override fun onClick(widget: View) {
            // Without this the same tap would also tick the checkbox.
            widget.cancelPendingInputEvents()
            open()
        }

        override fun updateDrawState(paint: TextPaint) {
            paint.color = getColor(R.color.primary)
        }
    }
}

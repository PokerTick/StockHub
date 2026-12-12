package com.example.mimeproductivity.ui.register

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.databinding.ActivityRegisterBinding
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.common.showLegalDialog
import com.example.mimeproductivity.ui.onboarding.OnboardingActivity

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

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
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.buttonLogin.setOnClickListener { finish() }
        binding.checkTerms.setOnCheckedChangeListener { _, _ -> binding.textTermsError.isVisible = false }
        listOf(binding.layoutName, binding.layoutPhone, binding.layoutPassword)
            .forEach { it.clearErrorWhenTyping() }
        binding.buttonRegister.setOnClickListener { register() }
        binding.buttonReadTerms.setOnClickListener {
            showLegalDialog(R.string.terms_link, R.string.terms_text)
        }
        binding.buttonReadPrivacy.setOnClickListener {
            showLegalDialog(R.string.privacy_link, R.string.profile_privacy_text)
        }
        binding.buttonGoogle.markUnavailable()
        // TODO: registration, Google sign-in, country picker, official terms and privacy text.
    }

    private fun register() {
        // Run every check so all wrong fields are marked at once, not one per tap.
        val nameOk = binding.layoutName.showFieldError(
            AuthValidator.name(binding.inputName.text.toString()), R.string.auth_error_name_required
        )
        val phoneOk = binding.layoutPhone.showFieldError(
            AuthValidator.phone(binding.inputPhone.text.toString()), R.string.auth_error_phone_required
        )
        val passwordOk = binding.layoutPassword.showFieldError(
            AuthValidator.newPassword(binding.inputPassword.text.toString()),
            R.string.auth_error_password_required,
        )
        // Consent is required before an account is created (UU PDP).
        val consentOk = binding.checkTerms.isChecked
        binding.textTermsError.isVisible = !consentOk
        if (!nameOk || !phoneOk || !passwordOk || !consentOk) return
        // TODO: send POST /auth/register before moving on.
        startActivity(Intent(this, OnboardingActivity::class.java))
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
        listOf(R.string.terms_link, R.string.privacy_link).forEach { id ->
            val link = getString(id)
            val start = full.indexOf(link)
            if (start >= 0) {
                text.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    start + link.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                text.setSpan(
                    ForegroundColorSpan(getColor(R.color.primary)),
                    start,
                    start + link.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        binding.checkTerms.text = text
    }
}

package com.example.mimeproductivity.ui.register

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityRegisterBinding
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.onboarding.OnboardingActivity

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
        binding.buttonRegister.setOnClickListener { register() }
        // TODO: field validation, registration, Google sign-in, country picker, terms and privacy pages.
    }

    // Consent is required before an account is created (UU PDP), so it is the one check done here.
    private fun register() {
        if (!binding.checkTerms.isChecked) {
            binding.textTermsError.isVisible = true
            return
        }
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

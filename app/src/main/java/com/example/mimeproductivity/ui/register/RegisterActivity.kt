package com.example.mimeproductivity.ui.register

import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityRegisterBinding
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard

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
        // TODO: validation, registration, Google sign-in, country picker, terms and privacy pages.
    }

    private fun styleDivider() = with(binding.divider) {
        textDivider.setTextAppearance(R.style.TextAppearance_MitraUMKM_FieldLabel)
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

package com.example.mimeproductivity.ui.login

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        showPhonePrefix()

        binding.header.textSubtitle.setText(R.string.login_subtitle)
        binding.divider.textDivider.setText(R.string.login_divider)
        binding.header.buttonBack.setOnClickListener { finish() }
        // TODO: login, forgot password, Google sign-in (needs backend) and navigation to registration.
    }

    private fun showPhonePrefix() {
        val dotColor = getColor(R.color.outline_variant)
        binding.layoutPhone.prefixText = buildSpannedString {
            append(getString(R.string.phone_prefix))
            color(dotColor) { append("  •  ") }
        }
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }
}

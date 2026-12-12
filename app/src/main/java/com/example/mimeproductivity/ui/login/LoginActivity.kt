package com.example.mimeproductivity.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.AuthValidator
import com.example.mimeproductivity.databinding.ActivityLoginBinding
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.home.HomeActivity
import com.example.mimeproductivity.ui.register.RegisterActivity

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        showPhonePrefix()

        binding.header.textSubtitle.setText(R.string.login_subtitle)
        binding.divider.textDivider.setText(R.string.login_divider)
        binding.header.buttonBack.setOnClickListener { finish() }
        binding.buttonRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.layoutPhone.clearErrorWhenTyping()
        binding.layoutPassword.clearErrorWhenTyping()
        binding.buttonLogin.setOnClickListener { login() }
        // TODO: login, forgot password, Google sign-in (needs backend).
        binding.buttonForgot.markUnavailable()
        binding.buttonGoogle.markUnavailable()
    }

    private fun login() {
        // Run both checks so every wrong field is marked at once, not one per tap.
        val phoneOk = binding.layoutPhone.showFieldError(
            AuthValidator.phone(binding.inputPhone.text.toString()), R.string.auth_error_phone_required
        )
        val passwordOk = binding.layoutPassword.showFieldError(
            AuthValidator.password(binding.inputPassword.text.toString()),
            R.string.auth_error_password_required,
        )
        if (!phoneOk || !passwordOk) return
        // TODO: send POST /auth/login with the normalized phone and show the server's error.
        startActivity(Intent(this, HomeActivity::class.java))
    }

    private fun showPhonePrefix() {
        val dotColor = getColor(R.color.outline_variant)
        binding.layoutPhone.prefixText = buildSpannedString {
            append(getString(R.string.phone_prefix))
            color(dotColor) { append("  •  ") }
        }
    }
}

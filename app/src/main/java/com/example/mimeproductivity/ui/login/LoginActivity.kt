package com.example.mimeproductivity.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.ActivityLoginBinding
import com.example.mimeproductivity.ui.common.clearErrorWhenTyping
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.markUnavailable
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.showFieldError
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.home.HomeActivity
import com.example.mimeproductivity.ui.register.RegisterActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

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
        // Decorative icon: a null listener keeps TalkBack from stopping on it.
        binding.layoutPhone.setEndIconOnClickListener(null)
        binding.layoutPhone.clearErrorWhenTyping()
        binding.layoutPassword.clearErrorWhenTyping()
        binding.buttonLogin.setOnClickListener { login() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.signingIn.state.collect { state ->
                    binding.buttonLogin.isEnabled = state != SaveState.SAVING
                    if (state == SaveState.SAVED) {
                        viewModel.signingIn.reset()
                        startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                    } else if (state == SaveState.FAILED) {
                        viewModel.signingIn.reset()
                        binding.root.showSaveFailed { login() }
                    }
                }
            }
        }
        // TODO: login, forgot password, Google sign-in (needs backend).
        binding.buttonForgot.markUnavailable()
        binding.buttonGoogle.markUnavailable()
    }

    private fun login() {
        val errors = viewModel.submit(
            binding.inputPhone.text.toString(), binding.inputPassword.text.toString()
        )
        binding.layoutPhone.showFieldError(errors.phone, R.string.auth_error_phone_required)
        binding.layoutPassword.showFieldError(errors.password, R.string.auth_error_password_required)
    }

    private fun showPhonePrefix() {
        val dotColor = getColor(R.color.outline_variant)
        binding.layoutPhone.prefixText = buildSpannedString {
            append(getString(R.string.phone_prefix))
            color(dotColor) { append("  •  ") }
        }
    }
}

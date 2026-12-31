package com.example.mimeproductivity.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isInvisible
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
import com.example.mimeproductivity.ui.common.showSaving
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
                    binding.buttonLogin.showSaving(state == SaveState.SAVING)
                    if (state == SaveState.SAVED) {
                        viewModel.signingIn.reset()
                        openHome()
                    } else if (state == SaveState.FAILED) {
                        viewModel.signingIn.reset()
                        binding.root.showSaveFailed(message = viewModel.signingIn.errorMessage) { login() }
                    }
                }
            }
        }
        // TODO: forgot password and Google sign-in.
        binding.buttonForgot.markUnavailable()
        binding.buttonGoogle.markUnavailable()
        if (isTaskRoot) skipWhenSignedIn()
    }

    // Hidden while the saved session is read, so a signed-in owner does not see the form flash.
    private fun skipWhenSignedIn() {
        binding.root.isInvisible = true
        lifecycleScope.launch {
            if (viewModel.isSignedIn()) openHome() else binding.root.isInvisible = false
        }
    }

    // Login leaves the task, so Back from Home closes the app instead of asking to sign in again.
    private fun openHome() {
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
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

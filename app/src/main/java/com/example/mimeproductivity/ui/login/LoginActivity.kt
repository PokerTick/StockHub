package com.example.mimeproductivity.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityLoginBinding
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.home.HomeActivity
import com.example.mimeproductivity.ui.register.RegisterActivity

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
        // TODO: validate credentials before opening Home.
        binding.buttonLogin.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
        }
        // TODO: login, forgot password, Google sign-in (needs backend).
    }

    private fun showPhonePrefix() {
        val dotColor = getColor(R.color.outline_variant)
        binding.layoutPhone.prefixText = buildSpannedString {
            append(getString(R.string.phone_prefix))
            color(dotColor) { append("  •  ") }
        }
    }
}

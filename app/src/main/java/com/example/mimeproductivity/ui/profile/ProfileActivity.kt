package com.example.mimeproductivity.ui.profile

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ActivityProfileBinding
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.login.LoginActivity
import com.example.mimeproductivity.ui.paywall.PaywallSheet
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.profile_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }

        val profile = viewModel.profile
        binding.textOwner.text = profile.ownerName
        binding.textBusiness.text = profile.businessName
        binding.textRole.setText(
            if (profile.role == Role.OWNER) R.string.profile_role_owner else R.string.profile_role_staff
        )
        binding.textBusinessType.text = profile.businessType
        binding.textPhone.text = profile.phone

        // TODO: hide this row for Premium businesses and for Staff, who cannot change the plan.
        binding.actionPremium.show(
            R.drawable.ic_sparkle, R.drawable.bg_tile_primary, R.color.primary,
            R.string.paywall_title, R.string.profile_premium_subtitle,
        ) { showPaywall() }
        binding.actionPrivacy.show(
            R.drawable.ic_lock, R.drawable.bg_tile_secondary, R.color.secondary,
            R.string.privacy_link, R.string.profile_privacy_subtitle,
        ) { showPrivacy() }
        binding.buttonLogout.setOnClickListener { confirmLogout() }
    }

    private fun showPaywall() {
        if (supportFragmentManager.findFragmentByTag(PaywallSheet.TAG) == null) {
            PaywallSheet.newInstance(limitReached = false)
                .show(supportFragmentManager, PaywallSheet.TAG)
        }
    }

    private fun showPrivacy() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.privacy_link)
            .setMessage(R.string.profile_privacy_text)
            .setPositiveButton(R.string.profile_privacy_close, null)
            .show()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.profile_logout_title)
            .setMessage(R.string.profile_logout_message)
            .setNegativeButton(R.string.profile_logout_cancel, null)
            .setPositiveButton(R.string.profile_logout_confirm) { _, _ -> logout() }
            .show()
    }

    // Clearing the task removes Home and the tabs, so Back cannot return to a signed-out session.
    private fun logout() {
        // TODO: clear tokens in DataStore and cached Room data once they exist.
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}

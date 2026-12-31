package com.example.mimeproductivity.ui.profile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.state.SaveState
import com.example.mimeproductivity.databinding.ActivityProfileBinding
import com.example.mimeproductivity.model.DailyUsage
import com.example.mimeproductivity.model.Role
import com.example.mimeproductivity.model.UserProfile
import com.example.mimeproductivity.ui.common.enableLightEdgeToEdge
import com.example.mimeproductivity.ui.common.padForSystemBarsAndKeyboard
import com.example.mimeproductivity.ui.common.show
import com.example.mimeproductivity.ui.common.showLegalDialog
import com.example.mimeproductivity.ui.common.showSaveFailed
import com.example.mimeproductivity.ui.login.LoginActivity
import com.example.mimeproductivity.ui.notification.StockAlertWorker
import com.example.mimeproductivity.ui.paywall.PaywallSheet
import com.example.mimeproductivity.ui.staff.StaffActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val viewModel: ProfileViewModel by viewModels()

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) enableNotifications() else showNotificationsBlocked()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBarsAndKeyboard()
        binding.header.textSubtitle.setText(R.string.profile_subtitle)
        binding.header.buttonBack.setOnClickListener { finish() }

        binding.actionEdit.show(
            R.drawable.ic_person, R.drawable.bg_tile_primary, R.color.primary,
            R.string.edit_profile_title, R.string.edit_profile_subtitle,
        ) { startActivity(Intent(this, EditProfileActivity::class.java)) }
        binding.actionPremium.show(
            R.drawable.ic_sparkle, R.drawable.bg_tile_primary, R.color.primary,
            R.string.paywall_title, R.string.profile_premium_subtitle,
        ) { showPaywall() }
        binding.actionPrivacy.show(
            R.drawable.ic_lock, R.drawable.bg_tile_secondary, R.color.secondary,
            R.string.privacy_link, R.string.profile_privacy_subtitle,
        ) { showLegalDialog(R.string.privacy_link, R.string.profile_privacy_text) }
        binding.actionStaff.show(
            R.drawable.ic_person, R.drawable.bg_tile_secondary, R.color.secondary,
            R.string.staff_title, R.string.staff_subtitle,
        ) { startActivity(Intent(this, StaffActivity::class.java)) }
        binding.actionDelete.show(
            R.drawable.ic_warning, R.drawable.bg_tile_primary, R.color.primary,
            R.string.delete_account_title,
            if (viewModel.deletesAccount) R.string.delete_account_now_subtitle else R.string.delete_account_subtitle,
        ) { confirmDeletion() }
        binding.buttonLogout.setOnClickListener { confirmLogout() }
        // Listen to taps only: a listener on every check change would also fire when state is restored.
        binding.switchStaff.setOnClickListener { viewModel.previewAsStaff(binding.switchStaff.isChecked) }
        binding.switchDemoLimit.setOnClickListener {
            viewModel.limitForDemo(binding.switchDemoLimit.isChecked)
        }
        binding.switchNotification.setOnClickListener {
            when {
                !binding.switchNotification.isChecked -> {
                    viewModel.setNotifications(false)
                    StockAlertWorker.cancel(this)
                }
                canNotify() -> enableNotifications()
                else -> askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.usage.collect(::showUsage) }
                // Collected again on return from system settings, where the permission may change.
                launch {
                    viewModel.notifications.collect {
                        binding.switchNotification.isChecked = it && canNotify()
                    }
                }
                launch { viewModel.deleting.state.collect(::showDeletion) }
                viewModel.profile.collect(::showProfile)
            }
        }
    }

    private fun showProfile(profile: UserProfile) {
        val owner = profile.role == Role.OWNER
        binding.textOwner.text = profile.ownerName
        binding.textBusiness.text = profile.businessName
        binding.textRole.setText(if (owner) R.string.profile_role_owner else R.string.profile_role_staff)
        binding.textBusinessType.text = profile.businessType
        binding.textPhone.text = profile.phone
        binding.switchStaff.isChecked = !owner
        binding.switchDemoLimit.isChecked = profile.dailyLimit < DailyUsage.FREE_LIMIT
        // Only the owner can change the plan (PRD Feature J).
        binding.actionPremium.root.isVisible = owner && !profile.isPremium
        // The business data belongs to the owner, so staff cannot ask to erase it.
        binding.actionDelete.root.isVisible = owner
        binding.actionStaff.root.isVisible = owner
    }

    private fun showUsage(usage: DailyUsage?) {
        binding.groupUsage.isVisible = usage != null
        if (usage == null) return
        binding.textUsage.text = getString(R.string.profile_usage, usage.used, usage.limit)
        binding.progressUsage.max = usage.limit
        binding.progressUsage.progress = usage.used
        binding.progressUsage.contentDescription = binding.textUsage.text
    }

    private fun canNotify() =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun enableNotifications() {
        binding.switchNotification.isChecked = true
        viewModel.setNotifications(true)
        StockAlertWorker.schedule(this)
    }

    // Android stops showing the dialog after repeated refusals, so offer the settings screen.
    private fun showNotificationsBlocked() {
        binding.switchNotification.isChecked = false
        Snackbar.make(binding.root, R.string.profile_notification_blocked, Snackbar.LENGTH_LONG)
            .setAction(R.string.profile_notification_settings) {
                startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                )
            }
            .show()
    }

    private fun showPaywall() {
        if (supportFragmentManager.findFragmentByTag(PaywallSheet.TAG) == null) {
            PaywallSheet.newInstance(limitReached = false)
                .show(supportFragmentManager, PaywallSheet.TAG)
        }
    }

    private fun confirmDeletion() {
        val now = viewModel.deletesAccount
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_account_title)
            .setMessage(if (now) R.string.delete_account_now_message else R.string.delete_account_message)
            .setNegativeButton(R.string.profile_logout_cancel, null)
            .setPositiveButton(
                if (now) R.string.delete_account_now_confirm else R.string.delete_account_confirm
            ) { _, _ -> viewModel.requestDeletion() }
            .show()
    }

    private fun showDeletion(state: SaveState) {
        if (state == SaveState.SAVED) {
            viewModel.deleting.reset()
            val done = if (viewModel.deletesAccount) R.string.delete_account_now_done else R.string.delete_account_sent
            Toast.makeText(this, done, Toast.LENGTH_LONG).show()
            logout()
        } else if (state == SaveState.FAILED) {
            viewModel.deleting.reset()
            binding.root.showSaveFailed { viewModel.requestDeletion() }
        }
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
    private fun logout() = lifecycleScope.launch {
        viewModel.logout()
        StockAlertWorker.cancel(this@ProfileActivity)
        // TODO: also clear the local database on sign-out.
        startActivity(
            Intent(this@ProfileActivity, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}

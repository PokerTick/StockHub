package com.example.mimeproductivity.ui.common

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import com.example.mimeproductivity.R
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.data.alerts
import com.example.mimeproductivity.databinding.ViewMainHeaderBinding
import com.example.mimeproductivity.ui.notification.NotificationsActivity
import com.example.mimeproductivity.ui.profile.ProfileActivity

fun ComponentActivity.setUpHeader(header: ViewMainHeaderBinding) {
    header.buttonProfile.setOnClickListener {
        startActivity(Intent(this, ProfileActivity::class.java))
    }
    header.buttonNotification.setOnClickListener {
        startActivity(Intent(this, NotificationsActivity::class.java))
    }
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            Repositories.stock.alerts.collect { alerts ->
                header.buttonNotification.foreground = alerts.takeIf { it.isNotEmpty() }?.let {
                    AppCompatResources.getDrawable(
                        this@setUpHeader, R.drawable.fg_notification_dot
                    )
                }
                header.buttonNotification.contentDescription = if (alerts.isEmpty()) {
                    getString(R.string.action_notification)
                } else {
                    resources.getQuantityString(
                        R.plurals.action_notification_count, alerts.size, alerts.size
                    )
                }
            }
        }
    }
}

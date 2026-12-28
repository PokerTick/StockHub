package com.example.mimeproductivity.ui.paywall

import android.view.View
import androidx.fragment.app.FragmentActivity
import com.example.mimeproductivity.R
import com.example.mimeproductivity.data.Repositories
import com.example.mimeproductivity.model.Role
import com.google.android.material.snackbar.Snackbar

// Only the owner can change the plan (PRD Feature J), so staff are told to ask.
fun FragmentActivity.showDailyLimit(view: View) {
    val profile = Repositories.session.profile.value
    if (profile.role != Role.OWNER) {
        Snackbar.make(view, R.string.limit_reached_staff, Snackbar.LENGTH_LONG).show()
    } else if (supportFragmentManager.findFragmentByTag(PaywallSheet.TAG) == null) {
        PaywallSheet.newInstance(limitReached = true, profile.dailyLimit)
            .show(supportFragmentManager, PaywallSheet.TAG)
    }
}

package com.example.mimeproductivity.ui.common

import android.app.Activity
import android.content.Intent
import com.example.mimeproductivity.databinding.ViewMainHeaderBinding
import com.example.mimeproductivity.ui.profile.ProfileActivity

fun Activity.setUpHeader(header: ViewMainHeaderBinding) {
    header.buttonProfile.setOnClickListener {
        startActivity(Intent(this, ProfileActivity::class.java))
    }
    // TODO: notification screen.
}

package com.example.mimeproductivity.ui.common

import android.content.Context
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.mimeproductivity.R

fun Context.showLegalDialog(@StringRes title: Int, @StringRes message: Int) {
    MaterialAlertDialogBuilder(this)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton(R.string.profile_privacy_close, null)
        .show()
}

package com.example.mimeproductivity.ui.common

import android.view.View
import com.example.mimeproductivity.R
import com.google.android.material.snackbar.Snackbar

// The form is left as typed, so retrying sends the same input again.
fun View.showSaveFailed(anchor: View? = null, message: String? = null, retry: () -> Unit) {
    Snackbar.make(this, message ?: context.getString(R.string.save_failed), RETRY_DURATION)
        .setAnchorView(anchor)
        .setAction(R.string.action_retry) { retry() }
        .show()
}

// The stock durations are too short to reach for the action.
private const val RETRY_DURATION = 8000

package com.example.mimeproductivity.ui.common

import android.view.View
import android.widget.Toast
import com.example.mimeproductivity.R

// Controls that need the backend or a later feature still answer a tap, so they do not look broken.
fun View.markUnavailable() = setOnClickListener { showUnavailable() }

fun View.showUnavailable() {
    Toast.makeText(context, R.string.feature_unavailable, Toast.LENGTH_SHORT).show()
}

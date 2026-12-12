package com.example.mimeproductivity.ui.common

import android.content.Context
import android.widget.Toast
import com.example.mimeproductivity.R

fun Context.showSaveFailed() =
    Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()

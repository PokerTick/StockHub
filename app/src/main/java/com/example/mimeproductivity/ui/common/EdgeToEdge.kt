package com.example.mimeproductivity.ui.common

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge

// The app theme is always light, so bar icons must stay dark even when the phone uses dark mode.
fun ComponentActivity.enableLightEdgeToEdge() {
    val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
}

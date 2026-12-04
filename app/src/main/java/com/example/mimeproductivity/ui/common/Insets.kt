package com.example.mimeproductivity.ui.common

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

fun View.padForSystemBarsAndKeyboard() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        view.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

// BottomNavigationView pads itself for the system bar; it is hidden while typing.
fun View.padForMainScreen(bottomNav: View) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val typing = insets.isVisible(WindowInsetsCompat.Type.ime())
        val bottom = if (typing) insets.getInsets(WindowInsetsCompat.Type.ime()).bottom else 0
        bottomNav.isVisible = !typing
        view.updatePadding(bars.left, bars.top, bars.right, bottom)
        insets
    }
}

package com.example.mimeproductivity.ui.common

import android.app.Activity
import android.content.Intent
import com.example.mimeproductivity.R
import com.example.mimeproductivity.ui.home.HomeActivity
import com.example.mimeproductivity.ui.stock.StockActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

// Returns false for other tabs so each screen keeps its own tab highlighted.
fun Activity.setUpTabs(nav: BottomNavigationView, currentTab: Int) {
    nav.selectedItemId = currentTab
    nav.setOnItemSelectedListener { item ->
        if (item.itemId != currentTab) openTab(item.itemId)
        item.itemId == currentTab
    }
}

fun Activity.openTab(tab: Int) {
    val target = when (tab) {
        R.id.nav_home -> HomeActivity::class.java
        R.id.nav_stock -> StockActivity::class.java
        else -> return // TODO: guide and finance screens.
    }
    // Reuse Home underneath instead of stacking a new copy on each tab switch.
    startActivity(
        Intent(this, target).addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
    )
}

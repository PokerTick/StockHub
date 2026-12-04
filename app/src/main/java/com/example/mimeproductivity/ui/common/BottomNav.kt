package com.example.mimeproductivity.ui.common

import android.app.Activity
import android.content.Intent
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ViewBottomNavBinding
import com.example.mimeproductivity.ui.addstock.AddStockActivity
import com.example.mimeproductivity.ui.finance.FinanceActivity
import com.example.mimeproductivity.ui.guide.GuideActivity
import com.example.mimeproductivity.ui.home.HomeActivity
import com.example.mimeproductivity.ui.stock.StockActivity

// Returns false for other tabs so each screen keeps its own tab highlighted.
fun Activity.setUpTabs(bar: ViewBottomNavBinding, currentTab: Int) {
    bar.fabAdd.setOnClickListener { openAddStock() }
    val nav = bar.bottomNav
    nav.selectedItemId = currentTab
    nav.setOnItemSelectedListener { item ->
        if (item.itemId != currentTab) openTab(item.itemId)
        item.itemId == currentTab
    }
}

fun Activity.openAddStock() {
    startActivity(Intent(this, AddStockActivity::class.java))
}

fun Activity.openTab(tab: Int) {
    val target = when (tab) {
        R.id.nav_home -> HomeActivity::class.java
        R.id.nav_stock -> StockActivity::class.java
        R.id.nav_finance -> FinanceActivity::class.java
        R.id.nav_guide -> GuideActivity::class.java
        else -> return
    }
    // Reuse Home underneath instead of stacking a new copy on each tab switch.
    startActivity(
        Intent(this, target).addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
    )
}

package com.example.mimeproductivity.ui.notification

import android.content.Context
import com.example.mimeproductivity.R
import com.example.mimeproductivity.model.StockAlert
import com.example.mimeproductivity.model.StockStatus

// Shared by the in-app list and the system notification so both word a warning the same way.
fun StockAlert.title(context: Context): String = context.getString(
    when {
        this is StockAlert.Expiring -> R.string.notification_expiry
        product.status == StockStatus.OUT -> R.string.notification_out
        else -> R.string.notification_low
    },
    product.name,
)

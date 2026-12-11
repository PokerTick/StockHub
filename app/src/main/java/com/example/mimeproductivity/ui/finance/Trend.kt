package com.example.mimeproductivity.ui.finance

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.example.mimeproductivity.R
import kotlin.math.abs

// Green means good for the owner: more income, or less spending, than the period before.
fun TextView.showTrend(change: Int?, goodWhenUp: Boolean, comparison: String) {
    if (change == null) {
        text = context.getString(R.string.finance_trend_none)
        setTextColor(context.getColor(R.color.on_surface_variant))
        setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
        return
    }
    val up = change >= 0
    val color = context.getColor(if (up == goodWhenUp) R.color.secondary else R.color.primary)
    text = context.getString(
        R.string.finance_trend, if (up) "+" else "-", abs(change), comparison
    )
    setTextColor(color)
    setCompoundDrawablesRelativeWithIntrinsicBounds(
        if (up) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down, 0, 0, 0
    )
    TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(color))
}

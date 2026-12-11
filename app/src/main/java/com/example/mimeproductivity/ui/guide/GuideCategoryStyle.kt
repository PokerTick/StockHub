package com.example.mimeproductivity.ui.guide

import android.widget.TextView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.model.GuideCategory

fun TextView.showCategoryTag(category: GuideCategory) {
    val (name, tag, color) = when (category) {
        GuideCategory.LEGAL -> Triple(R.string.guide_legal, R.drawable.bg_tag_primary, R.color.primary)
        GuideCategory.MARKETING -> Triple(
            R.string.guide_marketing, R.drawable.bg_tag_tertiary, R.color.tertiary
        )
        GuideCategory.FINANCE -> Triple(
            R.string.guide_finance, R.drawable.bg_tag_secondary, R.color.on_secondary_container
        )
    }
    setText(name)
    setBackgroundResource(tag)
    setTextColor(context.getColor(color))
}

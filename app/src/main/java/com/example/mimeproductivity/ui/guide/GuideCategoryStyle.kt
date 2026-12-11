package com.example.mimeproductivity.ui.guide

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ViewGuideCategoryBinding
import com.example.mimeproductivity.model.GuideCategory

private data class CategoryStyle(
    @StringRes val name: Int,
    @StringRes val topics: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val background: Int,
    @DrawableRes val tile: Int,
    @ColorRes val color: Int,
)

// One table for every category so the grid, module tags and article reader stay in sync.
private fun GuideCategory.style() = when (this) {
    GuideCategory.LEGAL -> CategoryStyle(
        R.string.guide_legal, R.string.guide_legal_text, R.drawable.ic_gavel,
        R.drawable.bg_tag_primary, R.drawable.bg_tile_primary, R.color.primary,
    )
    GuideCategory.MARKETING -> CategoryStyle(
        R.string.guide_marketing, R.string.guide_marketing_text, R.drawable.ic_campaign,
        R.drawable.bg_tag_tertiary, R.drawable.bg_tile_tertiary, R.color.tertiary,
    )
    GuideCategory.FINANCE -> CategoryStyle(
        R.string.guide_finance, R.string.guide_finance_text, R.drawable.ic_payments,
        R.drawable.bg_tag_secondary, R.drawable.bg_tile_secondary, R.color.on_secondary_container,
    )
    GuideCategory.OPERATIONS -> CategoryStyle(
        R.string.guide_operations, R.string.guide_operations_text, R.drawable.ic_operations,
        R.drawable.bg_tag_surface, R.drawable.bg_tile_surface, R.color.primary,
    )
    GuideCategory.SUPPLY_CHAIN -> CategoryStyle(
        R.string.guide_supply_chain, R.string.guide_supply_chain_text, R.drawable.ic_truck,
        R.drawable.bg_tag_tertiary, R.drawable.bg_tile_tertiary, R.color.tertiary,
    )
    GuideCategory.MANAGEMENT -> CategoryStyle(
        R.string.guide_management, R.string.guide_management_text, R.drawable.ic_badge,
        R.drawable.bg_tag_secondary, R.drawable.bg_tile_secondary, R.color.on_secondary_container,
    )
}

@StringRes
fun GuideCategory.nameRes(): Int = style().name

fun TextView.showCategoryTag(category: GuideCategory) {
    val style = category.style()
    setText(style.name)
    setBackgroundResource(style.background)
    setTextColor(context.getColor(style.color))
}

fun ViewGuideCategoryBinding.show(category: GuideCategory, selected: Boolean) {
    val style = category.style()
    val context = root.context
    icon.setImageResource(style.icon)
    icon.setBackgroundResource(style.tile)
    icon.imageTintList = ColorStateList.valueOf(context.getColor(style.color))
    textName.setText(style.name)
    textTopics.setText(style.topics)
    root.isChecked = selected
    root.strokeWidth = context.resources.getDimensionPixelSize(
        if (selected) R.dimen.input_stroke_focused else R.dimen.input_stroke
    )
    root.contentDescription = if (selected) {
        context.getString(R.string.guide_category_selected, context.getString(style.name))
    } else {
        null
    }
}

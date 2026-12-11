package com.example.mimeproductivity.ui.common

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.mimeproductivity.databinding.ViewActionRowBinding

fun ViewActionRowBinding.show(
    @DrawableRes icon: Int,
    @DrawableRes background: Int,
    @ColorRes color: Int,
    @StringRes title: Int,
    @StringRes subtitle: Int,
    onClick: () -> Unit,
) {
    this.icon.setImageResource(icon)
    this.icon.setBackgroundResource(background)
    this.icon.setColorFilter(root.context.getColor(color))
    textTitle.setText(title)
    textDetail.setText(subtitle)
    root.setOnClickListener { onClick() }
}

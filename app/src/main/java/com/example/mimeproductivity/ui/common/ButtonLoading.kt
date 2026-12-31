package com.example.mimeproductivity.ui.common

import android.graphics.drawable.Drawable
import android.widget.Button
import com.example.mimeproductivity.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec
import com.google.android.material.progressindicator.IndeterminateDrawable

// Blocks a second tap and swaps the icon for a spinner while the write runs.
fun Button.showSaving(saving: Boolean) {
    isEnabled = !saving
    val button = this as MaterialButton
    val spinning = button.icon is IndeterminateDrawable<*>
    if (saving == spinning) return
    if (saving) {
        // The view keeps the original, because each button has its own icon.
        button.setTag(R.id.tag_button_icon, button.icon)
        val spec = CircularProgressIndicatorSpec(
            context, null, 0,
            com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall,
        )
        button.icon = IndeterminateDrawable.createCircularDrawable(context, spec)
    } else {
        button.icon = button.getTag(R.id.tag_button_icon) as Drawable?
    }
}

package com.example.mimeproductivity.ui.common

import android.widget.EditText
import com.example.mimeproductivity.R
import com.example.mimeproductivity.ui.stock.formatExpiryDate
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.textfield.TextInputLayout
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// The optional expiry date field, shared by restock and the new product form.
fun TextInputLayout.showExpiry(input: EditText, date: LocalDate?) {
    input.setText(date?.let(::formatExpiryDate).orEmpty())
    setEndIconDrawable(if (date == null) R.drawable.ic_calendar else R.drawable.ic_remove)
    endIconContentDescription = context.getString(
        if (date == null) R.string.detail_pick_expiry else R.string.detail_clear_expiry
    )
}

// The picker works in UTC midnight; converting both ways in UTC keeps the chosen day.
fun expiryPicker(selected: LocalDate?): MaterialDatePicker<Long> =
    MaterialDatePicker.Builder.datePicker()
        .setTitleText(R.string.detail_label_expiry)
        .setSelection(
            (selected ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        .setCalendarConstraints(
            CalendarConstraints.Builder().setValidator(DateValidatorPointForward.now()).build()
        )
        .build()

fun MaterialDatePicker<*>.onDatePicked(picked: (LocalDate) -> Unit) {
    addOnPositiveButtonClickListener { selection ->
        (selection as? Long)?.let {
            picked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
        }
    }
}

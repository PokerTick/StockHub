package com.example.mimeproductivity.ui.common

import androidx.annotation.StringRes
import androidx.core.widget.doAfterTextChanged
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.FieldError
import com.google.android.material.textfield.TextInputLayout

/** Shows [error] under the field; returns true when the field is valid. */
fun TextInputLayout.showFieldError(error: FieldError?, @StringRes required: Int): Boolean {
    // The error icon would replace end icons such as the password eye; the message is enough.
    errorIconDrawable = null
    isErrorEnabled = error != null
    if (error != null) {
        this.error = context.getString(
            when (error) {
                FieldError.REQUIRED -> required
                FieldError.NAME_TOO_SHORT -> R.string.auth_error_name_short
                FieldError.PHONE_INVALID -> R.string.auth_error_phone
                FieldError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_short
            }
        )
    }
    return error == null
}

fun TextInputLayout.clearErrorWhenTyping() {
    editText?.doAfterTextChanged { isErrorEnabled = false }
}

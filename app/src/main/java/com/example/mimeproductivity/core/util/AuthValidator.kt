package com.example.mimeproductivity.core.util

enum class FieldError { REQUIRED, NAME_TOO_SHORT, PHONE_INVALID, PASSWORD_TOO_SHORT }

// Pure rules, kept apart from the screens so the backend contract can reuse the same limits.
object AuthValidator {
    private const val MIN_NAME = 3
    private const val MIN_PASSWORD = 8
    private val PHONE_LENGTH = 9..12

    fun name(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        value.trim().length < MIN_NAME -> FieldError.NAME_TOO_SHORT
        else -> null
    }

    // The +62 prefix is shown outside the field, so users may still type a leading 0 (0812...).
    fun normalizePhone(value: String): String =
        value.filter(Char::isDigit).removePrefix("0")

    fun phone(value: String): FieldError? {
        if (value.isBlank()) return FieldError.REQUIRED
        val digits = normalizePhone(value)
        val onlyDigits = value.all { it.isDigit() || it == ' ' || it == '-' }
        return if (onlyDigits && digits.startsWith('8') && digits.length in PHONE_LENGTH) {
            null
        } else {
            FieldError.PHONE_INVALID
        }
    }

    fun newPassword(value: String): FieldError? = when {
        value.isEmpty() -> FieldError.REQUIRED
        value.length < MIN_PASSWORD -> FieldError.PASSWORD_TOO_SHORT
        else -> null
    }

    // Login only checks presence: the server decides whether the password is right.
    fun password(value: String): FieldError? = if (value.isEmpty()) FieldError.REQUIRED else null
}

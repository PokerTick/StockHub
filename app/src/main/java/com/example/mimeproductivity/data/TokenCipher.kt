package com.example.mimeproductivity.data

interface TokenCipher {
    fun encrypt(plain: String): String

    // Null when the text cannot be read any more, which means signing in again.
    fun decrypt(stored: String): String?
}

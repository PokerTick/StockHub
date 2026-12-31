package com.example.mimeproductivity.model

// at is epoch millis, null until consent is given.
data class PdpConsent(val given: Boolean, val at: Long?)

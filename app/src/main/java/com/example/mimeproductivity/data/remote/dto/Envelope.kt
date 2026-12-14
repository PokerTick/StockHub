package com.example.mimeproductivity.data.remote.dto

// PRD 5.1: success and error responses share this wrapper.
data class Envelope<T>(
    val success: Boolean?,
    val message: String?,
    val data: T?,
    val error: ErrorBody?,
)

data class ErrorBody(val code: String?, val message: String?)

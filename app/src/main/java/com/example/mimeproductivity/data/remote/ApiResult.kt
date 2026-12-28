package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.core.state.DailyLimitException
import com.example.mimeproductivity.core.state.ServerMessageException
import com.example.mimeproductivity.data.remote.dto.Envelope
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.IOException
import retrofit2.Response

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val httpCode: Int, val code: String?, val message: String?) : ApiResult<Nothing>()
    data class NetworkError(val cause: IOException) : ApiResult<Nothing>()
}

class ApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

private const val PAYMENT_REQUIRED = 402

// Reads the PRD envelope; a success without data is an error because the caller needs it.
suspend fun <T : Any> apiCall(call: suspend () -> Response<Envelope<T>>): ApiResult<T> =
    request(call) { body -> body.data }

// For writes where only success matters.
suspend fun <T> apiAction(call: suspend () -> Response<Envelope<T>>): ApiResult<Unit> =
    request(call) { }

private suspend fun <T, R : Any> request(
    call: suspend () -> Response<Envelope<T>>,
    result: (Envelope<T>) -> R?,
): ApiResult<R> = try {
    val response = call()
    val body = response.body()
    val data = body?.takeIf { it.success == true }?.let(result)
    if (data != null) {
        ApiResult.Success(data)
    } else {
        val error = body?.error ?: response.errorBody()?.string()?.let(::parseError)
        ApiResult.Error(response.code(), error?.code, error?.message ?: body?.message)
    }
} catch (e: MalformedJsonException) {
    // A subclass of IOException, but the server did answer.
    ApiResult.Error(0, null, e.message)
} catch (e: IOException) {
    ApiResult.NetworkError(e)
} catch (e: JsonParseException) {
    ApiResult.Error(0, null, e.message)
}

// Proxies answer with HTML, so an unreadable error body is not a failure of its own.
private fun parseError(text: String) = try {
    Gson().fromJson(text, Envelope::class.java)?.error
} catch (e: JsonParseException) {
    null
}

// Repository writes throw, so SaveAction can show the failed or paywall state.
fun <T> ApiResult<T>.getOrThrow(): T = when (this) {
    is ApiResult.Success -> data
    is ApiResult.Error ->
        when {
            httpCode == PAYMENT_REQUIRED -> throw DailyLimitException()
            // Only the backend sends a code; other texts are technical and not for the user.
            code != null && message != null -> throw ServerMessageException(message)
            else -> throw ApiException(message ?: "HTTP $httpCode")
        }
    is ApiResult.NetworkError -> throw ApiException("Network failure", cause)
}

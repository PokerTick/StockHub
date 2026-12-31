package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

internal const val AUTHORIZATION = "Authorization"

internal fun bearer(token: String) = "Bearer $token"

class AuthInterceptor(private val tokens: TokenStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder().header("Accept-Language", "id-ID")
        // Blocking is fine here: OkHttp runs interceptors on its own threads.
        val token = runBlocking { tokens.read()?.access }
        token?.let { request.header(AUTHORIZATION, bearer(it)) }
        return chain.proceed(request.build())
    }
}

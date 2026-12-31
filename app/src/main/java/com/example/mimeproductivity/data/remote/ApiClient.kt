package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.TokenStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    const val BASE_URL = "https://backend-zeta-nine-34.vercel.app/api/v1/"

    fun create(tokens: TokenStore, baseUrl: String = BASE_URL): StockHubApi {
        val plain = OkHttpClient()
        val refreshApi = build(plain, baseUrl)
        val client = plain.newBuilder()
            .addInterceptor(AuthInterceptor(tokens))
            .authenticator(TokenAuthenticator(tokens, refreshApi))
            .build()
        return build(client, baseUrl)
    }

    private fun build(client: OkHttpClient, baseUrl: String): StockHubApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StockHubApi::class.java)
}

package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.TokenStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    const val BASE_URL = "https://stockhub-api.vercel.app/api/v1/"

    fun create(tokens: TokenStore, baseUrl: String = BASE_URL): StockHubApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(OkHttpClient.Builder().addInterceptor(AuthInterceptor(tokens)).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StockHubApi::class.java)
}

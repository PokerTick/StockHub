package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.remote.dto.AlertSummary
import com.example.mimeproductivity.data.remote.dto.AuthData
import com.example.mimeproductivity.data.remote.dto.BatchDto
import com.example.mimeproductivity.data.remote.dto.BusinessDto
import com.example.mimeproductivity.data.remote.dto.DashboardData
import com.example.mimeproductivity.data.remote.dto.Envelope
import com.example.mimeproductivity.data.remote.dto.LoginRequest
import com.example.mimeproductivity.data.remote.dto.OnboardingRequest
import com.example.mimeproductivity.data.remote.dto.ProductDto
import com.example.mimeproductivity.data.remote.dto.ProductRequest
import com.example.mimeproductivity.data.remote.dto.ProgressRequest
import com.example.mimeproductivity.data.remote.dto.RegisterRequest
import com.example.mimeproductivity.data.remote.dto.RestockRequest
import com.example.mimeproductivity.data.remote.dto.SaleData
import com.example.mimeproductivity.data.remote.dto.SaleRequest
import com.example.mimeproductivity.data.remote.dto.StaffRequest
import com.example.mimeproductivity.data.remote.dto.TransactionDto
import com.example.mimeproductivity.data.remote.dto.TransactionList
import com.example.mimeproductivity.data.remote.dto.TransactionRequest
import com.example.mimeproductivity.data.remote.dto.UpgradeRequest
import com.google.gson.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

// PRD 5.2. JsonElement marks responses whose fields the PRD does not name.
interface StockHubApi {
    @GET("health")
    suspend fun health(): Response<JsonElement>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<Envelope<AuthData>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<Envelope<AuthData>>

    @PATCH("profile/onboarding")
    suspend fun onboarding(@Body body: OnboardingRequest): Response<Envelope<BusinessDto>>

    @POST("business/staff")
    suspend fun addStaff(@Body body: StaffRequest): Response<Envelope<JsonElement>>

    @GET("dashboard")
    suspend fun dashboard(): Response<Envelope<DashboardData>>

    @GET("guides/steps")
    suspend fun guideSteps(@Query("businessType") businessType: String?): Response<Envelope<JsonElement>>

    @PATCH("guides/progress")
    suspend fun guideProgress(@Body body: ProgressRequest): Response<Envelope<JsonElement>>

    @GET("knowledge/modules")
    suspend fun modules(@Query("moduleId") moduleId: String?): Response<Envelope<JsonElement>>

    @GET("products")
    suspend fun products(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("supplier") supplier: String? = null,
        @Query("status") status: String? = null,
    ): Response<Envelope<List<ProductDto>>>

    @POST("products")
    suspend fun createProduct(@Body body: ProductRequest): Response<Envelope<ProductDto>>

    // Listed in PRD section 4 only.
    @PATCH("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @Body body: ProductRequest,
    ): Response<Envelope<ProductDto>>

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: String): Response<Envelope<JsonElement>>

    @POST("products/{id}/restock")
    suspend fun restock(
        @Path("id") id: String,
        @Body body: RestockRequest,
    ): Response<Envelope<JsonElement>>

    @GET("products/{id}/batches")
    suspend fun batches(@Path("id") id: String): Response<Envelope<List<BatchDto>>>

    @POST("sales")
    suspend fun createSale(@Body body: SaleRequest): Response<Envelope<SaleData>>

    @GET("transactions")
    suspend fun transactions(
        @Query("period") period: String? = null,
        @Query("type") type: String? = null,
    ): Response<Envelope<TransactionList>>

    @POST("transactions")
    suspend fun createTransaction(@Body body: TransactionRequest): Response<Envelope<TransactionDto>>

    @GET("analytics/overview")
    suspend fun analyticsOverview(@Query("period") period: String): Response<Envelope<JsonElement>>

    @GET("analytics/forecast")
    suspend fun forecast(@Query("windowWeeks") windowWeeks: Int): Response<Envelope<JsonElement>>

    @GET("alerts/summary")
    suspend fun alerts(): Response<Envelope<AlertSummary>>

    @Streaming
    @GET("export/csv")
    suspend fun exportCsv(
        @Query("type") type: String,
        @Query("from") from: String?,
        @Query("to") to: String?,
    ): Response<ResponseBody>

    @POST("billing/upgrade-sandbox")
    suspend fun upgrade(@Body body: UpgradeRequest): Response<Envelope<BusinessDto>>
}

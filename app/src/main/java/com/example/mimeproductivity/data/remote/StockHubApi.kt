package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.remote.dto.AlertSummary
import com.example.mimeproductivity.data.remote.dto.AuthData
import com.example.mimeproductivity.data.remote.dto.BatchDto
import com.example.mimeproductivity.data.remote.dto.BusinessData
import com.example.mimeproductivity.data.remote.dto.DashboardData
import com.example.mimeproductivity.data.remote.dto.Envelope
import com.example.mimeproductivity.data.remote.dto.GuideStepsData
import com.example.mimeproductivity.data.remote.dto.ItemList
import com.example.mimeproductivity.data.remote.dto.LoginRequest
import com.example.mimeproductivity.data.remote.dto.ModulesData
import com.example.mimeproductivity.data.remote.dto.MovementDto
import com.example.mimeproductivity.data.remote.dto.OnboardingRequest
import com.example.mimeproductivity.data.remote.dto.ProductDto
import com.example.mimeproductivity.data.remote.dto.ProductRequest
import com.example.mimeproductivity.data.remote.dto.ProfileData
import com.example.mimeproductivity.data.remote.dto.ProfileRequest
import com.example.mimeproductivity.data.remote.dto.ProgressRequest
import com.example.mimeproductivity.data.remote.dto.RefreshRequest
import com.example.mimeproductivity.data.remote.dto.RegisterRequest
import com.example.mimeproductivity.data.remote.dto.RestockRequest
import com.example.mimeproductivity.data.remote.dto.SaleData
import com.example.mimeproductivity.data.remote.dto.SaleRequest
import com.example.mimeproductivity.data.remote.dto.StaffRequest
import com.example.mimeproductivity.data.remote.dto.TransactionDto
import com.example.mimeproductivity.data.remote.dto.TransactionList
import com.example.mimeproductivity.data.remote.dto.TransactionRequest
import com.example.mimeproductivity.data.remote.dto.UpgradeRequest
import com.example.mimeproductivity.data.remote.dto.UserDto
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

// Matches the backend branch at 7ec8523. JsonElement marks responses the app does not read yet.
interface StockHubApi {
    @GET("health")
    suspend fun health(): Response<JsonElement>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<Envelope<AuthData>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<Envelope<AuthData>>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<Envelope<AuthData>>

    @POST("auth/logout")
    suspend fun logout(): Response<Envelope<JsonElement>>

    @GET("profile")
    suspend fun profile(): Response<Envelope<ProfileData>>

    @PATCH("profile")
    suspend fun updateProfile(@Body body: ProfileRequest): Response<Envelope<ProfileData>>

    // For an owner this deletes the whole business at once, staff accounts included.
    @DELETE("profile")
    suspend fun deleteAccount(): Response<Envelope<JsonElement>>

    @PATCH("profile/onboarding")
    suspend fun onboarding(@Body body: OnboardingRequest): Response<Envelope<BusinessData>>

    @GET("business/staff")
    suspend fun staff(): Response<Envelope<ItemList<UserDto>>>

    @POST("business/staff")
    suspend fun addStaff(@Body body: StaffRequest): Response<Envelope<JsonElement>>

    @DELETE("business/staff/{id}")
    suspend fun removeStaff(@Path("id") id: String): Response<Envelope<JsonElement>>

    @GET("dashboard")
    suspend fun dashboard(): Response<Envelope<DashboardData>>

    @GET("guides/steps")
    suspend fun guideSteps(@Query("businessType") businessType: String? = null): Response<Envelope<GuideStepsData>>

    @PATCH("guides/progress")
    suspend fun guideProgress(@Body body: ProgressRequest): Response<Envelope<JsonElement>>

    @GET("knowledge/modules")
    suspend fun modules(@Query("moduleId") moduleId: String? = null): Response<Envelope<ModulesData>>

    @GET("products")
    suspend fun products(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("supplier") supplier: String? = null,
        @Query("status") status: String? = null,
    ): Response<Envelope<ItemList<ProductDto>>>

    @POST("products")
    suspend fun createProduct(@Body body: ProductRequest): Response<Envelope<ProductDto>>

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

    @GET("inventory/batches")
    suspend fun batches(): Response<Envelope<ItemList<BatchDto>>>

    // Newest first; the server allows a limit of at most 100.
    @GET("inventory/movements")
    suspend fun movements(
        @Query("type") type: String,
        @Query("limit") limit: Int,
    ): Response<Envelope<ItemList<MovementDto>>>

    @POST("sales")
    suspend fun createSale(@Body body: SaleRequest): Response<Envelope<SaleData>>

    @GET("transactions")
    suspend fun transactions(
        @Query("startDate") startDate: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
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
    suspend fun upgrade(@Body body: UpgradeRequest): Response<Envelope<BusinessData>>
}

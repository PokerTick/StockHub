package com.example.mimeproductivity.data.remote

import com.example.mimeproductivity.data.AuthTokens
import com.example.mimeproductivity.data.TokenStore
import com.example.mimeproductivity.data.remote.dto.RefreshRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

// Access tokens are short-lived; a 401 trades the refresh token for a new pair and retries once.
class TokenAuthenticator(
    private val tokens: TokenStore,
    private val refreshApi: StockHubApi,
) : Authenticator {
    // Synchronized because a refresh token works once, and screens load several lists at a time.
    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        val sent = response.request.header(AUTHORIZATION) ?: return null
        val isAuthCall = "/auth/" in response.request.url.encodedPath
        if (isAuthCall || response.priorResponse != null) return null
        val access = runBlocking { currentOrRefreshed(sent) } ?: return null
        return response.request.newBuilder().header(AUTHORIZATION, bearer(access)).build()
    }

    private suspend fun currentOrRefreshed(sent: String): String? {
        val saved = tokens.read() ?: return null
        if (bearer(saved.access) != sent) return saved.access
        val refresh = saved.refresh ?: return null
        val result = apiCall { refreshApi.refresh(RefreshRequest(refresh)) }
        val data = (result as? ApiResult.Success)?.data ?: return null
        val access = data.accessToken ?: return null
        tokens.save(AuthTokens(access, data.refreshToken ?: refresh))
        return access
    }
}

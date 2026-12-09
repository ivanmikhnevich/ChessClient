package com.example.chessclient.data.remote

import com.example.chessclient.data.local.TokenStorage
import com.example.chessclient.data.repository.TokenRefresher
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.UUID
import javax.inject.Inject

class RequestHeadersInterceptor @Inject constructor(
    private val tokenStorage: TokenStorage
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val b = chain.request().newBuilder()
            .header("X-Request-Id", UUID.randomUUID().toString())
        tokenStorage.accessToken?.let { b.header("Authorization", "Bearer $it") }
        return chain.proceed(b.build())
    }
}

class AuthAuthenticator @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val refresher: TokenRefresher
) : Authenticator {

    @Volatile private var refreshing = false

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null
        val refresh = tokenStorage.refreshToken ?: return null
        synchronized(this) {
            if (refreshing) return null
            refreshing = true
        }
        return try {
            val newTokens = refresher.refreshSync(refresh)
            if (newTokens != null) {
                tokenStorage.saveTokens(newTokens.accessToken, newTokens.refreshToken ?: refresh)
                response.request.newBuilder()
                    .header("Authorization", "Bearer ${newTokens.accessToken}")
                    .build()
            } else {
                tokenStorage.clearSession()
                null
            }
        } finally {
            refreshing = false
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) { count++; prior = prior.priorResponse }
        return count
    }
}
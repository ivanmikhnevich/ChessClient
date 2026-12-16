package com.example.chessclient.data.remote

import com.example.chessclient.data.local.TokenStorage
import com.example.chessclient.data.repository.RefreshResult
import com.example.chessclient.data.repository.TokenRefresher
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class RequestHeadersInterceptor @Inject constructor(
    private val tokenStorage: TokenStorage
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("X-Request-Id", UUID.randomUUID().toString())
        tokenStorage.accessToken?.let { builder.header("Authorization", "Bearer $it") }

        // GET /games/{id}/events is a long poll: the server holds it for up to timeoutSec (25 s) and answers 204.
        // The client-wide readTimeout (15 s) would abort it every time and the poller would report
        // "connection lost". Give only this call a longer read timeout (the gateway allows 35 s for /games/**).
        val target = if (original.url.encodedPath.endsWith("/events")) {
            chain.withReadTimeout(LONG_POLL_READ_TIMEOUT_SEC, TimeUnit.SECONDS)
        } else {
            chain
        }
        return target.proceed(builder.build())
    }

    private companion object {
        const val LONG_POLL_READ_TIMEOUT_SEC = 40
    }
}

/**
 * 401 -> refresh -> retry. The gateway rotates refresh tokens: each one works exactly once, and presenting an
 * already used one revokes the whole session. So two parallel 401s must never refresh with the same token:
 * everything runs under one lock, and a caller that waited for the lock first checks whether somebody has
 * already refreshed.
 *
 * Session handling:
 *  - refresh token REJECTED by the server (401)  -> clearSession(): AuthRepository switches to LoggedOut
 *  - server/network unavailable (IO, 429, 5xx)    -> IOException: the call fails as a network error (retryable),
 *                                                    the session is kept
 *  - guest token expired (guests have no refresh token) -> clearSession(): the user picks "guest" or logs in again
 */
class AuthAuthenticator @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val refresher: TokenRefresher
) : Authenticator {

    private val lock = Any()

    @Throws(IOException::class)
    override fun authenticate(route: Route?, response: Response): Request? {
        // 401 from login/register is "wrong password", not an expired session.
        val path = response.request.url.encodedPath
        if (AUTH_PATHS.any { path.endsWith(it) }) return null
        if (responseCount(response) >= 2) return null

        return synchronized(lock) { refreshLocked(response) }
    }

    private fun refreshLocked(response: Response): Request? {
        val usedToken = response.request.header("Authorization")?.removePrefix("Bearer ")
        val currentToken = tokenStorage.accessToken ?: return null // nobody is logged in: nothing to refresh

        // Another request refreshed while we waited for the lock: just retry with the new access token.
        if (currentToken != usedToken) return withToken(response, currentToken)

        // Read the refresh token only now, inside the lock, so it is never stale.
        val refresh = tokenStorage.refreshToken
        if (refresh == null) { // expired guest token: it cannot be renewed silently
            tokenStorage.clearSession()
            return null
        }

        return when (val result = refresher.refreshSync(refresh)) {
            is RefreshResult.Success -> {
                tokenStorage.saveTokens(result.tokens.accessToken, result.tokens.refreshToken ?: refresh)
                withToken(response, result.tokens.accessToken)
            }
            RefreshResult.Rejected -> {
                tokenStorage.clearSession()
                null
            }
            RefreshResult.Unavailable -> throw IOException("Token refresh is temporarily unavailable")
        }
    }

    private fun withToken(response: Response, token: String): Request =
        response.request.newBuilder().header("Authorization", "Bearer $token").build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) { count++; prior = prior.priorResponse }
        return count
    }

    private companion object {
        val AUTH_PATHS = listOf("/auth/login", "/auth/register", "/auth/guest", "/auth/refresh")
    }
}

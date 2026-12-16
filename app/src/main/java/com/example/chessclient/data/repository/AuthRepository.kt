package com.example.chessclient.data.repository

import com.example.chessclient.data.remote.ApiResult
import com.example.chessclient.data.remote.AuthApi
import com.example.chessclient.data.remote.dto.*
import com.example.chessclient.di.RefreshClient
import com.example.chessclient.domain.model.AuthState
import com.example.chessclient.data.local.TokenStorage
import com.example.chessclient.data.remote.Gateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of a token refresh. "Null" used to mean both "rejected" and "could not reach the server". */
sealed interface RefreshResult {
    data class Success(val tokens: AuthResponse) : RefreshResult

    /** The server REJECTED the refresh token (401: revoked, expired or reused). The session is over. */
    data object Rejected : RefreshResult

    /** Network error, timeout, 429 or 5xx. The token may still be valid: keep the session and try later. */
    data object Unavailable : RefreshResult
}

@Singleton
class TokenRefresher @Inject constructor(
    @RefreshClient private val refreshAuthApi: AuthApi   // <-- только @RefreshClient экземпляр: без него возникает цикл
    // OkHttpClient -> AuthAuthenticator -> TokenRefresher -> AuthApi -> OkHttpClient
) {
    @Volatile var latest: AuthResponse? = null

    /**
     * FIX: before, every failure (airplane mode, gateway 503/429, timeout) returned null and AuthAuthenticator
     * answered with clearSession(): a flaky network logged the user out. Only a 401/403 from /auth/refresh
     * ends the session now.
     */
    fun refreshSync(refreshToken: String): RefreshResult = try {
        val resp = refreshAuthApi.refreshSync(RefreshRequest(refreshToken)).execute()
        val body = resp.body()
        when {
            resp.isSuccessful && body != null -> {
                latest = body
                RefreshResult.Success(body)
            }
            resp.code() == 401 || resp.code() == 403 -> RefreshResult.Rejected
            else -> RefreshResult.Unavailable
        }
    } catch (e: IOException) {
        RefreshResult.Unavailable
    } catch (e: RuntimeException) { // e.g. a malformed JSON body
        RefreshResult.Unavailable
    }
}

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val gateway: Gateway,
    private val tokenStorage: TokenStorage
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow<AuthState>(
        if (tokenStorage.accessToken != null)
            if (tokenStorage.isGuest) AuthState.Guest("") else AuthState.User("", "")
        else AuthState.Loading
    )
    val state: StateFlow<AuthState> = _state

    init {
        refreshAuthState()
        // FIX: the session can be dropped by AuthAuthenticator (refresh rejected, guest token expired).
        // Reflect it in the state so the UI leaves the logged-in screens.
        scope.launch { tokenStorage.sessionCleared.collect { refreshAuthState() } }
    }

    private fun refreshAuthState() {
        _state.value = when {
            tokenStorage.accessToken == null -> AuthState.LoggedOut
            tokenStorage.isGuest -> AuthState.Guest("guest")
            else -> AuthState.User("user", "")
        }
    }

    suspend fun register(email: String, password: String, nickname: String): ApiResult<Unit> =
        when (val r = gateway.call { authApi.register(RegisterRequest(email, password, nickname)) }) {
            is ApiResult.Success -> { saveAuth(r.data, guest = false); ApiResult.Success(Unit) }
            is ApiResult.Failure -> r
        }

    suspend fun login(email: String, password: String): ApiResult<Unit> =
        when (val r = gateway.call { authApi.login(mapOf("email" to email, "password" to password)) }) {
            is ApiResult.Success -> { saveAuth(r.data, guest = false); ApiResult.Success(Unit) }
            is ApiResult.Failure -> r
        }

    suspend fun loginAsGuest(): ApiResult<Unit> =
        when (val r = gateway.call { authApi.guest(GuestRequest(tokenStorage.deviceId)) }) {
            is ApiResult.Success -> { saveAuth(r.data, guest = true); ApiResult.Success(Unit) }
            is ApiResult.Failure -> r
        }

    suspend fun logout(): ApiResult<Unit> {
        val rt = tokenStorage.refreshToken
        val res = if (rt != null) gateway.call { authApi.logout(LogoutRequest(rt)) } else ApiResult.Success(Unit)
        tokenStorage.clearSession()
        refreshAuthState()
        return res
    }

    private fun saveAuth(r: AuthResponse, guest: Boolean) {
        tokenStorage.saveTokens(r.accessToken, r.refreshToken, guest)
        _state.value = when {
            guest -> AuthState.Guest(r.guestId ?: "guest")
            else -> AuthState.User(r.userId ?: "", r.nickname ?: "")
        }
    }
}

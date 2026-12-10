package com.example.chessclient.data.repository

import com.example.chessclient.data.local.TokenStorage
import com.example.chessclient.data.remote.ApiResult
import com.example.chessclient.data.remote.Gateway
import com.example.chessclient.data.remote.AuthApi
import com.example.chessclient.data.remote.dto.*
import com.example.chessclient.di.RefreshClient
import com.example.chessclient.domain.model.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenRefresher @Inject constructor(
    @RefreshClient private val refreshAuthApi: AuthApi   // <-- только @RefreshClient экземпляр: без него возникает цикл
    // OkHttpClient -> AuthAuthenticator -> TokenRefresher -> AuthApi -> OkHttpClient
) {
    @Volatile var latest: AuthResponse? = null

    fun refreshSync(refreshToken: String): AuthResponse? = runCatching {
        val resp = refreshAuthApi.refreshSync(RefreshRequest(refreshToken)).execute()
        if (resp.isSuccessful) resp.body()?.also { latest = it } else null
    }.getOrNull()
}

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val gateway: Gateway,
    private val tokenStorage: TokenStorage
) {
    private val _state = MutableStateFlow<AuthState>(
        if (tokenStorage.accessToken != null)
            if (tokenStorage.isGuest) AuthState.Guest("") else AuthState.User("", "")
        else AuthState.Loading
    )
    val state: StateFlow<AuthState> = _state

    init { refreshAuthState() }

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
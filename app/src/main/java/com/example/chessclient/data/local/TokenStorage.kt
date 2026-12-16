package com.example.chessclient.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStorage @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext ctx: Context) {

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            ctx, "secure_tokens",
            MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }


    /**
     * Emits when an existing session was dropped from outside the UI (refresh token rejected, guest token
     * expired). AuthRepository listens to it and switches AuthState to LoggedOut, so the UI can navigate to
     * the login screen. Before, the session was cleared silently and the app kept showing the logged-in state.
     */
    private val _sessionCleared = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val sessionCleared: SharedFlow<Unit> = _sessionCleared.asSharedFlow()

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: UUID.randomUUID().toString()
            .also { prefs.edit().putString("device_id", it).apply() }

    val accessToken: String?
        get() = prefs.getString(KEY_ACCESS, null)

    val refreshToken: String?
        get() = prefs.getString(KEY_REFRESH, null)

    val isGuest: Boolean
        get() = prefs.getBoolean(KEY_GUEST, false)

    /**
     * One edit for all three values (was three separate edits): another thread's interceptor can no longer read a
     * new access token together with the old refresh token / guest flag. refresh == null removes the key (guests).
     */
    fun saveTokens(access: String, refresh: String?, guest: Boolean = false) {
        prefs.edit()
            .putString(KEY_ACCESS, access)
            .putString(KEY_REFRESH, refresh)
            .putBoolean(KEY_GUEST, guest)
            .apply()
    }

    fun clearSession() {
        val hadSession = accessToken != null
        prefs.edit().remove(KEY_ACCESS).remove(KEY_REFRESH).putBoolean(KEY_GUEST, false).apply()
        if (hadSession) _sessionCleared.tryEmit(Unit)
    }

    private companion object {
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_GUEST = "is_guest"
    }
}

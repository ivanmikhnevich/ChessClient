package com.example.chessclient.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStorage @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext ctx: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        ctx, "secure_tokens",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    val deviceId: String
        get() = prefs.getString("device_id", null) ?: UUID.randomUUID().toString()
            .also { prefs.edit().putString("device_id", it).apply() }

    var accessToken: String?
        get() = prefs.getString("access_token", null)
        private set(v) = prefs.edit().putString("access_token", v).apply()

    var refreshToken: String?
        get() = prefs.getString("refresh_token", null)
        private set(v) = prefs.edit().putString("refresh_token", v).apply()

    var isGuest: Boolean
        get() = prefs.getBoolean("is_guest", false)
        private set(v) = prefs.edit().putBoolean("is_guest", v).apply()

    fun saveTokens(access: String, refresh: String?, guest: Boolean = false) {
        accessToken = access
        refreshToken = refresh
        isGuest = guest
    }

    fun clearSession() {
        prefs.edit().remove("access_token").remove("refresh_token").putBoolean("is_guest", false).apply()
    }
}
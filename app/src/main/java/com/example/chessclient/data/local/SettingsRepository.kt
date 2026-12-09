package com.example.chessclient.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("settings")

data class UiSettings(
    val darkTheme: Boolean = false,
    val boardTheme: String = "brown",
    val sound: Boolean = true,
    val highlightMoves: Boolean = true,
    val confirmMove: Boolean = false,
    val language: String = "ru"
)

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val ctx: Context) {

    private object K {
        val DARK = booleanPreferencesKey("dark")
        val BOARD = stringPreferencesKey("board_theme")
        val SOUND = booleanPreferencesKey("sound")
        val HIGHLIGHT = booleanPreferencesKey("highlight")
        val CONFIRM = booleanPreferencesKey("confirm")
        val LANG = stringPreferencesKey("lang")
    }

    val settings: Flow<UiSettings> = ctx.dataStore.data.map { p ->
        UiSettings(
            darkTheme = p[K.DARK] ?: false,
            boardTheme = p[K.BOARD] ?: "brown",
            sound = p[K.SOUND] ?: true,
            highlightMoves = p[K.HIGHLIGHT] ?: true,
            confirmMove = p[K.CONFIRM] ?: false,
            language = p[K.LANG] ?: "ru"
        )
    }

    suspend fun set(block: (MutablePreferences) -> Unit) {
        ctx.dataStore.edit { block(it) }
    }
}
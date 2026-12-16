package com.example.chessclient.di

import com.example.chessclient.data.local.TokenStorage
import com.example.chessclient.data.remote.*
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/** Маркер клиента/Retrofit, которые используются ТОЛЬКО для refresh токенов.
 *  У этого клиента нет AuthAuthenticator — это разрывает dependency cycle:
 *  основной OkHttpClient -> AuthAuthenticator -> TokenRefresher -> @RefreshClient AuthApi -> свой клиент. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RefreshClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides @Singleton
    fun json(): Json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    // ─── Основной клиент: с аутентификатором (401 -> refresh -> retry) ───

    @Provides @Singleton
    fun okHttp(tokenStorage: TokenStorage, authenticator: AuthAuthenticator): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(RequestHeadersInterceptor(tokenStorage))
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .authenticator(authenticator)
            .build()

    @Provides @Singleton
    fun retrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.example.com") // TODO: BuildConfig.API_URL
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides fun authApi(r: Retrofit): AuthApi = r.create(AuthApi::class.java)
    @Provides fun gameApi(r: Retrofit): GameApi = r.create(GameApi::class.java)
    @Provides fun chatApi(r: Retrofit): ChatApi = r.create(ChatApi::class.java)

    // ─── Отдельный клиент для refresh: БЕЗ аутентификатора ───
    // Цикла нет: этот клиент не требует AuthAuthenticator.
    // Важно: таймауты короче, чтобы зависший refresh не блокировал ретрай основных запросов.

    @Provides @Singleton @RefreshClient
    fun refreshOkHttp(tokenStorage: TokenStorage): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(RequestHeadersInterceptor(tokenStorage))
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()

    @Provides @Singleton @RefreshClient
    fun refreshRetrofit(@RefreshClient client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.example.com") // TODO: BuildConfig.API_URL
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    /** AuthApi только для refresh-сценария. Основной AuthApi выше — НЕ этот. */
    @Provides @Singleton @RefreshClient
    fun refreshAuthApi(@RefreshClient r: Retrofit): AuthApi = r.create(AuthApi::class.java)
}
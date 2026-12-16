package com.example.chessclient.data.remote

import com.example.chessclient.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.*

interface AuthApi {
    @POST("api/v1/auth/register") suspend fun register(@Body body: RegisterRequest): Response<AuthResponse>
    @POST("api/v1/auth/login") suspend fun login(@Body body: Map<String, String>): Response<AuthResponse>
    @POST("api/v1/auth/guest") suspend fun guest(@Body body: GuestRequest): Response<AuthResponse>
    @POST("api/v1/auth/refresh") suspend fun refresh(@Body body: RefreshRequest): Response<AuthResponse>
    @POST("api/v1/auth/logout") suspend fun logout(@Body body: LogoutRequest): Response<Unit>
    // FIX: the "api/v1/" prefix was missing -> the gateway answered 404 and token refresh never worked
    @POST("api/v1/auth/refresh") fun refreshSync(@Body body: RefreshRequest): Call<AuthResponse>
}

interface GameApi {
    @POST("api/v1/games")
    suspend fun create(@Header("Idempotency-Key") key: String, @Body body: CreateGameRequest): Response<GameDto>

    @POST("api/v1/games/join")
    suspend fun join(@Header("Idempotency-Key") key: String, @Body body: Map<String, String>): Response<GameDto>

    @GET("api/v1/games/{id}") suspend fun get(@Path("id") id: String): Response<GameDto>

    @POST("api/v1/games/{id}/moves")
    suspend fun move(@Path("id") id: String, @Header("Idempotency-Key") key: String, @Body body: MakeMoveRequest): Response<MakeMoveResponse>

    @GET("api/v1/games/{id}/events")
    suspend fun events(@Path("id") id: String, @Query("since") since: Long, @Query("timeoutSec") timeoutSec: Int = 25): Response<EventsResponse>

    @POST("api/v1/games/{id}/resign") suspend fun resign(@Path("id") id: String): Response<ResignResponse>
    @POST("api/v1/games/{id}/draw") suspend fun draw(@Path("id") id: String, @Body body: DrawRequest): Response<DrawResponse>
    @GET("api/v1/games/my") suspend fun my(@Query("status") status: String?, @Query("page") page: Int, @Query("size") size: Int): Response<MyGamesResponse>
    @DELETE("api/v1/games/{id}") suspend fun delete(@Path("id") id: String): Response<Unit>
}

interface ChatApi {
    @POST("api/v1/chats")
    suspend fun create(@Header("Idempotency-Key") key: String, @Body body: CreateChatRequest): Response<ChatDto>

    @GET("api/v1/chats") suspend fun list(@Query("page") page: Int, @Query("size") size: Int): Response<ChatListResponse>

    @GET("api/v1/chats/{id}/messages")
    suspend fun messages(@Path("id") id: String, @Query("beforeId") beforeId: String?, @Query("afterId") afterId: String?, @Query("limit") limit: Int = 50): Response<MessagesResponse>

    @POST("api/v1/chats/{id}/messages")
    suspend fun send(@Path("id") id: String, @Header("Idempotency-Key") key: String, @Body body: SendMessageRequest): Response<SendMessageResponse>

    @POST("api/v1/chats/{id}/read")
    suspend fun markRead(@Path("id") id: String, @Body body: ReadRequest): Response<Unit>

    @Multipart
    @POST("api/v1/attachments")
    suspend fun upload(@Header("Idempotency-Key") key: String, @Part file: MultipartBody.Part): Response<AttachmentResponse>

    @GET("api/v1/attachments/{id}")
    suspend fun attachment(@Path("id") id: String): Response<ResponseBody>
}

package com.example.chessclient.data.remote

import com.example.chessclient.data.remote.dto.ErrorResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Gateway @Inject constructor(private val json: Json) {

    /**
     * Runs [block] with retries (network errors, 429, 502, 503, 504).
     *
     * The Idempotency-Key is generated ONCE here and handed to [block], so every retry of the same
     * logical operation carries the same key (the gateway/services use it to deduplicate).
     * Existing call sites `gateway.call { api.foo() }` still compile: the key is simply the implicit `it`.
     * Creating requests should use it:  gateway.call { key -> chatApi.send(chatId, key, body) }
     */
    suspend fun <T> call(
        idempotencyKey: String? = null,
        block: suspend (idempotencyKey: String) -> Response<T>
    ): ApiResult<T> {
        val key = idempotencyKey ?: UUID.randomUUID().toString()
        var attempt = 0
        while (true) {
            val result = execute { block(key) }
            if (result is ApiResult.Success) return result
            val err = (result as ApiResult.Failure).error
            if (!err.isRetryable() || attempt >= MAX_RETRIES) return result

            // 429/503 from the gateway carry Retry-After; otherwise exponential backoff 1, 2, 4, 8 s
            val waitSec = (err as? AppError.Http)?.retryAfterSec?.coerceIn(1L, MAX_RETRY_AFTER_SEC)
                ?: (1L shl attempt)
            delay(waitSec * 1000)
            attempt++
        }
    }

    private suspend fun <T> execute(block: suspend () -> Response<T>): ApiResult<T> = try {
        val resp = block()
        val body = resp.body()
        when {
            !resp.isSuccessful ->
                ApiResult.Failure(parseError(resp.code(), resp.errorBody(), resp.headers()["Retry-After"]))
            body != null -> ApiResult.Success(body)
            // 204 No Content (logout, markRead, delete...): T is Unit. This branch was unreachable before
            // because isSuccessful is true for 204 and `body()!!` threw an NPE.
            resp.code() == 204 || resp.code() == 205 -> {
                @Suppress("UNCHECKED_CAST")
                ApiResult.Success(Unit as T)
            }
            else -> ApiResult.Failure(AppError.Unknown(IllegalStateException("Empty body, HTTP ${resp.code()}")))
        }
    } catch (e: CancellationException) {
        throw e // never swallow cancellation: viewModelScope / poller stop() rely on it
    } catch (e: IOException) {
        ApiResult.Failure(AppError.Network(e))
    } catch (e: Exception) {
        ApiResult.Failure(AppError.Unknown(e))
    }

    fun parseError(code: Int, body: ResponseBody?, retryAfterHeader: String? = null): AppError.Http {
        val parsed = body?.string()?.let {
            runCatching { json.decodeFromString<ErrorResponse>(it) }.getOrNull()
        }
        return AppError.Http(
            code = code,
            errorCode = parsed?.code ?: "INTERNAL_ERROR",
            message = parsed?.message ?: "HTTP $code",
            requestId = parsed?.requestId,
            fieldErrors = parsed?.fieldErrors ?: emptyList(),
            retryAfterSec = retryAfterHeader?.trim()?.toLongOrNull()
        )
    }

    private companion object {
        const val MAX_RETRIES = 4
        const val MAX_RETRY_AFTER_SEC = 30L
    }
}

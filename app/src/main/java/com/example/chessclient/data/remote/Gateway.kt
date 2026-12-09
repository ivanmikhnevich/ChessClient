package com.example.chessclient.data.remote

import com.example.chessclient.data.remote.dto.ErrorResponse
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Gateway @Inject constructor(private val json: Json) {

    suspend fun <T> call(
        idempotencyKey: String? = null,
        block: suspend () -> Response<T>
    ): ApiResult<T> {
        val key = idempotencyKey ?: java.util.UUID.randomUUID().toString()
        var attempt = 0
        while (true) {
            val result = execute(block)
            if (result is ApiResult.Success) return result
            val err = (result as ApiResult.Failure).error
            if (!err.isRetryable() || attempt >= 4) return result

            val waitSec = if (err is AppError.Http && err.code == 429) {
                err.retryAfterSec ?: 5L
            } else {
                1L shl attempt
            }

            delay(waitSec * 1000)
            attempt++
        }
    }

    private suspend fun <T> execute(block: suspend () -> Response<T>): ApiResult<T> = try {
        val resp = block()
        when {
            resp.isSuccessful -> ApiResult.Success(resp.body()!!)
            resp.code() == 204 -> ApiResult.Success(Unit as T)
            else -> ApiResult.Failure(parseError(resp.code(), resp.errorBody()))
        }
    } catch (e: IOException) {
        ApiResult.Failure(AppError.Network(e))
    } catch (e: Exception) {
        ApiResult.Failure(AppError.Unknown(e))
    }

    fun parseError(code: Int, body: ResponseBody?): AppError.Http {
        val parsed = body?.string()?.let {
            runCatching { json.decodeFromString<ErrorResponse>(it) }.getOrNull()
        }
        return AppError.Http(
            code = code,
            errorCode = parsed?.code ?: "INTERNAL_ERROR",
            message = parsed?.message ?: "HTTP $code",
            requestId = parsed?.requestId,
            fieldErrors = parsed?.fieldErrors ?: emptyList(),
            retryAfterSec = null
        )
    }
}
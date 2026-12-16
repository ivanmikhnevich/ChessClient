package com.example.chessclient.data.remote

import com.example.chessclient.data.remote.dto.FieldError
import java.io.IOException

sealed class AppError {
    data class Network(val cause: IOException?) : AppError()
    data class Http(
        val code: Int, val errorCode: String, val message: String,
        val requestId: String? = null, val fieldErrors: List<FieldError> = emptyList(),
        val retryAfterSec: Long? = null
    ) : AppError()
    data class Unknown(val cause: Throwable?) : AppError()

    fun isRetryable(): Boolean = when (this) {
        is Network -> true
        // FIX: 429 added. Gateway rate limiting answers 429 + Retry-After; Gateway.call and SendMessageWorker
        // use this flag to wait and retry instead of dropping the request.
        is Http -> code in listOf(429, 502, 503, 504)
        else -> false
    }
}

fun AppError.toUiMessage(): String = when (this) {
    is AppError.Network -> "Нет соединения. Проверьте сеть."
    is AppError.Http -> when (errorCode) {
        "VALIDATION_ERROR" -> fieldErrors.firstOrNull()?.message ?: message
        "MALFORMED_REQUEST" -> "Некорректный запрос."
        // FIX: UNAUTHORIZED is an invalid/expired token, not a wrong password (that is INVALID_CREDENTIALS)
        "UNAUTHORIZED", "REFRESH_TOKEN_INVALID" -> "Сессия истекла. Войдите снова."
        "INVALID_CREDENTIALS" -> "Неверный email или пароль."
        "FORBIDDEN" -> "Недостаточно прав."
        // FIX: codes the gateway can return for unknown paths / wrong methods
        "NOT_FOUND" -> "Ресурс не найден."
        "METHOD_NOT_ALLOWED" -> "Операция не поддерживается."
        "NOT_YOUR_TURN" -> "Сейчас ход соперника."
        "GAME_NOT_FOUND", "INVITE_NOT_FOUND" -> "Партия или приглашение не найдены."
        "CHAT_NOT_FOUND" -> "Чат не найден."
        "ATTACHMENT_NOT_FOUND" -> "Вложение не найдено."
        "EMAIL_ALREADY_EXISTS" -> "Этот email уже зарегистрирован."
        "NICKNAME_TAKEN" -> "Ник занят."
        "VERSION_CONFLICT" -> "Партия изменилась. Синхронизация…"
        "GAME_ALREADY_FINISHED" -> "Партия уже завершена."
        "GAME_ALREADY_STARTED" -> "Партия уже началась."
        "IDEMPOTENCY_CONFLICT" -> "Запрос обрабатывается. Повторите позже."
        "PAYLOAD_TOO_LARGE" -> "Файл слишком большой (макс. 5 МБ)."
        "UNSUPPORTED_MEDIA_TYPE" -> "Поддерживаются только JPEG и PNG."
        "ILLEGAL_MOVE" -> "Недопустимый ход."
        "RATE_LIMIT_EXCEEDED" -> "Слишком много запросов. Подождите ${retryAfterSec ?: 5} с."
        "INTERNAL_ERROR" -> "Ошибка сервера. Попробуйте позже."
        "UPSTREAM_ERROR" -> "Сервис временно недоступен."
        "SERVICE_UNAVAILABLE", "STORAGE_TEMPORARILY_UNAVAILABLE" -> "Сервис недоступен. Повторите позже."
        "GATEWAY_TIMEOUT" -> "Сервер не отвечает."
        else -> message
    }
    is AppError.Unknown -> "Неизвестная ошибка."
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: AppError) : ApiResult<Nothing>
}

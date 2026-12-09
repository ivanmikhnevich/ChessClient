package com.example.chessclient.data.repository

import com.example.chessclient.data.local.ChatDao
import com.example.chessclient.data.local.ChatEntity
import com.example.chessclient.data.local.MessageEntity
import com.example.chessclient.data.remote.ApiResult
import com.example.chessclient.data.remote.AppError
import com.example.chessclient.data.remote.Gateway
import com.example.chessclient.data.remote.ChatApi
import com.example.chessclient.data.remote.dto.*
import com.example.chessclient.domain.model.ChatMessage
import com.example.chessclient.domain.model.ChatSummary
import com.example.chessclient.domain.model.MessageStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val chatApi: ChatApi,
    private val chatDao: ChatDao,
    private val gateway: Gateway
) {
    private val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun observeChats(): Flow<List<ChatSummary>> = chatDao.observeChats().map { list ->
        list.map { ChatSummary(it.chatId, it.title, it.lastMessageText, it.lastMessageAt, it.unreadCount) }
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        chatDao.observeMessages(chatId).map { list -> list.map(::toModel) }

    private fun toModel(e: MessageEntity) = ChatMessage(
        localId = e.localId, chatId = e.chatId, serverId = e.serverId,
        clientMessageId = e.clientMessageId, isOutgoing = e.isOutgoing,
        text = e.text, attachmentId = e.attachmentId,
        createdAt = e.createdAt, status = MessageStatus.valueOf(e.status)
    )

    suspend fun refreshChatList(): ApiResult<Unit> =
        when (val r = gateway.call { chatApi.list(0, 50) }) {
            is ApiResult.Success -> {
                chatDao.upsertChats(r.data.items.map { item ->
                    val title = "Чат"
                    ChatEntity(
                        chatId = item.chatId, type = item.type, title = title,
                        lastMessageText = item.lastMessage?.text,
                        lastMessageAt = item.lastMessage?.let { parseIso(it.createdAt) } ?: 0,
                        unreadCount = item.unreadCount
                    )
                })
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> r
        }

    suspend fun createGameChat(gameId: String): ApiResult<String> =
        when (val r = gateway.call(idempotencyKey = UUID.randomUUID().toString()) {
            chatApi.create("", CreateChatRequest("GAME", gameId))
        }) {
            is ApiResult.Success -> {
                chatDao.upsertChat(ChatEntity(r.data.chatId, "GAME", gameId, "Партия $gameId"))
                ApiResult.Success(r.data.chatId)
            }
            is ApiResult.Failure -> r
        }

    suspend fun loadHistory(chatId: String, beforeId: String? = null): ApiResult<Boolean> =
        when (val r = gateway.call { chatApi.messages(chatId, beforeId, null) }) {
            is ApiResult.Success -> {
                chatDao.insertMessagesIgnore(r.data.items.mapNotNull { toEntity(chatId, it, outgoing = false) })
                ApiResult.Success(r.data.hasMore)
            }
            is ApiResult.Failure -> r
        }

    suspend fun pollNew(chatId: String): ApiResult<Unit> {
        val last = chatDao.lastServerMessage(chatId)?.serverId ?: return ApiResult.Success(Unit)
        return when (val r = gateway.call { chatApi.messages(chatId, null, last) }) {
            is ApiResult.Success -> {
                val entities = r.data.items.mapNotNull { toEntity(chatId, it, outgoing = false) }
                chatDao.insertMessagesIgnore(entities)
                entities.lastOrNull()?.let {
                    chatDao.updateLastMessage(chatId, it.text, it.createdAt)
                }
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> r
        }
    }

    suspend fun sendMessage(chatId: String, text: String?, attachmentId: String?): ApiResult<Unit> {
        val clientId = UUID.randomUUID().toString()
        val localId = chatDao.insertMessage(
            MessageEntity(
                chatId = chatId, clientMessageId = clientId, isOutgoing = true,
                text = text, attachmentId = attachmentId, status = "PENDING"
            )
        )
        return when (val r = trySend(localId, chatId, clientId, text, attachmentId)) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Failure -> {
                chatDao.updateStatus(localId, "FAILED")
                r
            }
        }
    }

    suspend fun trySend(localId: Long, chatId: String, clientMessageId: String, text: String?, attachmentId: String?): ApiResult<Unit> {
        chatDao.updateStatus(localId, "SENDING")
        return when (val r = gateway.call(idempotencyKey = clientMessageId) {
            chatApi.send(chatId, "", SendMessageRequest(clientMessageId, text ?: "", attachmentId))
        }) {
            is ApiResult.Success -> {
                chatDao.markSent(localId, r.data.messageId)
                chatDao.updateLastMessage(chatId, text, System.currentTimeMillis())
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> {
                chatDao.updateStatus(localId, if (r.error.isRetryable()) "PENDING" else "FAILED")
                r
            }
        }
    }

    suspend fun pendingMessages(): List<MessageEntity> = chatDao.pendingMessages()

    suspend fun retryFailed(localId: Long) {
        val m = chatDao.pendingMessages().firstOrNull { it.localId == localId }
            ?: chatDao.pendingMessages().firstOrNull()
        m ?: return
        trySend(m.localId, m.chatId, m.clientMessageId, m.text, m.attachmentId)
    }

    suspend fun markRead(chatId: String, lastReadMessageId: String): ApiResult<Unit> =
        when (val r = gateway.call { chatApi.markRead(chatId, ReadRequest(lastReadMessageId)) }) {
            is ApiResult.Success -> { chatDao.setUnread(chatId, 0); ApiResult.Success(Unit) }
            is ApiResult.Failure -> r
        }

    suspend fun uploadAttachment(bytes: ByteArray, fileName: String, mime: String): ApiResult<AttachmentResponse> {
        if (bytes.size > 5 * 1024 * 1024)
            return ApiResult.Failure(AppError.Http(413, "PAYLOAD_TOO_LARGE", "Файл больше 5 МБ", fieldErrors = emptyList(), requestId = null, retryAfterSec = null))
        val part = MultipartBody.Part.createFormData(
            "file", fileName, bytes.toRequestBody(mime.toMediaType())
        )
        return gateway.call(idempotencyKey = UUID.randomUUID().toString()) { chatApi.upload("", part) }
    }

    private fun toEntity(chatId: String, dto: MessageDto, outgoing: Boolean): MessageEntity? = runCatching {
        MessageEntity(
            chatId = chatId, serverId = dto.messageId,
            clientMessageId = dto.clientMessageId ?: dto.messageId,
            isOutgoing = outgoing, text = dto.text, attachmentId = dto.attachmentId,
            createdAt = parseIso(dto.createdAt),
            status = if (outgoing) "SENT" else "READ"
        )
    }.getOrNull()

    private fun parseIso(s: String): Long = runCatching { iso.parse(s)?.time ?: 0 }.getOrDefault(0)
}
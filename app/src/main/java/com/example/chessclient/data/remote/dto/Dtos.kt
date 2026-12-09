@file:Suppress("UnsafeOptInUsageError")

package com.example.chessclient.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable data class FieldError(val field: String, val message: String)

@Serializable data class ErrorResponse(
    val code: String, val message: String, val requestId: String? = null,
    val fieldErrors: List<FieldError> = emptyList()
)

// ─── Auth ───
@Serializable data class RegisterRequest(val email: String, val password: String, val nickname: String)
@Serializable data class AuthResponse(
    val userId: String? = null, val nickname: String? = null,
    val guestId: String? = null,
    val accessToken: String, val refreshToken: String? = null, val expiresIn: Long
)
@Serializable data class GuestRequest(val deviceId: String)
@Serializable data class RefreshRequest(val refreshToken: String)
@Serializable data class LogoutRequest(val refreshToken: String)

// ─── Game ───
@Serializable data class CreateGameRequest(val colorChoice: String, val opponentType: String, val timeControl: String? = null)
@Serializable data class MoveDto(val number: Int, val san: String, val from: String? = null, val to: String? = null, val promotion: String? = null)
@Serializable data class PlayerDto(val userId: String? = null, val nickname: String? = null, val color: String)
@Serializable data class GameResultDto(val winner: String? = null, val reason: String)
@Serializable data class GameDto(
    val gameId: String, val status: String,
    val yourColor: String? = null, val inviteCode: String? = null, val fen: String? = null,
    val moves: List<MoveDto> = emptyList(), val turn: String? = null,
    val players: List<PlayerDto> = emptyList(), val result: GameResultDto? = null,
    val version: Long = 0
)
@Serializable data class MakeMoveRequest(val from: String, val to: String, val promotion: String? = null, val expectedVersion: Long)
@Serializable data class MakeMoveResponse(val moveNumber: Int, val san: String, val fen: String, val status: String, val version: Long)
@Serializable data class EventsResponse(val events: List<EventDto> = emptyList(), val version: Long)
@Serializable data class EventDto(val type: String, val move: MoveDto? = null, val status: String? = null, val result: GameResultDto? = null)
@Serializable data class DrawRequest(val action: String)
@Serializable data class DrawResponse(val drawState: String)
@Serializable data class ResignResponse(val status: String, val result: GameResultDto)
@Serializable data class GameListItemDto(val gameId: String, val status: String, val fen: String? = null, val yourColor: String? = null, val result: GameResultDto? = null, val updatedAt: String? = null)
@Serializable data class MyGamesResponse(val items: List<GameListItemDto> = emptyList(), val page: Int, val totalPages: Int)

// ─── Messenger ───
@Serializable data class CreateChatRequest(val type: String, val gameId: String? = null, val participantId: String? = null)
@Serializable data class ParticipantDto(val userId: String, val nickname: String)
@Serializable data class ChatDto(val chatId: String, val type: String, val participants: List<ParticipantDto> = emptyList())
@Serializable data class MessageDto(
    val messageId: String, val clientMessageId: String? = null, val senderId: String? = null,
    val text: String? = null, val attachmentId: String? = null,
    val createdAt: String, val status: String? = null
)
@Serializable data class ChatListItemDto(val chatId: String, val type: String, val lastMessage: MessageDto? = null, val unreadCount: Int)
@Serializable data class ChatListResponse(val items: List<ChatListItemDto> = emptyList(), val page: Int, val totalPages: Int)
@Serializable data class MessagesResponse(val items: List<MessageDto> = emptyList(), val hasMore: Boolean)
@Serializable data class SendMessageRequest(val clientMessageId: String, val text: String, val attachmentId: String? = null)
@Serializable data class SendMessageResponse(val messageId: String, val clientMessageId: String, val createdAt: String, val status: String)
@Serializable data class ReadRequest(val lastReadMessageId: String)
@Serializable data class AttachmentResponse(val attachmentId: String, val size: Long, val contentType: String, val expiresAt: String)
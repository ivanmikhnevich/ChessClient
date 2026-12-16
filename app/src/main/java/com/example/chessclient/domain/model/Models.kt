package com.example.chessclient.domain.model

enum class PieceColor { WHITE, BLACK }
enum class GameMode { LOCAL, LOCAL_BOT, NETWORK }
enum class OpponentType { HUMAN, BOT }
enum class BotLevel(val depth: Int) { EASY(2), MEDIUM(2), HARD(3) }
enum class ColorChoice { WHITE, BLACK, RANDOM }
enum class GameStatus { WAITING, ACTIVE, FINISHED }
enum class PlayerRole { GUEST, USER }

data class GameResult(val winner: PieceColor?, val reason: String)

data class ChatSummary(
    val chatId: String,
    val title: String,
    val lastMessageText: String?,
    val lastMessageAt: Long,
    val unreadCount: Int
)

enum class MessageStatus { PENDING, SENDING, SENT, FAILED, READ }

data class ChatMessage(
    val localId: Long,
    val chatId: String,
    val serverId: String?,
    val clientMessageId: String,
    val isOutgoing: Boolean,
    val text: String?,
    val attachmentId: String?,
    val createdAt: Long,
    val status: MessageStatus
)

sealed interface AuthState {
    data object Loading : AuthState
    data class Guest(val guestId: String) : AuthState
    data class User(val userId: String, val nickname: String) : AuthState
    data object LoggedOut : AuthState
}
package com.example.chessclient.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val gameId: String,
    val mode: String,          // LOCAL_HUMAN | LOCAL_BOT | NETWORK
    val botLevel: Int = 0,
    val fen: String,
    val moves: String,         // SAN within space
    val status: String,        // WAITING | ACTIVE | FINISHED
    val resultWinner: String? = null,
    val resultReason: String? = null,
    val inviteCode: String? = null,
    val version: Long = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val playerColor: String = "WHITE"
)

@Entity(tableName = "chats", indices = [Index("chatId")])
data class ChatEntity(
    @PrimaryKey val chatId: String,
    val type: String,          // GAME | DIRECT
    val gameId: String? = null,
    val title: String,
    val lastMessageText: String? = null,
    val lastMessageAt: Long = 0,
    val unreadCount: Int = 0
)

@Entity(tableName = "messages", indices = [Index(value = ["chatId", "createdAt"])])
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val chatId: String,
    val serverId: String? = null,
    val clientMessageId: String,
    val isOutgoing: Boolean,
    val text: String? = null,
    val attachmentId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val status: String        // PENDING | SENDING | SENT | FAILED | READ
)
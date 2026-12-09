package com.example.chessclient.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Upsert suspend fun upsertChat(chat: ChatEntity)
    @Upsert suspend fun upsertChats(chats: List<ChatEntity>)
    @Query("SELECT * FROM chats ORDER BY lastMessageAt DESC") fun observeChats(): Flow<List<ChatEntity>>
    @Query("SELECT * FROM chats WHERE chatId = :id") suspend fun getChat(id: String): ChatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(m: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessagesIgnore(ms: List<MessageEntity>)

    /** Последние 100 сообщений на чат */
    @Query("SELECT * FROM (SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT 100) ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND serverId IS NOT NULL ORDER BY createdAt DESC LIMIT 1")
    suspend fun lastServerMessage(chatId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun pendingMessages(): List<MessageEntity>

    @Query("UPDATE messages SET status = :status WHERE localId = :localId")
    suspend fun updateStatus(localId: Long, status: String)

    @Query("UPDATE messages SET serverId = :serverId, status = 'SENT' WHERE localId = :localId")
    suspend fun markSent(localId: Long, serverId: String)

    @Query("UPDATE chats SET unreadCount = :count WHERE chatId = :chatId")
    suspend fun setUnread(chatId: String, count: Int)

    @Query("UPDATE chats SET lastMessageText = :text, lastMessageAt = :at WHERE chatId = :chatId")
    suspend fun updateLastMessage(chatId: String, text: String?, at: Long)
}
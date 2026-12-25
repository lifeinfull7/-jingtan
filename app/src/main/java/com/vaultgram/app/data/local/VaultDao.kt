package com.vaultgram.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ChatWithLastMessage(
    val id: String,
    val name: String,
    val emoji: String,
    val colorHex: Long,
    val description: String,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessageText: String?,
    val lastMessageType: String?,
    val lastMessageTime: Long?,
    val messageCount: Int
)

data class MessageSearchResult(
    val id: String,
    val chatId: String,
    val type: String,
    val text: String,
    val originalFileName: String?,
    val createdAt: Long,
    val chatName: String,
    val chatEmoji: String,
    val chatColorHex: Long
)

@Dao
interface VaultDao {

    @Query("""
        SELECT c.*,
               (SELECT m.text FROM messages m WHERE m.chatId = c.id ORDER BY m.createdAt DESC LIMIT 1) AS lastMessageText,
               (SELECT m.type FROM messages m WHERE m.chatId = c.id ORDER BY m.createdAt DESC LIMIT 1) AS lastMessageType,
               (SELECT m.createdAt FROM messages m WHERE m.chatId = c.id ORDER BY m.createdAt DESC LIMIT 1) AS lastMessageTime,
               (SELECT COUNT(*) FROM messages m WHERE m.chatId = c.id) AS messageCount
        FROM chats c
        ORDER BY c.pinned DESC, c.updatedAt DESC
    """)
    fun observeChatsWithSummary(): Flow<List<ChatWithLastMessage>>

    @Query("""
        SELECT m.id, m.chatId, m.type, m.text, m.originalFileName, m.createdAt,
               c.name AS chatName, c.emoji AS chatEmoji, c.colorHex AS chatColorHex
        FROM messages m
        INNER JOIN chats c ON m.chatId = c.id
        WHERE m.text LIKE '%' || :query || '%'
           OR IFNULL(m.originalFileName, '') LIKE '%' || :query || '%'
        ORDER BY m.createdAt DESC
        LIMIT 150
    """)
    fun searchMessages(query: String): Flow<List<MessageSearchResult>>

    @Query("SELECT * FROM chats ORDER BY pinned DESC, updatedAt DESC")
    suspend fun getAllChats(): List<ChatEntity>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatEntity?

    @Query("SELECT COUNT(*) FROM chats")
    suspend fun getChatCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChat(chat: ChatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChats(chats: List<ChatEntity>)

    @Update
    suspend fun updateChat(chat: ChatEntity)

    @Delete
    suspend fun deleteChat(chat: ChatEntity)

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId")
    suspend fun getMessagesForChat(chatId: String): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    suspend fun getAllMessages(): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE mediaFileName IS NOT NULL")
    suspend fun getMediaMessageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Delete
    suspend fun deleteMessage(message: MessageEntity)

    @Query("DELETE FROM messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM chats")
    suspend fun clearAllChats()
}

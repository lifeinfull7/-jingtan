package com.vaultgram.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String = "✉️",
    val colorHex: Long = 0xFFC86B3C,
    val description: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chatId"), Index("createdAt")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val type: String, // TEXT, IMAGE, VIDEO, FILE
    val text: String = "",
    val mediaFileName: String? = null,
    val originalFileName: String? = null,
    val mimeType: String? = null,
    val fileSize: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "")
    val editHistory: String = ""
) {
    fun editTimestamps(): List<Long> =
        if (editHistory.isBlank()) emptyList()
        else editHistory.split(",").mapNotNull { it.trim().toLongOrNull() }
}

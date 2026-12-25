package com.vaultgram.app.data.backup

import com.vaultgram.app.data.local.ChatEntity
import com.vaultgram.app.data.local.MessageEntity
import kotlinx.serialization.Serializable

@Serializable
data class VaultBackupManifest(
    val format: String = "VaultGramBackup",
    val version: String = "1.0.04",
    val exportedAt: Long = System.currentTimeMillis(),
    val chats: List<ChatEntity>,
    val messages: List<MessageEntity>
)

enum class RestoreMode {
    MERGE,
    OVERWRITE
}

data class StorageStats(
    val chatCount: Int = 0,
    val messageCount: Int = 0,
    val mediaCount: Int = 0,
    val totalMediaBytes: Long = 0L
)

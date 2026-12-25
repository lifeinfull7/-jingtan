package com.vaultgram.app.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.backup.StorageStats
import com.vaultgram.app.data.backup.VaultBackupManifest
import com.vaultgram.app.data.local.ChatEntity
import com.vaultgram.app.data.local.ChatWithLastMessage
import com.vaultgram.app.data.local.MessageEntity
import com.vaultgram.app.data.local.MessageSearchResult
import com.vaultgram.app.data.local.VaultDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class VaultRepository(
    private val context: Context,
    private val db: VaultDatabase
) {
    private val dao = db.vaultDao()
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    val mediaDir: File by lazy {
        File(context.filesDir, "vault_media").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getMediaFile(fileName: String): File = File(mediaDir, fileName)

    fun observeChats(): Flow<List<ChatWithLastMessage>> = dao.observeChatsWithSummary()

    fun observeMessages(chatId: String): Flow<List<MessageEntity>> = dao.observeMessages(chatId)

    fun searchMessages(query: String): Flow<List<MessageSearchResult>> = dao.searchMessages(query)

    suspend fun ensureWelcomeChat() = withContext(Dispatchers.IO) {
        if (dao.getChatCount() == 0) {
            val now = System.currentTimeMillis()
            val chatId = "welcome_vault"
            dao.upsertChat(
                ChatEntity(
                    id = chatId,
                    name = "使用指南",
                    emoji = "✉️",
                    colorHex = 0xFFC86B3C,
                    description = "纯离线本地聊天与原图原视频归档",
                    pinned = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertMessage(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    type = "TEXT",
                    text = "欢迎使用 电邮 v1.0.03！\n\n• 100% 纯离线：本应用未申请任何网络权限，数据仅存于本机。\n• 无限建群/聊天：点击右下角 + 号可无限创建本地聊天室，并可在顶栏或新建弹窗里设置默认建群图标。\n• 搜索已发送文字：支持首页全局搜索已发送文字直达原消息，也支持进入聊天后点击顶部放大镜精准定位。\n• 暖色护眼界面：默认暖色主题，点击顶栏明暗图标可一键切换暖色/深色模式。\n• 原图/原视频无损保存 & .vgram 全量本地备份恢复。",
                    createdAt = now
                )
            )
        }
    }

    suspend fun createChat(
        name: String,
        emoji: String,
        colorHex: Long,
        description: String
    ): ChatEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val chat = ChatEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            emoji = emoji.ifBlank { "✉️" },
            colorHex = colorHex,
            description = description.trim(),
            pinned = false,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertChat(chat)
        chat
    }

    suspend fun updateChat(
        chatId: String,
        name: String,
        emoji: String,
        colorHex: Long,
        description: String
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getChatById(chatId) ?: return@withContext
        dao.updateChat(
            existing.copy(
                name = name.trim(),
                emoji = emoji.ifBlank { "✉️" },
                colorHex = colorHex,
                description = description.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun togglePinChat(chatId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getChatById(chatId) ?: return@withContext
        dao.updateChat(existing.copy(pinned = !existing.pinned))
    }

    suspend fun deleteChat(chatId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getChatById(chatId) ?: return@withContext
        val msgs = dao.getMessagesForChat(chatId)
        msgs.forEach { msg ->
            msg.mediaFileName?.let { getMediaFile(it).delete() }
        }
        dao.deleteChat(existing)
    }

    suspend fun sendTextMessage(chatId: String, text: String) = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                type = "TEXT",
                text = trimmed,
                createdAt = now
            )
        )
        touchChat(chatId, now)
    }

    suspend fun sendMediaUris(
        chatId: String,
        uris: List<Uri>,
        caption: String = ""
    ) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        uris.forEachIndexed { index, uri ->
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val originalName = queryFileName(uri) ?: "file_${System.currentTimeMillis()}"
            val ext = originalName.substringAfterLast('.', "").take(10)
            val storedFileName = if (ext.isNotEmpty()) {
                "${UUID.randomUUID()}.$ext"
            } else {
                UUID.randomUUID().toString()
            }
            val targetFile = getMediaFile(storedFileName)

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return@forEachIndexed

            val type = when {
                mimeType.startsWith("image/") -> "IMAGE"
                mimeType.startsWith("video/") -> "VIDEO"
                else -> "FILE"
            }

            val now = System.currentTimeMillis() + index
            dao.insertMessage(
                MessageEntity(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    type = type,
                    text = if (index == 0) caption.trim() else "",
                    mediaFileName = storedFileName,
                    originalFileName = originalName,
                    mimeType = mimeType,
                    fileSize = targetFile.length(),
                    createdAt = now
                )
            )
            touchChat(chatId, now)
        }
    }

    suspend fun editMessage(message: MessageEntity, newText: String): Boolean =
        withContext(Dispatchers.IO) {
            val trimmed = newText.trim()
            if (message.type == "TEXT" && trimmed.isEmpty()) return@withContext false
            if (trimmed == message.text) return@withContext false
            val now = System.currentTimeMillis()
            val updatedHistory = if (message.editHistory.isBlank()) {
                now.toString()
            } else {
                "${message.editHistory},$now"
            }
            dao.updateMessage(
                message.copy(
                    text = trimmed,
                    editHistory = updatedHistory
                )
            )
            true
        }

    suspend fun deleteMessage(message: MessageEntity) = withContext(Dispatchers.IO) {
        message.mediaFileName?.let { getMediaFile(it).delete() }
        dao.deleteMessage(message)
    }

    suspend fun exportSingleMediaToUri(message: MessageEntity, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val fileName = message.mediaFileName ?: return@withContext false
            val src = getMediaFile(fileName)
            if (!src.exists()) return@withContext false
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(src).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: return@withContext false
            true
        }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val chats = dao.getAllChats()
        val messages = dao.getAllMessages()
        val mediaFiles = mediaDir.listFiles().orEmpty()
        val totalBytes = mediaFiles.sumOf { if (it.isFile) it.length() else 0L }
        StorageStats(
            chatCount = chats.size,
            messageCount = messages.size,
            mediaCount = dao.getMediaMessageCount(),
            totalMediaBytes = totalBytes
        )
    }

    /**
     * 将全部聊天、消息及无损原图/原视频打包导出为 .vgram 二进制归档文件
     */
    suspend fun exportBackupToUri(destUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val chats = dao.getAllChats()
            val messages = dao.getAllMessages()
            val manifest = VaultBackupManifest(
                chats = chats,
                messages = messages
            )
            val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)

            context.contentResolver.openOutputStream(destUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut, 64 * 1024)).use { zos ->
                    zos.putNextEntry(ZipEntry("manifest.json"))
                    zos.write(manifestBytes)
                    zos.closeEntry()

                    val referencedMedia = messages.mapNotNull { it.mediaFileName }.toSet()
                    val buffer = ByteArray(64 * 1024)
                    for (fileName in referencedMedia) {
                        val file = getMediaFile(fileName)
                        if (file.exists() && file.isFile) {
                            zos.putNextEntry(ZipEntry("media/$fileName"))
                            FileInputStream(file).use { fis ->
                                var read: Int
                                while (fis.read(buffer).also { read = it } != -1) {
                                    zos.write(buffer, 0, read)
                                }
                            }
                            zos.closeEntry()
                        }
                    }
                }
            } ?: error("无法写入目标备份文件")

            "备份成功：已导出 ${chats.size} 个聊天、${messages.size} 条消息"
        }
    }

    /**
     * 从 .vgram 归档文件恢复所有聊天与原始媒体文件
     */
    suspend fun restoreBackupFromUri(srcUri: Uri, mode: RestoreMode): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tempDir = File(context.cacheDir, "vgram_restore_${System.currentTimeMillis()}").apply {
                    mkdirs()
                }
                try {
                    var manifestText: String? = null
                    val extractedMediaDir = File(tempDir, "media").apply { mkdirs() }

                    context.contentResolver.openInputStream(srcUri)?.use { rawIn ->
                        ZipInputStream(BufferedInputStream(rawIn, 64 * 1024)).use { zis ->
                            var entry: ZipEntry? = zis.nextEntry
                            val buffer = ByteArray(64 * 1024)
                            while (entry != null) {
                                val entryName = entry.name
                                if (!entry.isDirectory) {
                                    if (entryName == "manifest.json") {
                                        manifestText = zis.readBytes().toString(Charsets.UTF_8)
                                    } else if (entryName.startsWith("media/")) {
                                        val safeName = File(entryName).name
                                        if (safeName.isNotBlank()) {
                                            val outFile = File(extractedMediaDir, safeName)
                                            FileOutputStream(outFile).use { fos ->
                                                var read: Int
                                                while (zis.read(buffer).also { read = it } != -1) {
                                                    fos.write(buffer, 0, read)
                                                }
                                            }
                                        }
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    } ?: error("无法读取备份文件")

                    val rawManifest = manifestText ?: error("无效的 .vgram 备份文件：缺少 manifest.json")
                    val manifest = json.decodeFromString<VaultBackupManifest>(rawManifest)

                    if (mode == RestoreMode.OVERWRITE) {
                        dao.clearAllMessages()
                        dao.clearAllChats()
                        mediaDir.listFiles()?.forEach { it.delete() }
                    }

                    extractedMediaDir.listFiles()?.forEach { srcFile ->
                        val destFile = getMediaFile(srcFile.name)
                        if (!destFile.exists() || mode == RestoreMode.OVERWRITE) {
                            srcFile.copyTo(destFile, overwrite = true)
                        }
                    }

                    dao.upsertChats(manifest.chats)
                    dao.insertMessages(manifest.messages)

                    val modeLabel = if (mode == RestoreMode.OVERWRITE) "覆盖恢复" else "合并导入"
                    "${modeLabel}成功：${manifest.chats.size} 个聊天、${manifest.messages.size} 条消息"
                } finally {
                    tempDir.deleteRecursively()
                }
            }
        }

    private suspend fun touchChat(chatId: String, timestamp: Long) {
        val chat = dao.getChatById(chatId) ?: return
        dao.updateChat(chat.copy(updatedAt = timestamp))
    }

    private fun queryFileName(uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}

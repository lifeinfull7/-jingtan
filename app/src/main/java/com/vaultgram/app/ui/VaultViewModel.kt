package com.vaultgram.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vaultgram.app.VaultGramApp
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.backup.StorageStats
import com.vaultgram.app.data.local.ChatWithLastMessage
import com.vaultgram.app.data.local.MessageEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as VaultGramApp).repository

    val chats: StateFlow<List<ChatWithLastMessage>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    val currentMessages: StateFlow<List<MessageEntity>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(emptyList()) else repo.observeMessages(chatId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _stats = MutableStateFlow(StorageStats())
    val stats: StateFlow<StorageStats> = _stats.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureWelcomeChat()
            refreshStats()
        }
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
    }

    fun getMediaFile(fileName: String): File = repo.getMediaFile(fileName)

    fun refreshStats() {
        viewModelScope.launch {
            _stats.value = repo.getStorageStats()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun createChat(name: String, emoji: String, colorHex: Long, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repo.createChat(name, emoji, colorHex, description)
            _selectedChatId.value = created.id
            refreshStats()
        }
    }

    fun updateChat(chatId: String, name: String, emoji: String, colorHex: Long, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.updateChat(chatId, name, emoji, colorHex, description)
        }
    }

    fun togglePin(chatId: String) {
        viewModelScope.launch {
            repo.togglePinChat(chatId)
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            if (_selectedChatId.value == chatId) {
                _selectedChatId.value = null
            }
            repo.deleteChat(chatId)
            refreshStats()
        }
    }

    fun sendText(text: String) {
        val chatId = _selectedChatId.value ?: return
        viewModelScope.launch {
            repo.sendTextMessage(chatId, text)
            refreshStats()
        }
    }

    fun sendMedia(uris: List<Uri>, caption: String = "") {
        val chatId = _selectedChatId.value ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repo.sendMediaUris(chatId, uris, caption)
                refreshStats()
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteMessage(message: MessageEntity) {
        viewModelScope.launch {
            repo.deleteMessage(message)
            refreshStats()
        }
    }

    fun saveMediaToDevice(message: MessageEntity, destUri: Uri) {
        viewModelScope.launch {
            val ok = repo.exportSingleMediaToUri(message, destUri)
            _statusBanner.value = if (ok) "原文件已保存到本机" else "保存失败"
        }
    }

    fun exportBackup(destUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.exportBackupToUri(destUri)
            _isBusy.value = false
            _statusBanner.value = result.fold(
                onSuccess = { it },
                onFailure = { "备份失败：${it.message}" }
            )
        }
    }

    fun restoreBackup(srcUri: Uri, mode: RestoreMode) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.restoreBackupFromUri(srcUri, mode)
            _isBusy.value = false
            if (mode == RestoreMode.OVERWRITE) {
                _selectedChatId.value = null
            }
            refreshStats()
            _statusBanner.value = result.fold(
                onSuccess = { it },
                onFailure = { "恢复失败：${it.message}" }
            )
        }
    }
}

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
import com.vaultgram.app.data.local.MessageSearchResult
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

    private val app = application as VaultGramApp
    private val repo = app.repository
    private val prefs = app.preferences

    val chats: StateFlow<List<ChatWithLastMessage>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    val currentMessages: StateFlow<List<MessageEntity>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(emptyList()) else repo.observeMessages(chatId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    val globalMessageSearchResults: StateFlow<List<MessageSearchResult>> = _globalSearchQuery
        .flatMapLatest { q ->
            val trimmed = q.trim()
            if (trimmed.isEmpty()) flowOf(emptyList()) else repo.searchMessages(trimmed)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pendingFocusMessageId = MutableStateFlow<String?>(null)
    val pendingFocusMessageId: StateFlow<String?> = _pendingFocusMessageId.asStateFlow()

    private val _pendingInChatQuery = MutableStateFlow<String?>(null)
    val pendingInChatQuery: StateFlow<String?> = _pendingInChatQuery.asStateFlow()

    private val _isWarmTheme = MutableStateFlow(prefs.isWarmTheme())
    val isWarmTheme: StateFlow<Boolean> = _isWarmTheme.asStateFlow()

    private val _defaultGroupEmoji = MutableStateFlow(prefs.getDefaultGroupEmoji())
    val defaultGroupEmoji: StateFlow<String> = _defaultGroupEmoji.asStateFlow()

    private val _defaultGroupColor = MutableStateFlow(prefs.getDefaultGroupColor())
    val defaultGroupColor: StateFlow<Long> = _defaultGroupColor.asStateFlow()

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
        if (chatId == null) {
            _pendingFocusMessageId.value = null
            _pendingInChatQuery.value = null
        }
    }

    fun openChatFromSearch(chatId: String, messageId: String, keyword: String) {
        _pendingFocusMessageId.value = messageId
        _pendingInChatQuery.value = keyword.trim()
        _selectedChatId.value = chatId
    }

    fun consumePendingFocus() {
        _pendingFocusMessageId.value = null
    }

    fun consumePendingInChatQuery() {
        _pendingInChatQuery.value = null
    }

    fun updateGlobalSearchQuery(query: String) {
        _globalSearchQuery.value = query
    }

    fun toggleTheme() {
        val next = !_isWarmTheme.value
        _isWarmTheme.value = next
        prefs.setWarmTheme(next)
        _statusBanner.value = if (next) "已切换为暖色护眼界面" else "已切换为深色夜间界面"
    }

    fun updateDefaultGroupIcon(emoji: String, colorHex: Long) {
        val safeEmoji = emoji.trim().ifBlank { "✉️" }
        prefs.setDefaultGroupIcon(safeEmoji, colorHex)
        _defaultGroupEmoji.value = safeEmoji
        _defaultGroupColor.value = colorHex
        _statusBanner.value = "默认建群图标已设为 $safeEmoji"
    }

    fun getMediaFile(fileName: String): File = repo.getMediaFile(fileName)

    fun refreshStats() {
        viewModelScope.launch {
            _stats.value = repo.getStorageStats()
        }
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun createChat(
        name: String,
        emoji: String,
        colorHex: Long,
        description: String,
        saveAsDefault: Boolean = false
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (saveAsDefault) {
                val safeEmoji = emoji.trim().ifBlank { "✉️" }
                prefs.setDefaultGroupIcon(safeEmoji, colorHex)
                _defaultGroupEmoji.value = safeEmoji
                _defaultGroupColor.value = colorHex
            }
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

    fun editMessage(message: MessageEntity, newText: String) {
        viewModelScope.launch {
            val edited = repo.editMessage(message, newText)
            if (edited) {
                _statusBanner.value = "消息已更新"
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

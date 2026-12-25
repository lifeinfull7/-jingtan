package com.vaultgram.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vaultgram.app.BuildConfig
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.local.ChatWithLastMessage
import com.vaultgram.app.data.local.MessageEntity
import com.vaultgram.app.data.local.MessageSearchResult
import com.vaultgram.app.ui.theme.LocalVaultPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultGramAppRoot(viewModel: VaultViewModel) {
    val chats by viewModel.chats.collectAsState()
    val selectedChatId by viewModel.selectedChatId.collectAsState()
    val messages by viewModel.currentMessages.collectAsState()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsState()
    val globalMessageResults by viewModel.globalMessageSearchResults.collectAsState()
    val pendingFocusMessageId by viewModel.pendingFocusMessageId.collectAsState()
    val pendingInChatQuery by viewModel.pendingInChatQuery.collectAsState()
    val isWarmTheme by viewModel.isWarmTheme.collectAsState()
    val defaultGroupEmoji by viewModel.defaultGroupEmoji.collectAsState()
    val defaultGroupColor by viewModel.defaultGroupColor.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateChatDialog by remember { mutableStateOf(false) }
    var showDefaultIconDialog by remember { mutableStateOf(false) }
    var editingChat by remember { mutableStateOf<ChatWithLastMessage?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingRestoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var pendingSaveMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var viewerMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var detailsMessage by remember { mutableStateOf<MessageEntity?>(null) }
    val context = LocalContext.current

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.restoreBackup(uri, pendingRestoreMode)
    }

    val saveMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val msg = pendingSaveMessage
        if (uri != null && msg != null) {
            viewModel.saveMediaToDevice(msg, uri)
        }
        pendingSaveMessage = null
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.sendMedia(uris)
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    val activeChat = chats.firstOrNull { it.id == selectedChatId }

    BackHandler(enabled = activeChat != null) {
        viewModel.selectChat(null)
    }

    if (activeChat == null) {
        ChatListScreen(
            chats = chats,
            searchQuery = globalSearchQuery,
            onSearchQueryChange = { viewModel.updateGlobalSearchQuery(it) },
            messageSearchResults = globalMessageResults,
            onMessageResultClick = { res ->
                viewModel.openChatFromSearch(res.chatId, res.id, globalSearchQuery)
            },
            isWarmTheme = isWarmTheme,
            onToggleTheme = { viewModel.toggleTheme() },
            defaultGroupEmoji = defaultGroupEmoji,
            defaultGroupColor = defaultGroupColor,
            onDefaultIconClick = { showDefaultIconDialog = true },
            statsText = "${stats.chatCount} 个聊天 · ${stats.mediaCount} 个媒体 · ${formatBytes(stats.totalMediaBytes)}",
            isBusy = isBusy,
            snackbarHostState = snackbarHostState,
            onSelectChat = { viewModel.selectChat(it.id) },
            onCreateChatClick = { showCreateChatDialog = true },
            onBackupClick = {
                viewModel.refreshStats()
                showBackupDialog = true
            },
            onPinChat = { viewModel.togglePin(it.id) },
            onEditChat = { editingChat = it },
            onDeleteChat = { viewModel.deleteChat(it.id) }
        )
    } else {
        ChatDetailScreen(
            chat = activeChat,
            messages = messages,
            pendingFocusMessageId = pendingFocusMessageId,
            pendingInChatQuery = pendingInChatQuery,
            onConsumePendingFocus = { viewModel.consumePendingFocus() },
            onConsumePendingInChatQuery = { viewModel.consumePendingInChatQuery() },
            isBusy = isBusy,
            snackbarHostState = snackbarHostState,
            getMediaFile = { viewModel.getMediaFile(it) },
            onBack = { viewModel.selectChat(null) },
            onSendText = { viewModel.sendText(it) },
            onAttachMedia = {
                pickMediaLauncher.launch(arrayOf("image/*", "video/*", "*/*"))
            },
            onOpenMedia = { viewerMessage = it },
            onDownloadMedia = { msg ->
                pendingSaveMessage = msg
                saveMediaLauncher.launch(msg.originalFileName ?: "vaultgram_media")
            },
            onCopyMessage = { msg ->
                val content = msg.text.ifBlank { msg.originalFileName.orEmpty() }
                if (content.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("电邮消息", content))
                    viewModel.showBanner(if (msg.text.isNotBlank()) "已复制到剪贴板" else "已复制文件名")
                }
            },
            onEditMessage = { editingMessage = it },
            onShareMessage = { msg ->
                shareMessageViaSystem(
                    context = context,
                    message = msg,
                    mediaFile = msg.mediaFileName?.let { viewModel.getMediaFile(it) },
                    onError = { err -> viewModel.showBanner(err) }
                )
            },
            onShowMessageDetails = { detailsMessage = it },
            onDeleteMessage = { viewModel.deleteMessage(it) },
            onEditChat = { editingChat = activeChat }
        )
    }

    if (showCreateChatDialog) {
        ChatEditorDialog(
            title = "新建本地聊天 / 群组",
            initialEmoji = defaultGroupEmoji,
            initialColor = defaultGroupColor,
            showSetAsDefaultOption = true,
            onDismiss = { showCreateChatDialog = false },
            onConfirm = { name, emoji, colorHex, desc, saveAsDefault ->
                viewModel.createChat(name, emoji, colorHex, desc, saveAsDefault)
                showCreateChatDialog = false
            }
        )
    }

    if (showDefaultIconDialog) {
        DefaultGroupIconDialog(
            currentEmoji = defaultGroupEmoji,
            currentColor = defaultGroupColor,
            onDismiss = { showDefaultIconDialog = false },
            onSave = { emoji, colorHex ->
                viewModel.updateDefaultGroupIcon(emoji, colorHex)
            }
        )
    }

    editingChat?.let { target ->
        ChatEditorDialog(
            title = "编辑聊天信息",
            initialName = target.name,
            initialEmoji = target.emoji,
            initialColor = target.colorHex,
            initialDescription = target.description,
            showSetAsDefaultOption = false,
            onDismiss = { editingChat = null },
            onConfirm = { name, emoji, colorHex, desc, _ ->
                viewModel.updateChat(target.id, name, emoji, colorHex, desc)
                editingChat = null
            }
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            stats = stats,
            onDismiss = { showBackupDialog = false },
            onExportClick = {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                exportBackupLauncher.launch("DianYou_v${BuildConfig.VERSION_NAME}_$stamp.vgram")
            },
            onRestoreClick = { mode ->
                pendingRestoreMode = mode
                importBackupLauncher.launch(arrayOf("*/*"))
            }
        )
    }

    viewerMessage?.let { msg ->
        val fileName = msg.mediaFileName
        if (fileName != null) {
            MediaViewerDialog(
                message = msg,
                file = viewModel.getMediaFile(fileName),
                onDismiss = { viewerMessage = null },
                onDownloadOriginal = {
                    pendingSaveMessage = msg
                    saveMediaLauncher.launch(msg.originalFileName ?: "vaultgram_media")
                }
            )
        }
    }

    editingMessage?.let { msg ->
        EditMessageDialog(
            message = msg,
            onDismiss = { editingMessage = null },
            onConfirm = { newText ->
                viewModel.editMessage(msg, newText)
                editingMessage = null
            }
        )
    }

    detailsMessage?.let { msg ->
        MessageDetailsDialog(
            message = msg,
            onDismiss = { detailsMessage = null }
        )
    }
}

private fun shareMessageViaSystem(
    context: Context,
    message: MessageEntity,
    mediaFile: java.io.File?,
    onError: (String) -> Unit
) {
    runCatching {
        val intent = if (mediaFile != null && mediaFile.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                mediaFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = message.mimeType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (message.text.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, message.text)
                }
                clipData = ClipData.newRawUri(message.originalFileName ?: "media", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message.text)
            }
        }
        val chooser = Intent.createChooser(intent, "分享消息").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        onError("无法调起系统分享：${it.message ?: "未知错误"}")
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatListScreen(
    chats: List<ChatWithLastMessage>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    messageSearchResults: List<MessageSearchResult>,
    onMessageResultClick: (MessageSearchResult) -> Unit,
    isWarmTheme: Boolean,
    onToggleTheme: () -> Unit,
    defaultGroupEmoji: String,
    defaultGroupColor: Long,
    onDefaultIconClick: () -> Unit,
    statsText: String,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectChat: (ChatWithLastMessage) -> Unit,
    onCreateChatClick: () -> Unit,
    onBackupClick: () -> Unit,
    onPinChat: (ChatWithLastMessage) -> Unit,
    onEditChat: (ChatWithLastMessage) -> Unit,
    onDeleteChat: (ChatWithLastMessage) -> Unit
) {
    val palette = LocalVaultPalette.current
    var deleteCandidate by remember { mutableStateOf<ChatWithLastMessage?>(null) }

    val filteredChats = remember(chats, searchQuery) {
        if (searchQuery.isBlank()) chats
        else chats.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = palette.bgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = palette.bgSurface),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "电邮",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "v${BuildConfig.VERSION_NAME}",
                                color = palette.accent,
                                fontSize = 11.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = palette.offlineGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "纯离线 · $statsText",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    // 设置默认建群图标按钮
                    Box(
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(defaultGroupColor))
                            .clickable(onClick = onDefaultIconClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(defaultGroupEmoji, fontSize = 15.sp)
                    }
                    // 暖色 / 深色界面一键切换
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isWarmTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isWarmTheme) "切换深色界面" else "切换暖色界面",
                            tint = palette.accent
                        )
                    }
                    // 备份与恢复
                    IconButton(onClick = onBackupClick) {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = "备份与恢复",
                            tint = palette.accent
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateChatClick,
                containerColor = palette.accent,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "新建聊天")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.accent
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "搜索聊天名称或已发送的文字...",
                        color = palette.textSecondary,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "清空搜索", tint = palette.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                if (searchQuery.isNotBlank() && filteredChats.isNotEmpty()) {
                    item(key = "header_chats") {
                        Text(
                            text = "匹配的聊天 / 群组 (${filteredChats.size})",
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                items(filteredChats, key = { it.id }) { chat ->
                    var menuExpanded by remember { mutableStateOf(false) }

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onSelectChat(chat) },
                                    onLongClick = { menuExpanded = true }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(chat.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(chat.emoji, fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (chat.pinned) {
                                            Icon(
                                                Icons.Default.PushPin,
                                                contentDescription = "已置顶",
                                                tint = palette.accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = chat.name,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatTime(chat.lastMessageTime ?: chat.updatedAt),
                                        color = palette.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                val preview = when (chat.lastMessageType) {
                                    "IMAGE" -> "[原图] ${chat.lastMessageText.orEmpty()}"
                                    "VIDEO" -> "[原视频] ${chat.lastMessageText.orEmpty()}"
                                    "FILE" -> "[原文件] ${chat.lastMessageText.orEmpty()}"
                                    else -> chat.lastMessageText?.ifBlank { chat.description }
                                        ?: chat.description.ifBlank { "暂无消息，点击开始记录" }
                                }
                                Text(
                                    text = preview,
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (chat.pinned) "取消置顶" else "置顶聊天") },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onPinChat(chat)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("编辑名称/图标") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditChat(chat)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("删除聊天", color = palette.dangerRed) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = palette.dangerRed)
                                },
                                onClick = {
                                    menuExpanded = false
                                    deleteCandidate = chat
                                }
                            )
                        }
                    }
                    HorizontalDivider(
                        color = palette.divider.copy(alpha = 0.45f),
                        modifier = Modifier.padding(start = 76.dp, end = 14.dp)
                    )
                }

                // 全局已发送文字搜索结果
                if (searchQuery.isNotBlank()) {
                    item(key = "header_messages") {
                        Text(
                            text = "匹配的已发送文字 (${messageSearchResults.size})",
                            color = palette.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    if (messageSearchResults.isEmpty()) {
                        item(key = "empty_messages") {
                            Text(
                                text = "未找到包含「$searchQuery」的已发送消息",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        items(messageSearchResults, key = { "search_${it.id}" }) { result ->
                            val displayContent = result.text.ifBlank {
                                result.originalFileName ?: "[媒体文件]"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMessageResultClick(result) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(result.chatColorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(result.chatEmoji, fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = result.chatName,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatTime(result.createdAt),
                                            color = palette.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = highlightKeyword(
                                            text = displayContent,
                                            query = searchQuery,
                                            highlightBg = palette.highlightBg,
                                            highlightFg = palette.highlightFg
                                        ),
                                        color = palette.textSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = palette.divider.copy(alpha = 0.45f),
                                modifier = Modifier.padding(start = 66.dp, end = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = palette.bgSurface,
            title = { Text("删除「${target.name}」？", color = palette.textPrimary) },
            text = { Text("该聊天室内的所有文字及本地原图、原视频将被永久移除。", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChat(target)
                    deleteCandidate = null
                }) {
                    Text("确认删除", color = palette.dangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("取消", color = palette.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatDetailScreen(
    chat: ChatWithLastMessage,
    messages: List<MessageEntity>,
    pendingFocusMessageId: String?,
    pendingInChatQuery: String?,
    onConsumePendingFocus: () -> Unit,
    onConsumePendingInChatQuery: () -> Unit,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    getMediaFile: (String) -> java.io.File,
    onBack: () -> Unit,
    onSendText: (String) -> Unit,
    onAttachMedia: () -> Unit,
    onOpenMedia: (MessageEntity) -> Unit,
    onDownloadMedia: (MessageEntity) -> Unit,
    onCopyMessage: (MessageEntity) -> Unit,
    onEditMessage: (MessageEntity) -> Unit,
    onShareMessage: (MessageEntity) -> Unit,
    onShowMessageDetails: (MessageEntity) -> Unit,
    onDeleteMessage: (MessageEntity) -> Unit,
    onEditChat: () -> Unit
) {
    val palette = LocalVaultPalette.current
    var inputText by remember { mutableStateOf("") }
    var isSearchingInChat by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var currentMatchCursor by remember { mutableIntStateOf(0) }
    var focusedMessageId by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val matchingIndices = remember(messages, inChatQuery) {
        val q = inChatQuery.trim()
        if (q.isEmpty()) emptyList()
        else messages.mapIndexedNotNull { idx, msg ->
            val hitText = msg.text.contains(q, ignoreCase = true)
            val hitFile = msg.originalFileName?.contains(q, ignoreCase = true) == true
            if (hitText || hitFile) idx else null
        }
    }

    LaunchedEffect(pendingInChatQuery) {
        if (!pendingInChatQuery.isNullOrBlank()) {
            isSearchingInChat = true
            inChatQuery = pendingInChatQuery
            onConsumePendingInChatQuery()
        }
    }

    LaunchedEffect(messages, pendingFocusMessageId) {
        if (pendingFocusMessageId != null && messages.isNotEmpty()) {
            val targetIdx = messages.indexOfFirst { it.id == pendingFocusMessageId }
            if (targetIdx >= 0) {
                focusedMessageId = pendingFocusMessageId
                val matchPos = matchingIndices.indexOf(targetIdx)
                if (matchPos >= 0) currentMatchCursor = matchPos
                listState.animateScrollToItem(targetIdx)
                onConsumePendingFocus()
            }
        }
    }

    LaunchedEffect(matchingIndices) {
        if (matchingIndices.isNotEmpty()) {
            if (focusedMessageId == null) {
                currentMatchCursor = matchingIndices.lastIndex
                val idx = matchingIndices[currentMatchCursor]
                focusedMessageId = messages[idx].id
                listState.animateScrollToItem(idx)
            } else {
                val existingPos = matchingIndices.indexOfFirst { messages[it].id == focusedMessageId }
                if (existingPos >= 0) {
                    currentMatchCursor = existingPos
                } else {
                    currentMatchCursor = matchingIndices.lastIndex
                    val idx = matchingIndices[currentMatchCursor]
                    focusedMessageId = messages[idx].id
                    listState.animateScrollToItem(idx)
                }
            }
        } else {
            currentMatchCursor = 0
            if (inChatQuery.isBlank()) focusedMessageId = null
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && !isSearchingInChat && pendingFocusMessageId == null) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = palette.bgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = palette.bgSurface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = palette.textPrimary
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(chat.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(chat.emoji, fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = chat.name,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${messages.size} 条本地记录 · 离线存储",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isSearchingInChat) {
                                isSearchingInChat = false
                                inChatQuery = ""
                                focusedMessageId = null
                            } else {
                                isSearchingInChat = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isSearchingInChat) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "搜索聊天记录",
                            tint = if (isSearchingInChat) palette.accent else palette.textSecondary
                        )
                    }
                    IconButton(onClick = onEditChat) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑群组", tint = palette.textSecondary)
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgSurface)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onAttachMedia) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "发送原图/原视频/文件",
                        tint = palette.accent
                    )
                }
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "输入消息或点击曲别针发原图/原视频...",
                            color = palette.textSecondary,
                            fontSize = 14.sp
                        )
                    },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = palette.bgInput,
                        unfocusedContainerColor = palette.bgInput,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "发送",
                        tint = if (inputText.isNotBlank()) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = palette.accent)
            }

            if (isSearchingInChat) {
                var jumpTrigger by remember { mutableIntStateOf(0) }
                LaunchedEffect(jumpTrigger) {
                    if (jumpTrigger > 0 && matchingIndices.isNotEmpty()) {
                        val idx = matchingIndices[currentMatchCursor.coerceIn(0, matchingIndices.lastIndex)]
                        focusedMessageId = messages[idx].id
                        listState.animateScrollToItem(idx)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inChatQuery,
                        onValueChange = {
                            inChatQuery = it
                            focusedMessageId = null
                        },
                        placeholder = {
                            Text("搜索本聊天已发送文字...", color = palette.textSecondary, fontSize = 13.sp)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (matchingIndices.isEmpty()) "0/0"
                        else "${currentMatchCursor + 1}/${matchingIndices.size}",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                    IconButton(
                        enabled = matchingIndices.isNotEmpty(),
                        onClick = {
                            currentMatchCursor = if (currentMatchCursor > 0) currentMatchCursor - 1
                            else matchingIndices.lastIndex
                            jumpTrigger++
                        }
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "上一条匹配",
                            tint = if (matchingIndices.isNotEmpty()) palette.accent else palette.textSecondary
                        )
                    }
                    IconButton(
                        enabled = matchingIndices.isNotEmpty(),
                        onClick = {
                            currentMatchCursor = if (currentMatchCursor < matchingIndices.lastIndex) currentMatchCursor + 1
                            else 0
                            jumpTrigger++
                        }
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "下一条匹配",
                            tint = if (matchingIndices.isNotEmpty()) palette.accent else palette.textSecondary
                        )
                    }
                }
                HorizontalDivider(color = palette.divider)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isFocusedMatch = isSearchingInChat && focusedMessageId == msg.id
                    val bubbleShape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 90.dp, max = 300.dp)
                                    .clip(bubbleShape)
                                    .background(palette.bgBubbleOut)
                                    .then(
                                        if (isFocusedMatch) Modifier.border(2.dp, palette.accent, bubbleShape)
                                        else Modifier
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (msg.type == "IMAGE" || msg.type == "VIDEO") {
                                                onOpenMedia(msg)
                                            } else if (msg.type == "FILE") {
                                                onDownloadMedia(msg)
                                            }
                                        },
                                        onLongClick = { menuOpen = true }
                                    )
                                    .padding(8.dp)
                            ) {
                                val mediaFile = msg.mediaFileName?.let { getMediaFile(it) }

                                if (msg.type == "IMAGE" && mediaFile != null) {
                                    AsyncImage(
                                        model = mediaFile,
                                        contentDescription = msg.originalFileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(210.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "原图 · ${formatBytes(msg.fileSize)}",
                                        color = palette.textSecondary,
                                        fontSize = 10.sp
                                    )
                                } else if (msg.type == "VIDEO" && mediaFile != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = mediaFile,
                                            contentDescription = msg.originalFileName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.6f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                contentDescription = "播放视频",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = highlightKeyword(
                                            text = "原视频 · ${msg.originalFileName ?: ""} (${formatBytes(msg.fileSize)})",
                                            query = if (isSearchingInChat) inChatQuery else "",
                                            highlightBg = palette.highlightBg,
                                            highlightFg = palette.highlightFg
                                        ),
                                        color = palette.textSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (msg.type == "FILE") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.bgFileCard)
                                            .padding(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.InsertDriveFile,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = highlightKeyword(
                                                    text = msg.originalFileName ?: "未命名文件",
                                                    query = if (isSearchingInChat) inChatQuery else "",
                                                    highlightBg = palette.highlightBg,
                                                    highlightFg = palette.highlightFg
                                                ),
                                                color = palette.textPrimary,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatBytes(msg.fileSize),
                                                color = palette.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                if (msg.text.isNotBlank()) {
                                    if (msg.mediaFileName != null) Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = highlightKeyword(
                                            text = msg.text,
                                            query = if (isSearchingInChat) inChatQuery else "",
                                            highlightBg = palette.highlightBg,
                                            highlightFg = palette.highlightFg
                                        ),
                                        color = palette.textPrimary,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp
                                    )
                                }

                                Text(
                                    text = formatTime(msg.createdAt),
                                    color = palette.timeText,
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .padding(top = 3.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                if (msg.text.isNotBlank() || !msg.originalFileName.isNullOrBlank()) {
                                    DropdownMenuItem(
                                        text = { Text("复制") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            onCopyMessage(msg)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("编辑") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onEditMessage(msg)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("分享") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onShareMessage(msg)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("信息详情") },
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onShowMessageDetails(msg)
                                    }
                                )
                                if (msg.mediaFileName != null) {
                                    DropdownMenuItem(
                                        text = { Text("保存原文件到手机") },
                                        leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            onDownloadMedia(msg)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("删除消息", color = palette.dangerRed) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = palette.dangerRed)
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDeleteMessage(msg)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

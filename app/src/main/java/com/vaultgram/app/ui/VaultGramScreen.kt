package com.vaultgram.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vaultgram.app.BuildConfig
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.local.ChatWithLastMessage
import com.vaultgram.app.data.local.MessageEntity
import com.vaultgram.app.ui.theme.AccentBlue
import com.vaultgram.app.ui.theme.BgBubbleOut
import com.vaultgram.app.ui.theme.BgDeep
import com.vaultgram.app.ui.theme.BgSurface
import com.vaultgram.app.ui.theme.DangerRed
import com.vaultgram.app.ui.theme.OfflineGreen
import com.vaultgram.app.ui.theme.TextPrimary
import com.vaultgram.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultGramAppRoot(viewModel: VaultViewModel) {
    val chats by viewModel.chats.collectAsState()
    val selectedChatId by viewModel.selectedChatId.collectAsState()
    val messages by viewModel.currentMessages.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateChatDialog by remember { mutableStateOf(false) }
    var editingChat by remember { mutableStateOf<ChatWithLastMessage?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingRestoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var pendingSaveMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var viewerMessage by remember { mutableStateOf<MessageEntity?>(null) }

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
            onDeleteMessage = { viewModel.deleteMessage(it) },
            onEditChat = { editingChat = activeChat }
        )
    }

    if (showCreateChatDialog) {
        ChatEditorDialog(
            title = "新建本地聊天 / 群组",
            onDismiss = { showCreateChatDialog = false },
            onConfirm = { name, emoji, colorHex, desc ->
                viewModel.createChat(name, emoji, colorHex, desc)
                showCreateChatDialog = false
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
            onDismiss = { editingChat = null },
            onConfirm = { name, emoji, colorHex, desc ->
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
                exportBackupLauncher.launch("VaultGram_v${BuildConfig.VERSION_NAME}_$stamp.vgram")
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatListScreen(
    chats: List<ChatWithLastMessage>,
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
    var searchQuery by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<ChatWithLastMessage?>(null) }

    val filtered = remember(chats, searchQuery) {
        if (searchQuery.isBlank()) chats
        else chats.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = BgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgSurface),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "VaultGram 密匣",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "v${BuildConfig.VERSION_NAME}",
                                color = AccentBlue,
                                fontSize = 11.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = OfflineGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "纯离线 · $statsText",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onBackupClick) {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = "备份与恢复",
                            tint = AccentBlue
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateChatClick,
                containerColor = AccentBlue,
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
                    color = AccentBlue
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜索本地聊天或群组...", color = TextSecondary, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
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
                items(filtered, key = { it.id }) { chat ->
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
                                                tint = AccentBlue,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = chat.name,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatTime(chat.lastMessageTime ?: chat.updatedAt),
                                        color = TextSecondary,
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
                                    color = TextSecondary,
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
                                text = { Text("删除聊天", color = DangerRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = DangerRed) },
                                onClick = {
                                    menuExpanded = false
                                    deleteCandidate = chat
                                }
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
            containerColor = BgSurface,
            title = { Text("删除「${target.name}」？", color = TextPrimary) },
            text = { Text("该聊天室内的所有文字及本地原图、原视频将被永久移除。", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChat(target)
                    deleteCandidate = null
                }) {
                    Text("确认删除", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("取消", color = TextSecondary)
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
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    getMediaFile: (String) -> java.io.File,
    onBack: () -> Unit,
    onSendText: (String) -> Unit,
    onAttachMedia: () -> Unit,
    onOpenMedia: (MessageEntity) -> Unit,
    onDownloadMedia: (MessageEntity) -> Unit,
    onDeleteMessage: (MessageEntity) -> Unit,
    onEditChat: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = BgDeep,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgSurface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextPrimary)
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
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${messages.size} 条本地记录 · 离线存储",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onEditChat) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑群组", tint = TextSecondary)
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgSurface)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onAttachMedia) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "发送原图/原视频/文件",
                        tint = AccentBlue
                    )
                }
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("输入消息或点击曲别针发原图/原视频...", color = TextSecondary, fontSize = 14.sp) },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = BgDeep,
                        unfocusedContainerColor = BgDeep,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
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
                        tint = if (inputText.isNotBlank()) AccentBlue else TextSecondary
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
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AccentBlue)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    var menuOpen by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 90.dp, max = 300.dp)
                                    .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                                    .background(BgBubbleOut)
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
                                        color = TextSecondary,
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
                                        text = "原视频 · ${msg.originalFileName ?: ""} (${formatBytes(msg.fileSize)})",
                                        color = TextSecondary,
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
                                            .background(BgDeep.copy(alpha = 0.45f))
                                            .padding(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.InsertDriveFile,
                                            contentDescription = null,
                                            tint = AccentBlue,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.originalFileName ?: "未命名文件",
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatBytes(msg.fileSize),
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                if (msg.text.isNotBlank()) {
                                    if (msg.mediaFileName != null) Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = msg.text,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp
                                    )
                                }

                                Text(
                                    text = formatTime(msg.createdAt),
                                    color = Color(0xFFA6C4DE),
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
                                    text = { Text("删除消息", color = DangerRed) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = DangerRed) },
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

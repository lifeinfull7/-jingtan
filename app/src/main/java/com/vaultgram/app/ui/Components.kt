package com.vaultgram.app.ui

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.backup.StorageStats
import com.vaultgram.app.data.local.MessageEntity
import com.vaultgram.app.ui.theme.LocalVaultPalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PresetEmojis = listOf(
    "✉️", "🔒", "💬", "📸", "🎬", "📝",
    "💡", "📁", "🛡️", "🌟", "🔖", "🏡"
)

val PresetColors = listOf(
    0xFFC86B3C, 0xFFD97706, 0xFF2AABEE, 0xFF10B981,
    0xFF8B5CF6, 0xFFEC4899, 0xFFEF4444, 0xFF06B6D4
)

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatFullDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy年MM月dd日 HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun highlightKeyword(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val lowerText = text.lowercase(Locale.getDefault())
    val lowerQuery = q.lowercase(Locale.getDefault())
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val matchIndex = lowerText.indexOf(lowerQuery, cursor)
            if (matchIndex < 0) {
                append(text.substring(cursor))
                break
            }
            if (matchIndex > cursor) {
                append(text.substring(cursor, matchIndex))
            }
            withStyle(
                SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append(text.substring(matchIndex, matchIndex + q.length))
            }
            cursor = matchIndex + q.length
        }
    }
}

@Composable
private fun IconAndColorPickerSection(
    emoji: String,
    onEmojiChange: (String) -> Unit,
    colorHex: Long,
    onColorChange: (Long) -> Unit
) {
    val palette = LocalVaultPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji.ifBlank { "✉️" }, fontSize = 22.sp)
            }
            OutlinedTextField(
                value = emoji,
                onValueChange = { input ->
                    if (input.length <= 4) onEmojiChange(input)
                },
                label = { Text("自定义图标 / 汉字") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text("预设图标", color = palette.textSecondary, fontSize = 12.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetEmojis.chunked(6).forEach { rowEmojis ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rowEmojis.forEach { e ->
                        val selected = emoji == e
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) palette.accent.copy(alpha = 0.25f) else palette.bgDeep
                                )
                                .then(
                                    if (selected) Modifier.border(1.5.dp, palette.accent, CircleShape)
                                    else Modifier
                                )
                                .clickable { onEmojiChange(e) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        Text("主题色", color = palette.textSecondary, fontSize = 12.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PresetColors.forEach { c ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .clickable { onColorChange(c) },
                    contentAlignment = Alignment.Center
                ) {
                    if (colorHex == c) {
                        Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatEditorDialog(
    title: String,
    initialName: String = "",
    initialEmoji: String = "✉️",
    initialColor: Long = 0xFFC86B3C,
    initialDescription: String = "",
    showSetAsDefaultOption: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, colorHex: Long, description: String, saveAsDefault: Boolean) -> Unit
) {
    val palette = LocalVaultPalette.current
    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf(initialEmoji) }
    var colorHex by remember { mutableLongStateOf(initialColor) }
    var description by remember { mutableStateOf(initialDescription) }
    var saveAsDefault by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = { Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("聊天 / 群组名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                IconAndColorPickerSection(
                    emoji = emoji,
                    onEmojiChange = { emoji = it },
                    colorHex = colorHex,
                    onColorChange = { colorHex = it }
                )
                if (showSetAsDefaultOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsDefault = !saveAsDefault },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveAsDefault,
                            onCheckedChange = { saveAsDefault = it }
                        )
                        Text(
                            text = "将该图标与颜色设为默认建群图标",
                            color = palette.textPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, emoji.ifBlank { "✉️" }, colorHex, description, saveAsDefault)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun DefaultGroupIconDialog(
    currentEmoji: String,
    currentColor: Long,
    onDismiss: () -> Unit,
    onSave: (emoji: String, colorHex: Long) -> Unit
) {
    val palette = LocalVaultPalette.current
    var emoji by remember { mutableStateOf(currentEmoji) }
    var colorHex by remember { mutableLongStateOf(currentColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = {
            Column {
                Text("设置默认建群图标", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(
                    "之后新建聊天/群组时将自动使用该图标与主题色",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                IconAndColorPickerSection(
                    emoji = emoji,
                    onEmojiChange = { emoji = it },
                    colorHex = colorHex,
                    onColorChange = { colorHex = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(emoji.ifBlank { "✉️" }, colorHex)
                    onDismiss()
                }
            ) {
                Text("设为默认")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun BackupRestoreDialog(
    stats: StorageStats,
    onDismiss: () -> Unit,
    onExportClick: () -> Unit,
    onRestoreClick: (RestoreMode) -> Unit
) {
    val palette = LocalVaultPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = {
            Column {
                Text("本地备份与恢复 (.vgram)", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(
                    "纯离线打包 · 无损原图原视频",
                    color = palette.offlineGreen,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("当前本机电邮数据", color = palette.textSecondary, fontSize = 12.sp)
                        Text(
                            "聊天室：${stats.chatCount} 个 · 消息：${stats.messageCount} 条",
                            color = palette.textPrimary,
                            fontSize = 14.sp
                        )
                        Text(
                            "原图/视频文件：${stats.mediaCount} 个 · 占用 ${formatBytes(stats.totalMediaBytes)}",
                            color = palette.textPrimary,
                            fontSize = 14.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onExportClick()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("导出全量本地备份 (.vgram)")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRestoreClick(RestoreMode.MERGE)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("合并导入备份（保留现有聊天）")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRestoreClick(RestoreMode.OVERWRITE)
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.dangerRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("覆盖恢复备份（清空后还原）")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun MediaViewerDialog(
    message: MessageEntity,
    file: File,
    onDismiss: () -> Unit,
    onDownloadOriginal: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (message.type == "IMAGE") {
                var scale by remember { mutableFloatStateOf(1f) }
                AsyncImage(
                    model = file,
                    contentDescription = message.originalFileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                            }
                        }
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                )
            } else if (message.type == "VIDEO") {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.fromFile(file))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message.originalFileName ?: "原文件",
                        color = Color.White,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "无损原文件 · ${formatBytes(message.fileSize)}",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onDownloadOriginal) {
                    Icon(Icons.Default.Download, contentDescription = "保存原文件", tint = Color.White)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun EditMessageDialog(
    message: MessageEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = LocalVaultPalette.current
    var text by remember(message.id) { mutableStateOf(message.text) }
    val isPureText = message.type == "TEXT"
    val canSave = if (isPureText) text.isNotBlank() else true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = {
            Text(
                text = if (isPureText) "编辑消息" else "编辑附带文字",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(if (isPureText) "消息内容" else "文字说明（可留空）") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = canSave
            ) {
                Text("保存修改")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun MessageDetailsDialog(
    message: MessageEntity,
    onDismiss: () -> Unit
) {
    val palette = LocalVaultPalette.current
    val editList = remember(message.editHistory) { message.editTimestamps() }
    val typeLabel = when (message.type) {
        "IMAGE" -> "原图"
        "VIDEO" -> "原视频"
        "FILE" -> "原文件"
        else -> "文字"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = {
            Text("信息详情", color = palette.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("发送时间", color = palette.textSecondary, fontSize = 12.sp)
                        Text(
                            text = formatFullDateTime(message.createdAt),
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (editList.isEmpty()) "编辑记录" else "编辑记录（共 ${editList.size} 次）",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                        if (editList.isEmpty()) {
                            Text(
                                text = "未编辑",
                                color = palette.textPrimary,
                                fontSize = 14.sp
                            )
                        } else {
                            editList.forEachIndexed { idx, ts ->
                                Text(
                                    text = "第 ${idx + 1} 次编辑：${formatFullDateTime(ts)}",
                                    color = palette.textPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgDeep)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("消息属性", color = palette.textSecondary, fontSize = 12.sp)
                        Text("类型：$typeLabel", color = palette.textPrimary, fontSize = 13.sp)
                        if (!message.originalFileName.isNullOrBlank()) {
                            Text(
                                text = "文件名：${message.originalFileName}",
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "大小：${formatBytes(message.fileSize)}",
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = palette.accent)
            }
        }
    )
}

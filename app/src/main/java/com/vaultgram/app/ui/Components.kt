package com.vaultgram.app.ui

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.vaultgram.app.data.backup.RestoreMode
import com.vaultgram.app.data.backup.StorageStats
import com.vaultgram.app.data.local.MessageEntity
import com.vaultgram.app.ui.theme.AccentBlue
import com.vaultgram.app.ui.theme.BgDeep
import com.vaultgram.app.ui.theme.BgSurface
import com.vaultgram.app.ui.theme.DangerRed
import com.vaultgram.app.ui.theme.OfflineGreen
import com.vaultgram.app.ui.theme.TextPrimary
import com.vaultgram.app.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PresetEmojis = listOf("🔒", "💬", "📸", "🎬", "📝", "💡", "📁", "🛡️", "🌟", "🔖")
val PresetColors = listOf(
    0xFF2AABEE, 0xFF10B981, 0xFFF59E0B, 0xFF8B5CF6,
    0xFFEC4899, 0xFFEF4444, 0xFF06B6D4, 0xFF6366F1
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

@Composable
fun ChatEditorDialog(
    title: String,
    initialName: String = "",
    initialEmoji: String = "🔒",
    initialColor: Long = 0xFF2AABEE,
    initialDescription: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, colorHex: Long, description: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf(initialEmoji) }
    var colorHex by remember { mutableLongStateOf(initialColor) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSurface,
        title = { Text(title, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Text("选择图标", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PresetEmojis.take(6).forEach { e ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (emoji == e) AccentBlue.copy(alpha = 0.35f) else BgDeep)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e, fontSize = 18.sp)
                        }
                    }
                }
                Text("主题色", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PresetColors.take(6).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { colorHex = c },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == c) {
                                Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, emoji, colorHex, description) },
                enabled = name.isNotBlank()
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondary)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSurface,
        title = {
            Column {
                Text("本地备份与恢复 (.vgram)", color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(
                    "纯离线打包 · 无损原图原视频",
                    color = OfflineGreen,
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
                        .background(BgDeep)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("当前本机密匣数据", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            "聊天室：${stats.chatCount} 个 · 消息：${stats.messageCount} 条",
                            color = TextPrimary,
                            fontSize = 14.sp
                        )
                        Text(
                            "原图/视频文件：${stats.mediaCount} 个 · 占用 ${formatBytes(stats.totalMediaBytes)}",
                            color = TextPrimary,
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
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("覆盖恢复备份（清空后还原）")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = TextSecondary)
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

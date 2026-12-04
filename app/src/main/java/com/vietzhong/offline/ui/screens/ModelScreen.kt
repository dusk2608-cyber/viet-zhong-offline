package com.vietzhong.offline.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vietzhong.offline.model.AiModelSpec
import com.vietzhong.offline.tts.TtsStatus
import com.vietzhong.offline.ui.TranslatorUiState
import java.io.File

@Composable
fun ModelScreen(
    state: TranslatorUiState,
    catalog: List<AiModelSpec>,
    ttsStatus: TtsStatus,
    onDownloadModel: (AiModelSpec) -> Unit,
    onCancelDownload: () -> Unit,
    onLoadModel: (File) -> Unit,
    onDeleteModel: (File) -> Unit,
    onImportLocalModel: (Uri, String?) -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName: String? = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    displayName = cursor.getString(nameIndex)
                }
            }
            onImportLocalModel(uri, displayName)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Checklist before flying
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Chuẩn bị trước khi bay (tải 1 lần bằng Wi-Fi)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1. Tải 1 model AI bên dưới (khuyên dùng Qwen 2.5 3B cho máy 12GB RAM).\n" +
                            "2. Kiểm tra giọng đọc tiếng Trung offline bên dưới để phát âm không cần mạng.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // TTS status card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Giọng đọc Offline (Text-to-Speech)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tiếng Trung (zh-CN): ${if (ttsStatus.chineseAvailable) "Đã sẵn sàng" else "Chưa tải gói giọng offline"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ttsStatus.chineseAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Tiếng Việt (vi-VN): ${if (ttsStatus.vietnameseAvailable) "Đã sẵn sàng" else "Chưa tải gói giọng offline"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onOpenTtsSettings) {
                        Icon(Icons.Default.SettingsVoice, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mở cài đặt giọng đọc máy")
                    }
                }
            }
        }

        item {
            Text(
                text = "Model AI Dịch Offline (Miễn phí)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(catalog, key = { it.id }) { spec ->
            val downloadedFile = state.downloadedFiles.firstOrNull { it.name == spec.fileName }
            val isLoaded = state.loadedModelName == spec.fileName
            val isDownloading = state.downloadingModelId == spec.id

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = spec.name,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = {},
                            label = { Text(spec.sizeLabel) }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (isDownloading) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.downloadBytesText,
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = onCancelDownload) {
                                Text("Hủy")
                            }
                        }
                    } else if (downloadedFile != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onLoadModel(downloadedFile) },
                                enabled = !isLoaded && !state.isModelLoading,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (isLoaded) Icons.Default.Check else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isLoaded) "Đang sử dụng" else "Nạp model")
                            }
                            OutlinedButton(
                                onClick = { onDeleteModel(downloadedFile) },
                                enabled = !state.isModelLoading
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Button(
                            onClick = { onDownloadModel(spec) },
                            enabled = state.downloadingModelId == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tải model (${spec.sizeLabel})")
                        }
                    }
                }
            }
        }

        // Custom imported models
        val customFiles = state.downloadedFiles.filter { f -> catalog.none { it.fileName == f.name } }
        if (customFiles.isNotEmpty()) {
            item {
                Text(
                    text = "Model đã nhập từ máy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(customFiles, key = { it.name }) { file ->
                val isLoaded = state.loadedModelName == file.name
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, fontWeight = FontWeight.Medium)
                            Text(
                                "${file.length() / (1024 * 1024)} MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onLoadModel(file) },
                            enabled = !isLoaded && !state.isModelLoading
                        ) {
                            Text(if (isLoaded) "Đang dùng" else "Nạp")
                        }
                        IconButton(onClick = { onDeleteModel(file) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa")
                        }
                    }
                }
            }
        }

        // Import from storage button
        item {
            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nhập file .gguf có sẵn từ bộ nhớ điện thoại")
            }
        }
    }
}

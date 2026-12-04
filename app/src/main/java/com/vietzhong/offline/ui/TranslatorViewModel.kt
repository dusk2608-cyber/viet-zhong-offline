package com.vietzhong.offline.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vietzhong.offline.data.HistoryItem
import com.vietzhong.offline.data.TranslationHistory
import com.vietzhong.offline.engine.LlamaBridge
import com.vietzhong.offline.engine.TokenCallback
import com.vietzhong.offline.model.AiModelSpec
import com.vietzhong.offline.model.ModelCatalog
import com.vietzhong.offline.model.ModelManager
import com.vietzhong.offline.tts.OfflineTtsManager
import com.vietzhong.offline.tts.TtsStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class FullscreenCardData(
    val primaryText: String,
    val pinyin: String,
    val secondaryText: String,
    val isChinesePrimary: Boolean
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

data class TranslatorUiState(
    val viToZh: Boolean = true,
    val inputText: String = "",
    val translatedText: String = "",
    val pinyinText: String = "",
    val isTranslating: Boolean = false,
    val chatInput: String = "",
    val chatMessages: List<ChatMessage> = emptyList(),
    val isChatting: Boolean = false,
    val isModelLoading: Boolean = false,
    val loadedModelName: String? = null,
    val downloadedFiles: List<File> = emptyList(),
    val downloadingModelId: String? = null,
    val downloadProgress: Float = 0f,
    val downloadBytesText: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val history: List<HistoryItem> = emptyList(),
    val fullscreenCard: FullscreenCardData? = null
)

class TranslatorViewModel(application: Application) : AndroidViewModel(application) {

    private val modelManager = ModelManager(application)
    private val ttsManager = OfflineTtsManager(application)
    private val historyStore = TranslationHistory(application)

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()
    val ttsStatus: StateFlow<TtsStatus> = ttsManager.status

    private var modelHandle: Long = 0L
    private var downloadJob: Job? = null
    private var translateJob: Job? = null

    init {
        refreshModelsAndHistory()
        autoLoadBestModel()
    }

    private fun refreshModelsAndHistory() {
        _uiState.update {
            it.copy(
                downloadedFiles = modelManager.listDownloadedModels(),
                history = historyStore.load()
            )
        }
    }

    private fun autoLoadBestModel() {
        val files = modelManager.listDownloadedModels()
        val preferred = files.firstOrNull { it.name.contains("3b", ignoreCase = true) }
            ?: files.firstOrNull()
        if (preferred != null) {
            loadModel(preferred)
        }
    }

    fun loadModel(file: File) {
        if (_uiState.value.isModelLoading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isModelLoading = true,
                    errorMessage = null,
                    statusMessage = "Đang nạp model ${file.name}..."
                )
            }
            val handle = withContext(Dispatchers.IO) {
                if (modelHandle != 0L) {
                    LlamaBridge.freeModel(modelHandle)
                    modelHandle = 0L
                }
                val cores = Runtime.getRuntime().availableProcessors()
                val threads = (cores / 2).coerceIn(4, 6)
                LlamaBridge.initModel(file.absolutePath, threads)
            }
            if (handle != 0L) {
                modelHandle = handle
                _uiState.update {
                    it.copy(
                        isModelLoading = false,
                        loadedModelName = file.name,
                        statusMessage = "Sẵn sàng dịch offline (${file.name})"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isModelLoading = false,
                        loadedModelName = null,
                        errorMessage = "Không nạp được model ${file.name}. Hãy thử tải lại hoặc kiểm tra RAM trống."
                    )
                }
            }
        }
    }

    fun downloadModel(spec: AiModelSpec) {
        if (downloadJob?.isActive == true) return
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingModelId = spec.id,
                    downloadProgress = 0f,
                    downloadBytesText = "Đang kết nối...",
                    errorMessage = null
                )
            }
            val result = modelManager.downloadModel(spec) { downloaded, total ->
                val pct = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                val dlMb = downloaded / (1024f * 1024f)
                val totMb = if (total > 0) total / (1024f * 1024f) else 0f
                val label = if (totMb > 0) {
                    String.format("%.0f / %.0f MB (%.0f%%)", dlMb, totMb, pct * 100)
                } else {
                    String.format("%.0f MB", dlMb)
                }
                _uiState.update {
                    it.copy(downloadProgress = pct, downloadBytesText = label)
                }
            }

            result.onSuccess { file ->
                refreshModelsAndHistory()
                _uiState.update {
                    it.copy(
                        downloadingModelId = null,
                        downloadProgress = 1f,
                        downloadBytesText = "",
                        statusMessage = "Tải xong ${spec.name}"
                    )
                }
                loadModel(file)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        downloadingModelId = null,
                        downloadProgress = 0f,
                        downloadBytesText = "",
                        errorMessage = err.message ?: "Lỗi tải model"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update {
            it.copy(
                downloadingModelId = null,
                downloadProgress = 0f,
                downloadBytesText = "",
                statusMessage = "Đã hủy tải xuống"
            )
        }
    }

    fun importLocalModel(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Đang nhập file model...", errorMessage = null) }
            val result = modelManager.importLocalGguf(uri, displayName)
            result.onSuccess { file ->
                refreshModelsAndHistory()
                loadModel(file)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = err.message ?: "Không thể nhập file GGUF")
                }
            }
        }
    }

    fun deleteModel(file: File) {
        viewModelScope.launch {
            if (_uiState.value.loadedModelName == file.name && modelHandle != 0L) {
                withContext(Dispatchers.IO) {
                    LlamaBridge.freeModel(modelHandle)
                    modelHandle = 0L
                }
                _uiState.update { it.copy(loadedModelName = null) }
            }
            modelManager.deleteModel(file.name)
            refreshModelsAndHistory()
        }
    }

    fun swapLanguages() {
        _uiState.update { state ->
            val newViToZh = !state.viToZh
            val newInput = if (state.translatedText.isNotBlank()) state.translatedText else state.inputText
            state.copy(
                viToZh = newViToZh,
                inputText = newInput,
                translatedText = "",
                pinyinText = ""
            )
        }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun clearInput() {
        _uiState.update { it.copy(inputText = "", translatedText = "", pinyinText = "") }
    }

    fun translate() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return
        if (modelHandle == 0L) {
            _uiState.update {
                it.copy(errorMessage = "Chưa có model AI offline. Vào tab 'Model AI' để tải hoặc nạp model trước nhé!")
            }
            return
        }
        if (_uiState.value.isTranslating) return

        val viToZh = _uiState.value.viToZh
        val prompt = buildQwenPrompt(text, viToZh)

        translateJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTranslating = true,
                    translatedText = "",
                    pinyinText = "",
                    errorMessage = null
                )
            }

            val rawBuffer = StringBuilder()
            val callback = object : TokenCallback {
                override fun onTokenBytes(bytes: ByteArray) {
                    val chunk = bytes.toString(Charsets.UTF_8)
                    rawBuffer.append(chunk)
                    val parsed = parseOutput(rawBuffer.toString(), viToZh)
                    _uiState.update {
                        it.copy(
                            translatedText = parsed.first,
                            pinyinText = parsed.second
                        )
                    }
                }
            }

            val genCode = withContext(Dispatchers.IO) {
                LlamaBridge.generateStream(modelHandle, prompt, 256, callback)
            }

            val finalParsed = parseOutput(rawBuffer.toString(), viToZh)
            _uiState.update { state ->
                val updatedHistory = if (finalParsed.first.isNotBlank()) {
                    val item = HistoryItem(
                        id = System.currentTimeMillis(),
                        sourceText = text,
                        translatedText = finalParsed.first,
                        pinyin = finalParsed.second,
                        viToZh = viToZh,
                        timestamp = System.currentTimeMillis()
                    )
                    val next = listOf(item) + state.history.filterNot {
                        it.sourceText == text && it.viToZh == viToZh
                    }
                    historyStore.save(next)
                    next.take(50)
                } else {
                    state.history
                }
                state.copy(
                    isTranslating = false,
                    translatedText = finalParsed.first,
                    pinyinText = finalParsed.second,
                    history = updatedHistory,
                    errorMessage = if (genCode < 0 && finalParsed.first.isBlank()) {
                        "Lỗi engine dịch (mã $genCode). Hãy thử nạp lại model."
                    } else null
                )
            }
        }
    }

    fun stopTranslation() {
        LlamaBridge.stopGeneration()
        _uiState.update { it.copy(isTranslating = false) }
    }

    fun updateChatInput(text: String) {
        _uiState.update { it.copy(chatInput = text) }
    }

    fun clearChat() {
        _uiState.update { it.copy(chatMessages = emptyList()) }
    }

    fun stopChat() {
        LlamaBridge.stopGeneration()
        _uiState.update { it.copy(isChatting = false) }
    }

    fun sendChatMessage(overrideText: String? = null) {
        val text = (overrideText ?: _uiState.value.chatInput).trim()
        if (text.isBlank()) return
        if (modelHandle == 0L) {
            _uiState.update {
                it.copy(errorMessage = "Chưa có model AI offline. Vào tab 'Model AI' để tải hoặc nạp model trước nhé!")
            }
            return
        }
        if (_uiState.value.isChatting || _uiState.value.isTranslating) return

        val userMsg = ChatMessage(id = System.currentTimeMillis(), isUser = true, text = text)
        val assistantMsgId = System.currentTimeMillis() + 1
        val historyForPrompt = (_uiState.value.chatMessages + userMsg).takeLast(6)
        val prompt = buildChatPrompt(historyForPrompt)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    chatInput = if (overrideText == null) "" else it.chatInput,
                    chatMessages = it.chatMessages + userMsg + ChatMessage(assistantMsgId, false, ""),
                    isChatting = true,
                    errorMessage = null
                )
            }

            val rawBuffer = StringBuilder()
            val callback = object : TokenCallback {
                override fun onTokenBytes(bytes: ByteArray) {
                    rawBuffer.append(bytes.toString(Charsets.UTF_8))
                    val cleaned = rawBuffer.toString()
                        .replace("<|im_end|>", "")
                        .replace("<|endoftext|>", "")
                    _uiState.update { state ->
                        state.copy(
                            chatMessages = state.chatMessages.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = cleaned) else msg
                            }
                        )
                    }
                }
            }

            withContext(Dispatchers.IO) {
                LlamaBridge.generateStream(modelHandle, prompt, 512, callback)
            }

            val finalReply = rawBuffer.toString()
                .replace("<|im_end|>", "")
                .replace("<|endoftext|>", "")
                .trim()

            _uiState.update { state ->
                state.copy(
                    isChatting = false,
                    chatMessages = state.chatMessages.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(text = finalReply.ifBlank { "(Không có phản hồi)" }) else msg
                    }
                )
            }
        }
    }

    private fun buildChatPrompt(messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        sb.append("<|im_start|>system\n")
        sb.append("Bạn là trợ lý AI du lịch thông minh chạy offline trên điện thoại. ")
        sb.append("Hãy trả lời ngắn gọn, rõ ràng, hữu ích bằng tiếng Việt (kèm chữ Trung/Pinyin nếu người dùng hỏi về tiếng Trung).")
        sb.append("<|im_end|>\n")
        for (m in messages) {
            val role = if (m.isUser) "user" else "assistant"
            sb.append("<|im_start|>").append(role).append("\n")
            sb.append(m.text).append("<|im_end|>\n")
        }
        sb.append("<|im_start|>assistant\n")
        return sb.toString()
    }

    fun speakChinese(text: String) {
        ttsManager.speakChinese(text)
    }

    fun speakVietnamese(text: String) {
        ttsManager.speakVietnamese(text)
    }

    fun openTtsSettings() {
        ttsManager.openTtsSettings()
    }

    fun showFullscreen(primary: String, pinyin: String, secondary: String, isChinesePrimary: Boolean) {
        _uiState.update {
            it.copy(
                fullscreenCard = FullscreenCardData(
                    primaryText = primary,
                    pinyin = pinyin,
                    secondaryText = secondary,
                    isChinesePrimary = isChinesePrimary
                )
            )
        }
    }

    fun dismissFullscreen() {
        _uiState.update { it.copy(fullscreenCard = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearHistory() {
        historyStore.save(emptyList())
        _uiState.update { it.copy(history = emptyList()) }
    }

    private fun buildQwenPrompt(text: String, viToZh: Boolean): String {
        val systemPrompt = if (viToZh) {
            "Bạn là thông dịch viên chuyên nghiệp Việt - Trung. Hãy dịch chính xác, tự nhiên câu tiếng Việt sang tiếng Trung Giản thể (Simplified Chinese) phù hợp ngữ cảnh giao tiếp thực tế.\n" +
                "BẮT BUỘC chỉ trả lời đúng 2 dòng theo mẫu sau, không giải thích thêm:\n" +
                "ZH: <câu tiếng Trung Giản thể>\n" +
                "PINYIN: <phiên âm Pinyin có dấu thanh điệu>"
        } else {
            "Bạn là thông dịch viên chuyên nghiệp Trung - Việt. Hãy dịch chính xác, tự nhiên câu tiếng Trung sang tiếng Việt.\n" +
                "Chỉ trả lời đúng phần bản dịch tiếng Việt, không giải thích thêm."
        }
        return "<|im_start|>system\n$systemPrompt<|im_end|>\n<|im_start|>user\n$text<|im_end|>\n<|im_start|>assistant\n"
    }

    private fun parseOutput(raw: String, viToZh: Boolean): Pair<String, String> {
        val cleaned = raw
            .replace("<|im_end|>", "")
            .replace("<|endoftext|>", "")
            .trim()
        if (!viToZh) {
            return cleaned to ""
        }
        var zh = ""
        var pinyin = ""
        val lines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            when {
                line.startsWith("ZH:", ignoreCase = true) -> {
                    zh = line.substringAfter(":").trim()
                }
                line.startsWith("PINYIN:", ignoreCase = true) -> {
                    pinyin = line.substringAfter(":").trim()
                }
                zh.isEmpty() -> {
                    zh = line
                }
                pinyin.isEmpty() -> {
                    pinyin = line
                }
            }
        }
        return zh to pinyin
    }

    fun getCatalog(): List<AiModelSpec> = ModelCatalog.models

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        if (modelHandle != 0L) {
            LlamaBridge.freeModel(modelHandle)
            modelHandle = 0L
        }
    }
}

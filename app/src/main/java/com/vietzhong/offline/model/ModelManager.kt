package com.vietzhong.offline.model

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AiModelSpec(
    val id: String,
    val name: String,
    val fileName: String,
    val sizeLabel: String,
    val description: String,
    val downloadUrl: String,
    val recommended: Boolean = false
)

object ModelCatalog {
    val models = listOf(
        AiModelSpec(
            id = "qwen2.5-3b",
            name = "Qwen 2.5 3B (Chuẩn nhất)",
            fileName = "qwen2.5-3b-instruct-q4_k_m.gguf",
            sizeLabel = "~1.9 GB",
            description = "Dịch tự nhiên, hiểu ngữ cảnh du lịch, thực đơn và khẩu ngữ cực chuẩn. Rất mượt trên máy 12GB RAM.",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-3B-Instruct-GGUF/resolve/main/qwen2.5-3b-instruct-q4_k_m.gguf",
            recommended = true
        ),
        AiModelSpec(
            id = "qwen2.5-1.5b",
            name = "Qwen 2.5 1.5B (Nhẹ & Nhanh)",
            fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sizeLabel = "~986 MB",
            description = "Gọn nhẹ, tiết kiệm bộ nhớ, phản hồi nhanh, phù hợp các câu giao tiếp hàng ngày.",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            recommended = false
        )
    )
}

class ModelManager(private val context: Context) {

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }

    fun getModelFile(fileName: String): File = File(modelsDir, fileName)

    fun listDownloadedModels(): List<File> {
        return modelsDir.listFiles { file ->
            file.isFile && file.name.endsWith(".gguf", ignoreCase = true) && isValidGguf(file)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun isModelDownloaded(spec: AiModelSpec): Boolean {
        val f = getModelFile(spec.fileName)
        return f.exists() && f.length() > 100_000_000L && isValidGguf(f)
    }

    fun deleteModel(fileName: String): Boolean {
        val f = getModelFile(fileName)
        val tmp = File(modelsDir, "$fileName.tmp")
        if (tmp.exists()) tmp.delete()
        return if (f.exists()) f.delete() else false
    }

    suspend fun downloadModel(
        spec: AiModelSpec,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = getModelFile(spec.fileName)
        val tmpFile = File(modelsDir, "${spec.fileName}.tmp")
        var connection: HttpURLConnection? = null
        try {
            var currentUrl = spec.downloadUrl
            var redirects = 0
            while (redirects < 8) {
                val url = URL(currentUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "VietZhongOffline/1.0")
                }
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing Location header")
                    connection.disconnect()
                    currentUrl = URL(url, location).toString()
                    redirects++
                } else {
                    break
                }
            }

            val conn = connection ?: throw IllegalStateException("No HTTP connection")
            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("HTTP $responseCode khi tải model")
            }

            val totalBytes = conn.contentLengthLong
            var downloaded = 0L
            val buffer = ByteArray(64 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    var lastReportTime = 0L
                    while (isActive) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportTime >= 200L) {
                            lastReportTime = now
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (!isActive) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("Đã hủy tải model"))
            }

            if (!isValidGguf(tmpFile)) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("File tải về không đúng định dạng GGUF"))
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(downloaded, totalBytes)
            Result.success(targetFile)
        } catch (e: Exception) {
            tmpFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun importLocalGguf(uri: Uri, displayName: String?): Result<File> = withContext(Dispatchers.IO) {
        val safeName = (displayName ?: "custom-model.gguf")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".gguf", true)) it else "$it.gguf" }
        val targetFile = getModelFile(safeName)
        val tmpFile = File(modelsDir, "$safeName.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Không thể đọc file đã chọn"))

            if (!isValidGguf(tmpFile)) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("File này không phải model GGUF hợp lệ"))
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            tmpFile.delete()
            Result.failure(e)
        }
    }

    private fun isValidGguf(file: File): Boolean {
        if (!file.exists() || file.length() < 16) return false
        return try {
            file.inputStream().use { ins ->
                val magic = ByteArray(4)
                if (ins.read(magic) != 4) return false
                magic[0] == 'G'.code.toByte() &&
                    magic[1] == 'G'.code.toByte() &&
                    magic[2] == 'U'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }
}

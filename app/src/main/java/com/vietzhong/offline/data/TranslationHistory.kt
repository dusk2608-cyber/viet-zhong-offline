package com.vietzhong.offline.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class HistoryItem(
    val id: Long,
    val sourceText: String,
    val translatedText: String,
    val pinyin: String,
    val viToZh: Boolean,
    val timestamp: Long
)

class TranslationHistory(private val context: Context) {
    private val file: File
        get() = File(context.filesDir, "history.json")

    fun load(): List<HistoryItem> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HistoryItem(
                            id = obj.optLong("id", i.toLong()),
                            sourceText = obj.getString("sourceText"),
                            translatedText = obj.getString("translatedText"),
                            pinyin = obj.optString("pinyin", ""),
                            viToZh = obj.getBoolean("viToZh"),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(items: List<HistoryItem>) {
        val trimmed = items.take(50)
        val arr = JSONArray()
        trimmed.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("sourceText", item.sourceText)
                    put("translatedText", item.translatedText)
                    put("pinyin", item.pinyin)
                    put("viToZh", item.viToZh)
                    put("timestamp", item.timestamp)
                }
            )
        }
        file.writeText(arr.toString())
    }
}

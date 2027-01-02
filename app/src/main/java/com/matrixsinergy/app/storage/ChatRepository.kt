package com.matrixsinergy.app.storage

import android.content.Context
import com.matrixsinergy.app.ui.ChatMessage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SavedChatSummary(
    val modelKey: String,
    val modelName: String,
    val messageCount: Int,
    val updatedAtMs: Long,
    val previewText: String = "",
    val sizeBytes: Long = 0L,
)

/**
 * Persistencia de chats aislada por modelo en filesDir/chats/<modelKey>.json
 * para que cada modelo conserve su propio historial sin mezclarse.
 */
object ChatRepository {

    private fun chatsDir(context: Context): File {
        val d = File(context.filesDir, "chats")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun keyForModel(displayName: String): String =
        displayName.lowercase()
            .replace(Regex("[^a-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "default" }

    private fun safeKey(rawKey: String): String =
        rawKey.replace(Regex("[^a-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "default" }

    fun saveChat(context: Context, modelName: String, messages: List<ChatMessage>) {
        try {
            val key = keyForModel(modelName)
            val root = JSONObject()
            root.put("modelKey", key)
            root.put("modelName", modelName)
            root.put("updatedAtMs", System.currentTimeMillis())
            val arr = JSONArray()
            messages.filter { !it.isStreaming && (it.content.isNotBlank() || it.thinking.isNotBlank()) }
                .forEach { m ->
                    val o = JSONObject()
                    o.put("id", m.id)
                    o.put("isUser", m.isUser)
                    o.put("agentRole", m.agentRole)
                    o.put("thinking", m.thinking)
                    o.put("content", m.content)
                    o.put("stats", m.stats)
                    arr.put(o)
                }
            val f = File(chatsDir(context), "$key.json")
            if (arr.length() == 0) {
                if (f.exists()) f.delete()
                return
            }
            root.put("messages", arr)
            f.writeText(root.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun parseMessagesFile(f: File): List<ChatMessage> {
        if (!f.isFile) return emptyList()
        return try {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("messages") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val isUser = o.optBoolean("isUser", false)
                    val defaultRole = if (isUser) "Tú" else "MatrixSinergy"
                    add(
                        ChatMessage(
                            id = o.optLong("id", (i + 1).toLong()),
                            isUser = isUser,
                            agentRole = o.optString("agentRole", defaultRole),
                            thinking = o.optString("thinking", ""),
                            content = o.optString("content", ""),
                            stats = o.optString("stats", ""),
                            isStreaming = false,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadChat(context: Context, modelName: String): List<ChatMessage> =
        parseMessagesFile(File(chatsDir(context), "${keyForModel(modelName)}.json"))

    fun loadChatByKey(context: Context, modelKey: String): List<ChatMessage> =
        parseMessagesFile(File(chatsDir(context), "${safeKey(modelKey)}.json"))

    fun listChats(context: Context): List<SavedChatSummary> {
        val d = chatsDir(context)
        return (d.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".json") }
            .mapNotNull { f ->
                try {
                    val root = JSONObject(f.readText(Charsets.UTF_8))
                    val arr = root.optJSONArray("messages")
                    val count = arr?.length() ?: 0
                    val preview = extractPreview(arr)
                    SavedChatSummary(
                        modelKey = root.optString("modelKey", f.nameWithoutExtension),
                        modelName = root.optString("modelName", f.nameWithoutExtension),
                        messageCount = count,
                        updatedAtMs = root.optLong("updatedAtMs", f.lastModified()),
                        previewText = preview,
                        sizeBytes = f.length(),
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .sortedByDescending { it.updatedAtMs }
    }

    private fun extractPreview(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        for (i in arr.length() - 1 downTo 0) {
            val o = arr.optJSONObject(i) ?: continue
            val content = o.optString("content", "").trim()
            if (content.isNotEmpty()) {
                return content.replace(Regex("\\s+"), " ").take(96)
            }
        }
        return ""
    }

    fun deleteChat(context: Context, modelName: String): Boolean =
        deleteChatByKey(context, keyForModel(modelName))

    fun deleteChatByKey(context: Context, modelKey: String): Boolean {
        val f = File(chatsDir(context), "${safeKey(modelKey)}.json")
        return if (f.exists()) f.delete() else false
    }

    fun deleteAllChats(context: Context): Int {
        val d = chatsDir(context)
        var removed = 0
        (d.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".json") }
            .forEach { if (it.delete()) removed++ }
        return removed
    }

    fun totalStorageBytes(context: Context): Long {
        val d = chatsDir(context)
        return (d.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".json") }
            .sumOf { it.length() }
    }
}

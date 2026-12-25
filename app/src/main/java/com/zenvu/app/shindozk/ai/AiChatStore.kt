package com.zenvu.app.shindozk.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Persistent per-project AI chat session & message history store.
 * Stores one JSON file per project inside internal storage (`filesDir/ai_chats/<projectId>.json`)
 * so large conversations never bloat SharedPreferences and survive app restarts.
 */
object AiChatStore {

    private const val DIR_NAME = "ai_chats"
    private const val MAX_SESSIONS_PER_PROJECT = 30
    private const val MAX_MESSAGES_PER_SESSION = 200
    private const val MAX_TITLE_LEN = 42

    private val lock = Any()

    private fun dir(ctx: Context): File {
        val d = File(ctx.filesDir, DIR_NAME)
        if (!d.exists()) d.mkdirs()
        return d
    }

    private fun sanitizeId(projectId: String): String =
        projectId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "_default" }

    private fun fileFor(ctx: Context, projectId: String): File =
        File(dir(ctx), "${sanitizeId(projectId)}.json")

    fun newSessionId(): String = "s_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"

    fun titleFromPrompt(prompt: String, fallback: String): String {
        val singleLine = prompt.trim().replace(Regex("\\s+"), " ")
        if (singleLine.isEmpty()) return fallback
        return if (singleLine.length <= MAX_TITLE_LEN) singleLine
        else singleLine.take(MAX_TITLE_LEN - 1).trimEnd() + "…"
    }

    fun load(ctx: Context, projectId: String): ProjectAiChatState = synchronized(lock) {
        if (projectId.isBlank()) return ProjectAiChatState()
        val f = fileFor(ctx, projectId)
        if (!f.exists()) return ProjectAiChatState()
        return try {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val activeId = root.optString("activeSessionId", "")
            val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
            val sessions = mutableListOf<AiChatSession>()
            for (i in 0 until sessionsArr.length()) {
                val so = sessionsArr.optJSONObject(i) ?: continue
                val sid = so.optString("id", "").ifBlank { continue }
                val title = so.optString("title", "")
                val createdAt = so.optLong("createdAt", 0L)
                val updatedAt = so.optLong("updatedAt", createdAt)
                val draft = so.optString("draft", "")
                val msgsArr = so.optJSONArray("messages") ?: JSONArray()
                val msgs = mutableListOf<AiChatMessage>()
                for (j in 0 until msgsArr.length()) {
                    val mo = msgsArr.optJSONObject(j) ?: continue
                    val mid = mo.optString("id", "").ifBlank { "m_${i}_$j" }
                    val role = if (mo.optString("role") == AiRole.USER.name) AiRole.USER else AiRole.ASSISTANT
                    val text = mo.optString("text", "")
                    val providerLabel = mo.optString("providerLabel", "")
                    val isError = mo.optBoolean("isError", false)
                    val timestamp = mo.optLong("timestamp", updatedAt)
                    val toolsArr = mo.optJSONArray("toolCalls") ?: JSONArray()
                    val tools = mutableListOf<AiToolExecutionRecord>()
                    for (k in 0 until toolsArr.length()) {
                        val to = toolsArr.optJSONObject(k) ?: continue
                        tools.add(
                            AiToolExecutionRecord(
                                toolName = to.optString("toolName", ""),
                                summary = to.optString("summary", ""),
                                success = to.optBoolean("success", true)
                            )
                        )
                    }
                    msgs.add(
                        AiChatMessage(
                            id = mid,
                            role = role,
                            text = text,
                            toolCalls = tools,
                            providerLabel = providerLabel,
                            isError = isError,
                            timestamp = timestamp
                        )
                    )
                }
                sessions.add(
                    AiChatSession(
                        id = sid,
                        title = title,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        messages = msgs,
                        draft = draft
                    )
                )
            }
            sessions.sortByDescending { it.updatedAt }
            val resolvedActive = when {
                sessions.any { it.id == activeId } -> activeId
                sessions.isNotEmpty() -> sessions.first().id
                else -> ""
            }
            ProjectAiChatState(
                activeSessionId = resolvedActive,
                sessions = sessions
            )
        } catch (_: Exception) {
            ProjectAiChatState()
        }
    }

    fun save(ctx: Context, projectId: String, state: ProjectAiChatState) {
        synchronized(lock) {
            if (projectId.isBlank()) return
            try {
                val trimmedSessions = state.sessions
                    .sortedByDescending { it.updatedAt }
                    .take(MAX_SESSIONS_PER_PROJECT)
                    .map { session ->
                        if (session.messages.size > MAX_MESSAGES_PER_SESSION) {
                            session.copy(messages = session.messages.takeLast(MAX_MESSAGES_PER_SESSION))
                        } else {
                            session
                        }
                    }
                val activeId = when {
                    trimmedSessions.any { it.id == state.activeSessionId } -> state.activeSessionId
                    trimmedSessions.isNotEmpty() -> trimmedSessions.first().id
                    else -> ""
                }
                val root = JSONObject().apply {
                    put("activeSessionId", activeId)
                    put("sessions", JSONArray().apply {
                        trimmedSessions.forEach { s ->
                            put(JSONObject().apply {
                                put("id", s.id)
                                put("title", s.title)
                                put("createdAt", s.createdAt)
                                put("updatedAt", s.updatedAt)
                                put("draft", s.draft)
                                put("messages", JSONArray().apply {
                                    s.messages.forEach { m ->
                                        put(JSONObject().apply {
                                            put("id", m.id)
                                            put("role", m.role.name)
                                            put("text", m.text)
                                            put("providerLabel", m.providerLabel)
                                            put("isError", m.isError)
                                            put("timestamp", m.timestamp)
                                            put("toolCalls", JSONArray().apply {
                                                m.toolCalls.forEach { t ->
                                                    put(JSONObject().apply {
                                                        put("toolName", t.toolName)
                                                        put("summary", t.summary)
                                                        put("success", t.success)
                                                    })
                                                }
                                            })
                                        })
                                    }
                                })
                            })
                        }
                    })
                }
                val target = fileFor(ctx, projectId)
                val tmp = File(dir(ctx), "${sanitizeId(projectId)}.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun delete(ctx: Context, projectId: String) {
        synchronized(lock) {
            if (projectId.isBlank()) return
            try {
                val f = fileFor(ctx, projectId)
                if (f.exists()) f.delete()
                val tmp = File(dir(ctx), "${sanitizeId(projectId)}.tmp")
                if (tmp.exists()) tmp.delete()
            } catch (_: Exception) {
            }
        }
    }

    fun copy(ctx: Context, sourceProjectId: String, destProjectId: String) {
        synchronized(lock) {
            if (sourceProjectId.isBlank() || destProjectId.isBlank()) return
            try {
                val src = fileFor(ctx, sourceProjectId)
                if (!src.exists()) return
                val dst = fileFor(ctx, destProjectId)
                src.copyTo(dst, overwrite = true)
            } catch (_: Exception) {
            }
        }
    }

    /** Returns the message count for every session across a project's saved file (lightweight preview helper). */
    fun totalMessageCount(ctx: Context, projectId: String): Int {
        val state = load(ctx, projectId)
        return state.sessions.sumOf { it.messages.size }
    }

    /** Returns the total disk usage in bytes of all saved AI chat files. */
    fun totalSizeBytes(ctx: Context): Long {
        synchronized(lock) {
            return try {
                dir(ctx).listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    /** Returns the total number of saved AI chat sessions across all projects. */
    fun totalSessionCount(ctx: Context): Int {
        synchronized(lock) {
            return try {
                dir(ctx).listFiles()
                    ?.filter { it.isFile && it.name.endsWith(".json") }
                    ?.sumOf { file ->
                        try {
                            val root = JSONObject(file.readText(Charsets.UTF_8))
                            root.optJSONArray("sessions")?.length() ?: 0
                        } catch (_: Exception) {
                            0
                        }
                    } ?: 0
            } catch (_: Exception) {
                0
            }
        }
    }

    /** Deletes all persisted AI chat files and returns the number of freed bytes. */
    fun clearAll(ctx: Context): Long {
        synchronized(lock) {
            val before = totalSizeBytes(ctx)
            try {
                dir(ctx).listFiles()?.forEach { it.delete() }
            } catch (_: Exception) {
            }
            val after = totalSizeBytes(ctx)
            return (before - after).coerceAtLeast(0L)
        }
    }

    /** Atomically updates a single session inside a project's stored chat state. */
    fun updateSession(
        ctx: Context,
        projectId: String,
        sessionId: String,
        transform: (AiChatSession?) -> AiChatSession?
    ): ProjectAiChatState = synchronized(lock) {
        val current = load(ctx, projectId)
        val existing = current.sessions.firstOrNull { it.id == sessionId }
        val updated = transform(existing)
        val nextList = current.sessions.toMutableList()
        val idx = nextList.indexOfFirst { it.id == sessionId }
        if (updated == null) {
            if (idx >= 0) nextList.removeAt(idx)
        } else {
            if (idx >= 0) nextList[idx] = updated else nextList.add(0, updated)
        }
        nextList.sortByDescending { it.updatedAt }
        val nextActive = when {
            nextList.any { it.id == current.activeSessionId } -> current.activeSessionId
            updated != null -> updated.id
            nextList.isNotEmpty() -> nextList.first().id
            else -> ""
        }
        val nextState = ProjectAiChatState(
            activeSessionId = nextActive,
            sessions = nextList
        )
        save(ctx, projectId, nextState)
        return nextState
    }
}

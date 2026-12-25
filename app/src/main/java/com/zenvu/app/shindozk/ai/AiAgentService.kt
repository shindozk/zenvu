package com.zenvu.app.shindozk.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiAgentService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_TOOL_TURNS = 6

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiTurnResult(
    val replyText: String,
    val executedTools: List<AiToolExecutionRecord>,
    val providerLabel: String
)

class AiAgentService {

    private fun systemPromptFor(langCode: String): String {
        val replyLang = when (langCode) {
            "pt" -> "Always reply in Portuguese (Brazil) in a direct, friendly, helpful way."
            "es" -> "Always reply in Spanish in a direct, friendly, helpful way."
            else -> "Always reply in English in a direct, friendly, helpful way."
        }
        return """
            You are Zenvu AI Copilot — an expert CapCut-style GPU video & audio visualizer assistant.
            $replyLang
            You have real tools that immediately modify the project, OpenGL ES 3.0 visualizer, particles, beat-reactive FX, timeline effect clips, text overlays, background, watermark, and export format.
            Rules:
            1. Whenever the user asks to change something or apply a style, CALL THE TOOLS immediately instead of only describing steps.
            2. Whenever you need to inspect current state before editing or deleting effects, call `get_project_state`.
            3. You may chain multiple tools in one turn (e.g., set style + set palette + add timeline effect + set aspect ratio).
            4. For broad requests ("Reels setup", "beat drop impact", "lofi vibe"), use `apply_skill_workflow` or combine specific tools for a complete result.
            5. After executing tools, summarize clearly in 1–3 concise sentences what was changed.
        """.trimIndent()
    }

    private val geminiTool: Tool by lazy {
        val declarations = EditorToolExecutor.TOOL_SPECS.map { spec ->
            val propsObj = spec.parametersJsonSchema.optJSONObject("properties") ?: JSONObject()
            val schemaProps = mutableMapOf<String, Schema>()
            val keys = propsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val def = propsObj.getJSONObject(key)
                val desc = def.optString("description", "")
                schemaProps[key] = when (def.optString("type")) {
                    "integer" -> Schema.integer(description = desc)
                    "number" -> Schema.double(description = desc)
                    "boolean" -> Schema.boolean(description = desc)
                    else -> Schema.string(description = desc)
                }
            }
            FunctionDeclaration(
                name = spec.name,
                description = spec.description,
                parameters = schemaProps,
                optionalParameters = schemaProps.keys.toList()
            )
        }
        Tool.functionDeclarations(declarations)
    }

    private fun buildGeminiModel(modelName: String, budgetTokens: Int, langCode: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptFor(langCode)) },
            tools = listOf(geminiTool),
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingBudget = budgetTokens
                    includeThoughts = false
                }
            }
        )

    suspend fun runAgentTurn(
        userPrompt: String,
        history: List<AiChatMessage>,
        prefs: AiAgentPreferences,
        bridge: EditorBridge,
        langCode: String = "en",
        onToolExecuted: suspend (AiToolExecutionRecord) -> Unit = {}
    ): AiTurnResult {
        val provider = prefs.activeProvider
        val settings = prefs.settingsFor(provider)

        return when (provider) {
            AiProviderKind.GEMINI_CLOUD -> {
                val effectiveBase = normalizeOpenAiBaseUrl(provider, settings.baseUrl)
                val isDefaultGoogle = effectiveBase.contains("generativelanguage.googleapis.com", ignoreCase = true)
                if (settings.apiKey.isNotBlank() || !isDefaultGoogle) {
                    val mappedModel = normalizeGeminiOpenAiModel(settings.modelId)
                    runOpenAiCompatibleAgentTurn(
                        provider = provider,
                        userPrompt = userPrompt,
                        history = history,
                        settings = settings.copy(baseUrl = effectiveBase, modelId = mappedModel),
                        bridge = bridge,
                        langCode = langCode,
                        onToolExecuted = onToolExecuted
                    )
                } else {
                    runGeminiAgentTurn(
                        userPrompt = userPrompt,
                        history = history,
                        customModelName = settings.modelId,
                        bridge = bridge,
                        langCode = langCode,
                        onToolExecuted = onToolExecuted
                    )
                }
            }

            AiProviderKind.ANTHROPIC -> {
                val effectiveBase = settings.baseUrl.ifBlank { provider.defaultBaseUrl }.trim().trimEnd('/')
                if (!effectiveBase.contains("api.anthropic.com", ignoreCase = true)) {
                    runOpenAiCompatibleAgentTurn(
                        provider = provider,
                        userPrompt = userPrompt,
                        history = history,
                        settings = settings.copy(baseUrl = effectiveBase),
                        bridge = bridge,
                        langCode = langCode,
                        onToolExecuted = onToolExecuted
                    )
                } else {
                    runAnthropicAgentTurn(
                        userPrompt = userPrompt,
                        history = history,
                        settings = settings.copy(baseUrl = effectiveBase),
                        bridge = bridge,
                        langCode = langCode,
                        onToolExecuted = onToolExecuted
                    )
                }
            }

            AiProviderKind.NVIDIA_NIM,
            AiProviderKind.OPENROUTER,
            AiProviderKind.OPENAI,
            AiProviderKind.GROQ,
            AiProviderKind.CUSTOM_OPENAI -> runOpenAiCompatibleAgentTurn(
                provider = provider,
                userPrompt = userPrompt,
                history = history,
                settings = settings.copy(baseUrl = normalizeOpenAiBaseUrl(provider, settings.baseUrl)),
                bridge = bridge,
                langCode = langCode,
                onToolExecuted = onToolExecuted
            )
        }
    }

    suspend fun fetchAvailableModels(
        provider: AiProviderKind,
        apiKey: String,
        baseUrl: String
    ): List<AiModelInfo> {
        val cleanKey = apiKey.trim()
        val effectiveBase = normalizeOpenAiBaseUrl(provider, baseUrl)

        if (provider == AiProviderKind.GEMINI_CLOUD &&
            cleanKey.isBlank() &&
            effectiveBase.contains("generativelanguage.googleapis.com", ignoreCase = true)
        ) {
            return provider.suggestedModels.map {
                AiModelInfo(id = it, displayName = it, ownedBy = "Firebase AI")
            }
        }

        val endpoint = "$effectiveBase/models"
        val headers = mutableMapOf("Accept" to "application/json")
        val isNativeAnthropic = provider == AiProviderKind.ANTHROPIC &&
            effectiveBase.contains("api.anthropic.com", ignoreCase = true)

        if (isNativeAnthropic) {
            if (cleanKey.isNotBlank()) headers["x-api-key"] = cleanKey
            headers["anthropic-version"] = "2023-06-01"
        } else if (cleanKey.isNotBlank()) {
            headers["Authorization"] = "Bearer $cleanKey"
        }

        if (provider == AiProviderKind.OPENROUTER) {
            headers["HTTP-Referer"] = "https://zenvu.app"
            headers["X-Title"] = "Zenvu Studio"
        }

        val respJson = withContext(Dispatchers.IO) {
            getJson(endpoint, headers)
        }
        return parseModelsList(provider, respJson)
    }

    private fun normalizeOpenAiBaseUrl(provider: AiProviderKind, rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/').ifBlank { provider.defaultBaseUrl.trimEnd('/') }
        return if (provider == AiProviderKind.GEMINI_CLOUD &&
            trimmed.contains("generativelanguage.googleapis.com", ignoreCase = true) &&
            !trimmed.endsWith("/openai", ignoreCase = true)
        ) {
            "$trimmed/openai"
        } else {
            trimmed
        }
    }

    private fun normalizeGeminiOpenAiModel(rawModel: String): String {
        val clean = rawModel.trim().removePrefix("models/")
        return when {
            clean.isBlank() ||
                clean.equals("gemini-4-hydrogen", ignoreCase = true) ||
                clean.equals("gemini-3.5-flash-lite", ignoreCase = true) ||
                clean.equals("gemini-3.8-flash", ignoreCase = true) -> "gemini-2.5-flash"
            else -> clean
        }
    }

    private fun parseModelsList(provider: AiProviderKind, json: JSONObject): List<AiModelInfo> {
        val collected = linkedMapOf<String, AiModelInfo>()

        val dataArr = json.optJSONArray("data")
        if (dataArr != null) {
            for (i in 0 until dataArr.length()) {
                val item = dataArr.optJSONObject(i) ?: continue
                val rawId = item.optString("id").trim()
                if (rawId.isBlank()) continue
                val cleanId = if (provider == AiProviderKind.GEMINI_CLOUD) rawId.removePrefix("models/") else rawId
                if (!isRelevantChatModel(provider, cleanId)) continue

                val disp = item.optString("display_name")
                    .ifBlank { item.optString("name") }
                    .ifBlank { cleanId }
                val owner = item.optString("owned_by")
                    .ifBlank { cleanId.substringBefore("/", "") }

                collected[cleanId] = AiModelInfo(
                    id = cleanId,
                    displayName = disp,
                    ownedBy = owner
                )
            }
        }

        // Fallback for Ollama native /api/tags or Gemini native /models schema
        if (collected.isEmpty()) {
            val modelsArr = json.optJSONArray("models")
            if (modelsArr != null) {
                for (i in 0 until modelsArr.length()) {
                    val item = modelsArr.optJSONObject(i) ?: continue
                    val rawId = item.optString("name").ifBlank { item.optString("model") }.trim()
                    if (rawId.isBlank()) continue
                    val cleanId = if (provider == AiProviderKind.GEMINI_CLOUD) rawId.removePrefix("models/") else rawId
                    if (!isRelevantChatModel(provider, cleanId)) continue
                    val disp = item.optString("displayName").ifBlank { cleanId }
                    collected[cleanId] = AiModelInfo(
                        id = cleanId,
                        displayName = disp,
                        ownedBy = cleanId.substringBefore("/", "")
                    )
                }
            }
        }

        val suggestedOrder = provider.suggestedModels
            .mapIndexed { idx, id -> id.lowercase() to idx }
            .toMap()

        return collected.values.sortedWith(
            compareBy<AiModelInfo>(
                { suggestedOrder[it.id.lowercase()] ?: Int.MAX_VALUE },
                { chatPriorityScore(provider, it.id) },
                { it.id.lowercase() }
            )
        )
    }

    private fun isRelevantChatModel(provider: AiProviderKind, id: String): Boolean {
        val low = id.lowercase()
        return when (provider) {
            AiProviderKind.GEMINI_CLOUD -> {
                ("gemini" in low || "gemma" in low) &&
                    "embedding" !in low &&
                    "aqa" !in low &&
                    "imagen" !in low &&
                    "veo" !in low &&
                    "lyria" !in low &&
                    "tts" !in low &&
                    "robotics" !in low
            }
            AiProviderKind.OPENAI -> {
                "embedding" !in low &&
                    "whisper" !in low &&
                    "tts-" !in low &&
                    "dall-e" !in low &&
                    "moderation" !in low &&
                    "babbage" !in low &&
                    "davinci" !in low &&
                    "sora" !in low &&
                    "transcribe" !in low
            }
            AiProviderKind.NVIDIA_NIM -> {
                "embed" !in low &&
                    "rerank" !in low &&
                    "guard" !in low &&
                    "nvclip" !in low &&
                    "parse" !in low
            }
            AiProviderKind.GROQ -> {
                "whisper" !in low &&
                    "guard" !in low &&
                    "playai-tts" !in low
            }
            else -> "embedding" !in low
        }
    }

    private fun chatPriorityScore(provider: AiProviderKind, id: String): Int {
        val low = id.lowercase()
        return when (provider) {
            AiProviderKind.GEMINI_CLOUD -> when {
                "2.5-flash" in low -> 0
                "2.5-pro" in low -> 1
                "2.0-flash" in low -> 2
                "flash" in low -> 3
                else -> 4
            }
            AiProviderKind.OPENAI -> when {
                low.startsWith("gpt-4.1") -> 0
                low.startsWith("gpt-4o") -> 1
                low.startsWith("o4") || low.startsWith("o3") -> 2
                low.startsWith("gpt-5") -> 0
                low.startsWith("gpt-") -> 3
                else -> 5
            }
            else -> 0
        }
    }

    private suspend fun runGeminiAgentTurn(
        userPrompt: String,
        history: List<AiChatMessage>,
        customModelName: String,
        bridge: EditorBridge,
        langCode: String,
        onToolExecuted: suspend (AiToolExecutionRecord) -> Unit
    ): AiTurnResult {
        val primaryName = customModelName.ifBlank { "gemini-4-hydrogen" }
        val budget = if (primaryName.contains("lite", ignoreCase = true)) 0 else 512
        val primary = buildGeminiModel(primaryName, budget, langCode)
        val fallback = buildGeminiModel("gemini-3.5-flash-lite", 0, langCode)

        val chatHistory = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.role == AiRole.USER) "user" else "model") {
                    text(msg.text)
                }
            }

        val executedRecords = mutableListOf<AiToolExecutionRecord>()
        val finalText = runWithGeminiFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            var response = chat.sendMessage(userPrompt)
            var steps = 0

            while (response.functionCalls.isNotEmpty() && steps < MAX_TOOL_TURNS) {
                steps++
                val responseParts = mutableListOf<FunctionResponsePart>()
                for (call in response.functionCalls) {
                    val argsJson = JSONObject()
                    call.args.forEach { (k, v) ->
                        argsJson.put(k, kotlinxJsonElementToOrgJson(v))
                    }
                    val (record, resultJson) = withContext(Dispatchers.Main) {
                        EditorToolExecutor.execute(bridge, call.name, argsJson)
                    }
                    executedRecords.add(record)
                    onToolExecuted(record)
                    responseParts.add(FunctionResponsePart(call.name, orgJsonToJsonObjectMap(resultJson)))
                }
                // Gemini generateContent/startChat only accepts "user" and "model" roles
                val responseContent = content(role = "user") {
                    responseParts.forEach { part(it) }
                }
                response = chat.sendMessage(responseContent)
            }

            response.text?.trim().orEmpty().ifBlank {
                doneFallbackText(langCode, executedRecords.size)
            }
        }

        return AiTurnResult(
            replyText = finalText,
            executedTools = executedRecords,
            providerLabel = "Gemini · Firebase AI"
        )
    }

    private suspend fun runGeminiRestAgentTurn(
        userPrompt: String,
        history: List<AiChatMessage>,
        settings: AiProviderSettings,
        bridge: EditorBridge,
        langCode: String,
        onToolExecuted: suspend (AiToolExecutionRecord) -> Unit
    ): AiTurnResult {
        val rawModel = settings.modelId.trim()
        val effectiveModel = when {
            rawModel.isBlank() ||
                rawModel.equals("gemini-4-hydrogen", ignoreCase = true) ||
                rawModel.equals("gemini-3.5-flash-lite", ignoreCase = true) ||
                rawModel.equals("gemini-3.8-flash", ignoreCase = true) -> "gemini-2.5-flash"
            else -> rawModel.removePrefix("models/")
        }

        val baseUrl = settings.baseUrl.ifBlank { AiProviderKind.GEMINI_CLOUD.defaultBaseUrl }.trimEnd('/')
        val endpoint = "$baseUrl/models/$effectiveModel:generateContent?key=${settings.apiKey.trim()}"

        val contents = JSONArray().apply {
            history.filter { !it.isError && it.text.isNotBlank() }.takeLast(12).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.role == AiRole.USER) "user" else "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
            }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            )
        }

        val toolsArr = JSONArray().put(
            JSONObject().put("functionDeclarations", EditorToolExecutor.toGeminiFunctionDeclarations())
        )
        val systemInstruction = JSONObject().put(
            "parts",
            JSONArray().put(JSONObject().put("text", systemPromptFor(langCode)))
        )

        val executedRecords = mutableListOf<AiToolExecutionRecord>()
        var replyText = ""

        for (step in 0 until MAX_TOOL_TURNS) {
            val body = JSONObject().apply {
                put("systemInstruction", systemInstruction)
                put("contents", contents)
                put("tools", toolsArr)
            }
            val respJson = withContext(Dispatchers.IO) {
                postJson(endpoint, mapOf("Content-Type" to "application/json"), body.toString())
            }

            val candidates = respJson.optJSONArray("candidates")
                ?: throw IllegalStateException("Invalid Gemini API response (no candidates).")
            if (candidates.length() == 0) {
                throw IllegalStateException("Gemini API returned empty candidates.")
            }

            val modelContent = candidates.getJSONObject(0).optJSONObject("content")
                ?: throw IllegalStateException("Gemini API returned empty content.")
            contents.put(modelContent)

            val parts = modelContent.optJSONArray("parts") ?: JSONArray()
            val fnCalls = mutableListOf<JSONObject>()
            val textParts = mutableListOf<String>()

            for (i in 0 until parts.length()) {
                val p = parts.getJSONObject(i)
                val fc = p.optJSONObject("functionCall")
                if (fc != null) {
                    fnCalls.add(fc)
                } else {
                    val txt = p.optString("text", "")
                    if (txt.isNotBlank()) textParts.add(txt)
                }
            }

            if (fnCalls.isNotEmpty()) {
                val respParts = JSONArray()
                for (fc in fnCalls) {
                    val fnName = fc.optString("name")
                    val argsObj = fc.optJSONObject("args") ?: JSONObject()
                    val (record, resultJson) = withContext(Dispatchers.Main) {
                        EditorToolExecutor.execute(bridge, fnName, argsObj)
                    }
                    executedRecords.add(record)
                    onToolExecuted(record)

                    respParts.put(
                        JSONObject().put(
                            "functionResponse",
                            JSONObject()
                                .put("name", fnName)
                                .put("response", resultJson)
                        )
                    )
                }
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", respParts)
                )
            } else {
                replyText = textParts.joinToString("\n").trim()
                break
            }
        }

        if (replyText.isBlank()) {
            replyText = doneFallbackText(langCode, executedRecords.size)
        }

        return AiTurnResult(
            replyText = replyText,
            executedTools = executedRecords,
            providerLabel = "Gemini · $effectiveModel"
        )
    }

    private suspend fun <T> runWithGeminiFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runOpenAiCompatibleAgentTurn(
        provider: AiProviderKind,
        userPrompt: String,
        history: List<AiChatMessage>,
        settings: AiProviderSettings,
        bridge: EditorBridge,
        langCode: String,
        onToolExecuted: suspend (AiToolExecutionRecord) -> Unit
    ): AiTurnResult {
        if (provider.requiresKey && settings.apiKey.isBlank()) {
            throw IllegalStateException("Configure the API Key for ${provider.displayName} first.")
        }

        val endpoint = settings.baseUrl.ifBlank { provider.defaultBaseUrl }.trimEnd('/') + "/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPromptFor(langCode)))
            history.filter { !it.isError && it.text.isNotBlank() }.takeLast(12).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.role == AiRole.USER) "user" else "assistant")
                        .put("content", msg.text)
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val toolsArray = EditorToolExecutor.toOpenAiToolsArray()
        val executedRecords = mutableListOf<AiToolExecutionRecord>()
        var replyText = ""
        val activeModel = settings.modelId.ifBlank { provider.defaultModel }
        var includeToolChoice = true

        for (step in 0 until MAX_TOOL_TURNS) {
            val body = JSONObject().apply {
                put("model", activeModel)
                put("messages", messages)
                put("tools", toolsArray)
                if (includeToolChoice) {
                    put("tool_choice", "auto")
                }
                put("temperature", 0.35)
            }

            val headers = mutableMapOf("Content-Type" to "application/json")
            if (settings.apiKey.isNotBlank()) {
                headers["Authorization"] = "Bearer ${settings.apiKey.trim()}"
            }
            if (provider == AiProviderKind.OPENROUTER) {
                headers["HTTP-Referer"] = "https://zenvu.app"
                headers["X-Title"] = "Zenvu Studio"
            }

            val respJson = withContext(Dispatchers.IO) {
                try {
                    postJson(endpoint, headers, body.toString())
                } catch (e: IllegalStateException) {
                    if (includeToolChoice && e.message.orEmpty().contains("tool_choice", ignoreCase = true)) {
                        includeToolChoice = false
                        body.remove("tool_choice")
                        postJson(endpoint, headers, body.toString())
                    } else {
                        throw e
                    }
                }
            }

            val choices = respJson.optJSONArray("choices")
                ?: throw IllegalStateException("Invalid response from ${provider.displayName}.")
            if (choices.length() == 0) {
                throw IllegalStateException("${provider.displayName} returned empty choices.")
            }

            val msgObj = choices.getJSONObject(0).getJSONObject("message")
            val sanitizedAssistant = JSONObject().apply {
                put("role", "assistant")
                val rawContent = if (msgObj.isNull("content")) "" else msgObj.optString("content", "")
                val tcs = msgObj.optJSONArray("tool_calls")
                if (rawContent.isNotBlank() || tcs == null || tcs.length() == 0) {
                    put("content", rawContent)
                }
                if (tcs != null && tcs.length() > 0) {
                    put("tool_calls", tcs)
                }
            }
            messages.put(sanitizedAssistant)

            val toolCalls = msgObj.optJSONArray("tool_calls")
            if (toolCalls != null && toolCalls.length() > 0) {
                for (i in 0 until toolCalls.length()) {
                    val tc = toolCalls.getJSONObject(i)
                    val tcId = tc.optString("id", "call_${step}_$i")
                    val fnObj = tc.getJSONObject("function")
                    val fnName = fnObj.optString("name")
                    val argsJson = parseToolArgsJson(fnObj.opt("arguments"))

                    val (record, resultJson) = withContext(Dispatchers.Main) {
                        EditorToolExecutor.execute(bridge, fnName, argsJson)
                    }
                    executedRecords.add(record)
                    onToolExecuted(record)

                    messages.put(
                        JSONObject().apply {
                            put("role", "tool")
                            put("tool_call_id", tcId)
                            put("name", fnName)
                            put("content", resultJson.toString())
                        }
                    )
                }
            } else {
                val rawReply = if (msgObj.isNull("content")) "" else msgObj.optString("content", "")
                replyText = stripReasoningTags(rawReply)
                break
            }
        }

        if (replyText.isBlank()) {
            replyText = doneFallbackText(langCode, executedRecords.size)
        }

        return AiTurnResult(
            replyText = replyText,
            executedTools = executedRecords,
            providerLabel = "${provider.displayName} · $activeModel"
        )
    }

    private suspend fun runAnthropicAgentTurn(
        userPrompt: String,
        history: List<AiChatMessage>,
        settings: AiProviderSettings,
        bridge: EditorBridge,
        langCode: String,
        onToolExecuted: suspend (AiToolExecutionRecord) -> Unit
    ): AiTurnResult {
        if (settings.apiKey.isBlank()) {
            throw IllegalStateException("Configure the API Key for Anthropic Claude first.")
        }

        val endpoint = settings.baseUrl.ifBlank { AiProviderKind.ANTHROPIC.defaultBaseUrl }.trimEnd('/') + "/messages"
        val messages = JSONArray().apply {
            history.filter { !it.isError && it.text.isNotBlank() }.takeLast(12).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.role == AiRole.USER) "user" else "assistant")
                        .put("content", msg.text)
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val toolsArray = EditorToolExecutor.toAnthropicToolsArray()
        val executedRecords = mutableListOf<AiToolExecutionRecord>()
        var replyText = ""
        val activeModel = settings.modelId.ifBlank { AiProviderKind.ANTHROPIC.defaultModel }

        for (step in 0 until MAX_TOOL_TURNS) {
            val body = JSONObject().apply {
                put("model", activeModel)
                put("max_tokens", 2048)
                put("system", systemPromptFor(langCode))
                put("messages", messages)
                put("tools", toolsArray)
            }
            val headers = mapOf(
                "Content-Type" to "application/json",
                "x-api-key" to settings.apiKey.trim(),
                "anthropic-version" to "2023-06-01"
            )

            val respJson = withContext(Dispatchers.IO) {
                postJson(endpoint, headers, body.toString())
            }

            val contentArr = respJson.optJSONArray("content") ?: JSONArray()
            messages.put(JSONObject().put("role", "assistant").put("content", contentArr))

            val toolUses = mutableListOf<JSONObject>()
            val textParts = mutableListOf<String>()
            for (i in 0 until contentArr.length()) {
                val block = contentArr.getJSONObject(i)
                when (block.optString("type")) {
                    "text" -> textParts.add(block.optString("text"))
                    "tool_use" -> toolUses.add(block)
                }
            }

            if (toolUses.isNotEmpty()) {
                val toolResultsContent = JSONArray()
                for (tu in toolUses) {
                    val toolId = tu.optString("id")
                    val fnName = tu.optString("name")
                    val inputObj = tu.optJSONObject("input") ?: JSONObject()
                    val (record, resultJson) = withContext(Dispatchers.Main) {
                        EditorToolExecutor.execute(bridge, fnName, inputObj)
                    }
                    executedRecords.add(record)
                    onToolExecuted(record)

                    toolResultsContent.put(
                        JSONObject().apply {
                            put("type", "tool_result")
                            put("tool_use_id", toolId)
                            put("content", resultJson.toString())
                        }
                    )
                }
                messages.put(JSONObject().put("role", "user").put("content", toolResultsContent))
            } else {
                replyText = textParts.joinToString("\n").trim()
                break
            }
        }

        if (replyText.isBlank()) {
            replyText = doneFallbackText(langCode, executedRecords.size)
        }

        return AiTurnResult(
            replyText = replyText,
            executedTools = executedRecords,
            providerLabel = "Claude · $activeModel"
        )
    }

    private fun parseToolArgsJson(rawArg: Any?): JSONObject {
        if (rawArg is JSONObject) return rawArg
        val str = (rawArg as? String)?.trim().orEmpty()
        if (str.isBlank()) return JSONObject()
        val unwrapped = str
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        return try {
            JSONObject(unwrapped)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun stripReasoningTags(text: String): String =
        text.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()

    private fun doneFallbackText(langCode: String, actionCount: Int): String = when (langCode) {
        "pt" -> if (actionCount > 0) "Edição aplicada ($actionCount ações executadas)." else "Sem resposta de texto do modelo."
        "es" -> if (actionCount > 0) "Edición aplicada ($actionCount acciones ejecutadas)." else "Sin respuesta de texto del modelo."
        else -> if (actionCount > 0) "Edit applied ($actionCount actions executed)." else "No text response returned by model."
    }

    private fun getJson(urlStr: String, headers: Map<String, String>): JSONObject {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            doInput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) {
                val errMsg = try {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty().ifBlank { raw }
                } catch (_: Exception) {
                    raw
                }
                throw IllegalStateException("HTTP $code: ${errMsg.take(180)}")
            }
            JSONObject(raw)
        } finally {
            conn.disconnect()
        }
    }

    private fun postJson(urlStr: String, headers: Map<String, String>, jsonBody: String): JSONObject {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doInput = true
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) {
                val errMsg = try {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty().ifBlank { raw }
                } catch (_: Exception) {
                    raw
                }
                throw IllegalStateException("HTTP $code: ${errMsg.take(240)}")
            }
            JSONObject(raw)
        } finally {
            conn.disconnect()
        }
    }

    private fun kotlinxJsonElementToOrgJson(el: kotlinx.serialization.json.JsonElement): Any? {
        return when (el) {
            is kotlinx.serialization.json.JsonNull -> JSONObject.NULL
            is kotlinx.serialization.json.JsonPrimitive -> {
                when {
                    el.isString -> el.content
                    el.content == "true" -> true
                    el.content == "false" -> false
                    el.content.toLongOrNull() != null -> el.content.toLong()
                    el.content.toDoubleOrNull() != null -> el.content.toDouble()
                    else -> el.content
                }
            }
            is kotlinx.serialization.json.JsonObject -> {
                JSONObject().apply {
                    el.forEach { (k, v) -> put(k, kotlinxJsonElementToOrgJson(v)) }
                }
            }
            is kotlinx.serialization.json.JsonArray -> {
                JSONArray().apply {
                    el.forEach { put(kotlinxJsonElementToOrgJson(it)) }
                }
            }
        }
    }

    private fun orgJsonToJsonObjectMap(obj: JSONObject): kotlinx.serialization.json.JsonObject {
        val map = mutableMapOf<String, kotlinx.serialization.json.JsonElement>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = anyToKotlinxJson(obj.opt(k))
        }
        return kotlinx.serialization.json.JsonObject(map)
    }

    private fun anyToKotlinxJson(value: Any?): kotlinx.serialization.json.JsonElement {
        return when (value) {
            null, JSONObject.NULL -> kotlinx.serialization.json.JsonNull
            is Boolean -> kotlinx.serialization.json.JsonPrimitive(value)
            is Number -> kotlinx.serialization.json.JsonPrimitive(value)
            is String -> kotlinx.serialization.json.JsonPrimitive(value)
            is JSONObject -> orgJsonToJsonObjectMap(value)
            is JSONArray -> {
                val list = (0 until value.length()).map { anyToKotlinxJson(value.opt(it)) }
                kotlinx.serialization.json.JsonArray(list)
            }
            else -> kotlinx.serialization.json.JsonPrimitive(value.toString())
        }
    }
}

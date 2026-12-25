package com.zenvu.app.shindozk.ai

import android.content.Context

enum class AiProviderKind(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val requiresKey: Boolean,
    val suggestedModels: List<String>,
    val badge: String
) {
    GEMINI_CLOUD(
        id = "gemini_cloud",
        displayName = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-4-hydrogen",
        requiresKey = false,
        suggestedModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-4-hydrogen"
        ),
        badge = "OpenAI / Firebase"
    ),
    NVIDIA_NIM(
        id = "nvidia_nim",
        displayName = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModel = "meta/llama-3.3-70b-instruct",
        requiresKey = true,
        suggestedModels = listOf(
            "meta/llama-3.3-70b-instruct",
            "qwen/qwen2.5-coder-32b-instruct",
            "nvidia/llama-3.1-nemotron-70b-instruct",
            "deepseek-ai/deepseek-v3.2"
        ),
        badge = "NIM API"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemini-2.5-flash",
        requiresKey = true,
        suggestedModels = listOf(
            "google/gemini-2.5-flash",
            "anthropic/claude-3.5-sonnet",
            "openai/gpt-4o-mini",
            "meta-llama/llama-3.3-70b-instruct"
        ),
        badge = "Multi-Model"
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        requiresKey = true,
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "o4-mini"),
        badge = "API Key"
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-haiku-latest",
        requiresKey = true,
        suggestedModels = listOf("claude-3-5-haiku-latest", "claude-3-7-sonnet-latest", "claude-sonnet-4-0"),
        badge = "API Key"
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        requiresKey = true,
        suggestedModels = listOf("llama-3.3-70b-versatile", "qwen-qwq-32b", "mixtral-8x7b-32768"),
        badge = "Fast"
    ),
    CUSTOM_OPENAI(
        id = "custom",
        displayName = "Custom / Ollama",
        defaultBaseUrl = "http://10.0.2.2:11434/v1",
        defaultModel = "llama3.2",
        requiresKey = false,
        suggestedModels = listOf("llama3.2", "qwen2.5", "deepseek-r1"),
        badge = "Endpoint"
    );

    companion object {
        fun fromId(id: String?): AiProviderKind =
            entries.firstOrNull { it.id == id } ?: GEMINI_CLOUD
    }
}

data class AiModelInfo(
    val id: String,
    val displayName: String = id,
    val ownedBy: String = ""
)

data class ProviderModelsUiState(
    val models: List<AiModelInfo> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastKeySignature: String = ""
)

data class AiProviderSettings(
    val apiKey: String = "",
    val baseUrl: String = "",
    val modelId: String = ""
)

data class AiAgentPreferences(
    val activeProvider: AiProviderKind = AiProviderKind.GEMINI_CLOUD,
    val configs: Map<AiProviderKind, AiProviderSettings> = emptyMap()
) {
    fun settingsFor(kind: AiProviderKind): AiProviderSettings {
        val raw = configs[kind] ?: AiProviderSettings()
        val rawUrl = raw.baseUrl.trim()
        val normalizedUrl = when {
            rawUrl.isBlank() -> kind.defaultBaseUrl
            kind == AiProviderKind.GEMINI_CLOUD &&
                rawUrl.equals("https://generativelanguage.googleapis.com/v1beta", ignoreCase = true) ->
                kind.defaultBaseUrl
            else -> rawUrl
        }
        return AiProviderSettings(
            apiKey = raw.apiKey,
            baseUrl = normalizedUrl,
            modelId = raw.modelId.ifBlank { kind.defaultModel }
        )
    }

    companion object {
        private const val PREFS = "zenvu_ai_providers"
        private const val KEY_ACTIVE = "active_provider"

        fun load(ctx: Context): AiAgentPreferences {
            val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val active = AiProviderKind.fromId(p.getString(KEY_ACTIVE, AiProviderKind.GEMINI_CLOUD.id))
            val map = mutableMapOf<AiProviderKind, AiProviderSettings>()
            for (kind in AiProviderKind.entries) {
                val savedUrl = p.getString("url_${kind.id}", kind.defaultBaseUrl) ?: kind.defaultBaseUrl
                val effectiveUrl = if (
                    kind == AiProviderKind.GEMINI_CLOUD &&
                    savedUrl.trim().equals("https://generativelanguage.googleapis.com/v1beta", ignoreCase = true)
                ) {
                    kind.defaultBaseUrl
                } else {
                    savedUrl
                }
                map[kind] = AiProviderSettings(
                    apiKey = p.getString("key_${kind.id}", "") ?: "",
                    baseUrl = effectiveUrl,
                    modelId = p.getString("model_${kind.id}", kind.defaultModel) ?: kind.defaultModel
                )
            }
            return AiAgentPreferences(activeProvider = active, configs = map)
        }

        fun save(ctx: Context, prefs: AiAgentPreferences) {
            val e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            e.putString(KEY_ACTIVE, prefs.activeProvider.id)
            for (kind in AiProviderKind.entries) {
                val cfg = prefs.configs[kind]
                if (cfg != null) {
                    e.putString("key_${kind.id}", cfg.apiKey.trim())
                    e.putString("url_${kind.id}", cfg.baseUrl.trim())
                    e.putString("model_${kind.id}", cfg.modelId.trim())
                }
            }
            e.apply()
        }
    }
}

enum class AiRole {
    USER,
    ASSISTANT
}

data class AiToolExecutionRecord(
    val toolName: String,
    val summary: String,
    val success: Boolean = true
)

data class AiChatMessage(
    val id: String,
    val role: AiRole,
    val text: String,
    val toolCalls: List<AiToolExecutionRecord> = emptyList(),
    val providerLabel: String = "",
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiChatSession(
    val id: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<AiChatMessage> = emptyList(),
    val draft: String = ""
)

data class ProjectAiChatState(
    val activeSessionId: String = "",
    val sessions: List<AiChatSession> = emptyList()
) {
    val activeSession: AiChatSession?
        get() = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()
}

data class AiSkillTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String
)

object ZenvuAiSkills {
    fun skillsFor(langCode: String): List<AiSkillTemplate> = when (langCode) {
        "pt" -> listOf(
            AiSkillTemplate(
                id = "beat_drop",
                title = "Impacto de Drop",
                subtitle = "Zoom, shake e onda na batida",
                prompt = "Aplique a skill de Impacto de Drop no trecho atual: adicione Zoom e Shake na timeline, ative partículas de faísca com explosão na batida e onda de choque forte."
            ),
            AiSkillTemplate(
                id = "lofi_chill",
                title = "Vibe Lo-Fi Chill",
                subtitle = "Cores suaves, bokeh e grão",
                prompt = "Transforme o projeto no estilo Lo-Fi Chill: use o visualizer ChillNation com paleta Chill Sunset, partículas bokeh suaves, sem shake agressivo e leve granulação cinematográfica."
            ),
            AiSkillTemplate(
                id = "reels_vertical",
                title = "Reels / TikTok 9:16",
                subtitle = "Formato vertical FHD 60fps",
                prompt = "Prepare o vídeo para Reels/TikTok: configure formato 9:16 em 1080p 60fps, centralize o espectro, ajuste texto legível na parte inferior e deixe o visual bem vivo."
            ),
            AiSkillTemplate(
                id = "cyber_neon",
                title = "Cyberpunk Neon",
                subtitle = "NCS, aberração e glitch",
                prompt = "Crie um visual Cyberpunk Neon intenso com paleta Cyber, brilho alto, aberração cromática e adicione um clipe de Glitch e Cromático na timeline."
            ),
            AiSkillTemplate(
                id = "minimal_clean",
                title = "Minimal Clean",
                subtitle = "Órbita elegante e limpa",
                prompt = "Deixe a edição minimalista e elegante usando o estilo Órbita, partículas de poeira sutis, paleta Material You e remova excessos de efeito."
            ),
            AiSkillTemplate(
                id = "beat_sync_sequence",
                title = "Sequência na Batida",
                subtitle = "Múltiplas faixas FX na timeline",
                prompt = "Crie uma sequência dinâmica na batida usando batch_add_timeline_effects com Zoom (0–3s), Shake (0–2.5s), Flash (2.5–4s) e Glitch (3.5–6s) distribuídos em faixas separadas na timeline."
            ),
            AiSkillTemplate(
                id = "clear_fx",
                title = "Limpar Efeitos",
                subtitle = "Remove clipes da timeline",
                prompt = "Limpe todos os clipes de efeito da timeline e suavize os efeitos de batida."
            )
        )
        "es" -> listOf(
            AiSkillTemplate(
                id = "beat_drop",
                title = "Impacto Drop",
                subtitle = "Zoom, shake y onda al ritmo",
                prompt = "Aplica la skill de Impacto Drop: añade Zoom y Shake en la línea de tiempo, activa partículas de chispas al ritmo y onda de choque."
            ),
            AiSkillTemplate(
                id = "lofi_chill",
                title = "Vibra Lo-Fi Chill",
                subtitle = "Tonos suaves, bokeh y grano",
                prompt = "Cambia el proyecto al estilo Lo-Fi Chill: usa ChillNation con paleta Chill Sunset, partículas bokeh suaves, sin shake y grano cinematográfico ligero."
            ),
            AiSkillTemplate(
                id = "reels_vertical",
                title = "Reels / TikTok 9:16",
                subtitle = "Formato vertical FHD 60fps",
                prompt = "Prepara el video para Reels/TikTok: configura formato 9:16 en 1080p 60fps, centra el espectro y deja el texto en la parte inferior."
            ),
            AiSkillTemplate(
                id = "cyber_neon",
                title = "Cyberpunk Neón",
                subtitle = "NCS, aberración y glitch",
                prompt = "Crea un look Cyberpunk Neón con paleta Cyber, brillo alto, aberración cromática y añade clips de Glitch y Cromático en la línea de tiempo."
            ),
            AiSkillTemplate(
                id = "minimal_clean",
                title = "Minimal Limpio",
                subtitle = "Órbita elegante y limpia",
                prompt = "Haz la edición minimalista con estilo Órbita, partículas de polvo sutiles, paleta Material You y limpia excesos de efecto."
            ),
            AiSkillTemplate(
                id = "beat_sync_sequence",
                title = "Secuencia al Ritmo",
                subtitle = "Múltiples pistas FX en timeline",
                prompt = "Crea una secuencia dinámica al ritmo usando batch_add_timeline_effects con Zoom (0–3s), Shake (0–2.5s), Flash (2.5–4s) y Glitch (3.5–6s) en pistas separadas."
            ),
            AiSkillTemplate(
                id = "clear_fx",
                title = "Limpiar Efectos",
                subtitle = "Quita clips de la timeline",
                prompt = "Elimina todos los clips de efectos de la línea de tiempo y suaviza los efectos de ritmo."
            )
        )
        else -> listOf(
            AiSkillTemplate(
                id = "beat_drop",
                title = "Beat Drop Impact",
                subtitle = "Zoom, shake & shockwave",
                prompt = "Apply the Beat Drop Impact skill: add Zoom and Shake to the timeline, enable spark particles bursting on the beat, and add a strong shockwave."
            ),
            AiSkillTemplate(
                id = "lofi_chill",
                title = "Lo-Fi Chill Vibe",
                subtitle = "Warm tones, bokeh & grain",
                prompt = "Transform the project into Lo-Fi Chill: use ChillNation visualizer with Chill Sunset palette, soft bokeh particles, no heavy shake, and subtle film grain."
            ),
            AiSkillTemplate(
                id = "reels_vertical",
                title = "Reels / TikTok 9:16",
                subtitle = "Vertical 1080p 60fps",
                prompt = "Prepare the video for Reels/TikTok: set 9:16 vertical format at 1080p 60fps, center the spectrum, set bottom legible text, and boost glow."
            ),
            AiSkillTemplate(
                id = "cyber_neon",
                title = "Cyberpunk Neon",
                subtitle = "NCS, RGB split & glitch",
                prompt = "Create an intense Cyberpunk Neon look with Cyber palette, strong glow, chromatic aberration, and add Glitch and Chroma clips to the timeline."
            ),
            AiSkillTemplate(
                id = "minimal_clean",
                title = "Minimal Clean",
                subtitle = "Sleek orbit & soft dust",
                prompt = "Make the edit clean and minimal using Orbit style, subtle dust particles, Material You palette, and remove heavy beat effects."
            ),
            AiSkillTemplate(
                id = "beat_sync_sequence",
                title = "Beat FX Sequence",
                subtitle = "Layered multi-lane FX clips",
                prompt = "Build a rhythmic beat-synced FX sequence using batch_add_timeline_effects with Zoom (0–3s), Shake (0–2.5s), Flash (2.5–4s), and Glitch (3.5–6s) across separate timeline lanes."
            ),
            AiSkillTemplate(
                id = "clear_fx",
                title = "Clear Effects",
                subtitle = "Remove timeline FX clips",
                prompt = "Clear all effect clips from the timeline and soften heavy beat effects."
            )
        )
    }

    val DEFAULT_SKILLS: List<AiSkillTemplate> get() = skillsFor("en")
}

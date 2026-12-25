package com.zenvu.app.shindozk.ai

import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

interface EditorBridge {
    fun inspectStateJson(): JSONObject
    fun mutateConfig(mutator: (Config) -> Unit)
    fun addTimelineEffect(type: Int, startMs: Long?, endMs: Long?, fullTrack: Boolean): EffectClip
    fun batchAddTimelineEffects(specs: List<Triple<Int, Long?, Long?>>): List<EffectClip>
    fun moveOrResizeTimelineEffect(index: Int?, typeNameOrId: String?, startMs: Long?, endMs: Long?): EffectClip?
    fun duplicateTimelineEffect(index: Int?, typeNameOrId: String?, startMs: Long?): EffectClip?
    fun removeTimelineEffect(index: Int?, typeNameOrId: String?): Boolean
    fun clearTimelineEffects()
    fun splitTimelineEffect(atMs: Long?): Boolean
    fun applyVisualPreset(presetIndex: Int)
    fun applyEffectCombo(comboIndex: Int)
    fun playbackAction(action: String, positionMs: Long?, trimStartMs: Long?, trimEndMs: Long?)
    fun renameProject(name: String)
    fun undoOrRedo(redo: Boolean): Boolean
}

data class ToolSpec(
    val name: String,
    val description: String,
    val parametersJsonSchema: JSONObject
)

object EditorToolExecutor {

    val TOOL_SPECS: List<ToolSpec> = listOf(
        ToolSpec(
            name = "get_project_state",
            description = "Lê todo o estado atual do projeto, timeline, áudio, estilo visual, cores, partículas, texto, marca d'água e formato.",
            parametersJsonSchema = objSchema()
        ),
        ToolSpec(
            name = "set_visualizer_style",
            description = "Altera o estilo do visualizer (0=NCS Radial, 1=TrapNation, 2=ChillNation, 3=Barras, 4=Órbita, 5=Espelho, 6=Anéis) e seus parâmetros de forma/movimento/brilho.",
            parametersJsonSchema = objSchema(
                "style" to intProp("0=NCS Radial, 1=TrapNation, 2=ChillNation, 3=Barras, 4=Órbita, 5=Espelho, 6=Anéis"),
                "barCount" to intProp("Quantidade de barras (24 a 128)"),
                "barThickness" to numProp("Espessura das barras (0.4 a 2.2)"),
                "sensitivity" to numProp("Sensibilidade ao áudio (0.4 a 2.5)"),
                "smoothing" to numProp("Suavização (0.1 a 0.95)"),
                "scale" to numProp("Escala geral (0.5 a 1.6)"),
                "verticalOffset" to numProp("Deslocamento vertical (-0.45 a 0.45)"),
                "rotationSpeed" to numProp("Velocidade de rotação (-1.5 a 1.5)"),
                "glowEnabled" to boolProp("Ativar brilho neon/glow"),
                "glowStrength" to numProp("Intensidade do brilho (0.0 a 1.5)")
            )
        ),
        ToolSpec(
            name = "set_palette_or_colors",
            description = "Define paleta predefinida ou cores hex personalizadas (#RRGGBB) para o visualizer e fundo.",
            parametersJsonSchema = objSchema(
                "paletteIndex" to intProp("0=NCS Neon, 1=Trap Gold, 2=Chill Sunset, 3=Cyber, 4=Emerald, 5=Mono, 6=Material You"),
                "primaryHex" to strProp("Cor primária em hex ex: #FF38BDF8"),
                "secondaryHex" to strProp("Cor secundária em hex ex: #FFEC4899"),
                "bgHex" to strProp("Cor de fundo em hex ex: #FF0B0614"),
                "colorOnBeat" to boolProp("Alternar/pulsar cor na batida")
            )
        ),
        ToolSpec(
            name = "set_particles",
            description = "Configura o sistema de partículas GPU (poeira, faíscas, bokeh, estrelas, chuva, órbita, confete).",
            parametersJsonSchema = objSchema(
                "enabled" to boolProp("Ativar/desativar partículas"),
                "particleStyle" to intProp("0=Poeira, 1=Faíscas, 2=Bokeh, 3=Estrelas, 4=Chuva, 5=Órbita, 6=Confete"),
                "density" to numProp("Densidade (0.1 a 1.5)"),
                "speed" to numProp("Velocidade (0.2 a 2.5)"),
                "burstOnBeat" to boolProp("Explodir partículas na batida")
            )
        ),
        ToolSpec(
            name = "set_beat_effects",
            description = "Configura efeitos reativos à batida: shake de graves, zoom punch, aberração cromática, onda de choque, flash e granulação.",
            parametersJsonSchema = objSchema(
                "bassShake" to boolProp("Ativar tremor nos graves"),
                "shakeStrength" to numProp("Força do tremor (0.0 a 1.5)"),
                "zoomPunch" to numProp("Força do zoom na batida (0.0 a 1.5)"),
                "chromaticEnabled" to boolProp("Ativar aberração cromática RGB"),
                "chromaticStrength" to numProp("Intensidade cromática (0.0 a 1.5)"),
                "shockwave" to boolProp("Ativar onda de choque"),
                "shockwaveStrength" to numProp("Intensidade da onda de choque (0.0 a 1.5)"),
                "beatFlash" to boolProp("Ativar flash de luz na batida"),
                "beatSensitivity" to numProp("Limiar/sensibilidade da batida (0.1 a 1.2)"),
                "grainEnabled" to boolProp("Ativar granulação de filme"),
                "grainAmount" to numProp("Intensidade da granulação (0.0 a 1.0)")
            )
        ),
        ToolSpec(
            name = "add_timeline_effect",
            description = "Adiciona um clipe de efeito na linha do tempo. Efeitos sobrepostos no tempo ganham automaticamente sua própria linha (FX 1, FX 2, ...) estilo CapCut. Tipos: shake, zoom, flash, chroma, spin, burst, color, glitch, wave, dolly.",
            parametersJsonSchema = objSchema(
                "effectType" to strProp("Nome ou índice: shake(0), zoom(1), flash(2), chroma(3), spin(4), burst(5), color(6), glitch(7), wave(8), dolly(9)"),
                "startMs" to intProp("Início opcional em ms (se omitido usa o playhead atual)"),
                "endMs" to intProp("Fim opcional em ms (se omitido usa +2500ms)"),
                "fullTrack" to boolProp("Aplicar no áudio/duração inteira")
            )
        ),
        ToolSpec(
            name = "batch_add_timeline_effects",
            description = "Adiciona vários clipes de efeito na timeline em uma única chamada (ótimo para drops e sequências sincronizadas; clipes sobrepostos são distribuídos em linhas separadas).",
            parametersJsonSchema = objSchema(
                "clipsSpec" to strProp("JSON array ou lista separada por ';' no formato 'tipo,startMs,endMs;...' ou '[{\"effectType\":\"zoom\",\"startMs\":0,\"endMs\":2500}]'")
            )
        ),
        ToolSpec(
            name = "move_or_resize_timeline_effect",
            description = "Move ou redimensiona um clipe de efeito já existente na timeline alterando startMs e/ou endMs.",
            parametersJsonSchema = objSchema(
                "index" to intProp("Índice 0-based do clipe na timeline"),
                "effectType" to strProp("Nome do efeito caso não informe o índice"),
                "startMs" to intProp("Novo tempo de início em ms"),
                "endMs" to intProp("Novo tempo de fim em ms")
            )
        ),
        ToolSpec(
            name = "duplicate_timeline_effect",
            description = "Duplica um clipe de efeito existente para outra posição na timeline.",
            parametersJsonSchema = objSchema(
                "index" to intProp("Índice 0-based do clipe"),
                "effectType" to strProp("Nome do efeito caso não informe o índice"),
                "startMs" to intProp("Posição inicial opcional em ms para a cópia")
            )
        ),
        ToolSpec(
            name = "remove_timeline_effect",
            description = "Remove um clipe de efeito da timeline por índice ou nome do efeito.",
            parametersJsonSchema = objSchema(
                "index" to intProp("Índice do clipe na timeline (0-based)"),
                "effectType" to strProp("Nome ou tipo do efeito caso não informe índice")
            )
        ),
        ToolSpec(
            name = "clear_timeline_effects",
            description = "Remove todos os clipes de efeito da timeline deixando a faixa de efeitos limpa.",
            parametersJsonSchema = objSchema()
        ),
        ToolSpec(
            name = "split_timeline_effect",
            description = "Divide o clipe de efeito que está sob o playhead (ou no tempo informado).",
            parametersJsonSchema = objSchema(
                "atMs" to intProp("Posição em milissegundos onde dividir (opcional)")
            )
        ),
        ToolSpec(
            name = "edit_text_overlay",
            description = "Edita texto sobreposto no vídeo (título, artista, posição, estilo, fonte, animação, tamanho e pulso na batida).",
            parametersJsonSchema = objSchema(
                "showText" to boolProp("Exibir texto no vídeo"),
                "titleText" to strProp("Texto principal/título"),
                "artistText" to strProp("Subtítulo/artista"),
                "position" to intProp("0=Inferior, 1=Centro, 2=Superior"),
                "style" to intProp("0=Preenchido, 1=Contornado, 2=Neon"),
                "fontIndex" to intProp("Índice da fonte (0 a 11)"),
                "animIndex" to intProp("0=Nenhuma, 1=Pulso, 2=Bounce, 3=Fade, 4=Slide, 5=Neon, 6=Glitch, 7=Onda, 8=Zoom"),
                "textSize" to numProp("Tamanho do texto (0.6 a 2.0)"),
                "textBeat" to boolProp("Pulsar texto com a batida")
            )
        ),
        ToolSpec(
            name = "set_background_settings",
            description = "Ajusta fundo animado, desfoque, escurecimento, vinheta, zoom na batida e capa central.",
            parametersJsonSchema = objSchema(
                "useBgImage" to boolProp("Usar imagem/arte no fundo"),
                "animatedBg" to boolProp("Animar movimento do fundo"),
                "bgBlur" to numProp("Desfoque do fundo (0.0 a 1.0)"),
                "bgDim" to numProp("Escurecimento do fundo (0.0 a 1.0)"),
                "vignette" to numProp("Vinheta nas bordas (0.0 a 1.0)"),
                "bgBeatZoom" to boolProp("Zoom do fundo na batida"),
                "bgBeatStrength" to numProp("Força do zoom de fundo (0.0 a 1.5)"),
                "showCenterCover" to boolProp("Mostrar capa circular no centro"),
                "centerSize" to numProp("Tamanho da capa central (0.5 a 1.6)")
            )
        ),
        ToolSpec(
            name = "set_logo_watermark",
            description = "Configura posição, opacidade e tamanho da marca d'água no vídeo.",
            parametersJsonSchema = objSchema(
                "logoEnabled" to boolProp("Exibir marca d'água"),
                "logoPosition" to intProp("0=Sup. esq., 1=Sup. dir., 2=Inf. esq., 3=Inf. dir."),
                "logoSize" to numProp("Tamanho (0.5 a 2.0)"),
                "logoOpacity" to numProp("Opacidade (0.1 a 1.0)")
            )
        ),
        ToolSpec(
            name = "set_export_format",
            description = "Define proporção do vídeo (9:16, 16:9, 1:1), resolução FHD 1080p, FPS (30 ou 60) e loop de áudio.",
            parametersJsonSchema = objSchema(
                "aspectRatio" to intProp("0=9:16 Vertical, 1=16:9 Widescreen, 2=1:1 Quadrado"),
                "export1080p" to boolProp("True para 1080p FHD, false para 720p HD"),
                "exportFps" to intProp("30 ou 60 fps"),
                "loopAudio" to boolProp("Repetir áudio em loop no preview")
            )
        ),
        ToolSpec(
            name = "playback_control",
            description = "Controla reprodução, playhead, faixa demo ou intervalo de corte (trim).",
            parametersJsonSchema = objSchema(
                "action" to strProp("play | pause | seek | start_demo | set_trim"),
                "positionMs" to intProp("Posição para seek em ms"),
                "trimStartMs" to intProp("Início do corte em ms"),
                "trimEndMs" to intProp("Fim do corte em ms")
            )
        ),
        ToolSpec(
            name = "apply_skill_workflow",
            description = "Executa uma skill completa de edição CapCut (combina visual, cores, partículas, efeitos GPU, formato e clipes na timeline).",
            parametersJsonSchema = objSchema(
                "skillId" to strProp("beat_drop | lofi_chill | reels_vertical | cyber_neon | minimal_clean | glitch_club | beat_sync_sequence | sunset_vaporwave")
            )
        ),
        ToolSpec(
            name = "rename_project",
            description = "Renomeia o projeto atual.",
            parametersJsonSchema = objSchema(
                "name" to strProp("Novo nome do projeto")
            )
        ),
        ToolSpec(
            name = "undo_last_edit",
            description = "Desfaz ou refaz a última alteração de edição.",
            parametersJsonSchema = objSchema(
                "redo" to boolProp("False para desfazer (undo), true para refazer (redo)")
            )
        )
    )

    fun execute(
        bridge: EditorBridge,
        name: String,
        args: JSONObject
    ): Pair<AiToolExecutionRecord, JSONObject> {
        return try {
            when (name) {
                "get_project_state" -> {
                    val stateJson = bridge.inspectStateJson()
                    AiToolExecutionRecord(name, "Estado do projeto lido", true) to stateJson
                }

                "set_visualizer_style" -> {
                    val styleName = args.optNullableInt("style")?.let {
                        Config.STYLE_NAMES[it.coerceIn(0, Config.STYLE_NAMES.lastIndex)]
                    }
                    bridge.mutateConfig { cfg ->
                        args.optNullableInt("style")?.let { cfg.style = it.coerceIn(0, Config.STYLE_NAMES.lastIndex) }
                        args.optNullableInt("barCount")?.let { cfg.barCount = it.coerceIn(24, 128) }
                        args.optNullableFloat("barThickness")?.let { cfg.barThickness = it.coerceIn(0.4f, 2.2f) }
                        args.optNullableFloat("sensitivity")?.let { cfg.sensitivity = it.coerceIn(0.4f, 2.5f) }
                        args.optNullableFloat("smoothing")?.let { cfg.smoothing = it.coerceIn(0.1f, 0.95f) }
                        args.optNullableFloat("scale")?.let { cfg.scale = it.coerceIn(0.5f, 1.6f) }
                        args.optNullableFloat("verticalOffset")?.let { cfg.verticalOffset = it.coerceIn(-0.45f, 0.45f) }
                        args.optNullableFloat("rotationSpeed")?.let { cfg.rotationSpeed = it.coerceIn(-1.5f, 1.5f) }
                        args.optNullableBool("glowEnabled")?.let { cfg.glowEnabled = it }
                        args.optNullableFloat("glowStrength")?.let { cfg.glowStrength = it.coerceIn(0f, 1.5f) }
                    }
                    val desc = styleName?.let { "Estilo: $it" } ?: "Parâmetros do visualizer ajustados"
                    AiToolExecutionRecord(name, desc, true) to okJson(desc)
                }

                "set_palette_or_colors" -> {
                    var summary = "Cores atualizadas"
                    bridge.mutateConfig { cfg ->
                        args.optNullableInt("paletteIndex")?.let { idx ->
                            val clamped = idx.coerceIn(0, Config.PALETTE_NAMES.lastIndex)
                            cfg.applyPalette(clamped)
                            summary = "Paleta: ${Config.PALETTE_NAMES[clamped]}"
                        }
                        parseHexColor(args.optString("primaryHex"))?.let { cfg.primaryColor = it }
                        parseHexColor(args.optString("secondaryHex"))?.let { cfg.secondaryColor = it }
                        parseHexColor(args.optString("bgHex"))?.let { cfg.bgColor = it }
                        args.optNullableBool("colorOnBeat")?.let { cfg.colorOnBeat = it }
                    }
                    AiToolExecutionRecord(name, summary, true) to okJson(summary)
                }

                "set_particles" -> {
                    bridge.mutateConfig { cfg ->
                        args.optNullableBool("enabled")?.let { cfg.particlesEnabled = it }
                        args.optNullableInt("particleStyle")?.let {
                            cfg.particleStyle = it.coerceIn(0, Config.PARTICLE_NAMES.lastIndex)
                        }
                        args.optNullableFloat("density")?.let { cfg.particleDensity = it.coerceIn(0.1f, 1.5f) }
                        args.optNullableFloat("speed")?.let { cfg.particleSpeed = it.coerceIn(0.2f, 2.5f) }
                        args.optNullableBool("burstOnBeat")?.let { cfg.particleBurst = it }
                    }
                    AiToolExecutionRecord(name, "Partículas configuradas", true) to okJson("Partículas atualizadas")
                }

                "set_beat_effects" -> {
                    bridge.mutateConfig { cfg ->
                        args.optNullableBool("bassShake")?.let { cfg.bassShake = it }
                        args.optNullableFloat("shakeStrength")?.let { cfg.shakeStrength = it.coerceIn(0f, 1.5f) }
                        args.optNullableFloat("zoomPunch")?.let { cfg.zoomPunch = it.coerceIn(0f, 1.5f) }
                        args.optNullableBool("chromaticEnabled")?.let { cfg.chromaticEnabled = it }
                        args.optNullableFloat("chromaticStrength")?.let { cfg.chromaticStrength = it.coerceIn(0f, 1.5f) }
                        args.optNullableBool("shockwave")?.let { cfg.shockwave = it }
                        args.optNullableFloat("shockwaveStrength")?.let { cfg.shockwaveStrength = it.coerceIn(0f, 1.5f) }
                        args.optNullableBool("beatFlash")?.let { cfg.beatFlash = it }
                        args.optNullableFloat("beatSensitivity")?.let { cfg.beatSensitivity = it.coerceIn(0.1f, 1.2f) }
                        args.optNullableBool("grainEnabled")?.let { cfg.grainEnabled = it }
                        args.optNullableFloat("grainAmount")?.let { cfg.grainAmount = it.coerceIn(0f, 1.0f) }
                    }
                    AiToolExecutionRecord(name, "Efeitos de batida ajustados", true) to okJson("Efeitos de batida aplicados")
                }

                "add_timeline_effect" -> {
                    val type = resolveEffectType(args.optString("effectType"))
                    val startMs = args.optNullableLong("startMs")
                    val endMs = args.optNullableLong("endMs")
                    val fullTrack = args.optBoolean("fullTrack", false)
                    val clip = bridge.addTimelineEffect(type, startMs, endMs, fullTrack)
                    val msg = "+ ${clip.name()} (${clip.startMs}ms–${clip.endMs}ms)"
                    AiToolExecutionRecord(name, msg, true) to JSONObject().apply {
                        put("ok", true)
                        put("addedEffect", clip.name())
                        put("startMs", clip.startMs)
                        put("endMs", clip.endMs)
                    }
                }

                "batch_add_timeline_effects" -> {
                    val parsed = parseBatchEffectSpecs(args)
                    if (parsed.isEmpty()) {
                        val errMsg = "Nenhum efeito válido informado em clipsSpec"
                        AiToolExecutionRecord(name, errMsg, false) to okJson(errMsg, false)
                    } else {
                        val added = bridge.batchAddTimelineEffects(parsed)
                        val msg = "+ ${added.size} efeitos em múltiplas linhas"
                        AiToolExecutionRecord(name, msg, true) to JSONObject().apply {
                            put("ok", true)
                            put("addedCount", added.size)
                            put("message", msg)
                        }
                    }
                }

                "move_or_resize_timeline_effect" -> {
                    val idx = args.optNullableInt("index")
                    val typeArg = args.optString("effectType").takeIf { it.isNotBlank() }
                    val startMs = args.optNullableLong("startMs")
                    val endMs = args.optNullableLong("endMs")
                    val updated = bridge.moveOrResizeTimelineEffect(idx, typeArg, startMs, endMs)
                    val ok = updated != null
                    val msg = if (updated != null) {
                        "${updated.name()} → ${updated.startMs}ms–${updated.endMs}ms"
                    } else {
                        "Clipe de efeito não encontrado"
                    }
                    AiToolExecutionRecord(name, msg, ok) to okJson(msg, ok)
                }

                "duplicate_timeline_effect" -> {
                    val idx = args.optNullableInt("index")
                    val typeArg = args.optString("effectType").takeIf { it.isNotBlank() }
                    val startMs = args.optNullableLong("startMs")
                    val dup = bridge.duplicateTimelineEffect(idx, typeArg, startMs)
                    val ok = dup != null
                    val msg = if (dup != null) {
                        "Duplicado ${dup.name()} (${dup.startMs}ms–${dup.endMs}ms)"
                    } else {
                        "Nenhum clipe encontrado para duplicar"
                    }
                    AiToolExecutionRecord(name, msg, ok) to okJson(msg, ok)
                }

                "remove_timeline_effect" -> {
                    val idx = args.optNullableInt("index")
                    val typeArg = args.optString("effectType").takeIf { it.isNotBlank() }
                    val removed = bridge.removeTimelineEffect(idx, typeArg)
                    val msg = if (removed) "Efeito removido da timeline" else "Nenhum efeito correspondente encontrado"
                    AiToolExecutionRecord(name, msg, removed) to okJson(msg, removed)
                }

                "clear_timeline_effects" -> {
                    bridge.clearTimelineEffects()
                    AiToolExecutionRecord(name, "Timeline de efeitos limpa", true) to okJson("Clipes de efeito removidos")
                }

                "split_timeline_effect" -> {
                    val atMs = args.optNullableLong("atMs")
                    val split = bridge.splitTimelineEffect(atMs)
                    val msg = if (split) "Efeito dividido na timeline" else "Nenhum efeito divisível na posição atual"
                    AiToolExecutionRecord(name, msg, split) to okJson(msg, split)
                }

                "edit_text_overlay" -> {
                    bridge.mutateConfig { cfg ->
                        args.optNullableBool("showText")?.let { cfg.showText = it }
                        if (args.has("titleText") && !args.isNull("titleText")) {
                            cfg.titleText = args.optString("titleText").take(80)
                            if (!args.has("showText")) cfg.showText = cfg.titleText.isNotBlank()
                        }
                        if (args.has("artistText") && !args.isNull("artistText")) {
                            cfg.artistText = args.optString("artistText").take(80)
                        }
                        args.optNullableInt("position")?.let { cfg.textPosition = it.coerceIn(0, 2) }
                        args.optNullableInt("style")?.let { cfg.textStyle = it.coerceIn(0, 2) }
                        args.optNullableInt("fontIndex")?.let { cfg.textFont = it.coerceIn(0, Config.TEXT_FONT_NAMES.lastIndex) }
                        args.optNullableInt("animIndex")?.let { cfg.textAnim = it.coerceIn(0, Config.TEXT_ANIM_NAMES.lastIndex) }
                        args.optNullableFloat("textSize")?.let { cfg.textSize = it.coerceIn(0.6f, 2.0f) }
                        args.optNullableBool("textBeat")?.let { cfg.textBeat = it }
                    }
                    AiToolExecutionRecord(name, "Texto atualizado", true) to okJson("Configuração de texto aplicada")
                }

                "set_background_settings" -> {
                    bridge.mutateConfig { cfg ->
                        args.optNullableBool("useBgImage")?.let { cfg.useBgImage = it }
                        args.optNullableBool("animatedBg")?.let { cfg.animatedBg = it }
                        args.optNullableFloat("bgBlur")?.let { cfg.bgBlur = it.coerceIn(0f, 1f) }
                        args.optNullableFloat("bgDim")?.let { cfg.bgDim = it.coerceIn(0f, 1f) }
                        args.optNullableFloat("vignette")?.let { cfg.vignette = it.coerceIn(0f, 1f) }
                        args.optNullableBool("bgBeatZoom")?.let { cfg.bgBeatZoom = it }
                        args.optNullableFloat("bgBeatStrength")?.let { cfg.bgBeatStrength = it.coerceIn(0f, 1.5f) }
                        args.optNullableBool("showCenterCover")?.let { cfg.showCenterCover = it }
                        args.optNullableFloat("centerSize")?.let { cfg.centerSize = it.coerceIn(0.5f, 1.6f) }
                    }
                    AiToolExecutionRecord(name, "Fundo e capa ajustados", true) to okJson("Fundo atualizado")
                }

                "set_logo_watermark" -> {
                    bridge.mutateConfig { cfg ->
                        args.optNullableBool("logoEnabled")?.let { cfg.logoEnabled = it }
                        args.optNullableInt("logoPosition")?.let { cfg.logoPosition = it.coerceIn(0, 3) }
                        args.optNullableFloat("logoSize")?.let { cfg.logoSize = it.coerceIn(0.5f, 2.0f) }
                        args.optNullableFloat("logoOpacity")?.let { cfg.logoOpacity = it.coerceIn(0.1f, 1.0f) }
                    }
                    AiToolExecutionRecord(name, "Marca d'água ajustada", true) to okJson("Marca d'água atualizada")
                }

                "set_export_format" -> {
                    var label = "Formato atualizado"
                    bridge.mutateConfig { cfg ->
                        args.optNullableInt("aspectRatio")?.let {
                            cfg.aspectRatio = it.coerceIn(0, 2)
                            label = "Formato ${Config.RATIO_NAMES[cfg.aspectRatio]}"
                        }
                        args.optNullableBool("export1080p")?.let { cfg.export1080p = it }
                        args.optNullableInt("exportFps")?.let { cfg.exportFps = if (it >= 50) 60 else 30 }
                        args.optNullableBool("loopAudio")?.let { cfg.loopAudio = it }
                    }
                    AiToolExecutionRecord(name, label, true) to okJson(label)
                }

                "playback_control" -> {
                    val action = args.optString("action", "play")
                    bridge.playbackAction(
                        action = action,
                        positionMs = args.optNullableLong("positionMs"),
                        trimStartMs = args.optNullableLong("trimStartMs"),
                        trimEndMs = args.optNullableLong("trimEndMs")
                    )
                    AiToolExecutionRecord(name, "Playback: $action", true) to okJson("Playback executado: $action")
                }

                "apply_skill_workflow" -> {
                    val skillId = args.optString("skillId").lowercase()
                    val summary = executeSkillWorkflow(bridge, skillId)
                    AiToolExecutionRecord(name, summary, true) to okJson(summary)
                }

                "rename_project" -> {
                    val newName = args.optString("name").trim()
                    if (newName.isNotBlank()) {
                        bridge.renameProject(newName)
                        AiToolExecutionRecord(name, "Renomeado: $newName", true) to okJson("Projeto renomeado para $newName")
                    } else {
                        AiToolExecutionRecord(name, "Nome vazio ignorado", false) to okJson("Nome inválido", false)
                    }
                }

                "undo_last_edit" -> {
                    val redo = args.optBoolean("redo", false)
                    val ok = bridge.undoOrRedo(redo)
                    val msg = if (redo) "Refazer executado" else "Desfazer executado"
                    AiToolExecutionRecord(name, msg, ok) to okJson(msg, ok)
                }

                else -> {
                    AiToolExecutionRecord(name, "Ferramenta desconhecida", false) to okJson("Tool '$name' não encontrada", false)
                }
            }
        } catch (e: Exception) {
            AiToolExecutionRecord(name, e.localizedMessage ?: "Erro", false) to okJson(e.localizedMessage ?: "Erro ao executar", false)
        }
    }

    private fun executeSkillWorkflow(bridge: EditorBridge, skillId: String): String {
        return when (skillId) {
            "beat_drop" -> {
                bridge.applyEffectCombo(0)
                "Skill aplicada: Impacto de Drop (Zoom + Shake + Faíscas)"
            }
            "lofi_chill" -> {
                bridge.applyVisualPreset(2)
                bridge.applyEffectCombo(1)
                "Skill aplicada: Vibe Lo-Fi Chill"
            }
            "reels_vertical" -> {
                bridge.mutateConfig { cfg ->
                    cfg.aspectRatio = Config.RATIO_9_16
                    cfg.export1080p = true
                    cfg.exportFps = 60
                    cfg.scale = 1.05f
                    cfg.verticalOffset = 0.04f
                    cfg.textPosition = Config.TEXT_BOTTOM
                    cfg.textBeat = true
                    cfg.glowEnabled = true
                }
                "Skill aplicada: Setup Reels/TikTok 9:16 FHD 60fps"
            }
            "cyber_neon" -> {
                bridge.mutateConfig { cfg ->
                    cfg.style = Config.STYLE_NCS
                    cfg.applyPalette(3)
                    cfg.glowEnabled = true
                    cfg.glowStrength = 1.15f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.85f
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_SPARKS
                    cfg.particleBurst = true
                }
                bridge.addTimelineEffect(EffectClip.GLITCH, null, null, false)
                bridge.addTimelineEffect(EffectClip.CHROMA, null, null, false)
                "Skill aplicada: Cyberpunk Neon + Glitch"
            }
            "minimal_clean" -> {
                bridge.applyVisualPreset(3)
                bridge.clearTimelineEffects()
                bridge.mutateConfig { cfg ->
                    cfg.beatFlash = false
                    cfg.chromaticEnabled = false
                    cfg.grainEnabled = false
                    cfg.shakeStrength = 0.15f
                }
                "Skill aplicada: Minimal Clean"
            }
            "glitch_club" -> {
                bridge.applyEffectCombo(2)
                "Skill aplicada: Glitch Club"
            }
            "beat_sync_sequence" -> {
                bridge.batchAddTimelineEffects(
                    listOf(
                        Triple(EffectClip.ZOOM, 0L, 3000L),
                        Triple(EffectClip.SHAKE, 0L, 2500L),
                        Triple(EffectClip.FLASH, 2500L, 4000L),
                        Triple(EffectClip.GLITCH, 3500L, 6000L)
                    )
                )
                "Skill aplicada: Sequência multi-linha na batida"
            }
            "sunset_vaporwave" -> {
                bridge.mutateConfig { cfg ->
                    cfg.style = Config.STYLE_RINGS
                    cfg.applyPalette(2)
                    cfg.glowEnabled = true
                    cfg.glowStrength = 1.0f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.55f
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_STARS
                    cfg.grainEnabled = true
                    cfg.grainAmount = 0.28f
                }
                bridge.addTimelineEffect(EffectClip.COLOR, 0L, 4000L, false)
                bridge.addTimelineEffect(EffectClip.WAVE, 0L, 3500L, false)
                "Skill aplicada: Sunset Vaporwave"
            }
            else -> {
                bridge.applyVisualPreset(0)
                "Skill aplicada: Estilo padrão NCS"
            }
        }
    }

    private fun parseBatchEffectSpecs(args: JSONObject): List<Triple<Int, Long?, Long?>> {
        val out = mutableListOf<Triple<Int, Long?, Long?>>()
        val directArr = args.optJSONArray("clipsSpec") ?: args.optJSONArray("clips")
        if (directArr != null) {
            parseJsonArraySpecs(directArr, out)
            return out
        }
        val raw = args.optString("clipsSpec")
            .ifBlank { args.optString("clips") }
            .trim()
        if (raw.isBlank()) return out
        if (raw.startsWith("[")) {
            try {
                parseJsonArraySpecs(JSONArray(raw), out)
                return out
            } catch (_: Exception) {
            }
        }
        raw.split(";").forEach { entry ->
            val parts = entry.split(",").map { it.trim() }
            if (parts.isNotEmpty() && parts[0].isNotBlank()) {
                val type = resolveEffectType(parts[0])
                val s = parts.getOrNull(1)?.toDoubleOrNull()?.toLong()
                val e = parts.getOrNull(2)?.toDoubleOrNull()?.toLong()
                out.add(Triple(type, s, e))
            }
        }
        return out
    }

    private fun parseJsonArraySpecs(arr: JSONArray, out: MutableList<Triple<Int, Long?, Long?>>) {
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val typeStr = item.optString("effectType")
                .ifBlank { item.optString("type") }
            val type = resolveEffectType(typeStr)
            val s = item.optNullableLong("startMs")
            val e = item.optNullableLong("endMs")
            out.add(Triple(type, s, e))
        }
    }

    fun resolveEffectType(raw: String?): Int {
        val cleaned = raw.orEmpty().trim().lowercase()
        cleaned.toIntOrNull()?.let { return it.coerceIn(0, EffectClip.NAMES.lastIndex) }
        return when {
            "shake" in cleaned || "tremor" in cleaned -> EffectClip.SHAKE
            "zoom" in cleaned -> EffectClip.ZOOM
            "flash" in cleaned -> EffectClip.FLASH
            "chroma" in cleaned || "cromat" in cleaned || "rgb" in cleaned -> EffectClip.CHROMA
            "spin" in cleaned || "giro" in cleaned || "rotat" in cleaned -> EffectClip.SPIN
            "burst" in cleaned || "partic" in cleaned -> EffectClip.BURST
            "color" in cleaned || "cor" in cleaned -> EffectClip.COLOR
            "glitch" in cleaned -> EffectClip.GLITCH
            "wave" in cleaned || "onda" in cleaned -> EffectClip.WAVE
            "dolly" in cleaned -> EffectClip.DOLLY
            else -> EffectClip.ZOOM
        }
    }

    private fun parseHexColor(hex: String?): Int? {
        val raw = hex?.trim()?.removePrefix("#").orEmpty()
        if (raw.length != 6 && raw.length != 8) return null
        return try {
            val full = if (raw.length == 6) "FF$raw" else raw
            full.toLong(16).toInt()
        } catch (_: Exception) {
            null
        }
    }

    private fun okJson(message: String, ok: Boolean = true): JSONObject = JSONObject().apply {
        put("ok", ok)
        put("message", message)
    }

    private fun objSchema(vararg props: Pair<String, JSONObject>): JSONObject {
        val propsObj = JSONObject()
        props.forEach { (k, v) -> propsObj.put(k, v) }
        return JSONObject().apply {
            put("type", "object")
            put("properties", propsObj)
        }
    }

    private fun strProp(desc: String) = JSONObject().apply {
        put("type", "string")
        put("description", desc)
    }

    private fun intProp(desc: String) = JSONObject().apply {
        put("type", "integer")
        put("description", desc)
    }

    private fun numProp(desc: String) = JSONObject().apply {
        put("type", "number")
        put("description", desc)
    }

    private fun boolProp(desc: String) = JSONObject().apply {
        put("type", "boolean")
        put("description", desc)
    }

    fun toGeminiFunctionDeclarations(): JSONArray = JSONArray().apply {
        TOOL_SPECS.forEach { spec ->
            val decl = JSONObject().apply {
                put("name", spec.name)
                put("description", spec.description)
                val propsObj = spec.parametersJsonSchema.optJSONObject("properties")
                if (propsObj != null && propsObj.length() > 0) {
                    put("parameters", spec.parametersJsonSchema)
                }
            }
            put(decl)
        }
    }

    fun toOpenAiToolsArray(): JSONArray = JSONArray().apply {
        TOOL_SPECS.forEach { spec ->
            put(
                JSONObject().apply {
                    put("type", "function")
                    put(
                        "function",
                        JSONObject().apply {
                            put("name", spec.name)
                            put("description", spec.description)
                            put("parameters", spec.parametersJsonSchema)
                        }
                    )
                }
            )
        }
    }

    fun toAnthropicToolsArray(): JSONArray = JSONArray().apply {
        TOOL_SPECS.forEach { spec ->
            put(
                JSONObject().apply {
                    put("name", spec.name)
                    put("description", spec.description)
                    put("input_schema", spec.parametersJsonSchema)
                }
            )
        }
    }
}

private fun JSONObject.optNullableInt(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toInt()
        is String -> raw.trim().toDoubleOrNull()?.toInt()
        else -> null
    }
}

private fun JSONObject.optNullableLong(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toLong()
        is String -> raw.trim().toDoubleOrNull()?.toLong()
        else -> null
    }
}

private fun JSONObject.optNullableFloat(key: String): Float? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toFloat()
        is String -> raw.trim().toFloatOrNull()
        else -> null
    }
}

private fun JSONObject.optNullableBool(key: String): Boolean? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
        is Boolean -> raw
        is Number -> raw.toInt() != 0
        is String -> when (raw.trim().lowercase()) {
            "true", "1", "yes", "sim" -> true
            "false", "0", "no", "nao", "não" -> false
            else -> null
        }
        else -> null
    }
}

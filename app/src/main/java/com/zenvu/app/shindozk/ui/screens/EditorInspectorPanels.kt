package com.zenvu.app.shindozk.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.ui.components.LogoCornerPicker
import com.zenvu.app.shindozk.ui.components.ParticleMiniArt
import com.zenvu.app.shindozk.ui.components.RatioMiniIcon
import com.zenvu.app.shindozk.ui.components.StyleMiniArt
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuViewModel
import kotlin.math.roundToInt

/**
 * Painéis estilo CapCut acoplados abaixo da timeline sem bloquear o preview OpenGL ES 3.0.
 */
@Composable
fun DockedInspectorDrawer(
    activeTool: Int,
    state: ZenvuUiState,
    onClose: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onOpenEffectLibrary: () -> Unit,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titles = listOf("Áudio", "Visual & Cores", "Efeitos GPU", "Texto & Fonte", "Fundo & Capa", "Marca d'água", "Formato")
    val title = titles.getOrElse(activeTool) { "Ajustes" }

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp, max = 270.dp)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Drawer header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_inspector_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar painel")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTool) {
                    ZenvuViewModel.TOOL_AUDIO -> AudioInspector(state, onOpenAudioPicker, onUseBeatDemo, onTrimChange, onUpdateConfig)
                    ZenvuViewModel.TOOL_VISUAL -> VisualInspector(state.config, onApplyPreset, onRandomizeVisual, onResetVisual, onUpdateConfig)
                    ZenvuViewModel.TOOL_EFFECTS -> EffectsInspector(state, onOpenEffectLibrary, onApplyEffectCombo, onUpdateConfig)
                    ZenvuViewModel.TOOL_TEXT -> TextInspector(state.config, onUpdateConfig)
                    ZenvuViewModel.TOOL_BG -> BackgroundInspector(
                        cfg = state.config,
                        onUpdateConfig = onUpdateConfig,
                        onImportBgImage = onImportBgImage,
                        onImportBgVideoOrGif = onImportBgVideoOrGif,
                        onClearBg = onClearBg,
                        onImportCenterCover = onImportCenterCover,
                        onClearCenterCover = onClearCenterCover
                    )
                    ZenvuViewModel.TOOL_LOGO -> BrandInspector(state.config, onUpdateConfig, onImportLogo, onClearLogo)
                    ZenvuViewModel.TOOL_FORMAT -> FormatInspector(state.config, onUpdateConfig)
                }
            }
        }
    }
}

@Composable
private fun AudioInspector(
    state: ZenvuUiState,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.trackTitle.ifBlank { "Sem áudio carregado" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val badgeText = when {
                    state.isDemo -> "Demo 124 BPM"
                    state.hasAudio -> "Áudio local"
                    else -> "Sem faixa"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            val spanTxt = if (state.durationMs > 0L) {
                val endMs = if (state.trimEndMs > 0L) state.trimEndMs else state.durationMs
                "Corte: ${formatMmSs(state.trimStartMs)} – ${formatMmSs(endMs)} · Cursor: ${formatMmSs(state.positionMs)}"
            } else {
                "Selecione uma música ou inicie o Beat Demo"
            }
            Text(
                text = spanTxt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onOpenAudioPicker,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("inspector_pick_audio_button")
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Escolher áudio", maxLines = 1)
        }
        FilledTonalButton(
            onClick = onUseBeatDemo,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("inspector_beat_demo_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Beat Demo", maxLines = 1)
        }
    }

    if (state.durationMs > 1000L) {
        val currentEnd = if (state.trimEndMs > 0L) state.trimEndMs else state.durationMs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onTrimChange(state.positionMs, currentEnd) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("audio_trim_start_here_button")
            ) {
                Icon(Icons.Rounded.FirstPage, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Início aqui", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onTrimChange(state.trimStartMs, state.positionMs) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("audio_trim_end_here_button")
            ) {
                Icon(Icons.Rounded.LastPage, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Fim aqui", maxLines = 1)
            }
        }
    }

    ToggleRow(
        label = "Repetir faixa em loop",
        checked = state.config.loopAudio,
        onCheckedChange = { v -> onUpdateConfig(true) { it.loopAudio = v } }
    )
}

@Composable
private fun VisualInspector(
    cfg: Config,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val primaryCol = Color(cfg.primaryColor)
    val secondaryCol = Color(cfg.secondaryColor)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = onRandomizeVisual,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("visual_randomize_button")
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("Aleatorizar", maxLines = 1)
        }
        OutlinedButton(
            onClick = onResetVisual,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("visual_reset_button")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("Resetar", maxLines = 1)
        }
    }

    Text("Presets rápidos", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("NCS Radial", "TrapNation", "ChillNation", "Órbita").forEachIndexed { idx, label ->
            FilterChip(
                selected = false,
                onClick = { onApplyPreset(idx) },
                label = { Text(label) }
            )
        }
    }

    Text("Estilo do visualizer", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Config.STYLE_NAMES.forEachIndexed { idx, name ->
            val selected = cfg.style == idx
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdateConfig(true) { it.style = idx } }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StyleMiniArt(
                    styleIndex = idx,
                    primaryColor = primaryCol,
                    secondaryColor = secondaryCol,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Text("Paleta de cores", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Config.PALETTE_NAMES.forEachIndexed { idx, name ->
            val selected = cfg.paletteIndex == idx
            val isDynamic = idx == Config.PALETTE_NAMES.lastIndex
            val pCol = if (isDynamic) MaterialTheme.colorScheme.primary else Color(Config.PALETTE_PRIMARY[idx])
            val sCol = if (isDynamic) MaterialTheme.colorScheme.tertiary else Color(Config.PALETTE_SECONDARY[idx])
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        val seed = ColorUtils.resolveDynamicSeed(context, 0)
                        onUpdateConfig(true) { it.applyPalette(idx, seed) }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(pCol)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(sCol)
                )
                Text(name, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    LabeledSlider("Sensibilidade", cfg.sensitivity, 0.4f..2.2f, "${(cfg.sensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.sensitivity = v }
    }
    LabeledSlider("Espessura das barras", cfg.barThickness, 0.4f..2.0f, "${(cfg.barThickness * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.barThickness = v }
    }
    LabeledSlider("Suavização", cfg.smoothing, 0.1f..0.95f, "${(cfg.smoothing * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.smoothing = v }
    }
    LabeledSlider("Escala", cfg.scale, 0.5f..1.6f, "${(cfg.scale * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.scale = v }
    }
    LabeledSlider("Posição vertical", cfg.verticalOffset, -0.35f..0.35f, "${(cfg.verticalOffset * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.verticalOffset = v }
    }
    LabeledSlider("Rotação", cfg.rotationSpeed, 0f..1.5f, "${(cfg.rotationSpeed * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.rotationSpeed = v }
    }
    LabeledSlider("Quantidade de barras", cfg.barCount.toFloat(), 24f..96f, "${cfg.barCount}") { v ->
        onUpdateConfig(false) { it.barCount = v.roundToInt() }
    }
    ToggleRow("Brilho / Bloom GPU", cfg.glowEnabled) { v -> onUpdateConfig(true) { it.glowEnabled = v } }
    if (cfg.glowEnabled) {
        LabeledSlider("Intensidade do brilho", cfg.glowStrength, 0.1f..1.5f, "${(cfg.glowStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.glowStrength = v }
        }
    }
}

@Composable
private fun EffectsInspector(
    state: ZenvuUiState,
    onOpenEffectLibrary: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val cfg = state.config
    Button(
        onClick = onOpenEffectLibrary,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("open_effect_library_button")
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Adicionar efeito na timeline (${state.effectClips.size})")
    }

    Text("Combos de efeitos", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Drop Intenso", "Clean Lo-Fi", "Glitch Club").forEachIndexed { idx, label ->
            FilterChip(
                selected = false,
                onClick = { onApplyEffectCombo(idx) },
                label = { Text(label) },
                modifier = Modifier.testTag("effect_combo_$idx")
            )
        }
    }

    Text("Sistema de partículas GPU", style = MaterialTheme.typography.labelLarge)
    ToggleRow("Partículas ativas", cfg.particlesEnabled) { v -> onUpdateConfig(true) { it.particlesEnabled = v } }
    if (cfg.particlesEnabled) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Config.PARTICLE_NAMES.forEachIndexed { idx, name ->
                val selected = cfg.particleStyle == idx
                Column(
                    modifier = Modifier
                        .width(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onUpdateConfig(true) { it.particleStyle = idx } }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ParticleMiniArt(
                        particleStyle = idx,
                        primaryColor = Color(cfg.primaryColor),
                        secondaryColor = Color(cfg.secondaryColor),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        LabeledSlider("Densidade", cfg.particleDensity, 0.2f..1.5f, "${(cfg.particleDensity * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleDensity = v }
        }
        LabeledSlider("Velocidade", cfg.particleSpeed, 0.3f..2.0f, "${(cfg.particleSpeed * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleSpeed = v }
        }
        ToggleRow("Explosão na batida", cfg.particleBurst) { v -> onUpdateConfig(true) { it.particleBurst = v } }
    }

    Text("Reatividade GPU global", style = MaterialTheme.typography.labelLarge)
    LabeledSlider("Sensibilidade da batida", cfg.beatSensitivity, 0.2f..1.4f, "${(cfg.beatSensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.beatSensitivity = v }
    }
    ToggleRow("Tremor no grave (Bass Shake)", cfg.bassShake) { v -> onUpdateConfig(true) { it.bassShake = v } }
    if (cfg.bassShake) {
        LabeledSlider("Força do tremor", cfg.shakeStrength, 0.1f..1.5f, "${(cfg.shakeStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shakeStrength = v }
        }
    }
    LabeledSlider("Punch de zoom", cfg.zoomPunch, 0f..1.5f, "${(cfg.zoomPunch * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.zoomPunch = v }
    }
    ToggleRow("Aberração cromática RGB", cfg.chromaticEnabled) { v -> onUpdateConfig(true) { it.chromaticEnabled = v } }
    if (cfg.chromaticEnabled) {
        LabeledSlider("Intensidade RGB", cfg.chromaticStrength, 0.1f..1.5f, "${(cfg.chromaticStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.chromaticStrength = v }
        }
    }
    ToggleRow("Ondas de choque (Shockwave)", cfg.shockwave) { v -> onUpdateConfig(true) { it.shockwave = v } }
    if (cfg.shockwave) {
        LabeledSlider("Força da onda", cfg.shockwaveStrength, 0.1f..1.5f, "${(cfg.shockwaveStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shockwaveStrength = v }
        }
    }
    ToggleRow("Pulso de cor na batida", cfg.colorOnBeat) { v -> onUpdateConfig(true) { it.colorOnBeat = v } }
    ToggleRow("Flash na batida", cfg.beatFlash) { v -> onUpdateConfig(true) { it.beatFlash = v } }
    ToggleRow("Granulado cinematográfico", cfg.grainEnabled) { v -> onUpdateConfig(true) { it.grainEnabled = v } }
    if (cfg.grainEnabled) {
        LabeledSlider("Intensidade do granulado", cfg.grainAmount, 0.05f..0.8f, "${(cfg.grainAmount * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.grainAmount = v }
        }
    }
}

@Composable
private fun TextInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    ToggleRow("Exibir texto na tela", cfg.showText) { v -> onUpdateConfig(true) { it.showText = v } }
    if (!cfg.showText) return

    OutlinedTextField(
        value = cfg.titleText,
        onValueChange = { v -> onUpdateConfig(false) { it.titleText = v } },
        singleLine = true,
        label = { Text("Título") },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_title_input")
    )
    OutlinedTextField(
        value = cfg.artistText,
        onValueChange = { v -> onUpdateConfig(false) { it.artistText = v } },
        singleLine = true,
        label = { Text("Subtítulo / Artista") },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_artist_input")
    )

    Text("Posição", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.TEXT_POS_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textPosition == idx,
                onClick = { onUpdateConfig(true) { it.textPosition = idx } },
                label = { Text(name) }
            )
        }
    }

    Text("Estilo de texto", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.TEXT_STYLE_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textStyle == idx,
                onClick = { onUpdateConfig(true) { it.textStyle = idx } },
                label = { Text(name) }
            )
        }
    }

    Text("Fonte", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Config.TEXT_FONT_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textFont == idx,
                onClick = { onUpdateConfig(true) { it.textFont = idx } },
                label = { Text(name) }
            )
        }
    }

    Text("Animação", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Config.TEXT_ANIM_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textAnim == idx,
                onClick = { onUpdateConfig(true) { it.textAnim = idx } },
                label = { Text(name) }
            )
        }
    }

    LabeledSlider("Tamanho do texto", cfg.textSize, 0.6f..1.6f, "${(cfg.textSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.textSize = v }
    }
    ToggleRow("Texto reage à batida", cfg.textBeat) { v -> onUpdateConfig(true) { it.textBeat = v } }
}

@Composable
private fun BackgroundInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit
) {
    val pickBgImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgImage(uri)
    }
    val pickBgVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgVideoOrGif(uri, true)
    }
    val pickBgGif = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBgVideoOrGif(uri, false)
    }
    val pickCenter = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportCenterCover(uri)
    }

    Text("Mídia de fundo", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = { pickBgImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Foto", maxLines = 1)
        }
        FilledTonalButton(
            onClick = { pickBgVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Vídeo", maxLines = 1)
        }
        FilledTonalButton(
            onClick = { pickBgGif.launch(arrayOf("image/gif")) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.GifBox, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("GIF", maxLines = 1)
        }
    }

    if (cfg.bgMediaPath.isNotBlank()) {
        val kindLabel = when (cfg.bgMediaKind) {
            Config.BG_MEDIA_VIDEO -> "Vídeo ativo no fundo"
            Config.BG_MEDIA_GIF -> "GIF animado ativo no fundo"
            else -> "Foto ativa no fundo"
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = kindLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Ativo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE) {
            ToggleRow("Repetir vídeo/GIF em loop", cfg.bgMediaLoop) { v ->
                onUpdateConfig(true) { it.bgMediaLoop = v }
            }
        }
        OutlinedButton(
            onClick = onClearBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Remover mídia de fundo")
        }
    }

    ToggleRow("Nebulosa animada", cfg.animatedBg) { v -> onUpdateConfig(true) { it.animatedBg = v } }
    ToggleRow("Usar capa da música no fundo", cfg.useAlbumArtAsBg) { v -> onUpdateConfig(true) { it.useAlbumArtAsBg = v } }
    ToggleRow("Zoom do fundo na batida", cfg.bgBeatZoom) { v -> onUpdateConfig(true) { it.bgBeatZoom = v } }
    LabeledSlider("Desfoque do fundo", cfg.bgBlur, 0f..1f, "${(cfg.bgBlur * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.bgBlur = v }
    }
    LabeledSlider("Escurecimento", cfg.bgDim, 0f..0.9f, "${(cfg.bgDim * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.bgDim = v }
    }
    LabeledSlider("Vinheta", cfg.vignette, 0f..1f, "${(cfg.vignette * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.vignette = v }
    }

    Text("Imagem central", style = MaterialTheme.typography.labelLarge)
    ToggleRow("Mostrar capa / imagem central", cfg.showCenterCover) { v -> onUpdateConfig(true) { it.showCenterCover = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
            onClick = { pickCenter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Text("Trocar centro")
        }
        if (cfg.centerImagePath.isNotBlank()) {
            OutlinedButton(
                onClick = onClearCenterCover,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Usar padrão")
            }
        }
    }
    LabeledSlider("Tamanho central", cfg.centerSize, 0.5f..1.6f, "${(cfg.centerSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.centerSize = v }
    }
}

@Composable
private fun BrandInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit
) {
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogo(uri)
    }

    ToggleRow("Ativar marca d'água", cfg.logoEnabled) { v -> onUpdateConfig(true) { it.logoEnabled = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Text(if (cfg.logoPath.isBlank()) "Escolher logo" else "Trocar logo")
        }
        if (cfg.logoPath.isNotBlank()) {
            OutlinedButton(
                onClick = onClearLogo,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Remover")
            }
        }
    }

    Text("Posição na tela", style = MaterialTheme.typography.labelLarge)
    LogoCornerPicker(
        selectedPosition = cfg.logoPosition,
        onSelect = { pos -> onUpdateConfig(true) { it.logoPosition = pos } }
    )
    LabeledSlider("Tamanho da logo", cfg.logoSize, 0.5f..2.0f, "${(cfg.logoSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoSize = v }
    }
    LabeledSlider("Opacidade", cfg.logoOpacity, 0.1f..1f, "${(cfg.logoOpacity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoOpacity = v }
    }
    LabeledSlider("Arredondamento", cfg.logoCorner, 0f..1f, "${(cfg.logoCorner * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoCorner = v }
    }
}

@Composable
private fun FormatInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    Text("Proporção do vídeo", style = MaterialTheme.typography.labelLarge)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Config.RATIO_NAMES.forEachIndexed { idx, label ->
            val selected = cfg.aspectRatio == idx
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onUpdateConfig(true) { it.aspectRatio = idx } }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RatioMiniIcon(ratioIndex = idx, active = selected, modifier = Modifier.size(34.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    Text("Qualidade de exportação padrão", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !cfg.export1080p,
            onClick = { onUpdateConfig(true) { it.export1080p = false } },
            label = { Text("720p HD") }
        )
        FilterChip(
            selected = cfg.export1080p,
            onClick = { onUpdateConfig(true) { it.export1080p = true } },
            label = { Text("1080p Full HD") }
        )
        FilterChip(
            selected = cfg.exportFps == 60,
            onClick = { onUpdateConfig(true) { it.exportFps = if (cfg.exportFps == 60) 30 else 60 } },
            label = { Text("${if (cfg.exportFps == 60) 60 else 30} fps") }
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

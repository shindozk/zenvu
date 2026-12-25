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
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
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
    val s = LocalStudioStrings.current
    val title = s.dockTools.getOrElse(activeTool) { s.toolSettings }

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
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
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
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
    val s = LocalStudioStrings.current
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
                    text = state.trackTitle.ifBlank { s.noAudioLoaded },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val badgeText = when {
                    state.isDemo -> s.badgeDemo
                    state.hasAudio -> s.badgeLocalAudio
                    else -> s.badgeNoTrack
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
                "${formatMmSs(state.trimStartMs)} – ${formatMmSs(endMs)} · ${formatMmSs(state.positionMs)}"
            } else {
                s.audioTrimHint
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
            Text(s.chooseAudio, maxLines = 1)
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
                Text(s.startHere, maxLines = 1)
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
                Text(s.endHere, maxLines = 1)
            }
        }
    }

    ToggleRow(
        label = s.loopTrack,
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
    val s = LocalStudioStrings.current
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
            Text(s.randomize, maxLines = 1)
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
            Text(s.reset, maxLines = 1)
        }
    }

    Text(s.quickPresets, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("NCS Radial", "TrapNation", "ChillNation", "Orbit").forEachIndexed { idx, label ->
            FilterChip(
                selected = false,
                onClick = { onApplyPreset(idx) },
                label = { Text(label) }
            )
        }
    }

    Text(s.visualizerStyle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Text(s.colorPalette, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
                Text(
                    name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    LabeledSlider(s.sensitivity, cfg.sensitivity, 0.4f..2.2f, "${(cfg.sensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.sensitivity = v }
    }
    LabeledSlider(s.barThickness, cfg.barThickness, 0.4f..2.0f, "${(cfg.barThickness * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.barThickness = v }
    }
    LabeledSlider(s.smoothing, cfg.smoothing, 0.1f..0.95f, "${(cfg.smoothing * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.smoothing = v }
    }
    LabeledSlider(s.scale, cfg.scale, 0.5f..1.6f, "${(cfg.scale * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.scale = v }
    }
    LabeledSlider(s.verticalPos, cfg.verticalOffset, -0.35f..0.35f, "${(cfg.verticalOffset * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.verticalOffset = v }
    }
    LabeledSlider(s.rotation, cfg.rotationSpeed, 0f..1.5f, "${(cfg.rotationSpeed * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.rotationSpeed = v }
    }
    LabeledSlider(s.barCount, cfg.barCount.toFloat(), 24f..96f, "${cfg.barCount}") { v ->
        onUpdateConfig(false) { it.barCount = v.roundToInt() }
    }
    ToggleRow(s.glowBloomGpu, cfg.glowEnabled) { v -> onUpdateConfig(true) { it.glowEnabled = v } }
    if (cfg.glowEnabled) {
        LabeledSlider(s.glowIntensity, cfg.glowStrength, 0.1f..1.5f, "${(cfg.glowStrength * 100).roundToInt()}%") { v ->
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
    val s = LocalStudioStrings.current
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
        Text(s.addTimelineEffectCount(state.effectClips.size))
    }

    Text(s.effectCombos, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        s.comboNames.forEachIndexed { idx, label ->
            FilterChip(
                selected = false,
                onClick = { onApplyEffectCombo(idx) },
                label = { Text(label) },
                modifier = Modifier.testTag("effect_combo_$idx")
            )
        }
    }

    Text(s.gpuParticleSystem, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    ToggleRow(s.particlesEnabled, cfg.particlesEnabled) { v -> onUpdateConfig(true) { it.particlesEnabled = v } }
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
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
        LabeledSlider(s.density, cfg.particleDensity, 0.2f..1.5f, "${(cfg.particleDensity * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleDensity = v }
        }
        LabeledSlider(s.speed, cfg.particleSpeed, 0.3f..2.0f, "${(cfg.particleSpeed * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleSpeed = v }
        }
        ToggleRow(s.beatBurst, cfg.particleBurst) { v -> onUpdateConfig(true) { it.particleBurst = v } }
    }

    Text(s.globalGpuReactivity, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    LabeledSlider(s.beatSensitivity, cfg.beatSensitivity, 0.2f..1.4f, "${(cfg.beatSensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.beatSensitivity = v }
    }
    ToggleRow(s.bassShake, cfg.bassShake) { v -> onUpdateConfig(true) { it.bassShake = v } }
    if (cfg.bassShake) {
        LabeledSlider(s.shakeStrength, cfg.shakeStrength, 0.1f..1.5f, "${(cfg.shakeStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shakeStrength = v }
        }
    }
    LabeledSlider(s.zoomPunch, cfg.zoomPunch, 0f..1.5f, "${(cfg.zoomPunch * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.zoomPunch = v }
    }
    ToggleRow(s.rgbChromatic, cfg.chromaticEnabled) { v -> onUpdateConfig(true) { it.chromaticEnabled = v } }
    if (cfg.chromaticEnabled) {
        LabeledSlider(s.rgbIntensity, cfg.chromaticStrength, 0.1f..1.5f, "${(cfg.chromaticStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.chromaticStrength = v }
        }
    }
    ToggleRow(s.shockwaves, cfg.shockwave) { v -> onUpdateConfig(true) { it.shockwave = v } }
    if (cfg.shockwave) {
        LabeledSlider(s.waveStrength, cfg.shockwaveStrength, 0.1f..1.5f, "${(cfg.shockwaveStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shockwaveStrength = v }
        }
    }
    ToggleRow(s.beatColorPulse, cfg.colorOnBeat) { v -> onUpdateConfig(true) { it.colorOnBeat = v } }
    ToggleRow(s.beatFlash, cfg.beatFlash) { v -> onUpdateConfig(true) { it.beatFlash = v } }
    ToggleRow(s.filmGrain, cfg.grainEnabled) { v -> onUpdateConfig(true) { it.grainEnabled = v } }
    if (cfg.grainEnabled) {
        LabeledSlider(s.grainIntensity, cfg.grainAmount, 0.05f..0.8f, "${(cfg.grainAmount * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.grainAmount = v }
        }
    }
}

@Composable
private fun TextInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    ToggleRow(s.showTextOnScreen, cfg.showText) { v -> onUpdateConfig(true) { it.showText = v } }
    if (!cfg.showText) return

    OutlinedTextField(
        value = cfg.titleText,
        onValueChange = { v -> onUpdateConfig(false) { it.titleText = v } },
        singleLine = true,
        label = { Text(s.titleLabel) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_title_input")
    )
    OutlinedTextField(
        value = cfg.artistText,
        onValueChange = { v -> onUpdateConfig(false) { it.artistText = v } },
        singleLine = true,
        label = { Text(s.subtitleArtistLabel) },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("text_artist_input")
    )

    Text(s.positionLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.TEXT_POS_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textPosition == idx,
                onClick = { onUpdateConfig(true) { it.textPosition = idx } },
                label = { Text(name) }
            )
        }
    }

    Text(s.textStyleLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.TEXT_STYLE_NAMES.forEachIndexed { idx, name ->
            FilterChip(
                selected = cfg.textStyle == idx,
                onClick = { onUpdateConfig(true) { it.textStyle = idx } },
                label = { Text(name) }
            )
        }
    }

    Text(s.fontLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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

    Text(s.animationLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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

    LabeledSlider(s.textSizeLabel, cfg.textSize, 0.6f..1.6f, "${(cfg.textSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.textSize = v }
    }
    ToggleRow(s.textReactsToBeat, cfg.textBeat) { v -> onUpdateConfig(true) { it.textBeat = v } }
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
    val s = LocalStudioStrings.current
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

    Text(s.bgMediaLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
            Text(s.photoLabel, maxLines = 1)
        }
        FilledTonalButton(
            onClick = { pickBgVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.videoLabel, maxLines = 1)
        }
        FilledTonalButton(
            onClick = { pickBgGif.launch(arrayOf("image/gif")) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.GifBox, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.gifLabel, maxLines = 1)
        }
    }

    if (cfg.bgMediaPath.isNotBlank()) {
        val kindLabel = when (cfg.bgMediaKind) {
            Config.BG_MEDIA_VIDEO -> s.activeVideoBg
            Config.BG_MEDIA_GIF -> s.activeGifBg
            else -> s.activePhotoBg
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
                    text = s.active,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE) {
            ToggleRow(s.loopVideoGif, cfg.bgMediaLoop) { v ->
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
            Text(s.removeBgMedia)
        }
    }

    ToggleRow(s.animatedNebula, cfg.animatedBg) { v -> onUpdateConfig(true) { it.animatedBg = v } }
    ToggleRow(s.useAlbumArtBg, cfg.useAlbumArtAsBg) { v -> onUpdateConfig(true) { it.useAlbumArtAsBg = v } }
    ToggleRow(s.bgBeatZoom, cfg.bgBeatZoom) { v -> onUpdateConfig(true) { it.bgBeatZoom = v } }
    LabeledSlider(s.bgBlur, cfg.bgBlur, 0f..1f, "${(cfg.bgBlur * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.bgBlur = v }
    }
    LabeledSlider(s.bgDim, cfg.bgDim, 0f..0.9f, "${(cfg.bgDim * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.bgDim = v }
    }
    LabeledSlider(s.vignette, cfg.vignette, 0f..1f, "${(cfg.vignette * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.vignette = v }
    }

    Text(s.centerImageSection, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    ToggleRow(s.showCenterCover, cfg.showCenterCover) { v -> onUpdateConfig(true) { it.showCenterCover = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
            onClick = { pickCenter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Text(s.changeCenter)
        }
        if (cfg.centerImagePath.isNotBlank()) {
            OutlinedButton(
                onClick = onClearCenterCover,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(s.useDefault)
            }
        }
    }
    LabeledSlider(s.centerSize, cfg.centerSize, 0.5f..1.6f, "${(cfg.centerSize * 100).roundToInt()}%") { v ->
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
    val s = LocalStudioStrings.current
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogo(uri)
    }

    ToggleRow(s.enableWatermark, cfg.logoEnabled) { v -> onUpdateConfig(true) { it.logoEnabled = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Text(if (cfg.logoPath.isBlank()) s.chooseLogo else s.changeLogo)
        }
        if (cfg.logoPath.isNotBlank()) {
            OutlinedButton(
                onClick = onClearLogo,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(s.remove)
            }
        }
    }

    Text(s.screenPosition, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    LogoCornerPicker(
        selectedPosition = cfg.logoPosition,
        onSelect = { pos -> onUpdateConfig(true) { it.logoPosition = pos } }
    )
    LabeledSlider(s.logoSize, cfg.logoSize, 0.5f..2.0f, "${(cfg.logoSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoSize = v }
    }
    LabeledSlider(s.opacity, cfg.logoOpacity, 0.1f..1f, "${(cfg.logoOpacity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoOpacity = v }
    }
    LabeledSlider(s.cornerRadius, cfg.logoCorner, 0f..1f, "${(cfg.logoCorner * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.logoCorner = v }
    }
}

@Composable
private fun FormatInspector(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    Text(s.videoAspectRatio, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Text(s.defaultExportQuality, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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

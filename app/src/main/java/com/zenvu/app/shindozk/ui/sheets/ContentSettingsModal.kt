package com.zenvu.app.shindozk.ui.sheets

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.ui.components.LogoCornerPicker
import com.zenvu.app.shindozk.ui.components.ParticleMiniArt
import com.zenvu.app.shindozk.ui.components.RatioMiniIcon
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuViewModel
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val CONTENT_SETTINGS_FX_CLIP = 100

private object ModalPalette {
    val Base: Color @Composable get() = LocalStudioPalette.current.panelSurface
    val Card: Color @Composable get() = LocalStudioPalette.current.panelElevated
    val Hairline: Color @Composable get() = LocalStudioPalette.current.hairline
    val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
    val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
    val TextPrimary: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * Dedicated modal bottom sheet exposing full fine-grained configuration for any editing content
 * type (selected timeline FX clip, Visualizer Style, Audio, Global Effects, Text, Background, Brand, Format).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentSettingsModal(
    target: Int,
    state: ZenvuUiState,
    onDismiss: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onEffectClipsChange: (List<EffectClip>, Boolean) -> Unit,
    onSplitEffect: () -> Unit,
    onDuplicateEffect: () -> Unit,
    onDeleteEffect: () -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit
) {
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedClip = state.effectClips.getOrNull(state.selectedEffectIndex)
    val title = if (target == CONTENT_SETTINGS_FX_CLIP && selectedClip != null) {
        s.panel.fxClipSettingsTitle(selectedClip.name())
    } else {
        val toolName = s.dockTools.getOrElse(target) { s.toolSettings }
        s.panel.contentSettingsTitle(toolName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ModalPalette.Base,
        contentColor = ModalPalette.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(ModalPalette.TextSecondary.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = ModalPalette.Accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ModalPalette.TextPrimary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_content_settings_modal")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = ModalPalette.TextSecondary
                    )
                }
            }
            HorizontalDivider(color = ModalPalette.Hairline, thickness = 0.5.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (target) {
                    CONTENT_SETTINGS_FX_CLIP -> {
                        if (selectedClip != null) {
                            FxClipSettingsBody(
                                clip = selectedClip,
                                clipIndex = state.selectedEffectIndex,
                                allClips = state.effectClips,
                                durationMs = max(8000L, state.durationMs),
                                playheadMs = state.positionMs,
                                onEffectClipsChange = onEffectClipsChange,
                                onSplitEffect = {
                                    onSplitEffect()
                                    onDismiss()
                                },
                                onDuplicateEffect = {
                                    onDuplicateEffect()
                                },
                                onDeleteEffect = {
                                    onDeleteEffect()
                                    onDismiss()
                                }
                            )
                        } else {
                            GlobalEffectsSettingsBody(state, onApplyEffectCombo, onUpdateConfig)
                        }
                    }
                    ZenvuViewModel.TOOL_VISUAL -> VisualSettingsBody(state.config, onApplyPreset, onRandomizeVisual, onResetVisual, onUpdateConfig)
                    ZenvuViewModel.TOOL_AUDIO -> AudioSettingsBody(state, onOpenAudioPicker, onUseBeatDemo, onTrimChange, onUpdateConfig)
                    ZenvuViewModel.TOOL_EFFECTS -> GlobalEffectsSettingsBody(state, onApplyEffectCombo, onUpdateConfig)
                    ZenvuViewModel.TOOL_TEXT -> TextSettingsBody(state.config, onUpdateConfig)
                    ZenvuViewModel.TOOL_BG -> BackgroundSettingsBody(
                        state.config, onUpdateConfig,
                        onImportBgImage, onImportBgVideoOrGif, onClearBg,
                        onImportCenterCover, onClearCenterCover
                    )
                    ZenvuViewModel.TOOL_LOGO -> BrandSettingsBody(state.config, onUpdateConfig, onImportLogo, onClearLogo)
                    ZenvuViewModel.TOOL_FORMAT -> FormatSettingsBody(state.config, onUpdateConfig)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun FxClipSettingsBody(
    clip: EffectClip,
    clipIndex: Int,
    allClips: List<EffectClip>,
    durationMs: Long,
    playheadMs: Long,
    onEffectClipsChange: (List<EffectClip>, Boolean) -> Unit,
    onSplitEffect: () -> Unit,
    onDuplicateEffect: () -> Unit,
    onDeleteEffect: () -> Unit
) {
    val s = LocalStudioStrings.current
    val safeEnd = clip.endMs.coerceIn(clip.startMs + 400L, durationMs)
    val spanSec = String.format(Locale.US, "%.1fs", (safeEnd - clip.startMs) / 1000f)

    Text(s.panel.clipTypeLabel, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EffectClip.NAMES.forEachIndexed { idx, name ->
            val selected = clip.type == idx
            val col = Color(EffectClip.COLORS[idx])
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) col.copy(alpha = 0.25f) else ModalPalette.Card)
                    .border(
                        width = if (selected) 1.5.dp else 0.7.dp,
                        color = if (selected) col else ModalPalette.Hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        val mut = allClips.toMutableList()
                        if (clipIndex in mut.indices) {
                            mut[clipIndex] = mut[clipIndex].copy(type = idx)
                            onEffectClipsChange(mut, true)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) ModalPalette.TextPrimary else ModalPalette.TextSecondary
                )
            }
        }
    }

    Text(
        text = s.panel.clipDurationSec(spanSec),
        fontFamily = JetBrainsMonoFont,
        style = MaterialTheme.typography.labelMedium,
        color = ModalPalette.Accent
    )

    ModalSlider(
        label = s.panel.clipStartLabel,
        value = clip.startMs.toFloat(),
        range = 0f..(durationMs - 500L).coerceAtLeast(1000L).toFloat(),
        valueLabel = formatMmSs(clip.startMs)
    ) { v ->
        val ns = v.roundToLong().coerceIn(0L, safeEnd - 450L)
        val mut = allClips.toMutableList()
        if (clipIndex in mut.indices) {
            mut[clipIndex] = mut[clipIndex].copy(startMs = ns)
            onEffectClipsChange(mut, false)
        }
    }

    ModalSlider(
        label = s.panel.clipEndLabel,
        value = safeEnd.toFloat(),
        range = 450f..durationMs.toFloat(),
        valueLabel = formatMmSs(safeEnd)
    ) { v ->
        val ne = v.roundToLong().coerceIn(clip.startMs + 450L, durationMs)
        val mut = allClips.toMutableList()
        if (clipIndex in mut.indices) {
            mut[clipIndex] = mut[clipIndex].copy(endMs = ne)
            onEffectClipsChange(mut, false)
        }
    }

    ModalSlider(
        label = s.panel.clipIntensityLabel,
        value = clip.intensity,
        range = 0.1f..2.0f,
        valueLabel = "${(clip.intensity * 100f).roundToInt()}%"
    ) { v ->
        val mut = allClips.toMutableList()
        if (clipIndex in mut.indices) {
            mut[clipIndex] = mut[clipIndex].copy(intensity = v.coerceIn(0.1f, 2.0f))
            onEffectClipsChange(mut, false)
        }
    }

    ModalSlider(
        label = s.panel.clipFadeLabel,
        value = clip.fadeMs.toFloat(),
        range = 0f..1000f,
        valueLabel = if (clip.fadeMs <= 0L) s.panel.clipFadeAuto else "${clip.fadeMs} ms"
    ) { v ->
        val snapped = ((v / 20f).roundToLong() * 20L).coerceIn(0L, 1000L)
        val mut = allClips.toMutableList()
        if (clipIndex in mut.indices) {
            mut[clipIndex] = mut[clipIndex].copy(fadeMs = snapped)
            onEffectClipsChange(mut, false)
        }
    }

    Text(s.panel.clipDurationPresetsLabel, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val currentSpan = safeEnd - clip.startMs
        listOf(500L to "0.5s", 1000L to "1s", 2000L to "2s", 4000L to "4s").forEach { (ms, label) ->
            ModalChip(label = label, selected = kotlin.math.abs(currentSpan - ms) < 60L) {
                val mut = allClips.toMutableList()
                if (clipIndex in mut.indices) {
                    val ne = (clip.startMs + ms).coerceIn(clip.startMs + 450L, durationMs)
                    mut[clipIndex] = mut[clipIndex].copy(endMs = ne)
                    onEffectClipsChange(mut, true)
                }
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                val mut = allClips.toMutableList()
                if (clipIndex in mut.indices) {
                    val span = (safeEnd - clip.startMs).coerceAtLeast(450L)
                    val ns = playheadMs.coerceIn(0L, (durationMs - 450L).coerceAtLeast(0L))
                    val ne = (ns + span).coerceIn(ns + 450L, durationMs)
                    mut[clipIndex] = mut[clipIndex].copy(startMs = ns, endMs = ne)
                    onEffectClipsChange(mut, true)
                }
            },
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Text(s.panel.moveStartToPlayhead, color = ModalPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                val mut = allClips.toMutableList()
                if (clipIndex in mut.indices) {
                    mut[clipIndex] = mut[clipIndex].copy(startMs = 0L, endMs = durationMs)
                    onEffectClipsChange(mut, true)
                }
            },
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Text(s.panel.applyFullTrack, color = ModalPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    Text(s.panel.quickActionsLabel, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onSplitEffect, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.ContentCut, null, tint = ModalPalette.Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.editor.splitLabel, maxLines = 1, color = ModalPalette.TextPrimary)
        }
        OutlinedButton(onClick = onDuplicateEffect, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.ContentCopy, null, tint = ModalPalette.TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.duplicate, maxLines = 1, color = ModalPalette.TextPrimary)
        }
    }
    Button(
        onClick = onDeleteEffect,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
            contentColor = MaterialTheme.colorScheme.error
        ),
        modifier = Modifier.fillMaxWidth().height(46.dp)
    ) {
        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(s.delete)
    }
}

@Composable
private fun VisualSettingsBody(
    cfg: Config,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStudioStrings.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRandomizeVisual, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.Shuffle, null, tint = ModalPalette.Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(s.randomize, color = ModalPalette.TextPrimary, maxLines = 1)
        }
        OutlinedButton(onClick = onResetVisual, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.RestartAlt, null, tint = ModalPalette.TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(s.reset, color = ModalPalette.TextPrimary, maxLines = 1)
        }
    }

    Text(s.quickPresets, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("NCS Radial", "TrapNation", "ChillNation", "Orbit").forEachIndexed { idx, label ->
            ModalChip(label = label, selected = false) { onApplyPreset(idx) }
        }
    }

    Text(s.colorPalette, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.PALETTE_NAMES.forEachIndexed { idx, name ->
            val selected = cfg.paletteIndex == idx
            val isDynamic = idx == Config.PALETTE_NAMES.lastIndex
            val pCol = if (isDynamic) ModalPalette.Accent else Color(Config.PALETTE_PRIMARY[idx])
            val sCol = if (isDynamic) Color(0xFFA78BFA) else Color(Config.PALETTE_SECONDARY[idx])
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) ModalPalette.Accent.copy(alpha = 0.16f) else ModalPalette.Card)
                    .border(
                        width = if (selected) 1.5.dp else 0.7.dp,
                        color = if (selected) ModalPalette.Accent else ModalPalette.Hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        val seed = ColorUtils.resolveDynamicSeed(context, 0)
                        onUpdateConfig(true) { it.applyPalette(idx, seed) }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(pCol))
                Box(Modifier.size(10.dp).clip(CircleShape).background(sCol))
                Text(name, style = MaterialTheme.typography.labelMedium, color = ModalPalette.TextPrimary)
            }
        }
    }

    ModalSlider(s.sensitivity, cfg.sensitivity, 0.4f..2.2f, "${(cfg.sensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.sensitivity = v }
    }
    ModalSlider(s.barThickness, cfg.barThickness, 0.4f..2.0f, "${(cfg.barThickness * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.barThickness = v }
    }
    ModalSlider(s.smoothing, cfg.smoothing, 0.1f..0.95f, "${(cfg.smoothing * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.smoothing = v }
    }
    ModalSlider(s.scale, cfg.scale, 0.5f..1.6f, "${(cfg.scale * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.scale = v }
    }
    ModalSlider(s.verticalPos, cfg.verticalOffset, -0.35f..0.35f, "${(cfg.verticalOffset * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.verticalOffset = v }
    }
    ModalSlider(s.rotation, cfg.rotationSpeed, 0f..1.5f, "${(cfg.rotationSpeed * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.rotationSpeed = v }
    }
    ModalSlider(s.barCount, cfg.barCount.toFloat(), 24f..96f, "${cfg.barCount}") { v ->
        onUpdateConfig(false) { it.barCount = v.roundToInt() }
    }
    ModalToggle(s.glowBloomGpu, cfg.glowEnabled) { v -> onUpdateConfig(true) { it.glowEnabled = v } }
    if (cfg.glowEnabled) {
        ModalSlider(s.glowIntensity, cfg.glowStrength, 0.1f..1.5f, "${(cfg.glowStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.glowStrength = v }
        }
    }
}

@Composable
private fun AudioSettingsBody(
    state: ZenvuUiState,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ModalPalette.Card)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = state.trackTitle.ifBlank { s.noAudioLoaded },
                style = MaterialTheme.typography.titleSmall,
                color = ModalPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val spanTxt = if (state.durationMs > 0L) {
                val endMs = if (state.trimEndMs > 0L) state.trimEndMs else state.durationMs
                "${formatMmSs(state.trimStartMs)} – ${formatMmSs(endMs)}"
            } else s.audioTrimHint
            Text(spanTxt, style = MaterialTheme.typography.bodySmall, color = ModalPalette.TextSecondary)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ModalPalette.Accent.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = when {
                    state.isDemo -> s.badgeDemo
                    state.hasAudio -> s.badgeLocalAudio
                    else -> s.badgeNoTrack
                },
                style = MaterialTheme.typography.labelSmall,
                color = ModalPalette.Accent
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onOpenAudioPicker,
            colors = ButtonDefaults.buttonColors(containerColor = ModalPalette.Accent, contentColor = ModalPalette.OnAccent),
            modifier = Modifier.weight(1f).height(46.dp)
        ) {
            Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(s.chooseAudio, maxLines = 1, fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(onClick = onUseBeatDemo, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = ModalPalette.Accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("Beat Demo", maxLines = 1, color = ModalPalette.TextPrimary)
        }
    }

    if (state.durationMs > 1000L) {
        val currentEnd = if (state.trimEndMs > 0L) state.trimEndMs else state.durationMs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onTrimChange(state.positionMs, currentEnd) }, modifier = Modifier.weight(1f).height(46.dp)) {
                Icon(Icons.Rounded.FirstPage, null, tint = ModalPalette.TextPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.startHere, color = ModalPalette.TextPrimary, maxLines = 1)
            }
            OutlinedButton(onClick = { onTrimChange(state.trimStartMs, state.positionMs) }, modifier = Modifier.weight(1f).height(46.dp)) {
                Icon(Icons.Rounded.LastPage, null, tint = ModalPalette.TextPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.endHere, color = ModalPalette.TextPrimary, maxLines = 1)
            }
        }
    }

    ModalToggle(s.loopTrack, state.config.loopAudio) { v -> onUpdateConfig(true) { it.loopAudio = v } }
}

@Composable
private fun GlobalEffectsSettingsBody(
    state: ZenvuUiState,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    val cfg = state.config

    Text(s.effectCombos, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.comboNames.forEachIndexed { idx, label ->
            ModalChip(label = label, selected = false) { onApplyEffectCombo(idx) }
        }
    }

    Text(s.gpuParticleSystem, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    ModalToggle(s.particlesEnabled, cfg.particlesEnabled) { v -> onUpdateConfig(true) { it.particlesEnabled = v } }
    if (cfg.particlesEnabled) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Config.PARTICLE_NAMES.forEachIndexed { idx, name ->
                val selected = cfg.particleStyle == idx
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ModalPalette.Card)
                        .border(if (selected) 1.5.dp else 0.7.dp, if (selected) ModalPalette.Accent else ModalPalette.Hairline, RoundedCornerShape(10.dp))
                        .clickable { onUpdateConfig(true) { it.particleStyle = idx } }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ParticleMiniArt(idx, Color(cfg.primaryColor), Color(cfg.secondaryColor), Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                    Text(name, fontSize = 10.sp, color = ModalPalette.TextPrimary, maxLines = 1)
                }
            }
        }
        ModalSlider(s.density, cfg.particleDensity, 0.2f..1.5f, "${(cfg.particleDensity * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleDensity = v }
        }
        ModalSlider(s.speed, cfg.particleSpeed, 0.3f..2.0f, "${(cfg.particleSpeed * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.particleSpeed = v }
        }
        ModalToggle(s.beatBurst, cfg.particleBurst) { v -> onUpdateConfig(true) { it.particleBurst = v } }
    }

    Text(s.globalGpuReactivity, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    ModalSlider(s.beatSensitivity, cfg.beatSensitivity, 0.2f..1.4f, "${(cfg.beatSensitivity * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.beatSensitivity = v }
    }
    ModalToggle(s.bassShake, cfg.bassShake) { v -> onUpdateConfig(true) { it.bassShake = v } }
    if (cfg.bassShake) {
        ModalSlider(s.shakeStrength, cfg.shakeStrength, 0.1f..1.5f, "${(cfg.shakeStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shakeStrength = v }
        }
    }
    ModalSlider(s.zoomPunch, cfg.zoomPunch, 0f..1.5f, "${(cfg.zoomPunch * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.zoomPunch = v }
    }
    ModalToggle(s.rgbChromatic, cfg.chromaticEnabled) { v -> onUpdateConfig(true) { it.chromaticEnabled = v } }
    if (cfg.chromaticEnabled) {
        ModalSlider(s.rgbIntensity, cfg.chromaticStrength, 0.1f..1.5f, "${(cfg.chromaticStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.chromaticStrength = v }
        }
    }
    ModalToggle(s.shockwaves, cfg.shockwave) { v -> onUpdateConfig(true) { it.shockwave = v } }
    if (cfg.shockwave) {
        ModalSlider(s.waveStrength, cfg.shockwaveStrength, 0.1f..1.5f, "${(cfg.shockwaveStrength * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.shockwaveStrength = v }
        }
    }
    ModalToggle(s.beatColorPulse, cfg.colorOnBeat) { v -> onUpdateConfig(true) { it.colorOnBeat = v } }
    ModalToggle(s.beatFlash, cfg.beatFlash) { v -> onUpdateConfig(true) { it.beatFlash = v } }
    ModalToggle(s.filmGrain, cfg.grainEnabled) { v -> onUpdateConfig(true) { it.grainEnabled = v } }
    if (cfg.grainEnabled) {
        ModalSlider(s.grainIntensity, cfg.grainAmount, 0.05f..0.8f, "${(cfg.grainAmount * 100).roundToInt()}%") { v ->
            onUpdateConfig(false) { it.grainAmount = v }
        }
    }
}

@Composable
private fun TextSettingsBody(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ModalPalette.Card,
        unfocusedContainerColor = ModalPalette.Card,
        focusedBorderColor = ModalPalette.Accent,
        unfocusedBorderColor = ModalPalette.Hairline,
        focusedTextColor = ModalPalette.TextPrimary,
        unfocusedTextColor = ModalPalette.TextPrimary,
        focusedLabelColor = ModalPalette.Accent,
        unfocusedLabelColor = ModalPalette.TextSecondary
    )
    ModalToggle(s.showTextOnScreen, cfg.showText) { v -> onUpdateConfig(true) { it.showText = v } }
    OutlinedTextField(
        value = cfg.titleText,
        onValueChange = { v -> onUpdateConfig(false) { it.titleText = v } },
        singleLine = true,
        label = { Text(s.titleLabel) },
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = cfg.artistText,
        onValueChange = { v -> onUpdateConfig(false) { it.artistText = v } },
        singleLine = true,
        label = { Text(s.subtitleArtistLabel) },
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
    Text(s.positionLabel, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Config.TEXT_POS_NAMES.forEachIndexed { idx, name ->
            ModalChip(label = name, selected = cfg.textPosition == idx) {
                onUpdateConfig(true) { it.textPosition = idx }
            }
        }
    }
    ModalSlider(s.textSizeLabel, cfg.textSize, 0.6f..1.6f, "${(cfg.textSize * 100).roundToInt()}%") { v ->
        onUpdateConfig(false) { it.textSize = v }
    }
    ModalToggle(s.textReactsToBeat, cfg.textBeat) { v -> onUpdateConfig(true) { it.textBeat = v } }
}

@Composable
private fun BackgroundSettingsBody(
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

    Text(s.bgMediaLabel, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pickBgImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.Image, null, tint = ModalPalette.Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.photoLabel, color = ModalPalette.TextPrimary, maxLines = 1)
        }
        OutlinedButton(onClick = { pickBgVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.Videocam, null, tint = ModalPalette.Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.videoLabel, color = ModalPalette.TextPrimary, maxLines = 1)
        }
        OutlinedButton(onClick = { pickBgGif.launch(arrayOf("image/gif")) }, modifier = Modifier.weight(1f).height(46.dp)) {
            Icon(Icons.Rounded.GifBox, null, tint = ModalPalette.Accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.gifLabel, color = ModalPalette.TextPrimary, maxLines = 1)
        }
    }
    if (cfg.bgMediaPath.isNotBlank()) {
        ModalToggle(s.loopVideoGif, cfg.bgMediaLoop) { v -> onUpdateConfig(true) { it.bgMediaLoop = v } }
        OutlinedButton(onClick = onClearBg, modifier = Modifier.fillMaxWidth().height(46.dp)) {
            Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(s.removeBgMedia, color = MaterialTheme.colorScheme.error)
        }
    }
    ModalToggle(s.animatedNebula, cfg.animatedBg) { v -> onUpdateConfig(true) { it.animatedBg = v } }
    ModalToggle(s.useAlbumArtBg, cfg.useAlbumArtAsBg) { v -> onUpdateConfig(true) { it.useAlbumArtAsBg = v } }
    ModalToggle(s.bgBeatZoom, cfg.bgBeatZoom) { v -> onUpdateConfig(true) { it.bgBeatZoom = v } }
    ModalSlider(s.bgBlur, cfg.bgBlur, 0f..1f, "${(cfg.bgBlur * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.bgBlur = v } }
    ModalSlider(s.bgDim, cfg.bgDim, 0f..0.9f, "${(cfg.bgDim * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.bgDim = v } }
    ModalSlider(s.vignette, cfg.vignette, 0f..1f, "${(cfg.vignette * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.vignette = v } }

    Text(s.centerImageSection, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    ModalToggle(s.showCenterCover, cfg.showCenterCover) { v -> onUpdateConfig(true) { it.showCenterCover = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pickCenter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f).height(46.dp)) {
            Text(s.changeCenter, color = ModalPalette.TextPrimary)
        }
        if (cfg.centerImagePath.isNotBlank()) {
            OutlinedButton(onClick = onClearCenterCover, modifier = Modifier.weight(1f).height(46.dp)) {
                Text(s.useDefault, color = ModalPalette.TextSecondary)
            }
        }
    }
    ModalSlider(s.centerSize, cfg.centerSize, 0.5f..1.6f, "${(cfg.centerSize * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.centerSize = v } }
}

@Composable
private fun BrandSettingsBody(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit
) {
    val s = LocalStudioStrings.current
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogo(uri)
    }
    ModalToggle(s.enableWatermark, cfg.logoEnabled) { v -> onUpdateConfig(true) { it.logoEnabled = v } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            colors = ButtonDefaults.buttonColors(containerColor = ModalPalette.Accent, contentColor = ModalPalette.OnAccent),
            modifier = Modifier.weight(1f).height(46.dp)
        ) {
            Text(if (cfg.logoPath.isBlank()) s.chooseLogo else s.changeLogo, fontWeight = FontWeight.SemiBold)
        }
        if (cfg.logoPath.isNotBlank()) {
            OutlinedButton(onClick = onClearLogo, modifier = Modifier.weight(1f).height(46.dp)) {
                Text(s.remove, color = MaterialTheme.colorScheme.error)
            }
        }
    }
    Text(s.screenPosition, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    LogoCornerPicker(
        selectedPosition = cfg.logoPosition,
        onSelect = { pos -> onUpdateConfig(true) { it.logoPosition = pos } }
    )
    ModalSlider(s.logoSize, cfg.logoSize, 0.5f..2.0f, "${(cfg.logoSize * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.logoSize = v } }
    ModalSlider(s.opacity, cfg.logoOpacity, 0.1f..1f, "${(cfg.logoOpacity * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.logoOpacity = v } }
    ModalSlider(s.cornerRadius, cfg.logoCorner, 0f..1f, "${(cfg.logoCorner * 100).roundToInt()}%") { v -> onUpdateConfig(false) { it.logoCorner = v } }
}

@Composable
private fun FormatSettingsBody(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    Text(s.videoAspectRatio, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Config.RATIO_NAMES.forEachIndexed { idx, label ->
            val selected = cfg.aspectRatio == idx
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ModalPalette.Card)
                    .border(if (selected) 1.5.dp else 0.7.dp, if (selected) ModalPalette.Accent else ModalPalette.Hairline, RoundedCornerShape(12.dp))
                    .clickable { onUpdateConfig(true) { it.aspectRatio = idx } }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RatioMiniIcon(ratioIndex = idx, active = selected, modifier = Modifier.size(32.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) ModalPalette.TextPrimary else ModalPalette.TextSecondary)
            }
        }
    }
    Text(s.defaultExportQuality, style = MaterialTheme.typography.labelLarge, color = ModalPalette.TextSecondary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModalChip("720p HD", !cfg.export1080p) { onUpdateConfig(true) { it.export1080p = false } }
        ModalChip("1080p FHD", cfg.export1080p) { onUpdateConfig(true) { it.export1080p = true } }
        ModalChip("${if (cfg.exportFps == 60) 60 else 30} fps", cfg.exportFps == 60) {
            onUpdateConfig(true) { it.exportFps = if (cfg.exportFps == 60) 30 else 60 }
        }
    }
}

@Composable
private fun ModalChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ModalPalette.Accent.copy(alpha = 0.18f) else ModalPalette.Card)
            .border(if (selected) 1.3.dp else 0.7.dp, if (selected) ModalPalette.Accent else ModalPalette.Hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) ModalPalette.Accent else ModalPalette.TextPrimary)
    }
}

@Composable
private fun ModalToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(ModalPalette.Card)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ModalPalette.TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ModalPalette.OnAccent,
                checkedTrackColor = ModalPalette.Accent
            )
        )
    }
}

@Composable
private fun ModalSlider(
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
            Text(label, style = MaterialTheme.typography.bodySmall, color = ModalPalette.TextSecondary)
            Text(valueLabel, fontFamily = JetBrainsMonoFont, style = MaterialTheme.typography.labelSmall, color = ModalPalette.Accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ModalPalette.Accent,
                activeTrackColor = ModalPalette.Accent,
                inactiveTrackColor = ModalPalette.Hairline
            )
        )
    }
}

package com.zenvu.app.shindozk.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.export.ExportProgressSnapshot
import com.zenvu.app.shindozk.export.ExportRunState
import com.zenvu.app.shindozk.gpu.GlPreviewView
import com.zenvu.app.shindozk.ui.components.CapCutTimeline
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.sheets.AudioPickerSheet
import com.zenvu.app.shindozk.ui.sheets.CONTENT_SETTINGS_FX_CLIP
import com.zenvu.app.shindozk.ui.sheets.ContentSettingsModal
import com.zenvu.app.shindozk.ui.sheets.EffectLibrarySheet
import com.zenvu.app.shindozk.ui.sheets.ExportSheet
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import com.zenvu.app.shindozk.ui.theme.ZenvuGradientBackdrop
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuViewModel

@Composable
fun EditorScreen(
    state: ZenvuUiState,
    exportSnapshot: ExportProgressSnapshot,
    openExportOnLaunch: Boolean,
    onAttachGlView: (GlPreviewView?) -> Unit,
    onRefreshSnapshot: () -> Unit,
    onBackToHome: () -> Unit,
    onRenameCurrentProject: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onSelectEffect: (Int) -> Unit,
    onEffectClipsChange: (List<EffectClip>, Boolean) -> Unit,
    onSplitEffect: () -> Unit,
    onDuplicateEffect: () -> Unit,
    onDeleteEffect: () -> Unit,
    onAddEffect: (Int, Boolean) -> Unit,
    onTimelineZoomDelta: (Float) -> Unit,
    onSetTimelineZoom: (Float) -> Unit,
    onSetActiveTool: (Int) -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onRequestAudioLibrary: () -> Unit,
    onPickAudioUri: (Uri) -> Unit,
    onUseBeatDemo: () -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit,
    onStartExport: (Long) -> Unit,
    onCancelExport: () -> Unit,
    onResetExportState: () -> Unit
) {
    val s = LocalStudioStrings.current
    val haptic = LocalHapticFeedback.current

    var showAudioSheet by remember { mutableStateOf(false) }
    var showEffectLibrary by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(openExportOnLaunch) }
    var settingsModalTarget by remember { mutableStateOf<Int?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(state.currentProject?.name) {
        mutableStateOf(state.currentProject?.name.orEmpty())
    }
    var timelineHeightDp by remember { mutableFloatStateOf(196f) }

    LaunchedEffect(openExportOnLaunch) {
        if (openExportOnLaunch) {
            onRefreshSnapshot()
            showExportSheet = true
        }
    }

    BackHandler(enabled = !state.isAiSheetOpen) {
        when {
            settingsModalTarget != null -> settingsModalTarget = null
            state.isFullscreen -> onSetFullscreen(false)
            state.activeTool >= 0 -> onSetActiveTool(-1)
            else -> onBackToHome()
        }
    }

    val studio = LocalStudioPalette.current
    ZenvuGradientBackdrop(intense = false) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                if (!state.isFullscreen) {
                    EditorTopBar(
                        ratioName = Config.RATIO_NAMES[state.config.aspectRatio.coerceIn(0, 2)],
                        isFhd = state.config.export1080p,
                        exportSnapshot = exportSnapshot,
                        onClose = onBackToHome,
                        onRatioClick = { settingsModalTarget = ZenvuViewModel.TOOL_FORMAT },
                        onRenameClick = {
                            renameDraft = state.currentProject?.name.orEmpty()
                            showRenameDialog = true
                        },
                        projectName = state.currentProject?.name.orEmpty().ifBlank { s.defaultProjectName },
                        onExportClick = {
                            onRefreshSnapshot()
                            showExportSheet = true
                        }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Live OpenGL ES 3.0 Stage
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(
                            horizontal = if (state.isFullscreen) 0.dp else 14.dp,
                            vertical = if (state.isFullscreen) 0.dp else 8.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val aspect = state.config.getAspectFloat()
                    val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else aspect
                    val fitModifier = if (containerAspect > aspect) {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect, matchHeightConstraintsFirst = false)
                    }
                    Box(
                        modifier = fitModifier
                            .clip(RoundedCornerShape(if (state.isFullscreen) 0.dp else 18.dp))
                            .border(
                                width = if (state.isFullscreen) 0.dp else 1.dp,
                                color = studio.hairline,
                                shape = RoundedCornerShape(if (state.isFullscreen) 0.dp else 18.dp)
                            )
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                GlPreviewView(ctx).also { onAttachGlView(it) }
                            },
                            update = { },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("gl_preview_surface")
                        )

                        DisposableEffect(Unit) {
                            onDispose { onAttachGlView(null) }
                        }

                        if (state.isFullscreen) {
                            IconButton(
                                onClick = { onSetFullscreen(false) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .statusBarsPadding()
                                    .padding(12.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.FullscreenExit,
                                    contentDescription = s.exitFullscreenCd,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                if (state.analyzing) {
                    LinearProgressIndicator(
                        progress = { state.analysisProgress.coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .clip(CircleShape)
                            .height(3.dp)
                    )
                }

                if (!state.isFullscreen) {
                    Surface(
                        color = studio.deckSurface.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = studio.hairline,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                            )
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        // Minimal polished Transport Strip (Fullscreen + timecode | Play Pill | +FX Undo Redo)
                        EditorTransportBar(
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            isPlaying = state.isPlaying,
                            canUndo = state.canUndo,
                            canRedo = state.canRedo,
                            onFullscreen = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetFullscreen(true)
                            },
                            onTogglePlayPause = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                            onUndo = onUndo,
                            onRedo = onRedo
                        )

                        // Switches cleanly between CapCut Multi-Lane Timeline and CapCraft Content Tab Panel
                        val textOverlayFormatted = listOf(state.config.titleText, state.config.artistText)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        val styleTitle = Config.STYLE_NAMES.getOrElse(state.config.style) { "NCS Radial" }

                        AnimatedContent(
                            targetState = state.activeTool,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "editor_deck_swap"
                        ) { tool ->
                            if (tool < 0) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Contextual quick-actions strip when an FX clip is selected
                                    if (state.selectedEffectIndex in state.effectClips.indices) {
                                        SelectedClipActionStrip(
                                            clipName = state.effectClips[state.selectedEffectIndex].name(),
                                            onOpenSettings = { settingsModalTarget = CONTENT_SETTINGS_FX_CLIP },
                                            onSplit = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSplitEffect()
                                            },
                                            onDuplicate = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDuplicateEffect()
                                            },
                                            onDelete = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDeleteEffect()
                                            },
                                            onZoomOut = { onTimelineZoomDelta(0.8f) },
                                            onZoomIn = { onTimelineZoomDelta(1.25f) }
                                        )
                                    }

                                    CapCutTimeline(
                                        durationMs = state.durationMs,
                                        positionMs = state.positionMs,
                                        trimStartMs = state.trimStartMs,
                                        trimEndMs = state.trimEndMs,
                                        hasAudio = state.hasAudio || state.isDemo,
                                        showTextOverlay = state.config.showText,
                                        trackLabel = state.trackTitle,
                                        textOverlayLabel = textOverlayFormatted,
                                        styleName = styleTitle,
                                        peaks = state.timelinePeaks,
                                        effectClips = state.effectClips,
                                        selectedEffectIndex = state.selectedEffectIndex,
                                        zoom = state.timelineZoom,
                                        heightDp = timelineHeightDp,
                                        onHeightChange = { timelineHeightDp = it },
                                        onSeek = onSeek,
                                        onTrimChange = onTrimChange,
                                        onSelectEffect = onSelectEffect,
                                        onEffectClipsChange = onEffectClipsChange,
                                        onZoomChange = onSetTimelineZoom,
                                        onTrackTap = { toolId -> onSetActiveTool(toolId) },
                                        onOpenEffectSettings = { settingsModalTarget = CONTENT_SETTINGS_FX_CLIP },
                                        hasBgMedia = state.config.bgMediaPath.isNotBlank() || state.config.centerImagePath.isNotBlank(),
                                        hasLogoWatermark = state.config.logoEnabled
                                    )
                                }
                            } else {
                                DockedInspectorDrawer(
                                    activeTool = tool,
                                    state = state,
                                    onClose = { onSetActiveTool(-1) },
                                    onOpenSettingsModal = { target -> settingsModalTarget = target },
                                    onOpenAudioPicker = { showAudioSheet = true },
                                    onUseBeatDemo = onUseBeatDemo,
                                    onTrimChange = onTrimChange,
                                    onOpenEffectLibrary = {
                                        onRefreshSnapshot()
                                        showEffectLibrary = true
                                    },
                                    onAddEffect = onAddEffect,
                                    onClearEffects = { onEffectClipsChange(emptyList(), true) },
                                    onApplyPreset = onApplyPreset,
                                    onRandomizeVisual = onRandomizeVisual,
                                    onResetVisual = onResetVisual,
                                    onApplyEffectCombo = onApplyEffectCombo,
                                    onUpdateConfig = onUpdateConfig,
                                    onImportBgImage = onImportBgImage,
                                    onImportBgVideoOrGif = onImportBgVideoOrGif,
                                    onClearBg = onClearBg,
                                    onImportCenterCover = onImportCenterCover,
                                    onClearCenterCover = onClearCenterCover,
                                    onImportLogo = onImportLogo,
                                    onClearLogo = onClearLogo
                                )
                            }
                        }

                        // Rounded Material You Bottom Tool Dock
                        EditorBottomToolDock(
                            activeTool = state.activeTool,
                            effectCount = state.effectClips.size,
                            onSelectTool = { toolId ->
                                onSetActiveTool(if (state.activeTool == toolId) -1 else toolId)
                            }
                        )
                    }
                    }
                }
            }
        }
    }

    settingsModalTarget?.let { modalTarget ->
        ContentSettingsModal(
            target = modalTarget,
            state = state,
            onDismiss = { settingsModalTarget = null },
            onOpenAudioPicker = { showAudioSheet = true },
            onUseBeatDemo = onUseBeatDemo,
            onTrimChange = onTrimChange,
            onApplyPreset = onApplyPreset,
            onRandomizeVisual = onRandomizeVisual,
            onResetVisual = onResetVisual,
            onApplyEffectCombo = onApplyEffectCombo,
            onUpdateConfig = onUpdateConfig,
            onEffectClipsChange = onEffectClipsChange,
            onSplitEffect = onSplitEffect,
            onDuplicateEffect = onDuplicateEffect,
            onDeleteEffect = onDeleteEffect,
            onImportBgImage = onImportBgImage,
            onImportBgVideoOrGif = onImportBgVideoOrGif,
            onClearBg = onClearBg,
            onImportCenterCover = onImportCenterCover,
            onClearCenterCover = onClearCenterCover,
            onImportLogo = onImportLogo,
            onClearLogo = onClearLogo
        )
    }

    if (showAudioSheet) {
        AudioPickerSheet(
            audioItems = state.audioItems,
            loadingLibrary = state.loadingAudioLibrary,
            onRequestLibraryLoad = onRequestAudioLibrary,
            onPickAudioUri = onPickAudioUri,
            onUseBeatDemo = onUseBeatDemo,
            onDismiss = { showAudioSheet = false }
        )
    }

    if (showEffectLibrary) {
        EffectLibrarySheet(
            previewSnapshot = state.previewSnapshot,
            onAddEffect = onAddEffect,
            onDismiss = { showEffectLibrary = false }
        )
    }

    if (showExportSheet) {
        ExportSheet(
            config = state.config,
            durationMs = state.durationMs,
            trimStartMs = state.trimStartMs,
            trimEndMs = state.trimEndMs,
            gpuLabel = state.gpuLabel,
            previewSnapshot = state.previewSnapshot,
            exportSnapshot = exportSnapshot,
            onUpdateExportConfig = { fhd, fps ->
                onUpdateConfig(true) {
                    it.export1080p = fhd
                    it.exportFps = fps
                }
            },
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
            onResetExportState = onResetExportState,
            onDismiss = { showExportSheet = false }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(s.renameProject) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text(s.projectNameLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameCurrentProject(renameDraft)
                    showRenameDialog = false
                }) {
                    Text(s.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    ratioName: String,
    isFhd: Boolean,
    projectName: String,
    exportSnapshot: ExportProgressSnapshot,
    onClose: () -> Unit,
    onRatioClick: () -> Unit,
    onRenameClick: () -> Unit,
    onExportClick: () -> Unit
) {
    val s = LocalStudioStrings.current
    val studio = LocalStudioPalette.current
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                contentColor = cs.onSurface,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .border(1.dp, studio.hairline, CircleShape)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("home_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = s.back,
                        tint = cs.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.7f),
                contentColor = cs.onSurface,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(1.dp, studio.hairline, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = onRenameClick)
                    .testTag("editor_rename_button")
            ) {
                Text(
                    text = projectName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                contentColor = cs.onSurface,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(1.dp, studio.hairline, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = onRatioClick)
                    .testTag("editor_ratio_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isFhd) "1080P" else "720P",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = ratioName,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            val isRunning = exportSnapshot.state == ExportRunState.RUNNING
            Button(
                onClick = onExportClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(38.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("export_button")
            ) {
                Text(
                    text = if (isRunning) "${exportSnapshot.percent}%" else s.exportBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Cohesive Material You transport strip matching Home & Settings aesthetic:
 * Left: Fullscreen button + timecode | Center: filled primary Play/Pause pill | Right: Undo, Redo
 */
@Composable
private fun EditorTransportBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    val s = LocalStudioStrings.current
    val studio = LocalStudioPalette.current
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onFullscreen,
                modifier = Modifier.testTag("fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = s.fullscreenCd,
                    tint = cs.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = "${formatMmSs(positionMs)} / ${formatMmSs(durationMs)}",
                fontFamily = JetBrainsMonoFont,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant
            )
        }

        Surface(
            onClick = onTogglePlayPause,
            shape = CircleShape,
            color = cs.primary,
            contentColor = cs.onPrimary,
            tonalElevation = 3.dp,
            modifier = Modifier
                .size(40.dp)
                .minimumInteractiveComponentSize()
                .testTag("play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) s.pauseCd else s.playCd,
                    tint = cs.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = s.editor.undoCd,
                    tint = if (canUndo) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier.testTag("redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = s.editor.redoCd,
                    tint = if (canRedo) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(studio.hairline)
    )
}

@Composable
private fun SelectedClipActionStrip(
    clipName: String,
    onOpenSettings: () -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit
) {
    val s = LocalStudioStrings.current
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cs.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = clipName,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = cs.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("selected_clip_settings_button")) {
                Icon(Icons.Rounded.Tune, s.panel.adjustSettingsCd, tint = cs.primary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onSplit, modifier = Modifier.testTag("effect_split_button")) {
                Icon(Icons.Rounded.ContentCut, s.splitFxCd, tint = cs.onPrimaryContainer, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onDuplicate, modifier = Modifier.testTag("effect_duplicate_button")) {
                Icon(Icons.Rounded.ContentCopy, s.duplicateFxCd, tint = cs.onPrimaryContainer, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("effect_delete_button")) {
                Icon(Icons.Rounded.DeleteOutline, s.deleteFxCd, tint = cs.error, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onZoomOut) {
                Icon(Icons.Rounded.ZoomOut, s.zoomOutCd, tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onZoomIn) {
                Icon(Icons.Rounded.ZoomIn, s.zoomInCd, tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
            }
        }
    }
}

private data class EditorDockItem(
    val toolId: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun EditorBottomToolDock(
    activeTool: Int,
    effectCount: Int,
    onSelectTool: (Int) -> Unit
) {
    val s = LocalStudioStrings.current
    val studio = LocalStudioPalette.current
    val cs = MaterialTheme.colorScheme
    val items = remember(s) {
        listOf(
            EditorDockItem(ZenvuViewModel.TOOL_VISUAL, s.dockTools[1], Icons.Rounded.Layers),
            EditorDockItem(ZenvuViewModel.TOOL_AUDIO, s.dockTools[0], Icons.Rounded.MusicNote),
            EditorDockItem(ZenvuViewModel.TOOL_TEXT, s.dockTools[3], Icons.Rounded.TextFields),
            EditorDockItem(ZenvuViewModel.TOOL_EFFECTS, s.dockTools[2], Icons.Rounded.AutoAwesome),
            EditorDockItem(ZenvuViewModel.TOOL_BG, s.dockTools[4], Icons.Rounded.Palette),
            EditorDockItem(ZenvuViewModel.TOOL_LOGO, s.dockTools[5], Icons.Rounded.Verified),
            EditorDockItem(ZenvuViewModel.TOOL_FORMAT, s.dockTools[6], Icons.Rounded.AspectRatio)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(studio.hairline)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(studio.panelSurface.copy(alpha = 0.72f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = activeTool == item.toolId
            val iconTint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
            val showBadge = item.toolId == ZenvuViewModel.TOOL_EFFECTS && effectCount > 0

            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) cs.primaryContainer else Color.Transparent)
                    .clickable { onSelectTool(item.toolId) }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
                    .testTag("tool_dock_${item.toolId}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    if (showBadge) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(cs.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = effectCount.coerceAtMost(9).toString(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimary
                            )
                        }
                    }
                }
                Text(
                    text = item.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

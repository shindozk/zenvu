package com.zenvu.app.shindozk.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.export.ExportProgressSnapshot
import com.zenvu.app.shindozk.export.ExportRunState
import com.zenvu.app.shindozk.gpu.GlPreviewView
import com.zenvu.app.shindozk.ui.components.CapCutTimeline
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.sheets.AudioPickerSheet
import com.zenvu.app.shindozk.ui.sheets.EffectLibrarySheet
import com.zenvu.app.shindozk.ui.sheets.ExportSheet
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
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
    val studio = LocalStudioPalette.current
    val haptic = LocalHapticFeedback.current

    var showAudioSheet by remember { mutableStateOf(false) }
    var showEffectLibrary by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(openExportOnLaunch) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(state.currentProject?.name) {
        mutableStateOf(state.currentProject?.name.orEmpty())
    }
    var timelineHeightDp by remember { mutableFloatStateOf(172f) }

    LaunchedEffect(openExportOnLaunch) {
        if (openExportOnLaunch) {
            onRefreshSnapshot()
            showExportSheet = true
        }
    }

    BackHandler {
        when {
            state.isFullscreen -> onSetFullscreen(false)
            state.activeTool >= 0 -> onSetActiveTool(-1)
            else -> onBackToHome()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!state.isFullscreen) {
                EditorTopBar(
                    ratioName = Config.RATIO_NAMES[state.config.aspectRatio.coerceIn(0, 2)],
                    isFhd = state.config.export1080p,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    exportSnapshot = exportSnapshot,
                    onBack = onBackToHome,
                    onRatioClick = { onSetActiveTool(ZenvuViewModel.TOOL_FORMAT) },
                    onUndo = onUndo,
                    onRedo = onRedo,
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
            // Large rounded live OpenGL ES 3.0 Preview Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = if (state.isFullscreen) 0.dp else 12.dp, vertical = if (state.isFullscreen) 0.dp else 6.dp),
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
                        .clip(RoundedCornerShape(if (state.isFullscreen) 0.dp else 22.dp))
                        .background(Color.Black)
                        .border(
                            width = if (state.isFullscreen) 0.dp else 1.dp,
                            color = studio.hairline,
                            shape = RoundedCornerShape(if (state.isFullscreen) 0.dp else 22.dp)
                        )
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
                                contentDescription = "Sair da tela cheia",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            if (state.analyzing) {
                LinearProgressIndicator(
                    progress = { state.analysisProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            if (!state.isFullscreen) {
                // Material You Rounded-top Editing Deck
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, studio.hairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        // Centered Play/Pause + Timecode & Project Rename pill + Quick Action Strip
                        EditorDeckHeader(
                            projectName = state.currentProject?.name.orEmpty().ifBlank { "Projeto Zenvu" },
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            isPlaying = state.isPlaying,
                            selectedEffectIndex = state.selectedEffectIndex,
                            onRenameClick = {
                                renameDraft = state.currentProject?.name.orEmpty()
                                showRenameDialog = true
                            },
                            onTogglePlayPause = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                            onSplitEffect = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSplitEffect()
                            },
                            onDuplicateEffect = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDuplicateEffect()
                            },
                            onDeleteEffect = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteEffect()
                            },
                            onZoomOut = { onTimelineZoomDelta(0.8f) },
                            onZoomIn = { onTimelineZoomDelta(1.25f) },
                            onFullscreen = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetFullscreen(true)
                            }
                        )

                        // Color-Coded Multi-Track Timeline (Image 1 signature!)
                        CapCutTimeline(
                            durationMs = state.durationMs,
                            positionMs = state.positionMs,
                            trimStartMs = state.trimStartMs,
                            trimEndMs = state.trimEndMs,
                            trackLabel = state.trackTitle.ifBlank { "Beat Demo" },
                            textOverlayLabel = "${state.config.titleText} · ${state.config.artistText}",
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
                            onAddEffectClick = {
                                onRefreshSnapshot()
                                showEffectLibrary = true
                            },
                            onTrackTap = { toolId -> onSetActiveTool(toolId) }
                        )

                        // Docked Inspector Drawer expands cleanly inside the deck
                        AnimatedVisibility(
                            visible = state.activeTool >= 0,
                            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                        ) {
                            DockedInspectorDrawer(
                                activeTool = state.activeTool,
                                state = state,
                                onClose = { onSetActiveTool(-1) },
                                onOpenAudioPicker = { showAudioSheet = true },
                                onUseBeatDemo = onUseBeatDemo,
                                onTrimChange = onTrimChange,
                                onOpenEffectLibrary = {
                                    onRefreshSnapshot()
                                    showEffectLibrary = true
                                },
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

                        // Circular Bottom Tool Buttons
                        EditorCircularToolDock(
                            activeTool = state.activeTool,
                            effectCount = state.effectClips.size,
                            onSelectTool = onSetActiveTool
                        )
                    }
                }
            }
        }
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
            title = { Text("Renomear projeto") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Nome") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameCurrentProject(renameDraft)
                    showRenameDialog = false
                }) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    ratioName: String,
    isFhd: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    exportSnapshot: ExportProgressSnapshot,
    onBack: () -> Unit,
    onRatioClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExportClick: () -> Unit
) {
    val studio = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left group: Back + Undo/Redo tonal pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("home_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar aos projetos",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, studio.hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Desfazer",
                        tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Refazer",
                        tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Center clickable Aspect Ratio | Quality pill
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                .clickable(onClick = onRatioClick)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("editor_ratio_pill"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "$ratioName | ${if (isFhd) "FHD" else "HD"}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Alterar formato",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }

        // Right Material You primary pill CTA
        val isRunning = exportSnapshot.state == ExportRunState.RUNNING
        Button(
            onClick = onExportClick,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
                .height(38.dp)
                .minimumInteractiveComponentSize()
                .testTag("export_button")
        ) {
            Text(
                text = if (isRunning) "${exportSnapshot.percent}%" else stringResource(R.string.action_export),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EditorDeckHeader(
    projectName: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    selectedEffectIndex: Int,
    onRenameClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSplitEffect: () -> Unit,
    onDuplicateEffect: () -> Unit,
    onDeleteEffect: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onFullscreen: () -> Unit
) {
    val studio = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 12.dp, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Project name (tappable rename) + Play/Pause Mono Timecode pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onRenameClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("editor_rename_button")
            ) {
                Text(
                    text = projectName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Renomear projeto",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onTogglePlayPause)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${formatMmSs(positionMs)} / ${formatMmSs(durationMs)}",
                    fontFamily = JetBrainsMonoFont,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Compact Rounded Quick-Action Strip
        val hasSelection = selectedEffectIndex >= 0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSplitEffect,
                enabled = hasSelection,
                modifier = Modifier.testTag("effect_split_button")
            ) {
                Icon(
                    Icons.Rounded.ContentCut,
                    contentDescription = "Dividir efeito",
                    tint = if (hasSelection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onDeleteEffect,
                enabled = hasSelection,
                modifier = Modifier.testTag("effect_delete_button")
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Excluir efeito",
                    tint = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onDuplicateEffect,
                enabled = hasSelection,
                modifier = Modifier.testTag("effect_duplicate_button")
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Duplicar efeito",
                    tint = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onZoomOut) {
                Icon(
                    Icons.Rounded.ZoomOut,
                    contentDescription = "Diminuir zoom da timeline",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onZoomIn) {
                Icon(
                    Icons.Rounded.ZoomIn,
                    contentDescription = "Aumentar zoom da timeline",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onFullscreen,
                modifier = Modifier.testTag("fullscreen_button")
            ) {
                Icon(
                    Icons.Rounded.Fullscreen,
                    contentDescription = "Tela cheia",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class CircularDockTool(
    val toolId: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun EditorCircularToolDock(
    activeTool: Int,
    effectCount: Int,
    onSelectTool: (Int) -> Unit
) {
    val studio = LocalStudioPalette.current
    val items = remember {
        listOf(
            CircularDockTool(ZenvuViewModel.TOOL_VISUAL, "Estilo", Icons.Rounded.Layers),
            CircularDockTool(ZenvuViewModel.TOOL_AUDIO, "Áudio", Icons.Rounded.MusicNote),
            CircularDockTool(ZenvuViewModel.TOOL_EFFECTS, "Efeitos", Icons.Rounded.AutoAwesome),
            CircularDockTool(ZenvuViewModel.TOOL_TEXT, "Texto", Icons.Rounded.TextFields),
            CircularDockTool(ZenvuViewModel.TOOL_BG, "Fundo", Icons.Rounded.Palette),
            CircularDockTool(ZenvuViewModel.TOOL_LOGO, "Marca", Icons.Rounded.Verified),
            CircularDockTool(ZenvuViewModel.TOOL_FORMAT, "Formato", Icons.Rounded.AspectRatio)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = activeTool == item.toolId
            val circleBg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
            val iconTint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            val showBadge = item.toolId == ZenvuViewModel.TOOL_EFFECTS && effectCount > 0

            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectTool(item.toolId) }
                    .testTag("tool_dock_${item.toolId}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(circleBg)
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else studio.hairline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (showBadge) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = effectCount.coerceAtMost(99).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                    }
                }
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

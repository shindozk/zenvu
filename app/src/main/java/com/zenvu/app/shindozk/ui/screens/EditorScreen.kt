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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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

    var showAudioSheet by remember { mutableStateOf(false) }
    var showEffectLibrary by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(openExportOnLaunch) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(state.currentProject?.name) {
        mutableStateOf(state.currentProject?.name.orEmpty())
    }
    var timelineHeightDp by remember { mutableFloatStateOf(158f) }

    LaunchedEffect(openExportOnLaunch) {
        if (openExportOnLaunch) {
            onRefreshSnapshot()
            showExportSheet = true
        }
    }

    // Sub-screen BackHandlers for fullscreen, active tool drawer, and project exit
    BackHandler {
        when {
            state.isFullscreen -> onSetFullscreen(false)
            state.activeTool >= 0 -> onSetActiveTool(-1)
            else -> onBackToHome()
        }
    }

    Scaffold(
        containerColor = studio.canvasObsidian,
        topBar = {
            if (!state.isFullscreen) {
                EditorTopBar(
                    projectName = state.currentProject?.name ?: "Projeto",
                    ratioName = Config.RATIO_NAMES[state.config.aspectRatio.coerceIn(0, 2)],
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    exportSnapshot = exportSnapshot,
                    onBack = onBackToHome,
                    onTitleClick = {
                        renameDraft = state.currentProject?.name.orEmpty()
                        showRenameDialog = true
                    },
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onExportClick = {
                        onRefreshSnapshot()
                        showExportSheet = true
                    }
                )
            }
        },
        bottomBar = {
            if (!state.isFullscreen) {
                EditorToolDock(
                    activeTool = state.activeTool,
                    onSelectTool = onSetActiveTool
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Live OpenGL ES 3.0 Preview Stage
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF050609))
                    .padding(if (state.isFullscreen) 0.dp else 10.dp),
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
                        .clip(RoundedCornerShape(if (state.isFullscreen) 0.dp else 16.dp))
                        .background(Color.Black)
                        .border(
                            width = if (state.isFullscreen) 0.dp else 1.dp,
                            color = studio.hairlineStrong,
                            shape = RoundedCornerShape(if (state.isFullscreen) 0.dp else 16.dp)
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
                        onDispose {
                            onAttachGlView(null)
                        }
                    }

                    // Overlay button in fullscreen to exit cleanly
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
                // CapCut Transport + Contextual Selected Effect Controls
                EditorTransportBar(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    selectedEffectIndex = state.selectedEffectIndex,
                    onTogglePlayPause = onTogglePlayPause,
                    onZoomOut = { onTimelineZoomDelta(0.8f) },
                    onZoomIn = { onTimelineZoomDelta(1.25f) },
                    onFullscreen = { onSetFullscreen(true) },
                    onSplitEffect = onSplitEffect,
                    onDuplicateEffect = onDuplicateEffect,
                    onDeleteEffect = onDeleteEffect
                )

                // Resizable Multi-Track CapCut Timeline
                CapCutTimeline(
                    durationMs = state.durationMs,
                    positionMs = state.positionMs,
                    trimStartMs = state.trimStartMs,
                    trimEndMs = state.trimEndMs,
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
                    }
                )

                // Non-blocking Docked CapCut Inspector Drawer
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
                        onOpenEffectLibrary = {
                            onRefreshSnapshot()
                            showEffectLibrary = true
                        },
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
    projectName: String,
    ratioName: String,
    canUndo: Boolean,
    canRedo: Boolean,
    exportSnapshot: ExportProgressSnapshot,
    onBack: () -> Unit,
    onTitleClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExportClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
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

        Column(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onTitleClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = projectName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = ratioName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "· GLES 3.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.testTag("undo_button")
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Desfazer",
                tint = if (canUndo) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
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
                tint = if (canRedo) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
            )
        }

        Spacer(Modifier.width(4.dp))

        val isRunning = exportSnapshot.state == ExportRunState.RUNNING
        Button(
            onClick = onExportClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(40.dp)
                .minimumInteractiveComponentSize()
                .testTag("export_button")
        ) {
            Text(
                text = if (isRunning) "${exportSnapshot.percent}%" else stringResource(R.string.action_export),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun EditorTransportBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    selectedEffectIndex: Int,
    onTogglePlayPause: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onFullscreen: () -> Unit,
    onSplitEffect: () -> Unit,
    onDuplicateEffect: () -> Unit,
    onDeleteEffect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "${formatMmSs(positionMs)} / ${formatMmSs(durationMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (selectedEffectIndex >= 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onSplitEffect, modifier = Modifier.testTag("effect_split_button")) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = "Dividir efeito", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDuplicateEffect, modifier = Modifier.testTag("effect_duplicate_button")) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar efeito", tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = onDeleteEffect, modifier = Modifier.testTag("effect_delete_button")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir efeito", tint = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .testTag("play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onZoomOut) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Diminuir zoom da timeline", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onZoomIn) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Aumentar zoom da timeline", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onFullscreen, modifier = Modifier.testTag("fullscreen_button")) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "Tela cheia", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

private data class DockToolItem(
    val toolId: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun EditorToolDock(
    activeTool: Int,
    onSelectTool: (Int) -> Unit
) {
    val items = remember {
        listOf(
            DockToolItem(ZenvuViewModel.TOOL_AUDIO, "Áudio", Icons.Rounded.MusicNote),
            DockToolItem(ZenvuViewModel.TOOL_VISUAL, "Visual", Icons.Rounded.GraphicEq),
            DockToolItem(ZenvuViewModel.TOOL_EFFECTS, "Efeitos", Icons.Rounded.AutoAwesome),
            DockToolItem(ZenvuViewModel.TOOL_TEXT, "Texto", Icons.Rounded.TextFields),
            DockToolItem(ZenvuViewModel.TOOL_BG, "Fundo", Icons.Rounded.Image),
            DockToolItem(ZenvuViewModel.TOOL_LOGO, "Marca", Icons.Rounded.Verified),
            DockToolItem(ZenvuViewModel.TOOL_FORMAT, "Formato", Icons.Rounded.AspectRatio)
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                val selected = activeTool == item.toolId
                val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(66.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelectTool(item.toolId) }
                        .padding(vertical = 8.dp)
                        .testTag("tool_dock_${item.toolId}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

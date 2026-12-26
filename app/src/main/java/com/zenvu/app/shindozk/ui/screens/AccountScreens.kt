package com.zenvu.app.shindozk.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenvu.app.shindozk.BuildConfig
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.ai.AiAgentPreferences
import com.zenvu.app.shindozk.ai.AiProviderKind
import com.zenvu.app.shindozk.ai.ProviderModelsUiState
import com.zenvu.app.shindozk.core.GpuInfo
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.ui.sheets.AiProviderConfigSheet
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import com.zenvu.app.shindozk.ui.theme.StudioLanguage
import com.zenvu.app.shindozk.ui.theme.ZenvuGradientBackdrop
import com.zenvu.app.shindozk.ui.theme.buildStudioColorScheme
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuSettings
import java.util.Locale

internal fun formatStorageSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

@Composable
fun SettingsScreen(
    settings: ZenvuSettings,
    projectCount: Int,
    gpuLabel: String,
    aiPrefs: AiAgentPreferences,
    getCacheSizeBytes: () -> Long,
    onClearCache: () -> Long,
    getAiChatsSizeBytes: () -> Long = { 0L },
    getAiChatsSessionCount: () -> Int = { 0 },
    onClearAiChats: () -> Long = { 0L },
    getProjectsStorageBytes: () -> Long = { 0L },
    onResetAiButtonPosition: () -> Unit = {},
    onResetSettings: () -> Unit = {},
    onUpdateSettings: ((ZenvuSettings) -> ZenvuSettings) -> Unit,
    onSaveAiProviderConfig: (AiProviderKind, String, String, String) -> Unit,
    aiProviderModels: Map<AiProviderKind, ProviderModelsUiState> = emptyMap(),
    onFetchAiProviderModels: (AiProviderKind, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStudioStrings.current
    val ss = s.settings
    val studio = LocalStudioPalette.current
    val cs = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }
    var cacheBytes by remember { mutableLongStateOf(getCacheSizeBytes()) }
    var aiChatBytes by remember { mutableLongStateOf(getAiChatsSizeBytes()) }
    var aiChatCount by remember { mutableIntStateOf(getAiChatsSessionCount()) }
    val projectsBytes = remember(projectCount) { getProjectsStorageBytes() }

    var showAiProviderSheet by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var confirmClearAiChats by remember { mutableStateOf(false) }
    var confirmResetSettings by remember { mutableStateOf(false) }

    val useDark = when (settings.themeMode) {
        1 -> true
        2 -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    val normalizedLang = StudioLanguage.normalizePref(settings.language)
    val selectedLangEnum = StudioLanguage.fromCode(normalizedLang)
    val systemLangTag = remember {
        StudioLanguage.resolveEffectiveCode("auto").uppercase(Locale.ROOT)
    }
    val activeLangLabel = if (selectedLangEnum == StudioLanguage.AUTO) {
        ss.langAutoLabel(systemLangTag)
    } else {
        selectedLangEnum.nativeName
    }

    val q = query.trim().lowercase()
    fun matches(vararg terms: String): Boolean {
        if (q.isEmpty()) return true
        return terms.any { it.lowercase().contains(q) }
    }

    val showAppearance = matches(
        ss.appearanceSection, ss.themeModeLabel, ss.colorPaletteLabel,
        ss.studioLanguageLabel, ss.showFloatingAiBtn, ss.resetAiBtnPos,
        "tema", "theme", "cor", "color", "idioma", "language", "ia", "ai", "botão", "button"
    )
    val showProjectDefaults = matches(
        ss.newProjectDefaultsSection, ss.defaultRatioLabel, ss.defaultStyleLabel,
        ss.defaultPaletteLabel, ss.defaultGlowLabel, ss.defaultParticlesLabel,
        "projeto", "project", "proporção", "ratio", "estilo", "style", "glow", "brilho", "partícula", "particle"
    )
    val showPreview = matches(
        ss.gpuPreviewPerfSection, ss.internalPreviewRes, ss.limitPreview30Fps,
        ss.defaultTimelineZoomLabel, ss.keepScreenOnLabel, ss.autoPlayOpenLabel,
        "preview", "gpu", "fps", "resolução", "resolution", "zoom", "timeline", "tela", "screen", "play"
    )
    val showExport = matches(
        ss.exportDefaultsSection, ss.defaultExportQualityLabel, ss.defaultExportFpsLabel,
        "export", "exportação", "mp4", "1080", "720", "30", "60", "fps"
    )
    val showExperience = matches(
        ss.experienceSafetySection, ss.tactileUiSounds, ss.hapticFeedbackLabel,
        ss.confirmDeleteLabel, ss.autoCloudSyncLabel,
        "som", "sound", "vibração", "haptic", "excluir", "delete", "nuvem", "cloud", "sync"
    )
    val showAi = matches(
        ss.aiCopilotProvidersSection, ss.configureAiProviders, ss.aiChatsStorageLabel,
        ss.clearAiChats, aiPrefs.activeProvider.displayName,
        "ia", "ai", "modelo", "model", "chat", "provedor", "provider", "api", "openai"
    )
    val showStorage = matches(
        ss.storageCacheSection, ss.tempCache, ss.projectsStorageLabel,
        ss.copyDiagnostics, ss.resetAllSettings,
        "cache", "storage", "armazenamento", "limpar", "clear", "reset", "restaurar", "diagnóstico", "gpu"
    )
    val showAbout = matches(
        ss.engineAboutSection, ss.sendFeedback, "zenvu", "sobre", "about", "versão", "version", "opengl", gpuLabel
    )
    val anyVisible = showAppearance || showProjectDefaults || showPreview ||
        showExport || showExperience || showAi || showStorage || showAbout

    ZenvuGradientBackdrop(intense = true) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = cs.onBackground,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = s.back,
                            tint = cs.onBackground
                        )
                    }
                    Text(
                        text = ss.settingsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick Search Bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(ss.searchPlaceholder) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = cs.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = s.close, tint = cs.onSurfaceVariant)
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                        unfocusedContainerColor = cs.surfaceContainer.copy(alpha = 0.82f),
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = studio.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )

                // Quick Overview Strip (hidden during search)
                AnimatedVisibility(visible = q.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsMiniStat(
                            icon = Icons.Rounded.AutoAwesome,
                            label = aiPrefs.activeProvider.displayName,
                            value = aiPrefs.settingsFor(aiPrefs.activeProvider).modelId.substringAfterLast('/').take(12),
                            accent = cs.primary,
                            onClick = { showAiProviderSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsMiniStat(
                            icon = Icons.Rounded.Storage,
                            label = ss.tempCache,
                            value = formatStorageSize(cacheBytes),
                            accent = cs.tertiary,
                            onClick = {
                                val freed = onClearCache()
                                cacheBytes = getCacheSizeBytes()
                                Toast.makeText(
                                    context,
                                    if (freed > 0L) ss.cacheFreedToast(formatStorageSize(freed)) else ss.cacheAlreadyClean,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 1. Appearance & Interface
                if (showAppearance) {
                    SettingsSectionCard(
                        title = ss.appearanceSection,
                        icon = Icons.Rounded.Palette,
                        iconTint = cs.primary
                    ) {
                        SettingsGroupLabel(ss.themeModeLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ss.themeModes.forEachIndexed { modeIdx, modeLabel ->
                                FilterChip(
                                    selected = settings.themeMode == modeIdx,
                                    onClick = { onUpdateSettings { it.copy(themeMode = modeIdx) } },
                                    label = { Text(modeLabel) }
                                )
                            }
                        }

                        SettingsGroupLabel(ss.colorPaletteLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ss.accentNames.forEachIndexed { idx, name ->
                                val selected = settings.accentIndex == idx
                                val swatch = if (idx == 0) cs.primary else buildStudioColorScheme(idx, useDark).primary
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) cs.primary else cs.outlineVariant,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(accentIndex = idx) } }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = cs.onPrimary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                    )
                                }
                            }
                        }

                        SettingsGroupLabel(ss.studioLanguageLabel)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showLanguageDialog = true }
                                .testTag("settings_language_picker_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeLangLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${StudioLanguage.selectableLanguages.size} ${ss.studioLanguageLabel.lowercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = cs.primaryContainer
                                ) {
                                    Text(
                                        text = ss.changeLanguageAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = ss.showFloatingAiBtn,
                            subtitle = ss.showFloatingAiBtnSub,
                            checked = settings.showFloatingAiButton,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showFloatingAiButton = v) } }
                        )

                        OutlinedButton(
                            onClick = {
                                onResetAiButtonPosition()
                                Toast.makeText(context, ss.resetAiBtnPosDone, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_reset_ai_pos_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ss.resetAiBtnPos)
                        }
                    }
                }

                // 2. New Project Defaults
                if (showProjectDefaults) {
                    SettingsSectionCard(
                        title = ss.newProjectDefaultsSection,
                        icon = Icons.Rounded.Tune,
                        iconTint = cs.secondary
                    ) {
                        SettingsGroupLabel(ss.defaultRatioLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Config.RATIO_NAMES.forEachIndexed { idx, ratio ->
                                FilterChip(
                                    selected = settings.defaultAspectRatio == idx,
                                    onClick = { onUpdateSettings { it.copy(defaultAspectRatio = idx) } },
                                    label = { Text(ratio) }
                                )
                            }
                        }

                        SettingsGroupLabel(ss.defaultStyleLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Config.STYLE_NAMES.forEachIndexed { idx, styleName ->
                                FilterChip(
                                    selected = settings.defaultVisualizerStyle == idx,
                                    onClick = { onUpdateSettings { it.copy(defaultVisualizerStyle = idx) } },
                                    label = { Text(styleName) }
                                )
                            }
                        }

                        SettingsGroupLabel(ss.defaultPaletteLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Config.PALETTE_NAMES.forEachIndexed { idx, paletteName ->
                                val selected = settings.defaultPaletteIndex == idx
                                val dotColor = if (idx in Config.PALETTE_PRIMARY.indices) {
                                    Color(Config.PALETTE_PRIMARY[idx])
                                } else cs.primary
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSettings { it.copy(defaultPaletteIndex = idx) } },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    },
                                    label = { Text(paletteName) }
                                )
                            }
                        }

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = ss.defaultGlowLabel,
                            subtitle = ss.defaultGlowSub,
                            checked = settings.defaultGlowEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(defaultGlowEnabled = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.defaultParticlesLabel,
                            subtitle = ss.defaultParticlesSub,
                            checked = settings.defaultParticlesEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(defaultParticlesEnabled = v) } }
                        )
                    }
                }

                // 3. Preview & GPU Engine
                if (showPreview) {
                    SettingsSectionCard(
                        title = ss.gpuPreviewPerfSection,
                        icon = Icons.Rounded.Speed,
                        iconTint = cs.tertiary
                    ) {
                        SettingsGroupLabel(ss.internalPreviewRes)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(480 to ss.resLight480, 720 to ss.resHd720, 1080 to ss.resSharp1080).forEach { (res, label) ->
                                FilterChip(
                                    selected = settings.previewRes == res,
                                    onClick = { onUpdateSettings { it.copy(previewRes = res) } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        SettingsGroupLabel(ss.defaultTimelineZoomLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.5f to "1.5×", 2.0f to "2.0×").forEach { (zoomVal, label) ->
                                FilterChip(
                                    selected = kotlin.math.abs(settings.defaultTimelineZoom - zoomVal) < 0.05f,
                                    onClick = { onUpdateSettings { it.copy(defaultTimelineZoom = zoomVal) } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = ss.limitPreview30Fps,
                            subtitle = ss.limitPreview30FpsSub,
                            checked = settings.preview30Fps,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(preview30Fps = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.keepScreenOnLabel,
                            subtitle = ss.keepScreenOnSub,
                            checked = settings.keepScreenOn,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOn = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.autoPlayOpenLabel,
                            subtitle = ss.autoPlayOpenSub,
                            checked = settings.autoPlayOnOpen,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoPlayOnOpen = v) } }
                        )
                    }
                }

                // 4. Export Defaults
                if (showExport) {
                    SettingsSectionCard(
                        title = ss.exportDefaultsSection,
                        icon = Icons.Rounded.HighQuality,
                        iconTint = cs.primary
                    ) {
                        SettingsGroupLabel(ss.defaultExportQualityLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !settings.defaultExport1080p,
                                onClick = { onUpdateSettings { it.copy(defaultExport1080p = false) } },
                                label = { Text("720p HD") }
                            )
                            FilterChip(
                                selected = settings.defaultExport1080p,
                                onClick = { onUpdateSettings { it.copy(defaultExport1080p = true) } },
                                label = { Text("1080p Full HD") }
                            )
                        }

                        SettingsGroupLabel(ss.defaultExportFpsLabel)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(30, 60).forEach { fps ->
                                FilterChip(
                                    selected = settings.defaultExportFps == fps,
                                    onClick = { onUpdateSettings { it.copy(defaultExportFps = fps) } },
                                    label = { Text("$fps fps") }
                                )
                            }
                        }
                    }
                }

                // 5. Experience & Safety
                if (showExperience) {
                    SettingsSectionCard(
                        title = ss.experienceSafetySection,
                        icon = Icons.Rounded.Security,
                        iconTint = cs.secondary
                    ) {
                        SettingsSwitchRow(
                            title = ss.tactileUiSounds,
                            subtitle = ss.tactileUiSoundsSub,
                            checked = settings.soundEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.hapticFeedbackLabel,
                            subtitle = ss.hapticFeedbackSub,
                            checked = settings.hapticEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(hapticEnabled = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.confirmDeleteLabel,
                            subtitle = ss.confirmDeleteSub,
                            checked = settings.confirmDeleteProject,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(confirmDeleteProject = v) } }
                        )

                        SettingsSwitchRow(
                            title = ss.autoCloudSyncLabel,
                            subtitle = ss.autoCloudSyncSub,
                            checked = settings.autoCloudSync,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoCloudSync = v) } }
                        )
                    }
                }

                // 6. AI Copilot & Saved Chats
                if (showAi) {
                    val active = aiPrefs.activeProvider
                    val cfg = aiPrefs.settingsFor(active)
                    SettingsSectionCard(
                        title = ss.aiCopilotProvidersSection,
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = cs.primary
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        active.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = ss.activeModelPrefix(cfg.modelId),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { showAiProviderSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_ai_providers_button")
                        ) {
                            Text(ss.configureAiProviders)
                        }

                        SettingsDivider()

                        SettingsValueRow(
                            title = ss.aiChatsStorageLabel,
                            subtitle = ss.aiChatsStorageSub(aiChatCount),
                            value = formatStorageSize(aiChatBytes)
                        )

                        OutlinedButton(
                            onClick = { confirmClearAiChats = true },
                            enabled = aiChatCount > 0 || aiChatBytes > 0L,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_ai_chats_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ss.clearAiChats)
                        }
                    }
                }

                // 7. Storage & Maintenance
                if (showStorage) {
                    SettingsSectionCard(
                        title = ss.storageCacheSection,
                        icon = Icons.Rounded.Storage,
                        iconTint = cs.tertiary
                    ) {
                        SettingsValueRow(
                            title = ss.tempCache,
                            subtitle = ss.tempCacheSub,
                            value = formatStorageSize(cacheBytes)
                        )
                        SettingsValueRow(
                            title = ss.projectsStorageLabel,
                            subtitle = ss.projectsStorageSub(projectCount),
                            value = formatStorageSize(projectsBytes)
                        )

                        OutlinedButton(
                            onClick = {
                                val freed = onClearCache()
                                cacheBytes = getCacheSizeBytes()
                                Toast.makeText(
                                    context,
                                    if (freed > 0L) ss.cacheFreedToast(formatStorageSize(freed)) else ss.cacheAlreadyClean,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_cache_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ss.clearTempCache)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val info = buildString {
                                        appendLine("Zenvu v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                        appendLine("Android API ${android.os.Build.VERSION.SDK_INT}")
                                        appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                                        appendLine("GPU: $gpuLabel (${GpuInfo.vendor().ifBlank { "Hardware" }})")
                                        appendLine("Preview: ${settings.previewRes}p / ${if (settings.preview30Fps) 30 else 60}fps")
                                        appendLine("Projects: $projectCount (${formatStorageSize(projectsBytes)})")
                                        appendLine("Cache: ${formatStorageSize(cacheBytes)}")
                                    }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Zenvu Diagnostics", info))
                                    Toast.makeText(context, ss.diagnosticsCopied, Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ss.copyDiagnostics, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = { confirmResetSettings = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_reset_defaults_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // 8. About & Graphics Engine
                if (showAbout) {
                    SettingsSectionCard(
                        title = ss.engineAboutSection,
                        icon = Icons.Rounded.Info,
                        iconTint = cs.primary
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.logo_zenvu),
                                contentDescription = "Zenvu",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Zenvu Studio",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    ss.versionBuildLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "OpenGL ES 3.0 · $gpuLabel (${GpuInfo.vendor().ifBlank { "Hardware" }})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_SUBJECT, "Zenvu v${BuildConfig.VERSION_NAME} Feedback")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Throwable) {
                                    Toast.makeText(context, ss.noEmailApp, Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ss.sendFeedback)
                        }
                    }
                }

                if (!anyVisible) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = cs.onSurfaceVariant)
                            Text(
                                text = ss.noSearchResults,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showAiProviderSheet) {
        AiProviderConfigSheet(
            aiPrefs = aiPrefs,
            providerModels = aiProviderModels,
            onSaveProviderConfig = onSaveAiProviderConfig,
            onFetchProviderModels = onFetchAiProviderModels,
            onDismiss = { showAiProviderSheet = false }
        )
    }

    if (confirmClearAiChats) {
        AlertDialog(
            onDismissRequest = { confirmClearAiChats = false },
            title = { Text(ss.clearAiChatsTitle) },
            text = { Text(ss.clearAiChatsMsg) },
            confirmButton = {
                Button(onClick = {
                    val freed = onClearAiChats()
                    aiChatBytes = getAiChatsSizeBytes()
                    aiChatCount = getAiChatsSessionCount()
                    confirmClearAiChats = false
                    Toast.makeText(context, ss.aiChatsClearedToast(formatStorageSize(freed)), Toast.LENGTH_SHORT).show()
                }) {
                    Text(s.home.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAiChats = false }) { Text(s.cancel) }
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedCode = normalizedLang,
            systemLangTag = systemLangTag,
            onSelect = { code ->
                onUpdateSettings { it.copy(language = code) }
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (confirmResetSettings) {
        AlertDialog(
            onDismissRequest = { confirmResetSettings = false },
            title = { Text(ss.resetAllSettingsTitle) },
            text = { Text(ss.resetAllSettingsMsg) },
            confirmButton = {
                Button(onClick = {
                    onResetSettings()
                    confirmResetSettings = false
                    Toast.makeText(context, ss.settingsResetToast, Toast.LENGTH_SHORT).show()
                }) {
                    Text(s.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetSettings = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    selectedCode: String,
    systemLangTag: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val ss = s.settings
    val cs = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    val allEntries = remember { listOf(StudioLanguage.AUTO) + StudioLanguage.selectableLanguages }
    val filtered = remember(search, systemLangTag) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) allEntries
        else allEntries.filter { lang ->
            val label = if (lang == StudioLanguage.AUTO) ss.langAutoLabel(systemLangTag) else lang.nativeName
            label.lowercase().contains(q) || lang.code.lowercase().contains(q) || lang.name.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = cs.primary)
                Text(ss.chooseLanguageTitle, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text(ss.searchLanguagesPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filtered.forEach { lang ->
                        val isSelected = selectedCode == lang.code
                        val label = if (lang == StudioLanguage.AUTO) ss.langAutoLabel(systemLangTag) else lang.nativeName
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    if (isSelected) 1.5.dp else 0.8.dp,
                                    if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(lang.code) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) cs.primary else cs.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = lang.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
            }
        }
    )
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainer.copy(alpha = 0.88f),
        contentColor = cs.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            }
            content()
        }
    }
}

@Composable
internal fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        thickness = 1.dp
    )
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SettingsValueRow(
    title: String,
    subtitle: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingsMiniStat(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.86f),
        modifier = modifier
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

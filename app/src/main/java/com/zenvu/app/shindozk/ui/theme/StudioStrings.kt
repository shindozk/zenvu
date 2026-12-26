package com.zenvu.app.shindozk.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class StudioLanguage(
    val code: String,
    val nativeName: String,
    val shortBadge: String,
    val isRtl: Boolean = false
) {
    AUTO("auto", "Auto", "AUTO"),
    EN("en", "English", "EN"),
    PT("pt", "Português (BR)", "PT"),
    ES("es", "Español", "ES"),
    FR("fr", "Français", "FR"),
    DE("de", "Deutsch", "DE"),
    IT("it", "Italiano", "IT"),
    JA("ja", "日本語", "JA"),
    KO("ko", "한국어", "KO"),
    ZH("zh", "中文 (简体)", "ZH"),
    RU("ru", "Русский", "RU"),
    AR("ar", "العربية", "AR", isRtl = true),
    HI("hi", "हिन्दी", "HI"),
    TR("tr", "Türkçe", "TR"),
    ID("id", "Bahasa Indonesia", "ID"),
    NL("nl", "Nederlands", "NL");

    companion object {
        val selectableLanguages: List<StudioLanguage> = entries.filter { it != AUTO }

        fun fromCode(code: String?): StudioLanguage {
            val norm = normalizePref(code)
            return entries.firstOrNull { it.code == norm } ?: AUTO
        }

        fun normalizePref(raw: String?): String = when (raw?.trim()?.lowercase()) {
            "pt", "português (br)", "portugues (br)", "pt-br", "pt-pt" -> "pt"
            "es", "español", "espanol" -> "es"
            "fr", "français", "francais", "french" -> "fr"
            "de", "deutsch", "german" -> "de"
            "it", "italiano", "italian" -> "it"
            "ja", "jp", "日本語", "japanese" -> "ja"
            "ko", "kr", "한국어", "korean" -> "ko"
            "zh", "zh-cn", "zh-hans", "中文", "chinese" -> "zh"
            "ru", "русский", "russian" -> "ru"
            "ar", "العربية", "arabic" -> "ar"
            "hi", "हिन्दी", "hindi" -> "hi"
            "tr", "türkçe", "turkish" -> "tr"
            "id", "in", "bahasa indonesia", "indonesian" -> "id"
            "nl", "nederlands", "dutch" -> "nl"
            "en", "english" -> "en"
            else -> "auto"
        }

        fun resolveEffectiveCode(prefCode: String?): String {
            val norm = normalizePref(prefCode)
            if (norm != "auto") return norm
            return when (Locale.getDefault().language.lowercase()) {
                "pt" -> "pt"
                "es" -> "es"
                "fr" -> "fr"
                "de" -> "de"
                "it" -> "it"
                "ja" -> "ja"
                "ko" -> "ko"
                "zh" -> "zh"
                "ru" -> "ru"
                "ar" -> "ar"
                "hi" -> "hi"
                "tr" -> "tr"
                "id", "in" -> "id"
                "nl" -> "nl"
                else -> "en"
            }
        }

        fun isRtlCode(effectiveCode: String): Boolean = effectiveCode == "ar"
    }
}

@Immutable
data class CommonStrings(
    val back: String,
    val save: String,
    val cancel: String,
    val close: String,
    val ok: String,
    val remove: String,
    val active: String,
    val now: String
)

@Immutable
data class HomeStrings(
    val heroKicker: String,
    val heroTitle: String,
    val newProject: String,
    val createWithAi: String,
    val toolCleanTimeline: String,
    val toolBeatDemo: String,
    val toolAiCopilot: String,
    val toolCloudActive: String,
    val toolCloudSync: String,
    val toolMyAccount: String,
    val toolSettings: String,
    val yourProjectsCount: (Int) -> String,
    val cloudCountBadge: (Int) -> String,
    val emptyProjectsTitle: String,
    val emptyProjectsDesc: String,
    val createFirst: String,
    val renameProject: String,
    val projectNameLabel: String,
    val duplicate: String,
    val delete: String,
    val rename: String,
    val projectOptionsCd: String,
    val deleteProjectTitle: String = "Delete project?",
    val deleteProjectMessage: (String) -> String = { n -> "Remove \"$n\" and its AI chat history from this device?" },
    val copySuffix: String = "copy"
)

@Immutable
data class SettingsStrings(
    val settingsTitle: String,
    val appearanceSection: String,
    val themeModeLabel: String,
    val themeModes: List<String>,
    val colorPaletteLabel: String,
    val accentNames: List<String>,
    val studioLanguageLabel: String,
    val langAutoLabel: (String) -> String,
    val langEnglishLabel: String,
    val langPortugueseLabel: String,
    val langSpanishLabel: String,
    val aiCopilotProvidersSection: String,
    val activeModelPrefix: (String) -> String,
    val configureAiProviders: String,
    val gpuPreviewPerfSection: String,
    val internalPreviewRes: String,
    val resLight480: String,
    val resHd720: String,
    val resSharp1080: String,
    val limitPreview30Fps: String,
    val limitPreview30FpsSub: String,
    val tactileUiSounds: String,
    val tactileUiSoundsSub: String,
    val storageCacheSection: String,
    val tempCache: String,
    val tempCacheSub: String,
    val clearTempCache: String,
    val cacheFreedToast: (String) -> String,
    val cacheAlreadyClean: String,
    val engineAboutSection: String,
    val sendFeedback: String,
    val noEmailApp: String,
    // Search & expanded sections
    val searchPlaceholder: String = "Search settings…",
    val noSearchResults: String = "No matching settings found.",
    val showFloatingAiBtn: String = "Floating AI button",
    val showFloatingAiBtnSub: String = "Show the draggable AI shortcut across the app",
    val resetAiBtnPos: String = "Reset AI button position",
    val resetAiBtnPosDone: String = "AI button returned to default position",
    val newProjectDefaultsSection: String = "New Project Defaults",
    val defaultRatioLabel: String = "Default aspect ratio",
    val defaultStyleLabel: String = "Default visualizer style",
    val defaultPaletteLabel: String = "Default color palette",
    val defaultGlowLabel: String = "Glow enabled by default",
    val defaultGlowSub: String = "Apply luminous bloom to new blank projects",
    val defaultParticlesLabel: String = "Particles enabled by default",
    val defaultParticlesSub: String = "Start new projects with beat-reactive particles",
    val defaultTimelineZoomLabel: String = "Default timeline zoom",
    val keepScreenOnLabel: String = "Keep screen on in editor",
    val keepScreenOnSub: String = "Prevent the display from sleeping while editing or exporting",
    val autoPlayOpenLabel: String = "Auto-play on project open",
    val autoPlayOpenSub: String = "Start audio playback automatically when opening a project",
    val exportDefaultsSection: String = "Export Defaults",
    val defaultExportQualityLabel: String = "Default export resolution",
    val defaultExportFpsLabel: String = "Default frame rate",
    val experienceSafetySection: String = "Experience & Safety",
    val hapticFeedbackLabel: String = "Haptic feedback",
    val hapticFeedbackSub: String = "Subtle vibrations on timeline snaps and controls",
    val confirmDeleteLabel: String = "Confirm before deleting",
    val confirmDeleteSub: String = "Ask for confirmation before removing a project",
    val autoCloudSyncLabel: String = "Auto-sync to cloud",
    val autoCloudSyncSub: String = "Automatically back up projects when leaving the editor",
    val aiChatsStorageLabel: String = "Saved AI chats",
    val aiChatsStorageSub: (Int) -> String = { n -> "$n saved conversations across projects" },
    val clearAiChats: String = "Clear all AI chats",
    val clearAiChatsTitle: String = "Clear all AI chat history?",
    val clearAiChatsMsg: String = "This deletes every saved AI conversation for all projects on this device.",
    val aiChatsClearedToast: (String) -> String = { sz -> "Cleared $sz of AI chat history" },
    val projectsStorageLabel: String = "Local projects & media",
    val projectsStorageSub: (Int) -> String = { n -> "$n projects saved on device" },
    val copyDiagnostics: String = "Copy GPU & app info",
    val diagnosticsCopied: String = "System diagnostics copied",
    val resetAllSettings: String = "Reset preferences to default",
    val resetAllSettingsTitle: String = "Reset all preferences?",
    val resetAllSettingsMsg: String = "Restores theme, preview, export, and editor defaults. Your projects and profile stay untouched.",
    val settingsResetToast: String = "Preferences reset to defaults",
    val versionBuildLabel: (String, Int) -> String = { v, c -> "Version $v (build $c)" },
    val chooseLanguageTitle: String = "Choose language",
    val searchLanguagesPlaceholder: String = "Search language…",
    val changeLanguageAction: String = "Change"
)

@Immutable
data class ProfileStrings(
    val profileTitle: String,
    val defaultCreatorName: String,
    val verifiedCloudSyncChip: String,
    val localOnlyModeChip: String,
    val statLocalProjects: String,
    val statCloudBackups: String,
    val statSyncStatus: String,
    val statSyncedOn: String,
    val statOfflineOnly: String,
    val googleCloudSection: String,
    val googleSignInDesc: String,
    val signInWithGoogle: String,
    val connecting: String,
    val connectedAs: (String) -> String,
    val syncNow: String,
    val syncing: String,
    val signOut: String,
    val cloudBackupsCount: (Int) -> String,
    val noCloudBackupsYet: String,
    val restore: String,
    val restoredToast: (String) -> String,
    val removeCloudBackupCd: String,
    val creatorIdentitySection: String,
    val displayNameLabel: String,
    val bioLabel: String,
    val saveChanges: String,
    val profileUpdatedToast: String,
    val devicePrivacySection: String,
    val localStudioIdLabel: String,
    val idCopiedToast: String,
    val localProcessingPrivacy: String,
    val cloudPrivacyNote: String,
    // Reorganized tabs & insights
    val tabAccount: String = "Account",
    val tabCloud: String = "Cloud",
    val tabData: String = "Privacy & Data",
    val statTotalTime: String = "Total time",
    val statAiChats: String = "AI chats",
    val insightsSection: String = "Studio Insights",
    val favoriteStyleLabel: String = "Top visualizer style",
    val favoriteRatioLabel: String = "Most used ratio",
    val noProjectsInsight: String = "Create a project to unlock your studio insights.",
    val autoSyncToggleTitle: String = "Automatic backup",
    val autoSyncToggleSub: String = "Sync each project when closing the editor",
    val manageStorageInSettings: String = "Open Settings & Storage",
    val aiChatsStoredLine: (Int, String) -> String = { n, sz -> "$n saved AI chat sessions ($sz) stored locally on your device." },
    val memberLocalBadge: String = "Creator Studio"
)

@Immutable
data class EditorStrings(
    val defaultProjectName: String,
    val exportBtn: String,
    val aiFabIdle: String,
    val aiFabThinking: String,
    val exitFullscreenCd: String,
    val playCd: String,
    val pauseCd: String,
    val splitFxCd: String,
    val deleteFxCd: String,
    val duplicateFxCd: String,
    val zoomOutCd: String,
    val zoomInCd: String,
    val fullscreenCd: String,
    val dockTools: List<String>,
    val timelineAddAudio: String,
    val timelineAddEffect: String,
    val timelineAddText: String,
    val timelineVisualizerPrefix: (String) -> String,
    val timelineBgLabel: String,
    val timelineBrandLabel: String,
    val movableAiButtonCd: String,
    val undoCd: String = "Undo",
    val redoCd: String = "Redo",
    val splitLabel: String = "Split"
)

@Immutable
data class InspectorVisualStrings(
    val noAudioLoaded: String,
    val badgeDemo: String,
    val badgeLocalAudio: String,
    val badgeNoTrack: String,
    val chooseAudio: String,
    val audioTrimHint: String,
    val startHere: String,
    val endHere: String,
    val loopTrack: String,
    val randomize: String,
    val reset: String,
    val quickPresets: String,
    val visualizerStyle: String,
    val colorPalette: String,
    val sensitivity: String,
    val barThickness: String,
    val smoothing: String,
    val scale: String,
    val verticalPos: String,
    val rotation: String,
    val barCount: String,
    val glowBloomGpu: String,
    val glowIntensity: String,
    val addTimelineEffectCount: (Int) -> String,
    val effectCombos: String,
    val comboNames: List<String>,
    val gpuParticleSystem: String,
    val particlesEnabled: String,
    val density: String,
    val speed: String,
    val beatBurst: String,
    val globalGpuReactivity: String,
    val beatSensitivity: String,
    val bassShake: String,
    val shakeStrength: String,
    val zoomPunch: String,
    val rgbChromatic: String,
    val rgbIntensity: String,
    val shockwaves: String,
    val waveStrength: String,
    val beatColorPulse: String,
    val beatFlash: String,
    val filmGrain: String,
    val grainIntensity: String
)

@Immutable
data class InspectorOverlayStrings(
    val showTextOnScreen: String,
    val titleLabel: String,
    val subtitleArtistLabel: String,
    val positionLabel: String,
    val textStyleLabel: String,
    val fontLabel: String,
    val animationLabel: String,
    val textSizeLabel: String,
    val textReactsToBeat: String,
    val bgMediaLabel: String,
    val photoLabel: String,
    val videoLabel: String,
    val gifLabel: String,
    val activeVideoBg: String,
    val activeGifBg: String,
    val activePhotoBg: String,
    val loopVideoGif: String,
    val removeBgMedia: String,
    val animatedNebula: String,
    val useAlbumArtBg: String,
    val bgBeatZoom: String,
    val bgBlur: String,
    val bgDim: String,
    val vignette: String,
    val centerImageSection: String,
    val showCenterCover: String,
    val changeCenter: String,
    val useDefault: String,
    val centerSize: String,
    val enableWatermark: String,
    val chooseLogo: String,
    val changeLogo: String,
    val screenPosition: String,
    val logoSize: String,
    val opacity: String,
    val cornerRadius: String,
    val videoAspectRatio: String,
    val defaultExportQuality: String
)

@Immutable
data class SheetsStrings(
    val audioPickerTitle: String,
    val fileLabel: String,
    val listDeviceAudioTitle: String,
    val listDeviceAudioDesc: String,
    val allowLibrary: String,
    val searchTrackPlaceholder: String,
    val noAudioFound: String,
    val localAudioFallback: String,
    val effectsLibraryTitle: (Int) -> String,
    val fullTrackLabel: String,
    val cursorSpanLabel: String,
    val searchEffectPlaceholder: String,
    val exportingTitle: String,
    val exportTitle: String,
    val renderingStatus: String,
    val elapsedLabel: String,
    val remainingLabel: String,
    val cancelExport: String,
    val videoSavedGallery: String,
    val shareVideo: String,
    val shareChooserTitle: String,
    val done: String,
    val exportFailed: String,
    val tryAgain: String,
    val resolution: String,
    val frameRate: String,
    val fluid60Fps: String,
    val clipDuration: String,
    val fullDuration: (String) -> String,
    val estTime: (String) -> String,
    val startMp4Export: String
)

@Immutable
data class AiStrings(
    val aiCopilotTitle: String,
    val connectAiProviderTitle: String,
    val openCodeMultiProviderSub: String,
    val aiProvidersTitle: String,
    val aiProviderIntro: String,
    val providerConfigTitle: (String) -> String,
    val suggestedModels: String,
    val modelIdLabel: String,
    val apiBaseUrlLabel: String,
    val apiKeyOptionalGemini: String,
    val apiKeyRequired: String,
    val apiKeyOptional: String,
    val geminiKeyHint: String,
    val saveAndActivate: (String) -> String,
    val aiPromptPlaceholder: String,
    val aiWelcomeTitle: String,
    val aiWelcomeDesc: String,
    val aiExamples: List<String>,
    val aiThinkingDefault: String,
    val stopAi: String,
    val statusConnecting: (String) -> String,
    val statusExecuting: (String) -> String,
    val errorFallbackAi: String,
    val availableModelsCount: (Int) -> String,
    val fetchingModels: String,
    val refreshModelsCd: String,
    val searchModelsPlaceholder: String,
    val enterKeyToFetchModels: String,
    val modelsFetchFailed: (String) -> String,
    val sendCd: String = "Send"
)

@Immutable
data class StudioPanelStrings(
    val noneLabel: String,
    val enterTextPlaceholder: String,
    val searchEffectsPlaceholder: String,
    val searchStylesPlaceholder: String,
    val searchFontsPlaceholder: String,
    val textTabs: List<String>,
    val fontCategories: List<String>,
    val fxCategories: List<String>,
    val adjustSettingsCd: String,
    val adjustSettingsLabel: String,
    val contentSettingsTitle: (String) -> String,
    val fxClipSettingsTitle: (String) -> String,
    val clipStartLabel: String,
    val clipEndLabel: String,
    val clipDurationSec: (String) -> String,
    val clipTypeLabel: String,
    val applyFullTrack: String,
    val textTemplatesLabel: String,
    val quickActionsLabel: String,
    val chatHistoryTitle: String,
    val newChatLabel: String,
    val noSavedChatsYet: String,
    val chatMsgCount: (Int) -> String,
    val deleteChatCd: String,
    val defaultChatTitle: String,
    val chatSavedLocally: String,
    val chatHistoryCd: String,
    val chatActiveBadge: String,
    val clipIntensityLabel: String = "Intensity",
    val clipFadeLabel: String = "Fade in / out",
    val clipFadeAuto: String = "Auto",
    val clipDurationPresetsLabel: String = "Duration presets",
    val moveStartToPlayhead: String = "Move to playhead"
)

/**
 * Modularized string bundle keeping each data class under ~45 fields so Android DEX/ART
 * never hits the 255-parameter JVM/DEX constructor or copy$default register limit.
 */
@Immutable
data class StudioStrings(
    val code: String,
    val common: CommonStrings,
    val home: HomeStrings,
    val settings: SettingsStrings,
    val profile: ProfileStrings,
    val editor: EditorStrings,
    val inspectorVisual: InspectorVisualStrings,
    val inspectorOverlay: InspectorOverlayStrings,
    val sheets: SheetsStrings,
    val ai: AiStrings,
    val panel: StudioPanelStrings
) {
    val back: String get() = common.back
    val save: String get() = common.save
    val cancel: String get() = common.cancel
    val close: String get() = common.close
    val ok: String get() = common.ok
    val remove: String get() = common.remove
    val active: String get() = common.active
    val now: String get() = common.now

    val heroKicker: String get() = home.heroKicker
    val heroTitle: String get() = home.heroTitle
    val newProject: String get() = home.newProject
    val createWithAi: String get() = home.createWithAi
    val toolCleanTimeline: String get() = home.toolCleanTimeline
    val toolBeatDemo: String get() = home.toolBeatDemo
    val toolAiCopilot: String get() = home.toolAiCopilot
    val toolCloudActive: String get() = home.toolCloudActive
    val toolCloudSync: String get() = home.toolCloudSync
    val toolMyAccount: String get() = home.toolMyAccount
    val toolSettings: String get() = home.toolSettings
    val yourProjectsCount: (Int) -> String get() = home.yourProjectsCount
    val cloudCountBadge: (Int) -> String get() = home.cloudCountBadge
    val emptyProjectsTitle: String get() = home.emptyProjectsTitle
    val emptyProjectsDesc: String get() = home.emptyProjectsDesc
    val createFirst: String get() = home.createFirst
    val renameProject: String get() = home.renameProject
    val projectNameLabel: String get() = home.projectNameLabel
    val duplicate: String get() = home.duplicate
    val delete: String get() = home.delete
    val rename: String get() = home.rename
    val projectOptionsCd: String get() = home.projectOptionsCd

    val settingsTitle: String get() = settings.settingsTitle
    val appearanceSection: String get() = settings.appearanceSection
    val themeModeLabel: String get() = settings.themeModeLabel
    val themeModes: List<String> get() = settings.themeModes
    val colorPaletteLabel: String get() = settings.colorPaletteLabel
    val accentNames: List<String> get() = settings.accentNames
    val studioLanguageLabel: String get() = settings.studioLanguageLabel
    val langAutoLabel: (String) -> String get() = settings.langAutoLabel
    val langEnglishLabel: String get() = settings.langEnglishLabel
    val langPortugueseLabel: String get() = settings.langPortugueseLabel
    val langSpanishLabel: String get() = settings.langSpanishLabel
    val aiCopilotProvidersSection: String get() = settings.aiCopilotProvidersSection
    val activeModelPrefix: (String) -> String get() = settings.activeModelPrefix
    val configureAiProviders: String get() = settings.configureAiProviders
    val gpuPreviewPerfSection: String get() = settings.gpuPreviewPerfSection
    val internalPreviewRes: String get() = settings.internalPreviewRes
    val resLight480: String get() = settings.resLight480
    val resHd720: String get() = settings.resHd720
    val resSharp1080: String get() = settings.resSharp1080
    val limitPreview30Fps: String get() = settings.limitPreview30Fps
    val limitPreview30FpsSub: String get() = settings.limitPreview30FpsSub
    val tactileUiSounds: String get() = settings.tactileUiSounds
    val tactileUiSoundsSub: String get() = settings.tactileUiSoundsSub
    val storageCacheSection: String get() = settings.storageCacheSection
    val tempCache: String get() = settings.tempCache
    val tempCacheSub: String get() = settings.tempCacheSub
    val clearTempCache: String get() = settings.clearTempCache
    val cacheFreedToast: (String) -> String get() = settings.cacheFreedToast
    val cacheAlreadyClean: String get() = settings.cacheAlreadyClean
    val engineAboutSection: String get() = settings.engineAboutSection
    val sendFeedback: String get() = settings.sendFeedback
    val noEmailApp: String get() = settings.noEmailApp

    val profileTitle: String get() = profile.profileTitle
    val defaultCreatorName: String get() = profile.defaultCreatorName
    val verifiedCloudSyncChip: String get() = profile.verifiedCloudSyncChip
    val localOnlyModeChip: String get() = profile.localOnlyModeChip
    val statLocalProjects: String get() = profile.statLocalProjects
    val statCloudBackups: String get() = profile.statCloudBackups
    val statSyncStatus: String get() = profile.statSyncStatus
    val statSyncedOn: String get() = profile.statSyncedOn
    val statOfflineOnly: String get() = profile.statOfflineOnly
    val googleCloudSection: String get() = profile.googleCloudSection
    val googleSignInDesc: String get() = profile.googleSignInDesc
    val signInWithGoogle: String get() = profile.signInWithGoogle
    val connecting: String get() = profile.connecting
    val connectedAs: (String) -> String get() = profile.connectedAs
    val syncNow: String get() = profile.syncNow
    val syncing: String get() = profile.syncing
    val signOut: String get() = profile.signOut
    val cloudBackupsCount: (Int) -> String get() = profile.cloudBackupsCount
    val noCloudBackupsYet: String get() = profile.noCloudBackupsYet
    val restore: String get() = profile.restore
    val restoredToast: (String) -> String get() = profile.restoredToast
    val removeCloudBackupCd: String get() = profile.removeCloudBackupCd
    val creatorIdentitySection: String get() = profile.creatorIdentitySection
    val displayNameLabel: String get() = profile.displayNameLabel
    val bioLabel: String get() = profile.bioLabel
    val saveChanges: String get() = profile.saveChanges
    val profileUpdatedToast: String get() = profile.profileUpdatedToast
    val devicePrivacySection: String get() = profile.devicePrivacySection
    val localStudioIdLabel: String get() = profile.localStudioIdLabel
    val idCopiedToast: String get() = profile.idCopiedToast
    val localProcessingPrivacy: String get() = profile.localProcessingPrivacy
    val cloudPrivacyNote: String get() = profile.cloudPrivacyNote

    val defaultProjectName: String get() = editor.defaultProjectName
    val exportBtn: String get() = editor.exportBtn
    val aiFabIdle: String get() = editor.aiFabIdle
    val aiFabThinking: String get() = editor.aiFabThinking
    val exitFullscreenCd: String get() = editor.exitFullscreenCd
    val playCd: String get() = editor.playCd
    val pauseCd: String get() = editor.pauseCd
    val splitFxCd: String get() = editor.splitFxCd
    val deleteFxCd: String get() = editor.deleteFxCd
    val duplicateFxCd: String get() = editor.duplicateFxCd
    val zoomOutCd: String get() = editor.zoomOutCd
    val zoomInCd: String get() = editor.zoomInCd
    val fullscreenCd: String get() = editor.fullscreenCd
    val dockTools: List<String> get() = editor.dockTools
    val timelineAddAudio: String get() = editor.timelineAddAudio
    val timelineAddEffect: String get() = editor.timelineAddEffect
    val timelineAddText: String get() = editor.timelineAddText
    val timelineVisualizerPrefix: (String) -> String get() = editor.timelineVisualizerPrefix
    val timelineBgLabel: String get() = editor.timelineBgLabel
    val timelineBrandLabel: String get() = editor.timelineBrandLabel
    val movableAiButtonCd: String get() = editor.movableAiButtonCd

    val noAudioLoaded: String get() = inspectorVisual.noAudioLoaded
    val badgeDemo: String get() = inspectorVisual.badgeDemo
    val badgeLocalAudio: String get() = inspectorVisual.badgeLocalAudio
    val badgeNoTrack: String get() = inspectorVisual.badgeNoTrack
    val chooseAudio: String get() = inspectorVisual.chooseAudio
    val audioTrimHint: String get() = inspectorVisual.audioTrimHint
    val startHere: String get() = inspectorVisual.startHere
    val endHere: String get() = inspectorVisual.endHere
    val loopTrack: String get() = inspectorVisual.loopTrack
    val randomize: String get() = inspectorVisual.randomize
    val reset: String get() = inspectorVisual.reset
    val quickPresets: String get() = inspectorVisual.quickPresets
    val visualizerStyle: String get() = inspectorVisual.visualizerStyle
    val colorPalette: String get() = inspectorVisual.colorPalette
    val sensitivity: String get() = inspectorVisual.sensitivity
    val barThickness: String get() = inspectorVisual.barThickness
    val smoothing: String get() = inspectorVisual.smoothing
    val scale: String get() = inspectorVisual.scale
    val verticalPos: String get() = inspectorVisual.verticalPos
    val rotation: String get() = inspectorVisual.rotation
    val barCount: String get() = inspectorVisual.barCount
    val glowBloomGpu: String get() = inspectorVisual.glowBloomGpu
    val glowIntensity: String get() = inspectorVisual.glowIntensity
    val addTimelineEffectCount: (Int) -> String get() = inspectorVisual.addTimelineEffectCount
    val effectCombos: String get() = inspectorVisual.effectCombos
    val comboNames: List<String> get() = inspectorVisual.comboNames
    val gpuParticleSystem: String get() = inspectorVisual.gpuParticleSystem
    val particlesEnabled: String get() = inspectorVisual.particlesEnabled
    val density: String get() = inspectorVisual.density
    val speed: String get() = inspectorVisual.speed
    val beatBurst: String get() = inspectorVisual.beatBurst
    val globalGpuReactivity: String get() = inspectorVisual.globalGpuReactivity
    val beatSensitivity: String get() = inspectorVisual.beatSensitivity
    val bassShake: String get() = inspectorVisual.bassShake
    val shakeStrength: String get() = inspectorVisual.shakeStrength
    val zoomPunch: String get() = inspectorVisual.zoomPunch
    val rgbChromatic: String get() = inspectorVisual.rgbChromatic
    val rgbIntensity: String get() = inspectorVisual.rgbIntensity
    val shockwaves: String get() = inspectorVisual.shockwaves
    val waveStrength: String get() = inspectorVisual.waveStrength
    val beatColorPulse: String get() = inspectorVisual.beatColorPulse
    val beatFlash: String get() = inspectorVisual.beatFlash
    val filmGrain: String get() = inspectorVisual.filmGrain
    val grainIntensity: String get() = inspectorVisual.grainIntensity

    val showTextOnScreen: String get() = inspectorOverlay.showTextOnScreen
    val titleLabel: String get() = inspectorOverlay.titleLabel
    val subtitleArtistLabel: String get() = inspectorOverlay.subtitleArtistLabel
    val positionLabel: String get() = inspectorOverlay.positionLabel
    val textStyleLabel: String get() = inspectorOverlay.textStyleLabel
    val fontLabel: String get() = inspectorOverlay.fontLabel
    val animationLabel: String get() = inspectorOverlay.animationLabel
    val textSizeLabel: String get() = inspectorOverlay.textSizeLabel
    val textReactsToBeat: String get() = inspectorOverlay.textReactsToBeat
    val bgMediaLabel: String get() = inspectorOverlay.bgMediaLabel
    val photoLabel: String get() = inspectorOverlay.photoLabel
    val videoLabel: String get() = inspectorOverlay.videoLabel
    val gifLabel: String get() = inspectorOverlay.gifLabel
    val activeVideoBg: String get() = inspectorOverlay.activeVideoBg
    val activeGifBg: String get() = inspectorOverlay.activeGifBg
    val activePhotoBg: String get() = inspectorOverlay.activePhotoBg
    val loopVideoGif: String get() = inspectorOverlay.loopVideoGif
    val removeBgMedia: String get() = inspectorOverlay.removeBgMedia
    val animatedNebula: String get() = inspectorOverlay.animatedNebula
    val useAlbumArtBg: String get() = inspectorOverlay.useAlbumArtBg
    val bgBeatZoom: String get() = inspectorOverlay.bgBeatZoom
    val bgBlur: String get() = inspectorOverlay.bgBlur
    val bgDim: String get() = inspectorOverlay.bgDim
    val vignette: String get() = inspectorOverlay.vignette
    val centerImageSection: String get() = inspectorOverlay.centerImageSection
    val showCenterCover: String get() = inspectorOverlay.showCenterCover
    val changeCenter: String get() = inspectorOverlay.changeCenter
    val useDefault: String get() = inspectorOverlay.useDefault
    val centerSize: String get() = inspectorOverlay.centerSize
    val enableWatermark: String get() = inspectorOverlay.enableWatermark
    val chooseLogo: String get() = inspectorOverlay.chooseLogo
    val changeLogo: String get() = inspectorOverlay.changeLogo
    val screenPosition: String get() = inspectorOverlay.screenPosition
    val logoSize: String get() = inspectorOverlay.logoSize
    val opacity: String get() = inspectorOverlay.opacity
    val cornerRadius: String get() = inspectorOverlay.cornerRadius
    val videoAspectRatio: String get() = inspectorOverlay.videoAspectRatio
    val defaultExportQuality: String get() = inspectorOverlay.defaultExportQuality

    val audioPickerTitle: String get() = sheets.audioPickerTitle
    val fileLabel: String get() = sheets.fileLabel
    val listDeviceAudioTitle: String get() = sheets.listDeviceAudioTitle
    val listDeviceAudioDesc: String get() = sheets.listDeviceAudioDesc
    val allowLibrary: String get() = sheets.allowLibrary
    val searchTrackPlaceholder: String get() = sheets.searchTrackPlaceholder
    val noAudioFound: String get() = sheets.noAudioFound
    val localAudioFallback: String get() = sheets.localAudioFallback
    val effectsLibraryTitle: (Int) -> String get() = sheets.effectsLibraryTitle
    val fullTrackLabel: String get() = sheets.fullTrackLabel
    val cursorSpanLabel: String get() = sheets.cursorSpanLabel
    val searchEffectPlaceholder: String get() = sheets.searchEffectPlaceholder
    val exportingTitle: String get() = sheets.exportingTitle
    val exportTitle: String get() = sheets.exportTitle
    val renderingStatus: String get() = sheets.renderingStatus
    val elapsedLabel: String get() = sheets.elapsedLabel
    val remainingLabel: String get() = sheets.remainingLabel
    val cancelExport: String get() = sheets.cancelExport
    val videoSavedGallery: String get() = sheets.videoSavedGallery
    val shareVideo: String get() = sheets.shareVideo
    val shareChooserTitle: String get() = sheets.shareChooserTitle
    val done: String get() = sheets.done
    val exportFailed: String get() = sheets.exportFailed
    val tryAgain: String get() = sheets.tryAgain
    val resolution: String get() = sheets.resolution
    val frameRate: String get() = sheets.frameRate
    val fluid60Fps: String get() = sheets.fluid60Fps
    val clipDuration: String get() = sheets.clipDuration
    val fullDuration: (String) -> String get() = sheets.fullDuration
    val estTime: (String) -> String get() = sheets.estTime
    val startMp4Export: String get() = sheets.startMp4Export

    val aiCopilotTitle: String get() = ai.aiCopilotTitle
    val connectAiProviderTitle: String get() = ai.connectAiProviderTitle
    val openCodeMultiProviderSub: String get() = ai.openCodeMultiProviderSub
    val aiProvidersTitle: String get() = ai.aiProvidersTitle
    val aiProviderIntro: String get() = ai.aiProviderIntro
    val providerConfigTitle: (String) -> String get() = ai.providerConfigTitle
    val suggestedModels: String get() = ai.suggestedModels
    val modelIdLabel: String get() = ai.modelIdLabel
    val apiBaseUrlLabel: String get() = ai.apiBaseUrlLabel
    val apiKeyOptionalGemini: String get() = ai.apiKeyOptionalGemini
    val apiKeyRequired: String get() = ai.apiKeyRequired
    val apiKeyOptional: String get() = ai.apiKeyOptional
    val geminiKeyHint: String get() = ai.geminiKeyHint
    val saveAndActivate: (String) -> String get() = ai.saveAndActivate
    val aiPromptPlaceholder: String get() = ai.aiPromptPlaceholder
    val aiWelcomeTitle: String get() = ai.aiWelcomeTitle
    val aiWelcomeDesc: String get() = ai.aiWelcomeDesc
    val aiExamples: List<String> get() = ai.aiExamples
    val aiThinkingDefault: String get() = ai.aiThinkingDefault
    val stopAi: String get() = ai.stopAi
    val statusConnecting: (String) -> String get() = ai.statusConnecting
    val statusExecuting: (String) -> String get() = ai.statusExecuting
    val errorFallbackAi: String get() = ai.errorFallbackAi
    val availableModelsCount: (Int) -> String get() = ai.availableModelsCount
    val fetchingModels: String get() = ai.fetchingModels
    val refreshModelsCd: String get() = ai.refreshModelsCd
    val searchModelsPlaceholder: String get() = ai.searchModelsPlaceholder
    val enterKeyToFetchModels: String get() = ai.enterKeyToFetchModels
    val modelsFetchFailed: (String) -> String get() = ai.modelsFetchFailed
}

fun studioStringsFor(effectiveCode: String): StudioStrings = when (effectiveCode) {
    "pt" -> PortugueseStrings
    "es" -> SpanishStrings
    "fr" -> FrenchStrings
    "de" -> GermanStrings
    "it" -> ItalianStrings
    "nl" -> DutchStrings
    "tr" -> TurkishStrings
    "ja" -> JapaneseStrings
    "ko" -> KoreanStrings
    "zh" -> ChineseStrings
    "ru" -> RussianStrings
    "ar" -> ArabicStrings
    "hi" -> HindiStrings
    "id" -> IndonesianStrings
    else -> EnglishStrings
}

val EnglishStrings: StudioStrings by lazy { buildEnglishStrings() }
val PortugueseStrings: StudioStrings by lazy { buildPortugueseStrings() }
val SpanishStrings: StudioStrings by lazy { buildSpanishStrings() }
val FrenchStrings: StudioStrings by lazy { buildFrenchStrings() }
val GermanStrings: StudioStrings by lazy { buildGermanStrings() }
val ItalianStrings: StudioStrings by lazy { buildItalianStrings() }
val DutchStrings: StudioStrings by lazy { buildDutchStrings() }
val TurkishStrings: StudioStrings by lazy { buildTurkishStrings() }
val JapaneseStrings: StudioStrings by lazy { buildJapaneseStrings() }
val KoreanStrings: StudioStrings by lazy { buildKoreanStrings() }
val ChineseStrings: StudioStrings by lazy { buildChineseStrings() }
val RussianStrings: StudioStrings by lazy { buildRussianStrings() }
val ArabicStrings: StudioStrings by lazy { buildArabicStrings() }
val HindiStrings: StudioStrings by lazy { buildHindiStrings() }
val IndonesianStrings: StudioStrings by lazy { buildIndonesianStrings() }

private fun buildEnglishStrings(): StudioStrings = StudioStrings(
    code = "en",
    common = CommonStrings(
        back = "Back",
        save = "Save",
        cancel = "Cancel",
        close = "Close",
        ok = "OK",
        remove = "Remove",
        active = "Active",
        now = "Now"
    ),
    home = HomeStrings(
        heroKicker = "GPU STUDIO · OPENGL ES 3.0",
        heroTitle = "Start creating",
        newProject = "New project",
        createWithAi = "Create with AI",
        toolCleanTimeline = "Clean timeline",
        toolBeatDemo = "Beat Demo",
        toolAiCopilot = "AI Copilot",
        toolCloudActive = "Cloud active",
        toolCloudSync = "Cloud & Sync",
        toolMyAccount = "My account",
        toolSettings = "Settings",
        yourProjectsCount = { n -> "Your projects ($n)" },
        cloudCountBadge = { n -> "$n in cloud" },
        emptyProjectsTitle = "No projects yet",
        emptyProjectsDesc = "Tap New project or pick an audio track to begin with a clean timeline.",
        createFirst = "Create first",
        renameProject = "Rename project",
        projectNameLabel = "Name",
        duplicate = "Duplicate",
        delete = "Delete",
        rename = "Rename",
        projectOptionsCd = "Project options"
    ),
    settings = SettingsStrings(
        settingsTitle = "Settings",
        appearanceSection = "Appearance & Material You",
        themeModeLabel = "Theme mode",
        themeModes = listOf("System", "Dark", "Light"),
        colorPaletteLabel = "Color palette",
        accentNames = listOf("Material You", "Studio Blue", "Neon Violet", "Coral Sunset", "Emerald"),
        studioLanguageLabel = "App language",
        langAutoLabel = { sys -> "Auto ($sys)" },
        langEnglishLabel = "English",
        langPortugueseLabel = "Português (BR)",
        langSpanishLabel = "Español",
        aiCopilotProvidersSection = "AI Copilot & Providers",
        activeModelPrefix = { m -> "Active model: $m" },
        configureAiProviders = "Configure AI providers",
        gpuPreviewPerfSection = "GPU Preview Performance",
        internalPreviewRes = "Internal preview resolution",
        resLight480 = "480p Fast",
        resHd720 = "720p HD",
        resSharp1080 = "1080p Crisp",
        limitPreview30Fps = "Cap preview at 30 fps",
        limitPreview30FpsSub = "Saves battery without affecting 60 fps MP4 export",
        tactileUiSounds = "Tactile UI sounds",
        tactileUiSoundsSub = "Audio feedback when adjusting effects and timeline",
        storageCacheSection = "Storage & Cache",
        tempCache = "Temporary cache",
        tempCacheSub = "Temporary preview and export render files",
        clearTempCache = "Clear temporary cache",
        cacheFreedToast = { s -> "Freed $s of cache" },
        cacheAlreadyClean = "Cache is already clean",
        engineAboutSection = "Graphics Engine & About",
        sendFeedback = "Send feedback",
        noEmailApp = "No email app available."
    ),
    profile = ProfileStrings(
        profileTitle = "Profile",
        defaultCreatorName = "Zenvu Creator",
        verifiedCloudSyncChip = "Google Cloud Sync Active",
        localOnlyModeChip = "Local Studio · Offline Ready",
        statLocalProjects = "Local",
        statCloudBackups = "Cloud",
        statSyncStatus = "Sync",
        statSyncedOn = "Online",
        statOfflineOnly = "Device",
        googleCloudSection = "Google Account & Cloud (Optional)",
        googleSignInDesc = "Optionally sign in with Google to back up your projects to the cloud and restore settings across devices.",
        signInWithGoogle = "Sign in with Google",
        connecting = "Connecting…",
        connectedAs = { n -> "Signed in as $n. Offline editing always works too." },
        syncNow = "Sync now",
        syncing = "Syncing…",
        signOut = "Sign out",
        cloudBackupsCount = { n -> "Cloud Backups ($n)" },
        noCloudBackupsYet = "No cloud backups yet. Tap Sync now to save your current projects.",
        restore = "Restore",
        restoredToast = { n -> "Project '$n' restored!" },
        removeCloudBackupCd = "Delete cloud backup",
        creatorIdentitySection = "Creator Identity",
        displayNameLabel = "Display name",
        bioLabel = "Bio / Tagline",
        saveChanges = "Save changes",
        profileUpdatedToast = "Profile updated",
        devicePrivacySection = "Device ID & Privacy",
        localStudioIdLabel = "Local studio ID",
        idCopiedToast = "ID copied",
        localProcessingPrivacy = "All audio, images, and MP4 exports are rendered 100% locally on your device.",
        cloudPrivacyNote = "Cloud sync only stores project metadata and effect settings when you connect an account."
    ),
    editor = EditorStrings(
        defaultProjectName = "Zenvu Project",
        exportBtn = "Export",
        aiFabIdle = "AI",
        aiFabThinking = "Editing…",
        exitFullscreenCd = "Exit fullscreen",
        playCd = "Play",
        pauseCd = "Pause",
        splitFxCd = "Split effect",
        deleteFxCd = "Delete effect",
        duplicateFxCd = "Duplicate effect",
        zoomOutCd = "Zoom out timeline",
        zoomInCd = "Zoom in timeline",
        fullscreenCd = "Fullscreen",
        dockTools = listOf("Audio", "Style", "Effects", "Text", "Bg", "Brand", "Format"),
        timelineAddAudio = "+ Add audio",
        timelineAddEffect = "+ Add effect",
        timelineAddText = "+ Add text",
        timelineVisualizerPrefix = { s -> "Visualizer · $s" },
        timelineBgLabel = "Media / Background",
        timelineBrandLabel = "Watermark / Logo",
        movableAiButtonCd = "Zenvu AI Copilot (drag to move)"
    ),
    inspectorVisual = InspectorVisualStrings(
        noAudioLoaded = "No audio loaded",
        badgeDemo = "124 BPM Demo",
        badgeLocalAudio = "Local audio",
        badgeNoTrack = "No track",
        chooseAudio = "Choose audio",
        audioTrimHint = "Pick a song or start the Beat Demo",
        startHere = "Start here",
        endHere = "End here",
        loopTrack = "Loop audio track",
        randomize = "Randomize",
        reset = "Reset",
        quickPresets = "Quick presets",
        visualizerStyle = "Visualizer style",
        colorPalette = "Color palette",
        sensitivity = "Sensitivity",
        barThickness = "Bar thickness",
        smoothing = "Smoothing",
        scale = "Scale",
        verticalPos = "Vertical offset",
        rotation = "Rotation",
        barCount = "Bar count",
        glowBloomGpu = "GPU Glow / Bloom",
        glowIntensity = "Glow intensity",
        addTimelineEffectCount = { n -> "Add timeline effect ($n)" },
        effectCombos = "Effect combos",
        comboNames = listOf("Heavy Drop", "Clean Lo-Fi", "Glitch Club"),
        gpuParticleSystem = "GPU Particle System",
        particlesEnabled = "Particles enabled",
        density = "Density",
        speed = "Speed",
        beatBurst = "Burst on beat",
        globalGpuReactivity = "Global GPU Reactivity",
        beatSensitivity = "Beat sensitivity",
        bassShake = "Bass Shake",
        shakeStrength = "Shake strength",
        zoomPunch = "Zoom punch",
        rgbChromatic = "RGB Chromatic Aberration",
        rgbIntensity = "RGB intensity",
        shockwaves = "Shockwaves",
        waveStrength = "Wave strength",
        beatColorPulse = "Color pulse on beat",
        beatFlash = "Beat flash",
        filmGrain = "Cinematic film grain",
        grainIntensity = "Grain intensity"
    ),
    inspectorOverlay = InspectorOverlayStrings(
        showTextOnScreen = "Show text on screen",
        titleLabel = "Title",
        subtitleArtistLabel = "Subtitle / Artist",
        positionLabel = "Position",
        textStyleLabel = "Text style",
        fontLabel = "Font",
        animationLabel = "Animation",
        textSizeLabel = "Text size",
        textReactsToBeat = "Pulse text with beat",
        bgMediaLabel = "Background media",
        photoLabel = "Photo",
        videoLabel = "Video",
        gifLabel = "GIF",
        activeVideoBg = "Video background active",
        activeGifBg = "Animated GIF background active",
        activePhotoBg = "Photo background active",
        loopVideoGif = "Loop video/GIF",
        removeBgMedia = "Remove background media",
        animatedNebula = "Animated nebula",
        useAlbumArtBg = "Use track cover as background",
        bgBeatZoom = "Background beat zoom",
        bgBlur = "Background blur",
        bgDim = "Dimming",
        vignette = "Vignette",
        centerImageSection = "Center image",
        showCenterCover = "Show center cover / art",
        changeCenter = "Change cover",
        useDefault = "Use default",
        centerSize = "Center size",
        enableWatermark = "Enable watermark",
        chooseLogo = "Choose logo",
        changeLogo = "Change logo",
        screenPosition = "Screen position",
        logoSize = "Logo size",
        opacity = "Opacity",
        cornerRadius = "Corner radius",
        videoAspectRatio = "Video aspect ratio",
        defaultExportQuality = "Default export quality"
    ),
    sheets = SheetsStrings(
        audioPickerTitle = "Choose an audio track",
        fileLabel = "File",
        listDeviceAudioTitle = "Browse device music",
        listDeviceAudioDesc = "Grant audio library access to list your songs here, or tap \"File\" above.",
        allowLibrary = "Allow library",
        searchTrackPlaceholder = "Search song or artist…",
        noAudioFound = "No matching tracks found.",
        localAudioFallback = "Local audio",
        effectsLibraryTitle = { n -> "Effects library ($n)" },
        fullTrackLabel = "Full track",
        cursorSpanLabel = "2.5s at playhead",
        searchEffectPlaceholder = "Search GPU effect…",
        exportingTitle = "Exporting video",
        exportTitle = "Export video",
        renderingStatus = "Rendering…",
        elapsedLabel = "Elapsed",
        remainingLabel = "Remaining",
        cancelExport = "Cancel export",
        videoSavedGallery = "Video saved to Gallery",
        shareVideo = "Share",
        shareChooserTitle = "Share video",
        done = "Done",
        exportFailed = "Export failed",
        tryAgain = "Try again",
        resolution = "Resolution",
        frameRate = "Frame rate",
        fluid60Fps = "60 fps Smooth",
        clipDuration = "Clip duration",
        fullDuration = { d -> "Full ($d)" },
        estTime = { d -> "Est. time: $d" },
        startMp4Export = "Start MP4 export"
    ),
    ai = AiStrings(
        aiCopilotTitle = "Zenvu AI Copilot",
        connectAiProviderTitle = "Connect AI Provider",
        openCodeMultiProviderSub = "OpenCode-style multi-provider",
        aiProvidersTitle = "AI Providers",
        aiProviderIntro = "Choose your AI engine (all editor tools and skills work across Gemini, NVIDIA NIM, OpenRouter, and compatible providers):",
        providerConfigTitle = { name -> "Setup · $name" },
        suggestedModels = "Suggested models",
        modelIdLabel = "Model ID",
        apiBaseUrlLabel = "API Base URL",
        apiKeyOptionalGemini = "Gemini API Key (optional)",
        apiKeyRequired = "API Key (required)",
        apiKeyOptional = "API Key (optional)",
        geminiKeyHint = "Leave blank to use built-in Gemini Cloud (Firebase), or enter a Gemini API Key to use Google's OpenAI-compatible API and auto-fetch all available models.",
        saveAndActivate = { name -> "Save & activate $name" },
        aiPromptPlaceholder = "Ask AI to edit style, timeline, colors, text…",
        aiWelcomeTitle = "What should we edit?",
        aiWelcomeDesc = "AI controls visualizer styles, timeline FX, particles, text overlays, and export format in real time.",
        aiExamples = listOf(
            "Set NCS Neon style, spark particles, and add Shake on the timeline",
            "Set 9:16 1080p 60fps with title and artist text at the bottom",
            "Apply Cyberpunk look with RGB split and Glitch for 3 seconds"
        ),
        aiThinkingDefault = "Editing with AI…",
        stopAi = "Stop",
        statusConnecting = { p -> "Connecting ($p)…" },
        statusExecuting = { s -> "Running: $s" },
        errorFallbackAi = "Could not complete the AI request.",
        availableModelsCount = { n -> "Available models ($n)" },
        fetchingModels = "Fetching models from provider…",
        refreshModelsCd = "Refresh models",
        searchModelsPlaceholder = "Filter models by name or ID…",
        enterKeyToFetchModels = "Enter an API Key to auto-load all models from this provider.",
        modelsFetchFailed = { err -> "Could not load live models ($err). Showing defaults." }
    ),
    panel = StudioPanelStrings(
        noneLabel = "None",
        enterTextPlaceholder = "Enter text",
        searchEffectsPlaceholder = "Search effects",
        searchStylesPlaceholder = "Search styles",
        searchFontsPlaceholder = "Search fonts",
        textTabs = listOf("Templates", "Fonts", "Styles", "Effects", "Animations", "Position"),
        fontCategories = listOf("All", "Clean", "Bold", "Script", "Serif", "Mono"),
        fxCategories = listOf("All", "Motion", "Light", "Distort", "Style"),
        adjustSettingsCd = "Adjust settings",
        adjustSettingsLabel = "Settings",
        contentSettingsTitle = { name -> "$name settings" },
        fxClipSettingsTitle = { name -> "Effect · $name" },
        clipStartLabel = "Start",
        clipEndLabel = "End",
        clipDurationSec = { s -> "Duration: $s" },
        clipTypeLabel = "Effect type",
        applyFullTrack = "Full track",
        textTemplatesLabel = "Templates",
        quickActionsLabel = "Quick actions",
        chatHistoryTitle = "Project chats",
        newChatLabel = "New chat",
        noSavedChatsYet = "No saved conversations for this project yet.",
        chatMsgCount = { n -> if (n == 1) "1 message" else "$n messages" },
        deleteChatCd = "Delete chat",
        defaultChatTitle = "New conversation",
        chatSavedLocally = "Saved automatically to this project",
        chatHistoryCd = "Chat history",
        chatActiveBadge = "Active",
        clipIntensityLabel = "Intensity",
        clipFadeLabel = "Fade in / out",
        clipFadeAuto = "Auto",
        clipDurationPresetsLabel = "Duration presets",
        moveStartToPlayhead = "Move to playhead"
    )
)

private fun buildPortugueseStrings(): StudioStrings = StudioStrings(
    code = "pt",
    common = CommonStrings(
        back = "Voltar",
        save = "Salvar",
        cancel = "Cancelar",
        close = "Fechar",
        ok = "OK",
        remove = "Remover",
        active = "Ativo",
        now = "Agora"
    ),
    home = HomeStrings(
        heroKicker = "ESTÚDIO GPU · OPENGL ES 3.0",
        heroTitle = "Começar a criar",
        newProject = "Novo projeto",
        createWithAi = "Criar com IA",
        toolCleanTimeline = "Timeline limpa",
        toolBeatDemo = "Beat Demo",
        toolAiCopilot = "Copiloto IA",
        toolCloudActive = "Nuvem ativa",
        toolCloudSync = "Nuvem & Sync",
        toolMyAccount = "Minha conta",
        toolSettings = "Ajustes",
        yourProjectsCount = { n -> "Seus projetos ($n)" },
        cloudCountBadge = { n -> "$n na nuvem" },
        emptyProjectsTitle = "Nenhum projeto ainda",
        emptyProjectsDesc = "Toque em Novo projeto ou escolha um áudio para começar com a timeline limpa.",
        createFirst = "Criar o primeiro",
        renameProject = "Renomear projeto",
        projectNameLabel = "Nome",
        duplicate = "Duplicar",
        delete = "Excluir",
        rename = "Renomear",
        projectOptionsCd = "Opções do projeto",
        deleteProjectTitle = "Excluir projeto?",
        deleteProjectMessage = { n -> "Remover \"$n\" e o histórico de chat IA deste aparelho?" },
        copySuffix = "cópia"
    ),
    settings = SettingsStrings(
        settingsTitle = "Configurações",
        appearanceSection = "Aparência & Interface",
        themeModeLabel = "Modo de tema",
        themeModes = listOf("Sistema", "Escuro", "Claro"),
        colorPaletteLabel = "Paleta de cores",
        accentNames = listOf("Material You", "Azul Studio", "Violeta Neon", "Sunset Coral", "Esmeralda"),
        studioLanguageLabel = "Idioma do estúdio",
        langAutoLabel = { sys -> "Auto ($sys)" },
        langEnglishLabel = "English",
        langPortugueseLabel = "Português (BR)",
        langSpanishLabel = "Español",
        aiCopilotProvidersSection = "Copiloto de IA & Chats",
        activeModelPrefix = { m -> "Modelo ativo: $m" },
        configureAiProviders = "Configurar provedores de IA",
        gpuPreviewPerfSection = "Preview & Motor GPU",
        internalPreviewRes = "Resolução interna do preview",
        resLight480 = "480p Leve",
        resHd720 = "720p HD",
        resSharp1080 = "1080p Nitidez",
        limitPreview30Fps = "Limitar preview a 30 fps",
        limitPreview30FpsSub = "Economiza bateria sem afetar a exportação em 60 fps",
        tactileUiSounds = "Sons táteis da interface",
        tactileUiSoundsSub = "Retorno sonoro ao ajustar efeitos e timeline",
        storageCacheSection = "Armazenamento & Manutenção",
        tempCache = "Cache temporário",
        tempCacheSub = "Arquivos temporários de preview e exportação",
        clearTempCache = "Limpar cache temporário",
        cacheFreedToast = { s -> "Liberado $s de cache" },
        cacheAlreadyClean = "Cache já está limpo",
        engineAboutSection = "Sobre & Motor Gráfico",
        sendFeedback = "Enviar feedback",
        noEmailApp = "Nenhum app de e-mail disponível.",
        searchPlaceholder = "Buscar configurações…",
        noSearchResults = "Nenhuma opção encontrada para essa busca.",
        showFloatingAiBtn = "Botão flutuante de IA",
        showFloatingAiBtnSub = "Exibir o atalho móvel de IA sobre o app",
        resetAiBtnPos = "Centralizar posição do botão IA",
        resetAiBtnPosDone = "Botão de IA voltou à posição padrão",
        newProjectDefaultsSection = "Padrões de Novo Projeto",
        defaultRatioLabel = "Proporção padrão",
        defaultStyleLabel = "Estilo visualizador padrão",
        defaultPaletteLabel = "Paleta de cores padrão",
        defaultGlowLabel = "Brilho ativado por padrão",
        defaultGlowSub = "Aplicar glow luminoso ao criar projetos em branco",
        defaultParticlesLabel = "Partículas ativadas por padrão",
        defaultParticlesSub = "Iniciar novos projetos com partículas reativas à batida",
        defaultTimelineZoomLabel = "Zoom inicial da timeline",
        keepScreenOnLabel = "Manter tela ligada no editor",
        keepScreenOnSub = "Evita que a tela apague durante edição ou exportação",
        autoPlayOpenLabel = "Reproduzir ao abrir projeto",
        autoPlayOpenSub = "Iniciar o áudio automaticamente ao abrir um projeto salvo",
        exportDefaultsSection = "Exportação Padrão",
        defaultExportQualityLabel = "Resolução padrão de exportação",
        defaultExportFpsLabel = "Taxa de quadros padrão",
        experienceSafetySection = "Experiência & Segurança",
        hapticFeedbackLabel = "Vibração háptica",
        hapticFeedbackSub = "Retorno tátil sutil ao interagir com a timeline e controles",
        confirmDeleteLabel = "Confirmar antes de excluir",
        confirmDeleteSub = "Pedir confirmação antes de apagar um projeto",
        autoCloudSyncLabel = "Backup automático na nuvem",
        autoCloudSyncSub = "Salvar automaticamente na nuvem ao sair do editor (se conectado)",
        aiChatsStorageLabel = "Chats de IA salvos",
        aiChatsStorageSub = { n -> "$n conversas salvas entre seus projetos" },
        clearAiChats = "Limpar todos os chats de IA",
        clearAiChatsTitle = "Limpar todo o histórico de IA?",
        clearAiChatsMsg = "Isso apaga todas as conversas salvas com a IA em todos os projetos deste aparelho.",
        aiChatsClearedToast = { sz -> "Liberado $sz em histórico de IA" },
        projectsStorageLabel = "Projetos e mídias locais",
        projectsStorageSub = { n -> "$n projetos salvos no aparelho" },
        copyDiagnostics = "Copiar diagnóstico da GPU",
        diagnosticsCopied = "Informações da GPU e app copiadas",
        resetAllSettings = "Restaurar preferências padrão",
        resetAllSettingsTitle = "Restaurar todas as preferências?",
        resetAllSettingsMsg = "Restaura tema, preview, exportação e padrões do editor. Seus projetos e perfil não serão apagados.",
        settingsResetToast = "Preferências restauradas ao padrão",
        versionBuildLabel = { v, c -> "Versão $v (build $c)" },
        chooseLanguageTitle = "Escolher idioma",
        searchLanguagesPlaceholder = "Buscar idioma…",
        changeLanguageAction = "Alterar"
    ),
    profile = ProfileStrings(
        profileTitle = "Perfil",
        defaultCreatorName = "Criador Zenvu",
        verifiedCloudSyncChip = "Google Cloud Sync Ativo",
        localOnlyModeChip = "Estúdio Local · Offline",
        statLocalProjects = "Locais",
        statCloudBackups = "Nuvem",
        statSyncStatus = "Status",
        statSyncedOn = "Online",
        statOfflineOnly = "Local",
        googleCloudSection = "Conta Google & Nuvem (Opcional)",
        googleSignInDesc = "Entre opcionalmente com sua conta Google para fazer backup dos projetos na nuvem e restaurar suas configurações em outros aparelhos.",
        signInWithGoogle = "Entrar com Google",
        connecting = "Conectando…",
        connectedAs = { n -> "Conectado como $n. O editor continua funcionando 100% offline." },
        syncNow = "Sincronizar",
        syncing = "Enviando…",
        signOut = "Sair",
        cloudBackupsCount = { n -> "Backups na Nuvem ($n)" },
        noCloudBackupsYet = "Nenhum backup enviado ainda. Toque em Sincronizar para salvar seus projetos atuais.",
        restore = "Restaurar",
        restoredToast = { n -> "Projeto '$n' restaurado!" },
        removeCloudBackupCd = "Remover backup da nuvem",
        creatorIdentitySection = "Identidade do Criador",
        displayNameLabel = "Nome de exibição",
        bioLabel = "Bio / Assinatura",
        saveChanges = "Salvar alterações",
        profileUpdatedToast = "Perfil atualizado",
        devicePrivacySection = "ID do Aparelho & Privacidade",
        localStudioIdLabel = "ID local do estúdio",
        idCopiedToast = "ID copiado",
        localProcessingPrivacy = "Todos os áudios, imagens e vídeos MP4 são processados 100% no aparelho.",
        cloudPrivacyNote = "A sincronização na nuvem salva apenas metadados e configurações de efeito se você conectar sua conta.",
        tabAccount = "Conta",
        tabCloud = "Nuvem",
        tabData = "Dados & Privacidade",
        statTotalTime = "Duração",
        statAiChats = "Chats IA",
        insightsSection = "Resumo do Estúdio",
        favoriteStyleLabel = "Estilo favorito",
        favoriteRatioLabel = "Proporção mais usada",
        noProjectsInsight = "Crie um projeto para desbloquear suas estatísticas.",
        autoSyncToggleTitle = "Backup automático",
        autoSyncToggleSub = "Sincronizar cada projeto automaticamente ao fechar o editor",
        manageStorageInSettings = "Abrir Configurações & Cache",
        aiChatsStoredLine = { n, sz -> "$n sessões de chat IA ($sz) salvas localmente neste aparelho." },
        memberLocalBadge = "Estúdio Criador"
    ),
    editor = EditorStrings(
        defaultProjectName = "Projeto Zenvu",
        exportBtn = "Exportar",
        aiFabIdle = "IA",
        aiFabThinking = "Editando…",
        exitFullscreenCd = "Sair da tela cheia",
        playCd = "Reproduzir",
        pauseCd = "Pausar",
        splitFxCd = "Dividir efeito",
        deleteFxCd = "Excluir efeito",
        duplicateFxCd = "Duplicar efeito",
        zoomOutCd = "Diminuir zoom da timeline",
        zoomInCd = "Aumentar zoom da timeline",
        fullscreenCd = "Tela cheia",
        dockTools = listOf("Áudio", "Estilo", "Efeitos", "Texto", "Fundo", "Marca", "Formato"),
        timelineAddAudio = "+ Adicionar áudio",
        timelineAddEffect = "+ Adicionar efeito",
        timelineAddText = "+ Adicionar texto",
        timelineVisualizerPrefix = { s -> "Visualizer · $s" },
        timelineBgLabel = "Mídia / Fundo",
        timelineBrandLabel = "Marca d'água / Logo",
        movableAiButtonCd = "Copiloto Zenvu IA (arraste para mover)",
        undoCd = "Desfazer",
        redoCd = "Refazer",
        splitLabel = "Dividir"
    ),
    inspectorVisual = InspectorVisualStrings(
        noAudioLoaded = "Sem áudio carregado",
        badgeDemo = "Demo 124 BPM",
        badgeLocalAudio = "Áudio local",
        badgeNoTrack = "Sem faixa",
        chooseAudio = "Escolher áudio",
        audioTrimHint = "Selecione uma música ou inicie o Beat Demo",
        startHere = "Início aqui",
        endHere = "Fim aqui",
        loopTrack = "Repetir faixa em loop",
        randomize = "Aleatorizar",
        reset = "Resetar",
        quickPresets = "Presets rápidos",
        visualizerStyle = "Estilo do visualizer",
        colorPalette = "Paleta de cores",
        sensitivity = "Sensibilidade",
        barThickness = "Espessura das barras",
        smoothing = "Suavização",
        scale = "Escala",
        verticalPos = "Posição vertical",
        rotation = "Rotação",
        barCount = "Quantidade de barras",
        glowBloomGpu = "Brilho / Bloom GPU",
        glowIntensity = "Intensidade do brilho",
        addTimelineEffectCount = { n -> "Adicionar efeito na timeline ($n)" },
        effectCombos = "Combos de efeitos",
        comboNames = listOf("Drop Intenso", "Clean Lo-Fi", "Glitch Club"),
        gpuParticleSystem = "Sistema de partículas GPU",
        particlesEnabled = "Partículas ativas",
        density = "Densidade",
        speed = "Velocidade",
        beatBurst = "Explosão na batida",
        globalGpuReactivity = "Reatividade GPU global",
        beatSensitivity = "Sensibilidade da batida",
        bassShake = "Tremor no grave (Bass Shake)",
        shakeStrength = "Força do tremor",
        zoomPunch = "Punch de zoom",
        rgbChromatic = "Aberração cromática RGB",
        rgbIntensity = "Intensidade RGB",
        shockwaves = "Ondas de choque (Shockwave)",
        waveStrength = "Força da onda",
        beatColorPulse = "Pulso de cor na batida",
        beatFlash = "Flash na batida",
        filmGrain = "Granulado cinematográfico",
        grainIntensity = "Intensidade do granulado"
    ),
    inspectorOverlay = InspectorOverlayStrings(
        showTextOnScreen = "Exibir texto na tela",
        titleLabel = "Título",
        subtitleArtistLabel = "Subtítulo / Artista",
        positionLabel = "Posição",
        textStyleLabel = "Estilo de texto",
        fontLabel = "Fonte",
        animationLabel = "Animação",
        textSizeLabel = "Tamanho do texto",
        textReactsToBeat = "Texto reage à batida",
        bgMediaLabel = "Mídia de fundo",
        photoLabel = "Foto",
        videoLabel = "Vídeo",
        gifLabel = "GIF",
        activeVideoBg = "Vídeo ativo no fundo",
        activeGifBg = "GIF animado ativo no fundo",
        activePhotoBg = "Foto ativa no fundo",
        loopVideoGif = "Repetir vídeo/GIF em loop",
        removeBgMedia = "Remover mídia de fundo",
        animatedNebula = "Nebulosa animada",
        useAlbumArtBg = "Usar capa da música no fundo",
        bgBeatZoom = "Zoom do fundo na batida",
        bgBlur = "Desfoque do fundo",
        bgDim = "Escurecimento",
        vignette = "Vinheta",
        centerImageSection = "Imagem central",
        showCenterCover = "Mostrar capa / imagem central",
        changeCenter = "Trocar centro",
        useDefault = "Usar padrão",
        centerSize = "Tamanho central",
        enableWatermark = "Ativar marca d'água",
        chooseLogo = "Escolher logo",
        changeLogo = "Trocar logo",
        screenPosition = "Posição na tela",
        logoSize = "Tamanho da logo",
        opacity = "Opacidade",
        cornerRadius = "Arredondamento",
        videoAspectRatio = "Proporção do vídeo",
        defaultExportQuality = "Qualidade de exportação padrão"
    ),
    sheets = SheetsStrings(
        audioPickerTitle = "Escolha um áudio",
        fileLabel = "Arquivo",
        listDeviceAudioTitle = "Listar músicas do aparelho",
        listDeviceAudioDesc = "Permita acesso à biblioteca de áudio para buscar suas músicas aqui, ou use \"Arquivo\" acima.",
        allowLibrary = "Permitir biblioteca",
        searchTrackPlaceholder = "Buscar música ou artista…",
        noAudioFound = "Nenhuma faixa encontrada na biblioteca.",
        localAudioFallback = "Áudio local",
        effectsLibraryTitle = { n -> "Biblioteca de efeitos ($n)" },
        fullTrackLabel = "Faixa inteira",
        cursorSpanLabel = "2,5 s no cursor",
        searchEffectPlaceholder = "Buscar efeito GPU…",
        exportingTitle = "Exportando vídeo",
        exportTitle = "Exportar vídeo",
        renderingStatus = "Renderizando…",
        elapsedLabel = "Decorrido",
        remainingLabel = "Restante",
        cancelExport = "Cancelar exportação",
        videoSavedGallery = "Vídeo salvo na Galeria",
        shareVideo = "Compartilhar",
        shareChooserTitle = "Compartilhar vídeo",
        done = "Concluir",
        exportFailed = "Não foi possível exportar",
        tryAgain = "Tentar novamente",
        resolution = "Resolução",
        frameRate = "Taxa de quadros",
        fluid60Fps = "60 fps Fluido",
        clipDuration = "Duração do corte",
        fullDuration = { d -> "Completa ($d)" },
        estTime = { d -> "Tempo est.: $d" },
        startMp4Export = "Iniciar exportação MP4"
    ),
    ai = AiStrings(
        aiCopilotTitle = "Copiloto Zenvu IA",
        connectAiProviderTitle = "Conectar Provedor de IA",
        openCodeMultiProviderSub = "Multi-provedor estilo OpenCode",
        aiProvidersTitle = "Provedores de IA",
        aiProviderIntro = "Escolha o motor de IA (todas as ferramentas e skills do editor funcionam com Gemini, NVIDIA NIM, OpenRouter e provedores compatíveis):",
        providerConfigTitle = { name -> "Configuração · $name" },
        suggestedModels = "Modelos sugeridos",
        modelIdLabel = "ID do Modelo",
        apiBaseUrlLabel = "Base URL da API",
        apiKeyOptionalGemini = "API Key do Gemini (opcional)",
        apiKeyRequired = "API Key (obrigatória)",
        apiKeyOptional = "API Key (opcional)",
        geminiKeyHint = "Deixe em branco para usar o Gemini Nuvem integrado (Firebase), ou cole sua API Key do Gemini para usar a API compatível com OpenAI e puxar os modelos automaticamente.",
        saveAndActivate = { name -> "Salvar e ativar $name" },
        aiPromptPlaceholder = "Peça para editar estilo, timeline, cores, texto…",
        aiWelcomeTitle = "O que vamos editar agora?",
        aiWelcomeDesc = "A IA controla estilos, timeline, partículas, texto e formato em tempo real.",
        aiExamples = listOf(
            "Coloque o estilo NCS Neon, partículas de faísca e Shake na timeline",
            "Configure o vídeo em 9:16 1080p 60fps com título e artista embaixo",
            "Aplique visual Cyberpunk com aberração cromática e Glitch nos primeiros 3s"
        ),
        aiThinkingDefault = "Editando com IA…",
        stopAi = "Parar",
        statusConnecting = { p -> "Conectando ($p)…" },
        statusExecuting = { s -> "Executando: $s" },
        errorFallbackAi = "Não foi possível completar a solicitação da IA.",
        availableModelsCount = { n -> "Modelos disponíveis ($n)" },
        fetchingModels = "Buscando modelos do provedor…",
        refreshModelsCd = "Atualizar modelos",
        searchModelsPlaceholder = "Filtrar modelos por nome ou ID…",
        enterKeyToFetchModels = "Informe a API Key para puxar automaticamente todos os modelos deste provedor.",
        modelsFetchFailed = { err -> "Não foi possível buscar a lista ($err). Exibindo padrões." },
        sendCd = "Enviar"
    ),
    panel = StudioPanelStrings(
        noneLabel = "Nenhum",
        enterTextPlaceholder = "Digite o texto",
        searchEffectsPlaceholder = "Buscar efeitos",
        searchStylesPlaceholder = "Buscar estilos",
        searchFontsPlaceholder = "Buscar fontes",
        textTabs = listOf("Modelos", "Fontes", "Estilos", "Efeitos", "Animações", "Posição"),
        fontCategories = listOf("Todas", "Limpa", "Bold", "Script", "Serifa", "Mono"),
        fxCategories = listOf("Todos", "Movimento", "Luz", "Distorção", "Estilo"),
        adjustSettingsCd = "Ajustar configurações",
        adjustSettingsLabel = "Ajustes",
        contentSettingsTitle = { name -> "Configurações · $name" },
        fxClipSettingsTitle = { name -> "Efeito · $name" },
        clipStartLabel = "Início",
        clipEndLabel = "Fim",
        clipDurationSec = { s -> "Duração: $s" },
        clipTypeLabel = "Tipo de efeito",
        applyFullTrack = "Faixa inteira",
        textTemplatesLabel = "Modelos",
        quickActionsLabel = "Ações rápidas",
        chatHistoryTitle = "Conversas do projeto",
        newChatLabel = "Nova conversa",
        noSavedChatsYet = "Nenhuma conversa salva neste projeto ainda.",
        chatMsgCount = { n -> if (n == 1) "1 mensagem" else "$n mensagens" },
        deleteChatCd = "Excluir conversa",
        defaultChatTitle = "Nova conversa",
        chatSavedLocally = "Salvo automaticamente neste projeto",
        chatHistoryCd = "Histórico de chats",
        chatActiveBadge = "Ativa",
        clipIntensityLabel = "Intensidade",
        clipFadeLabel = "Fade entrada / saída",
        clipFadeAuto = "Auto",
        clipDurationPresetsLabel = "Durações rápidas",
        moveStartToPlayhead = "Mover para o cursor"
    )
)

private fun buildSpanishStrings(): StudioStrings {
    val en = buildEnglishStrings()
    return en.copy(
        code = "es",
        common = en.common.copy(
            back = "Volver",
            save = "Guardar",
            cancel = "Cancelar",
            close = "Cerrar",
            remove = "Quitar",
            active = "Activo",
            now = "Ahora"
        ),
        home = en.home.copy(
            heroKicker = "ESTUDIO GPU · OPENGL ES 3.0",
            heroTitle = "Empezar a crear",
            newProject = "Nuevo proyecto",
            createWithAi = "Crear con IA",
            toolCleanTimeline = "Timeline limpia",
            toolAiCopilot = "Copiloto IA",
            toolCloudActive = "Nube activa",
            toolCloudSync = "Nube y Sync",
            toolMyAccount = "Mi cuenta",
            toolSettings = "Ajustes",
            yourProjectsCount = { n -> "Tus proyectos ($n)" },
            cloudCountBadge = { n -> "$n en la nube" },
            emptyProjectsTitle = "Sin proyectos aún",
            emptyProjectsDesc = "Toca Nuevo proyecto o elige un audio para empezar con la línea de tiempo limpia.",
            createFirst = "Crear el primero",
            renameProject = "Renombrar proyecto",
            projectNameLabel = "Nombre",
            duplicate = "Duplicar",
            delete = "Eliminar",
            rename = "Renombrar",
            projectOptionsCd = "Opciones del proyecto",
            deleteProjectTitle = "¿Eliminar proyecto?",
            deleteProjectMessage = { n -> "¿Quitar \"$n\" y su historial de chat IA de este dispositivo?" },
            copySuffix = "copia"
        ),
        settings = en.settings.copy(
            settingsTitle = "Ajustes",
            appearanceSection = "Apariencia & Interfaz",
            themeModeLabel = "Modo de tema",
            themeModes = listOf("Sistema", "Oscuro", "Claro"),
            colorPaletteLabel = "Paleta de colores",
            accentNames = listOf("Material You", "Azul Studio", "Violeta Neón", "Coral Sunset", "Esmeralda"),
            studioLanguageLabel = "Idioma del estudio",
            aiCopilotProvidersSection = "Copiloto IA & Chats",
            activeModelPrefix = { m -> "Modelo activo: $m" },
            configureAiProviders = "Configurar proveedores de IA",
            gpuPreviewPerfSection = "Preview y Motor GPU",
            internalPreviewRes = "Resolución interna del preview",
            limitPreview30Fps = "Limitar preview a 30 fps",
            limitPreview30FpsSub = "Ahorra batería sin afectar la exportación a 60 fps",
            tactileUiSounds = "Sonidos táctiles",
            tactileUiSoundsSub = "Audio al ajustar efectos y línea de tiempo",
            storageCacheSection = "Almacenamiento y Mantenimiento",
            tempCache = "Caché temporal",
            tempCacheSub = "Archivos temporales de vista previa y exportación",
            clearTempCache = "Limpiar caché temporal",
            cacheAlreadyClean = "La caché ya está limpia",
            engineAboutSection = "Acerca de y Motor Gráfico",
            sendFeedback = "Enviar comentarios",
            searchPlaceholder = "Buscar ajustes…",
            noSearchResults = "No se encontraron ajustes.",
            showFloatingAiBtn = "Botón flotante de IA",
            showFloatingAiBtnSub = "Mostrar el acceso rápido móvil de IA sobre la app",
            resetAiBtnPos = "Restablecer posición del botón IA",
            resetAiBtnPosDone = "Botón IA devuelto a su posición inicial",
            newProjectDefaultsSection = "Valores predeterminados de proyecto",
            defaultRatioLabel = "Proporción predeterminada",
            defaultStyleLabel = "Estilo visualizador predeterminado",
            defaultPaletteLabel = "Paleta de colores predeterminada",
            defaultGlowLabel = "Brillo activo por defecto",
            defaultGlowSub = "Aplicar brillo luminoso a nuevos proyectos",
            defaultParticlesLabel = "Partículas activas por defecto",
            defaultParticlesSub = "Iniciar proyectos nuevos con partículas reactivas",
            defaultTimelineZoomLabel = "Zoom inicial de la línea de tiempo",
            keepScreenOnLabel = "Mantener pantalla encendida",
            keepScreenOnSub = "Evita que la pantalla se apague al editar o exportar",
            autoPlayOpenLabel = "Reproducir al abrir proyecto",
            autoPlayOpenSub = "Iniciar el audio automáticamente al abrir un proyecto",
            exportDefaultsSection = "Exportación predeterminada",
            defaultExportQualityLabel = "Resolución de exportación",
            defaultExportFpsLabel = "Cuadros por segundo",
            experienceSafetySection = "Experiencia y Seguridad",
            hapticFeedbackLabel = "Vibración háptica",
            hapticFeedbackSub = "Feedback táctil sutil en la línea de tiempo y controles",
            confirmDeleteLabel = "Confirmar antes de eliminar",
            confirmDeleteSub = "Pedir confirmación antes de borrar un proyecto",
            autoCloudSyncLabel = "Respaldo automático en la nube",
            autoCloudSyncSub = "Sincronizar al salir del editor si estás conectado",
            aiChatsStorageLabel = "Chats de IA guardados",
            aiChatsStorageSub = { n -> "$n conversaciones guardadas en proyectos" },
            clearAiChats = "Limpiar todos los chats de IA",
            clearAiChatsTitle = "¿Limpiar historial de IA?",
            clearAiChatsMsg = "Elimina todas las conversaciones guardadas con IA en todos los proyectos.",
            aiChatsClearedToast = { sz -> "Liberado $sz de historial IA" },
            projectsStorageLabel = "Proyectos y medios locales",
            projectsStorageSub = { n -> "$n proyectos guardados en el dispositivo" },
            copyDiagnostics = "Copiar diagnóstico GPU",
            diagnosticsCopied = "Diagnóstico copiado",
            resetAllSettings = "Restablecer preferencias",
            resetAllSettingsTitle = "¿Restablecer preferencias?",
            resetAllSettingsMsg = "Restaura tema, vista previa, exportación y valores iniciales.",
            settingsResetToast = "Preferencias restablecidas",
            versionBuildLabel = { v, c -> "Versión $v (build $c)" },
            chooseLanguageTitle = "Elegir idioma",
            searchLanguagesPlaceholder = "Buscar idioma…",
            changeLanguageAction = "Cambiar"
        ),
        profile = en.profile.copy(
            profileTitle = "Perfil",
            defaultCreatorName = "Creador Zenvu",
            verifiedCloudSyncChip = "Google Cloud Sync Activo",
            localOnlyModeChip = "Estudio Local · Sin conexión",
            statLocalProjects = "Locales",
            statCloudBackups = "Nube",
            statSyncStatus = "Estado",
            statSyncedOn = "En línea",
            statOfflineOnly = "Local",
            googleCloudSection = "Cuenta Google y Nube (Opcional)",
            googleSignInDesc = "Inicia sesión con Google opcionalmente para respaldar tus proyectos y ajustes en la nube.",
            signInWithGoogle = "Iniciar sesión con Google",
            connecting = "Conectando…",
            connectedAs = { n -> "Conectado como $n. El editor sigue funcionando sin conexión." },
            syncNow = "Sincronizar",
            syncing = "Sincronizando…",
            signOut = "Salir",
            cloudBackupsCount = { n -> "Copias en la Nube ($n)" },
            noCloudBackupsYet = "Aún no hay copias en la nube. Toca Sincronizar para guardar tus proyectos.",
            restore = "Restaurar",
            creatorIdentitySection = "Identidad del Creador",
            displayNameLabel = "Nombre público",
            bioLabel = "Biografía",
            saveChanges = "Guardar cambios",
            profileUpdatedToast = "Perfil actualizado",
            tabAccount = "Cuenta",
            tabCloud = "Nube",
            tabData = "Datos y Privacidad",
            statTotalTime = "Duración",
            statAiChats = "Chats IA",
            insightsSection = "Resumen del Estudio",
            favoriteStyleLabel = "Estilo favorito",
            favoriteRatioLabel = "Proporción más usada",
            noProjectsInsight = "Crea un proyecto para ver tus estadísticas.",
            autoSyncToggleTitle = "Respaldo automático",
            autoSyncToggleSub = "Sincronizar cada proyecto al cerrar el editor",
            manageStorageInSettings = "Abrir Ajustes y Caché",
            aiChatsStoredLine = { n, sz -> "$n sesiones de chat IA ($sz) guardadas localmente." },
            memberLocalBadge = "Estudio Creador",
            devicePrivacySection = "ID del Dispositivo y Privacidad",
            localStudioIdLabel = "ID local del estudio",
            idCopiedToast = "ID copiado",
            localProcessingPrivacy = "Todos los audios, imágenes y videos MP4 se procesan 100% en tu dispositivo.",
            cloudPrivacyNote = "La sincronización solo guarda metadatos y ajustes de efectos si conectas una cuenta."
        ),
        editor = en.editor.copy(
            defaultProjectName = "Proyecto Zenvu",
            exportBtn = "Exportar",
            aiFabIdle = "IA",
            aiFabThinking = "Editando…",
            dockTools = listOf("Audio", "Estilo", "Efectos", "Texto", "Fondo", "Marca", "Formato"),
            timelineAddAudio = "+ Añadir audio",
            timelineAddEffect = "+ Añadir efecto",
            timelineAddText = "+ Añadir texto",
            timelineBgLabel = "Fondo / Media",
            timelineBrandLabel = "Marca de agua / Logo",
            movableAiButtonCd = "Copiloto Zenvu IA (arrastra para mover)",
            undoCd = "Deshacer",
            redoCd = "Rehacer",
            splitLabel = "Dividir"
        ),
        sheets = en.sheets.copy(
            audioPickerTitle = "Elegir un audio",
            effectsLibraryTitle = { n -> "Biblioteca de efectos ($n)" },
            exportingTitle = "Exportando video",
            exportTitle = "Exportar video"
        ),
        ai = en.ai.copy(
            aiCopilotTitle = "Copiloto Zenvu IA",
            connectAiProviderTitle = "Conectar Proveedor de IA",
            aiProvidersTitle = "Proveedores de IA",
            aiProviderIntro = "Elige el motor de IA (todas las herramientas funcionan con Gemini, NVIDIA NIM, OpenRouter y proveedores compatibles):",
            providerConfigTitle = { name -> "Configuración · $name" },
            suggestedModels = "Modelos sugeridos",
            modelIdLabel = "ID del Modelo",
            apiBaseUrlLabel = "URL Base de la API",
            apiKeyOptionalGemini = "API Key de Gemini (opcional)",
            apiKeyRequired = "API Key (obligatoria)",
            apiKeyOptional = "API Key (opcional)",
            geminiKeyHint = "Déjalo vacío para usar Gemini Cloud integrado (Firebase), o pega tu API Key de Gemini para usar el formato OpenAI y cargar los modelos automáticamente.",
            saveAndActivate = { name -> "Guardar y activar $name" },
            aiPromptPlaceholder = "Pide editar estilo, timeline, colores, texto…",
            aiWelcomeTitle = "¿Qué editamos ahora?",
            aiWelcomeDesc = "La IA controla estilos, timeline, partículas, texto y formato en tiempo real.",
            aiThinkingDefault = "Editando con IA…",
            stopAi = "Parar",
            errorFallbackAi = "No se pudo completar la solicitud de la IA.",
            availableModelsCount = { n -> "Modelos disponibles ($n)" },
            fetchingModels = "Buscando modelos del proveedor…",
            refreshModelsCd = "Actualizar modelos",
            searchModelsPlaceholder = "Filtrar modelos por nombre o ID…",
            enterKeyToFetchModels = "Ingresa la API Key para cargar automáticamente los modelos disponibles.",
            modelsFetchFailed = { err -> "No se pudo cargar la lista ($err). Mostrando predeterminados." },
            sendCd = "Enviar"
        ),
        panel = StudioPanelStrings(
            noneLabel = "Ninguno",
            enterTextPlaceholder = "Escribir texto",
            searchEffectsPlaceholder = "Buscar efectos",
            searchStylesPlaceholder = "Buscar estilos",
            searchFontsPlaceholder = "Buscar fuentes",
            textTabs = listOf("Plantillas", "Fuentes", "Estilos", "Efectos", "Animaciones", "Posición"),
            fontCategories = listOf("Todas", "Limpia", "Bold", "Script", "Serif", "Mono"),
            fxCategories = listOf("Todos", "Movimiento", "Luz", "Distorsión", "Estilo"),
            adjustSettingsCd = "Ajustar configuración",
            adjustSettingsLabel = "Ajustes",
            contentSettingsTitle = { name -> "Ajustes · $name" },
            fxClipSettingsTitle = { name -> "Efecto · $name" },
            clipStartLabel = "Inicio",
            clipEndLabel = "Fin",
            clipDurationSec = { s -> "Duración: $s" },
            clipTypeLabel = "Tipo de efecto",
            applyFullTrack = "Pista completa",
            textTemplatesLabel = "Plantillas",
            quickActionsLabel = "Acciones rápidas",
            chatHistoryTitle = "Chats del proyecto",
            newChatLabel = "Nuevo chat",
            noSavedChatsYet = "Aún no hay conversaciones guardadas en este proyecto.",
            chatMsgCount = { n -> if (n == 1) "1 mensaje" else "$n mensajes" },
            deleteChatCd = "Eliminar chat",
            defaultChatTitle = "Nueva conversación",
            chatSavedLocally = "Guardado automáticamente en este proyecto",
            chatHistoryCd = "Historial de chats",
            chatActiveBadge = "Activa",
            clipIntensityLabel = "Intensidad",
            clipFadeLabel = "Fade entrada / salida",
            clipFadeAuto = "Auto",
            clipDurationPresetsLabel = "Duraciones rápidas",
            moveStartToPlayhead = "Mover al cursor"
        )
    )
}

val LocalStudioStrings = staticCompositionLocalOf { EnglishStrings }

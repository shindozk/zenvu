package com.zenvu.app.shindozk.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.zenvu.app.shindozk.cloud.configureAppCheck
import com.zenvu.app.shindozk.ui.screens.EditorScreen
import com.zenvu.app.shindozk.ui.screens.HomeScreen
import com.zenvu.app.shindozk.ui.screens.ProfileScreen
import com.zenvu.app.shindozk.ui.screens.SettingsScreen
import com.zenvu.app.shindozk.ui.theme.ZenvuTheme
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class EditorRoute(val projectId: String, val openAi: Boolean = false)

@Serializable
object SettingsRoute

@Serializable
object ProfileRoute

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_EXPORT = "openExport"
        const val EXTRA_PROJECT_ID = "projectId"
    }

    private val viewModel: ZenvuViewModel by viewModels()
    private var deepLinkExport by mutableStateOf(false)
    private var deepLinkProjectId by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        consumeIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val exportSnap by viewModel.exportSnapshot.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            LaunchedEffect(Unit) {
                viewModel.attemptAutoSignIn(this@MainActivity)
            }

            ZenvuTheme(
                accentIndex = state.settings.accentIndex,
                themeMode = state.settings.themeMode,
                languageCode = state.settings.language
            ) {
                LaunchedEffect(deepLinkExport, deepLinkProjectId) {
                    if (deepLinkExport && deepLinkProjectId.isNotBlank()) {
                        val proj = state.projects.find { it.id == deepLinkProjectId }
                        if (proj != null && state.currentProject?.id != proj.id) {
                            viewModel.openProject(proj)
                        }
                        navController.navigate(EditorRoute(deepLinkProjectId, openAi = false)) {
                            launchSingleTop = true
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            state = state,
                            onCreateNew = { beatDemo, openAiOnLaunch ->
                                val proj = viewModel.createNewProject(
                                    presetIndex = if (beatDemo) 0 else null,
                                    startDemo = beatDemo
                                )
                                navController.navigate(EditorRoute(proj.id, openAi = openAiOnLaunch))
                            },
                            onOpenProject = { proj ->
                                viewModel.openProject(proj)
                                navController.navigate(EditorRoute(proj.id, openAi = false))
                            },
                            onRenameProject = viewModel::renameProject,
                            onDuplicateProject = viewModel::duplicateProject,
                            onDeleteProject = viewModel::deleteProject,
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onOpenProfile = { navController.navigate(ProfileRoute) }
                        )
                    }

                    composable<EditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<EditorRoute>()
                        LaunchedEffect(route.projectId) {
                            if (state.currentProject?.id != route.projectId) {
                                state.projects.find { it.id == route.projectId }?.let { proj ->
                                    viewModel.openProject(proj)
                                }
                            }
                        }

                        EditorScreen(
                            state = state,
                            exportSnapshot = exportSnap,
                            openExportOnLaunch = deepLinkExport,
                            openAiOnLaunch = route.openAi,
                            onAttachGlView = viewModel::attachGlPreview,
                            onRefreshSnapshot = viewModel::refreshPreviewSnapshot,
                            onBackToHome = {
                                deepLinkExport = false
                                viewModel.closeCurrentProjectAndSave()
                                navController.popBackStack()
                            },
                            onRenameCurrentProject = { newName ->
                                state.currentProject?.let { viewModel.renameProject(it, newName) }
                            },
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSeek = viewModel::seekTo,
                            onTrimChange = viewModel::setTrimRange,
                            onSelectEffect = viewModel::selectEffectClip,
                            onEffectClipsChange = { clips, recordUndo ->
                                viewModel.updateEffectClips(clips, recordUndo = recordUndo)
                            },
                            onSplitEffect = viewModel::splitSelectedEffectAtPlayhead,
                            onDuplicateEffect = viewModel::duplicateSelectedEffect,
                            onDeleteEffect = viewModel::deleteSelectedEffect,
                            onAddEffect = viewModel::addEffectClip,
                            onTimelineZoomDelta = viewModel::adjustTimelineZoom,
                            onSetTimelineZoom = viewModel::setTimelineZoom,
                            onSetActiveTool = viewModel::setActiveTool,
                            onSetFullscreen = viewModel::setFullscreen,
                            onApplyPreset = viewModel::applyVisualPreset,
                            onRandomizeVisual = viewModel::randomizeVisualizer,
                            onResetVisual = viewModel::resetVisualizerToDefaults,
                            onApplyEffectCombo = viewModel::applyEffectCombo,
                            onUpdateConfig = viewModel::updateConfig,
                            onRequestAudioLibrary = viewModel::loadDeviceAudioLibrary,
                            onPickAudioUri = { uri -> viewModel.loadAudioUri(uri, autoPlay = true) },
                            onUseBeatDemo = { viewModel.startDemoTrack(autoPlay = true) },
                            onImportBgImage = viewModel::importBackgroundImage,
                            onImportBgVideoOrGif = viewModel::importBackgroundVideoOrGif,
                            onClearBg = viewModel::clearBackgroundMedia,
                            onImportCenterCover = viewModel::importCenterCover,
                            onClearCenterCover = viewModel::clearCenterCover,
                            onImportLogo = viewModel::importLogoWatermark,
                            onClearLogo = viewModel::clearLogoWatermark,
                            onStartExport = viewModel::startExport,
                            onCancelExport = viewModel::cancelExport,
                            onResetExportState = {
                                deepLinkExport = false
                                viewModel.resetExportState()
                            },
                            onSendAiMessage = viewModel::sendAiMessage,
                            onCancelAi = viewModel::cancelAiGeneration,
                            onClearAiChat = viewModel::clearAiChat,
                            onSaveAiProviderConfig = viewModel::saveAiProviderConfig,
                            onFetchAiProviderModels = viewModel::fetchAiProviderModels
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = state.settings,
                            gpuLabel = state.gpuLabel,
                            aiPrefs = state.aiPrefs,
                            getCacheSizeBytes = viewModel::getCacheSizeBytes,
                            onClearCache = viewModel::clearAppCache,
                            onUpdateSettings = viewModel::updateSettings,
                            onSaveAiProviderConfig = viewModel::saveAiProviderConfig,
                            aiProviderModels = state.aiProviderModels,
                            onFetchAiProviderModels = viewModel::fetchAiProviderModels,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<ProfileRoute> {
                        ProfileScreen(
                            state = state,
                            onSignInGoogle = viewModel::signInWithGoogle,
                            onSignOut = viewModel::signOut,
                            onSyncAllCloud = viewModel::syncAllProjectsToCloud,
                            onRestoreCloudProject = { cloudProj ->
                                val restored = viewModel.restoreCloudProject(cloudProj)
                                viewModel.openProject(restored)
                                navController.navigate(EditorRoute(restored.id, openAi = false))
                            },
                            onDeleteCloudProject = viewModel::deleteCloudProject,
                            onSaveProfile = { name, bio ->
                                viewModel.updateSettings {
                                    it.copy(profileName = name, profileBio = bio)
                                }
                                viewModel.syncProfileToCloud(name, bio)
                            },
                            onClearAuthMessages = viewModel::clearAuthMessages,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_EXPORT, false)) {
            deepLinkExport = true
            deepLinkProjectId = intent.getStringExtra(EXTRA_PROJECT_ID).orEmpty()
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveCurrentProject(captureThumbnail = false)
        if (viewModel.uiState.value.isPlaying) {
            viewModel.pausePlayback()
        }
    }
}

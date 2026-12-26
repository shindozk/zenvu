package com.zenvu.app.shindozk.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.zenvu.app.shindozk.ai.AiAgentPreferences
import com.zenvu.app.shindozk.ai.AiAgentService
import com.zenvu.app.shindozk.ai.AiChatMessage
import com.zenvu.app.shindozk.ai.AiChatSession
import com.zenvu.app.shindozk.ai.AiChatStore
import com.zenvu.app.shindozk.ai.AiProviderKind
import com.zenvu.app.shindozk.ai.AiProviderSettings
import com.zenvu.app.shindozk.ai.AiRole
import com.zenvu.app.shindozk.ai.EditorBridge
import com.zenvu.app.shindozk.ai.EditorToolExecutor
import com.zenvu.app.shindozk.ai.ProjectAiChatState
import com.zenvu.app.shindozk.ai.ProviderModelsUiState
import com.zenvu.app.shindozk.cloud.AuthRepository
import com.zenvu.app.shindozk.cloud.AuthUser
import com.zenvu.app.shindozk.cloud.CloudProject
import com.zenvu.app.shindozk.cloud.CloudSyncRepository
import com.zenvu.app.shindozk.cloud.GoogleSignInOutcome
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.core.GpuInfo
import com.zenvu.app.shindozk.core.SoundFx
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.data.ProjectStore
import com.zenvu.app.shindozk.export.ExportEstimator
import com.zenvu.app.shindozk.export.ExportProgressSnapshot
import com.zenvu.app.shindozk.export.ExportService
import com.zenvu.app.shindozk.gpu.GlPreviewView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

data class AudioMediaItem(
    val uri: Uri,
    val title: String,
    val artist: String,
    val durationMs: Long
)

data class ZenvuSettings(
    val accentIndex: Int = 0, // 0 = Material You (Dynamic)
    val themeMode: Int = 0,   // 0 = System, 1 = Dark, 2 = Light
    val previewRes: Int = 720,
    val preview30Fps: Boolean = false,
    val soundEnabled: Boolean = true,
    val language: String = "auto",
    val profileName: String = "Zenvu Creator",
    val profileBio: String = "Real-time GPU visualizers",
    val profileId: String = "",
    // New project defaults
    val defaultAspectRatio: Int = Config.RATIO_9_16,
    val defaultVisualizerStyle: Int = Config.STYLE_NCS,
    val defaultPaletteIndex: Int = 0,
    val defaultExport1080p: Boolean = false,
    val defaultExportFps: Int = 30,
    val defaultGlowEnabled: Boolean = true,
    val defaultParticlesEnabled: Boolean = true,
    val defaultTimelineZoom: Float = 1.0f,
    // Experience, AI & safety
    val showFloatingAiButton: Boolean = true,
    val hapticEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val confirmDeleteProject: Boolean = true,
    val autoCloudSync: Boolean = false,
    val autoPlayOnOpen: Boolean = false
)

data class ZenvuUiState(
    val projects: List<ProjectStore.Project> = emptyList(),
    val projectThumbs: Map<String, Bitmap> = emptyMap(),
    val currentProject: ProjectStore.Project? = null,
    val config: Config = Config(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val trackTitle: String = "",
    val trackArtist: String = "",
    val hasAudio: Boolean = false,
    val isDemo: Boolean = false,
    val analyzing: Boolean = false,
    val analysisProgress: Float = 0f,
    val timelinePeaks: FloatArray = FloatArray(AudioEngine.TIMELINE_PEAKS),
    val effectClips: List<EffectClip> = emptyList(),
    val activeTool: Int = -1,
    val selectedEffectIndex: Int = -1,
    val isFullscreen: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val settings: ZenvuSettings = ZenvuSettings(),
    val customBgBitmap: Bitmap? = null,
    val customCoverBitmap: Bitmap? = null,
    val previewSnapshot: Bitmap? = null,
    val gpuLabel: String = "OpenGL ES 3.0",
    val audioItems: List<AudioMediaItem> = emptyList(),
    val loadingAudioLibrary: Boolean = false,
    val timelineZoom: Float = 1f,

    // Optional Firebase Account & Cloud Sync
    val authUser: AuthUser? = null,
    val authAvatarBitmap: Bitmap? = null,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val cloudProjects: List<CloudProject> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val cloudStatusMessage: String? = null,

    // Multi-provider AI Assistant & Skills (persisted per project)
    val aiPrefs: AiAgentPreferences = AiAgentPreferences(),
    val aiProviderModels: Map<AiProviderKind, ProviderModelsUiState> = emptyMap(),
    val aiSessions: List<AiChatSession> = emptyList(),
    val activeAiSessionId: String = "",
    val aiMessages: List<AiChatMessage> = emptyList(),
    val aiDraft: String = "",
    val isAiThinking: Boolean = false,
    val aiStatusText: String = "",
    val isAiSheetOpen: Boolean = false
)

class ZenvuViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val TOOL_AUDIO = 0
        const val TOOL_VISUAL = 1
        const val TOOL_EFFECTS = 2
        const val TOOL_TEXT = 3
        const val TOOL_BG = 4
        const val TOOL_LOGO = 5
        const val TOOL_FORMAT = 6
    }

    private val ctx: Context get() = getApplication()
    val audioEngine = AudioEngine()
    val soundFx = SoundFx(application)

    private val authRepository = AuthRepository()
    private val cloudSyncRepository = CloudSyncRepository(application)
    private val aiAgentService = AiAgentService()

    private val _uiState = MutableStateFlow(ZenvuUiState())
    val uiState: StateFlow<ZenvuUiState> = _uiState.asStateFlow()

    val exportSnapshot: StateFlow<ExportProgressSnapshot> = ExportService.snapshot

    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var cloudObserverJob: Job? = null
    private var aiJob: Job? = null
    private val modelFetchJobs = mutableMapOf<AiProviderKind, Job>()
    private val undoStack = ArrayDeque<Config>()
    private val redoStack = ArrayDeque<Config>()
    private var lastUndoPushAt = 0L

    private var glPreviewRef: GlPreviewView? = null
    private var bgBitmapPath: String = ""
    private var centerBitmapPath: String = ""
    private var projectList = mutableListOf<ProjectStore.Project>()

    private val editorBridge = object : EditorBridge {
        override fun inspectStateJson(): JSONObject {
            val st = _uiState.value
            val c = st.config
            val clipLanes = EffectClip.assignLanes(st.effectClips)
            val clipsArr = JSONArray().apply {
                st.effectClips.forEachIndexed { idx, clip ->
                    put(
                        JSONObject().apply {
                            put("index", idx)
                            put("type", clip.name())
                            put("typeId", clip.type)
                            put("startMs", clip.startMs)
                            put("endMs", clip.endMs)
                            put("lane", clipLanes.getOrElse(idx) { 0 })
                        }
                    )
                }
            }
            return JSONObject().apply {
                put("projectName", st.currentProject?.name.orEmpty())
                put("hasAudio", st.hasAudio)
                put("isDemo", st.isDemo)
                put("isPlaying", st.isPlaying)
                put("trackTitle", st.trackTitle)
                put("positionMs", st.positionMs)
                put("durationMs", st.durationMs)
                put("trimStartMs", st.trimStartMs)
                put("trimEndMs", st.trimEndMs)
                put("style", c.style)
                put("styleName", Config.STYLE_NAMES.getOrElse(c.style) { "NCS Radial" })
                put("paletteIndex", c.paletteIndex)
                put("paletteName", Config.PALETTE_NAMES.getOrElse(c.paletteIndex) { "NCS Neon" })
                put("glowEnabled", c.glowEnabled)
                put("glowStrength", c.glowStrength)
                put("sensitivity", c.sensitivity)
                put("barCount", c.barCount)
                put("barThickness", c.barThickness)
                put("smoothing", c.smoothing)
                put("scale", c.scale)
                put("verticalOffset", c.verticalOffset)
                put("rotationSpeed", c.rotationSpeed)
                put("particlesEnabled", c.particlesEnabled)
                put("particleStyle", c.particleStyle)
                put("particleName", Config.PARTICLE_NAMES.getOrElse(c.particleStyle) { "Faíscas" })
                put("particleDensity", c.particleDensity)
                put("particleSpeed", c.particleSpeed)
                put("particleBurst", c.particleBurst)
                put("bassShake", c.bassShake)
                put("shakeStrength", c.shakeStrength)
                put("zoomPunch", c.zoomPunch)
                put("chromaticEnabled", c.chromaticEnabled)
                put("chromaticStrength", c.chromaticStrength)
                put("shockwave", c.shockwave)
                put("shockwaveStrength", c.shockwaveStrength)
                put("beatFlash", c.beatFlash)
                put("grainEnabled", c.grainEnabled)
                put("showText", c.showText)
                put("titleText", c.titleText)
                put("artistText", c.artistText)
                put("textPosition", c.textPosition)
                put("textStyle", c.textStyle)
                put("textAnim", c.textAnim)
                put("textSize", c.textSize)
                put("showCenterCover", c.showCenterCover)
                put("animatedBg", c.animatedBg)
                put("bgBlur", c.bgBlur)
                put("bgDim", c.bgDim)
                put("aspectRatio", Config.RATIO_NAMES.getOrElse(c.aspectRatio) { "9:16" })
                put("export1080p", c.export1080p)
                put("exportFps", c.exportFps)
                put("logoEnabled", c.logoEnabled)
            put("effectClips", clipsArr)
            put("fxLaneCount", max(1, (clipLanes.maxOrNull() ?: -1) + 1))
        }
    }

    override fun mutateConfig(mutator: (Config) -> Unit) {
        updateConfig(recordUndo = true, mutator = mutator)
    }

    override fun addTimelineEffect(type: Int, startMs: Long?, endMs: Long?, fullTrack: Boolean): EffectClip {
        val st = _uiState.value
        val dur = max(4000L, st.durationMs)
        val s = when {
            startMs != null -> startMs.coerceIn(0L, max(0L, dur - 450L))
            else -> 0L
        }
        val e = when {
            endMs != null -> endMs.coerceIn(s + 450L, dur)
            else -> dur
        }
        val clip = EffectClip(type.coerceIn(0, EffectClip.NAMES.lastIndex), s, max(s + 450L, e), intensity = 0.30f)
        val nextList = st.effectClips.toMutableList().apply { add(clip) }
        updateEffectClips(nextList, selectedIndex = nextList.lastIndex, recordUndo = true)
        soundFx.play(SoundFx.SUCCESS)
        return clip
    }

    override fun batchAddTimelineEffects(specs: List<Triple<Int, Long?, Long?>>): List<EffectClip> {
        val st = _uiState.value
        val dur = max(4000L, st.durationMs)
        val nextList = st.effectClips.toMutableList()
        val added = mutableListOf<EffectClip>()
        for ((type, rawStart, rawEnd) in specs) {
            val s = (rawStart ?: 0L).coerceIn(0L, max(0L, dur - 450L))
            val e = (rawEnd ?: dur).coerceIn(s + 450L, dur)
            val clip = EffectClip(type.coerceIn(0, EffectClip.NAMES.lastIndex), s, max(s + 450L, e), intensity = 0.30f)
            nextList.add(clip)
            added.add(clip)
        }
        if (added.isNotEmpty()) {
            updateEffectClips(nextList, selectedIndex = nextList.lastIndex, recordUndo = true)
            soundFx.play(SoundFx.SUCCESS)
        }
        return added
    }

    override fun moveOrResizeTimelineEffect(
        index: Int?,
        typeNameOrId: String?,
        startMs: Long?,
        endMs: Long?
    ): EffectClip? {
        val st = _uiState.value
        val list = st.effectClips.toMutableList()
        if (list.isEmpty()) return null
        val targetIdx = when {
            index != null && index in list.indices -> index
            !typeNameOrId.isNullOrBlank() -> {
                val resolved = EditorToolExecutor.resolveEffectType(typeNameOrId)
                list.indexOfLast { it.type == resolved }
            }
            st.selectedEffectIndex in list.indices -> st.selectedEffectIndex
            else -> list.lastIndex
        }
        if (targetIdx !in list.indices) return null
        val cur = list[targetIdx]
        val dur = max(4000L, st.durationMs)
        val span = (cur.endMs - cur.startMs).coerceAtLeast(450L)
        val newStart = (startMs ?: cur.startMs).coerceIn(0L, max(0L, dur - 450L))
        val newEnd = when {
            endMs != null -> endMs.coerceIn(newStart + 450L, dur)
            startMs != null -> min(dur, newStart + span)
            else -> cur.endMs.coerceIn(newStart + 450L, dur)
        }
        val updated = cur.copy(startMs = newStart, endMs = max(newStart + 450L, newEnd))
        list[targetIdx] = updated
        updateEffectClips(list, selectedIndex = targetIdx, recordUndo = true)
        soundFx.play(SoundFx.CHIP)
        return updated
    }

    override fun duplicateTimelineEffect(
        index: Int?,
        typeNameOrId: String?,
        startMs: Long?
    ): EffectClip? {
        val st = _uiState.value
        val list = st.effectClips.toMutableList()
        if (list.isEmpty()) return null
        val targetIdx = when {
            index != null && index in list.indices -> index
            !typeNameOrId.isNullOrBlank() -> {
                val resolved = EditorToolExecutor.resolveEffectType(typeNameOrId)
                list.indexOfLast { it.type == resolved }
            }
            st.selectedEffectIndex in list.indices -> st.selectedEffectIndex
            else -> list.lastIndex
        }
        if (targetIdx !in list.indices) return null
        val src = list[targetIdx]
        val dur = max(4000L, st.durationMs)
        val len = (src.endMs - src.startMs).coerceAtLeast(450L)
        val ns = (startMs ?: src.endMs).coerceIn(0L, max(0L, dur - 450L))
        val ne = min(dur, ns + len)
        val copy = src.copy(startMs = ns, endMs = max(ns + 450L, ne))
        list.add(copy)
        updateEffectClips(list, selectedIndex = list.lastIndex, recordUndo = true)
        soundFx.play(SoundFx.CHIP)
        return copy
    }

        override fun removeTimelineEffect(index: Int?, typeNameOrId: String?): Boolean {
            val list = _uiState.value.effectClips.toMutableList()
            if (list.isEmpty()) return false
            val targetIdx = when {
                index != null && index in list.indices -> index
                !typeNameOrId.isNullOrBlank() -> {
                    val resolved = EditorToolExecutor.resolveEffectType(typeNameOrId)
                    list.indexOfLast { it.type == resolved }
                }
                else -> list.lastIndex
            }
            if (targetIdx !in list.indices) return false
            list.removeAt(targetIdx)
            updateEffectClips(list, selectedIndex = -1, recordUndo = true)
            soundFx.play(SoundFx.DELETE)
            return true
        }

        override fun clearTimelineEffects() {
            if (_uiState.value.effectClips.isEmpty()) return
            updateEffectClips(emptyList(), selectedIndex = -1, recordUndo = true)
            soundFx.play(SoundFx.DELETE)
        }

        override fun splitTimelineEffect(atMs: Long?): Boolean {
            val st = _uiState.value
            val pos = atMs ?: st.positionMs
            val idx = if (st.selectedEffectIndex in st.effectClips.indices) {
                st.selectedEffectIndex
            } else {
                st.effectClips.indexOfLast { pos in (it.startMs + 300L)..(it.endMs - 300L) }
            }
            if (idx !in st.effectClips.indices) return false
            val clip = st.effectClips[idx]
            if (pos <= clip.startMs + 300L || pos >= clip.endMs - 300L) return false
            val next = st.effectClips.toMutableList()
            val oldEnd = clip.endMs
            next[idx] = clip.copy(endMs = pos)
            next.add(idx + 1, clip.copy(startMs = pos, endMs = oldEnd))
            updateEffectClips(next, selectedIndex = idx + 1, recordUndo = true)
            return true
        }

        override fun applyVisualPreset(presetIndex: Int) {
            this@ZenvuViewModel.applyVisualPreset(presetIndex)
        }

        override fun applyEffectCombo(comboIndex: Int) {
            this@ZenvuViewModel.applyEffectCombo(comboIndex)
        }

        override fun playbackAction(action: String, positionMs: Long?, trimStartMs: Long?, trimEndMs: Long?) {
            when (action.lowercase()) {
                "play" -> if (!_uiState.value.isPlaying) togglePlayPause()
                "pause" -> if (_uiState.value.isPlaying) pausePlayback()
                "seek" -> positionMs?.let { seekTo(it) }
                "start_demo" -> startDemoTrack(autoPlay = true)
                "set_trim" -> {
                    val dur = max(2000L, _uiState.value.durationMs)
                    val s = (trimStartMs ?: _uiState.value.trimStartMs).coerceIn(0L, dur - 1000L)
                    val e = (trimEndMs ?: _uiState.value.trimEndMs).coerceIn(s + 1000L, dur)
                    setTrimRange(s, e)
                }
            }
        }

        override fun renameProject(name: String) {
            _uiState.value.currentProject?.let { this@ZenvuViewModel.renameProject(it, name) }
        }

        override fun undoOrRedo(redo: Boolean): Boolean {
            return if (redo) {
                val had = redoStack.isNotEmpty()
                redo()
                had
            } else {
                val had = undoStack.isNotEmpty()
                undo()
                had
            }
        }
    }

    init {
        val loadedSettings = loadSettings()
        val loadedAiPrefs = AiAgentPreferences.load(ctx)
        soundFx.enabled = loadedSettings.soundEnabled
        projectList = ProjectStore.load(ctx)

        val gpuRaw = GpuInfo.renderer().ifBlank { "OpenGL ES 3.0" }
        _uiState.update {
            it.copy(
                projects = projectList.toList(),
                settings = loadedSettings,
                gpuLabel = gpuRaw,
                aiPrefs = loadedAiPrefs,
                authUser = authRepository.currentUser()
            )
        }
        loadProjectThumbnails()
        observeAuthAndCloud()
        startTicker()
    }

    private fun observeAuthAndCloud() {
        viewModelScope.launch {
            authRepository.observeAuthUser().collect { user ->
                _uiState.update { it.copy(authUser = user) }
                cloudObserverJob?.cancel()
                cloudObserverJob = null

                if (user != null && user.uid.isNotBlank()) {
                    loadAuthAvatar(user.photoUrl)
                    cloudObserverJob = viewModelScope.launch {
                        cloudSyncRepository.observeCloudProjects(user.uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                _uiState.update { cur ->
                                    cur.copy(
                                        authError = (fsErr ?: err).localizedMessage
                                            ?: "Cloud sync error."
                                    )
                                }
                            }
                            .collect { cloudList ->
                                _uiState.update { cur -> cur.copy(cloudProjects = cloudList) }
                            }
                    }

                    // Load or initialize optional user profile safely
                    cloudSyncRepository.fetchUserProfile(user.uid).onSuccess { remoteProfile ->
                        if (remoteProfile != null) {
                            updateSettings { s ->
                                s.copy(
                                    profileName = remoteProfile.displayName.ifBlank { user.displayName },
                                    profileBio = remoteProfile.bio.ifBlank { s.profileBio }
                                )
                            }
                        } else {
                            val st = _uiState.value.settings
                            cloudSyncRepository.upsertUserProfile(
                                displayName = user.displayName.ifBlank { st.profileName },
                                bio = st.profileBio,
                                photoUrl = user.photoUrl
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            authAvatarBitmap = null,
                            cloudProjects = emptyList(),
                            isSyncingCloud = false
                        )
                    }
                }
            }
        }
    }

    private fun loadAuthAvatar(photoUrl: String?) {
        if (photoUrl.isNullOrBlank()) {
            _uiState.update { it.copy(authAvatarBitmap = null) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = try {
                val conn = java.net.URL(photoUrl).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 8_000
                conn.readTimeout = 10_000
                conn.instanceFollowRedirects = true
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } catch (_: Throwable) {
                null
            }
            if (bmp != null) {
                _uiState.update { it.copy(authAvatarBitmap = bmp) }
            }
        }
    }

    // --- Optional Firebase Account & Cloud Sync ---

    fun attemptAutoSignIn(context: Context) {
        if (_uiState.value.authUser != null) return
        viewModelScope.launch {
            authRepository.attemptAutoSignIn(context)
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null, cloudStatusMessage = null) }
            when (val outcome = authRepository.signInWithGoogle(context)) {
                is GoogleSignInOutcome.Success -> {
                    val user = outcome.user
                    val st = _uiState.value.settings
                    cloudSyncRepository.upsertUserProfile(
                        displayName = user.displayName,
                        bio = st.profileBio,
                        photoUrl = user.photoUrl
                    )
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authUser = user,
                            cloudStatusMessage = "Conectado como ${user.displayName}"
                        )
                    }
                    soundFx.play(SoundFx.SUCCESS)
                }

                is GoogleSignInOutcome.Cancelled -> {
                    _uiState.update { it.copy(isAuthLoading = false) }
                }

                is GoogleSignInOutcome.Error -> {
                    _uiState.update { it.copy(isAuthLoading = false, authError = outcome.message) }
                }
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            cloudObserverJob?.cancel()
            cloudObserverJob = null
            _uiState.update {
                it.copy(
                    cloudProjects = emptyList(),
                    isSyncingCloud = false,
                    cloudStatusMessage = null,
                    authError = null
                )
            }
            authRepository.signOut(context)
            soundFx.play(SoundFx.TICK)
        }
    }

    fun syncProfileToCloud(name: String, bio: String) {
        val user = _uiState.value.authUser ?: return
        if (user.uid.isBlank()) return
        viewModelScope.launch {
            val res = cloudSyncRepository.upsertUserProfile(
                displayName = name,
                bio = bio,
                photoUrl = user.photoUrl
            )
            res.onSuccess {
                _uiState.update { it.copy(cloudStatusMessage = "Perfil salvo na nuvem") }
            }.onFailure { err ->
                _uiState.update { it.copy(authError = err.localizedMessage ?: "Falha ao atualizar perfil") }
            }
        }
    }

    fun syncAllProjectsToCloud() {
        val user = _uiState.value.authUser
        if (user == null || user.uid.isBlank()) {
            _uiState.update { it.copy(authError = "Conecte sua conta Google para sincronizar na nuvem.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true, authError = null, cloudStatusMessage = null) }
            saveCurrentProject(captureThumbnail = false)
            val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
            var syncedCount = 0
            var lastError: String? = null
            for (proj in projectList.toList()) {
                val cfg = Config().apply { loadFrom(ctx, seed, ProjectStore.cfgPrefs(proj)) }
                val res = cloudSyncRepository.syncProject(proj, cfg)
                if (res.isSuccess) syncedCount++ else lastError = res.exceptionOrNull()?.localizedMessage
            }
            _uiState.update {
                it.copy(
                    isSyncingCloud = false,
                    cloudStatusMessage = if (lastError == null) {
                        "$syncedCount projetos sincronizados com a nuvem"
                    } else {
                        "Sincronizados $syncedCount · Erro: $lastError"
                    }
                )
            }
            soundFx.play(SoundFx.SUCCESS)
        }
    }

    fun restoreCloudProject(cloud: CloudProject): ProjectStore.Project {
        soundFx.play(SoundFx.OPEN)
        val existing = projectList.find { it.id == cloud.id }
        val target = existing ?: ProjectStore.create(ctx, projectList, cloud.aspectRatio).apply {
            id = cloud.id
        }
        target.name = cloud.name.ifBlank { "Projeto Nuvem" }
        target.title = cloud.title
        target.artist = cloud.artist
        target.style = cloud.style
        target.aspectRatio = cloud.aspectRatio
        target.durationMs = cloud.durationMs

        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        val base = Config().apply { applyPalette(0, seed) }
        val restoredCfg = CloudSyncRepository.mapToConfig(cloud.config, base)
        restoredCfg.saveTo(ctx, ProjectStore.cfgPrefs(target))
        ProjectStore.touch(projectList, target)
        ProjectStore.save(ctx, projectList)
        _uiState.update {
            it.copy(
                projects = projectList.toList(),
                cloudStatusMessage = "Projeto '${target.name}' restaurado no estúdio"
            )
        }
        return target
    }

    fun deleteCloudProject(projectId: String) {
        if (_uiState.value.authUser?.uid.isNullOrBlank()) return
        viewModelScope.launch {
            val res = cloudSyncRepository.deleteCloudProject(projectId)
            res.onSuccess {
                _uiState.update { it.copy(cloudStatusMessage = "Backup removido da nuvem") }
                soundFx.play(SoundFx.DELETE)
            }.onFailure { err ->
                _uiState.update { it.copy(authError = err.localizedMessage ?: "Falha ao remover da nuvem") }
            }
        }
    }

    fun clearAuthMessages() {
        _uiState.update { it.copy(authError = null, cloudStatusMessage = null) }
    }

    // --- AI Assistant & Multi-Provider ---

    fun updateAiProviderSelection(kind: AiProviderKind) {
        val next = _uiState.value.aiPrefs.copy(activeProvider = kind)
        AiAgentPreferences.save(ctx, next)
        _uiState.update { it.copy(aiPrefs = next) }
        soundFx.play(SoundFx.CHIP)
    }

    fun saveAiProviderConfig(
        kind: AiProviderKind,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ) {
        val cur = _uiState.value.aiPrefs
        val updatedMap = cur.configs.toMutableMap()
        updatedMap[kind] = AiProviderSettings(
            apiKey = apiKey.trim(),
            baseUrl = baseUrl.trim().ifBlank { kind.defaultBaseUrl },
            modelId = modelId.trim().ifBlank { kind.defaultModel }
        )
        val next = cur.copy(activeProvider = kind, configs = updatedMap)
        AiAgentPreferences.save(ctx, next)
        _uiState.update { it.copy(aiPrefs = next) }
        soundFx.play(SoundFx.SUCCESS)
    }

    fun fetchAiProviderModels(
        kind: AiProviderKind,
        apiKey: String,
        baseUrl: String,
        forceRefresh: Boolean = false
    ) {
        val cleanKey = apiKey.trim()
        val cleanUrl = baseUrl.trim().ifBlank { kind.defaultBaseUrl }
        val sig = "$cleanUrl|$cleanKey"
        val current = _uiState.value.aiProviderModels[kind]
        if (!forceRefresh && current != null && current.lastKeySignature == sig && current.models.isNotEmpty()) {
            return
        }

        if (kind.requiresKey &&
            kind != AiProviderKind.OPENROUTER &&
            kind != AiProviderKind.NVIDIA_NIM &&
            cleanKey.isBlank()
        ) {
            modelFetchJobs[kind]?.cancel()
            _uiState.update { state ->
                val nextMap = state.aiProviderModels.toMutableMap()
                nextMap[kind] = ProviderModelsUiState(
                    models = emptyList(),
                    isLoading = false,
                    error = null,
                    lastKeySignature = sig
                )
                state.copy(aiProviderModels = nextMap)
            }
            return
        }

        modelFetchJobs[kind]?.cancel()
        _uiState.update { state ->
            val nextMap = state.aiProviderModels.toMutableMap()
            nextMap[kind] = (nextMap[kind] ?: ProviderModelsUiState()).copy(
                isLoading = true,
                error = null
            )
            state.copy(aiProviderModels = nextMap)
        }

        modelFetchJobs[kind] = viewModelScope.launch {
            try {
                val models = aiAgentService.fetchAvailableModels(kind, cleanKey, cleanUrl)
                _uiState.update { state ->
                    val nextMap = state.aiProviderModels.toMutableMap()
                    nextMap[kind] = ProviderModelsUiState(
                        models = models,
                        isLoading = false,
                        error = null,
                        lastKeySignature = sig
                    )
                    state.copy(aiProviderModels = nextMap)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    val nextMap = state.aiProviderModels.toMutableMap()
                    val prev = nextMap[kind]?.models.orEmpty()
                    nextMap[kind] = ProviderModelsUiState(
                        models = prev,
                        isLoading = false,
                        error = e.localizedMessage ?: "Error",
                        lastKeySignature = sig
                    )
                    state.copy(aiProviderModels = nextMap)
                }
            }
        }
    }

    fun setAiSheetOpen(open: Boolean) {
        if (!open) {
            persistActiveAiDraft()
        }
        _uiState.update { it.copy(isAiSheetOpen = open) }
    }

    fun updateAiDraft(draft: String) {
        _uiState.update { it.copy(aiDraft = draft) }
    }

    private fun currentChatFallbackTitle(): String {
        val effLang = com.zenvu.app.shindozk.ui.theme.StudioLanguage.resolveEffectiveCode(
            _uiState.value.settings.language
        )
        return com.zenvu.app.shindozk.ui.theme.studioStringsFor(effLang).panel.defaultChatTitle
    }

    private fun persistActiveAiDraft() {
        val st = _uiState.value
        val projId = st.currentProject?.id ?: return
        val sessionId = st.activeAiSessionId
        if (sessionId.isBlank()) return
        val existing = st.aiSessions.firstOrNull { it.id == sessionId } ?: return
        if (existing.draft == st.aiDraft) return
        val saved = AiChatStore.updateSession(ctx, projId, sessionId) { current ->
            current?.copy(draft = st.aiDraft)
        }
        _uiState.update { cur ->
            if (cur.currentProject?.id == projId) cur.copy(aiSessions = saved.sessions) else cur
        }
    }

    private fun persistAiStateForCurrentProject(
        activeSessionId: String,
        sessions: List<AiChatSession>
    ) {
        val projId = _uiState.value.currentProject?.id ?: return
        AiChatStore.save(
            ctx,
            projId,
            ProjectAiChatState(activeSessionId = activeSessionId, sessions = sessions)
        )
    }

    fun startNewAiSession() {
        persistActiveAiDraft()
        val projId = _uiState.value.currentProject?.id
        if (projId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    activeAiSessionId = "",
                    aiMessages = emptyList(),
                    aiDraft = "",
                    isAiThinking = false,
                    aiStatusText = ""
                )
            }
            return
        }
        aiJob?.cancel()
        val now = System.currentTimeMillis()
        val newSession = AiChatSession(
            id = AiChatStore.newSessionId(),
            title = currentChatFallbackTitle(),
            createdAt = now,
            updatedAt = now,
            messages = emptyList(),
            draft = ""
        )
        // Reuse an empty active session instead of stacking blank sessions
        val existingEmpty = _uiState.value.aiSessions.firstOrNull { it.messages.isEmpty() }
        val target = existingEmpty ?: newSession
        val nextSessions = if (existingEmpty != null) {
            listOf(target.copy(updatedAt = now, draft = "")) +
                _uiState.value.aiSessions.filterNot { it.id == target.id }
        } else {
            listOf(target) + _uiState.value.aiSessions
        }
        persistAiStateForCurrentProject(target.id, nextSessions)
        _uiState.update {
            it.copy(
                aiSessions = nextSessions,
                activeAiSessionId = target.id,
                aiMessages = emptyList(),
                aiDraft = "",
                isAiThinking = false,
                aiStatusText = ""
            )
        }
    }

    fun selectAiSession(sessionId: String) {
        val st = _uiState.value
        if (sessionId == st.activeAiSessionId) return
        val projId = st.currentProject?.id ?: return
        persistActiveAiDraft()
        aiJob?.cancel()
        val reloaded = AiChatStore.load(ctx, projId)
        val target = reloaded.sessions.firstOrNull { it.id == sessionId } ?: return
        val updatedState = reloaded.copy(activeSessionId = target.id)
        AiChatStore.save(ctx, projId, updatedState)
        _uiState.update {
            it.copy(
                aiSessions = updatedState.sessions,
                activeAiSessionId = target.id,
                aiMessages = target.messages,
                aiDraft = target.draft,
                isAiThinking = false,
                aiStatusText = ""
            )
        }
    }

    fun deleteAiSession(sessionId: String) {
        val st = _uiState.value
        val projId = st.currentProject?.id ?: return
        if (sessionId == st.activeAiSessionId) {
            aiJob?.cancel()
        }
        val current = AiChatStore.load(ctx, projId)
        val remaining = current.sessions.filterNot { it.id == sessionId }
        val nextActive = when {
            current.activeSessionId != sessionId && remaining.any { it.id == current.activeSessionId } -> current.activeSessionId
            else -> remaining.firstOrNull()?.id.orEmpty()
        }
        val nextState = ProjectAiChatState(activeSessionId = nextActive, sessions = remaining)
        AiChatStore.save(ctx, projId, nextState)
        val active = nextState.activeSession
        _uiState.update {
            it.copy(
                aiSessions = nextState.sessions,
                activeAiSessionId = nextActive,
                aiMessages = active?.messages.orEmpty(),
                aiDraft = active?.draft.orEmpty(),
                isAiThinking = if (sessionId == st.activeAiSessionId) false else it.isAiThinking,
                aiStatusText = if (sessionId == st.activeAiSessionId) "" else it.aiStatusText
            )
        }
    }

    fun clearAiChat() {
        aiJob?.cancel()
        val st = _uiState.value
        val projId = st.currentProject?.id
        val sessionId = st.activeAiSessionId
        if (!projId.isNullOrBlank() && sessionId.isNotBlank()) {
            val saved = AiChatStore.updateSession(ctx, projId, sessionId) { existing ->
                existing?.copy(
                    messages = emptyList(),
                    draft = "",
                    updatedAt = System.currentTimeMillis()
                )
            }
            _uiState.update {
                it.copy(
                    aiSessions = saved.sessions,
                    aiMessages = emptyList(),
                    aiDraft = "",
                    isAiThinking = false,
                    aiStatusText = ""
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    aiMessages = emptyList(),
                    aiDraft = "",
                    isAiThinking = false,
                    aiStatusText = ""
                )
            }
        }
    }

    fun cancelAiGeneration() {
        aiJob?.cancel()
        _uiState.update { it.copy(isAiThinking = false, aiStatusText = "") }
    }

    fun sendAiMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _uiState.value.isAiThinking) return

        // If triggered from Home without an active project yet, initialize a clean studio project automatically
        if (_uiState.value.currentProject == null) {
            createNewProject(presetIndex = null, startDemo = false)
        }

        val targetProjectId = _uiState.value.currentProject?.id ?: return
        val now = System.currentTimeMillis()
        val fallbackTitle = currentChatFallbackTitle()
        val existingSessionId = _uiState.value.activeAiSessionId
        val targetSessionId = existingSessionId.ifBlank { AiChatStore.newSessionId() }
        val historySnapshot = _uiState.value.aiMessages
        val userMsg = AiChatMessage(
            id = "u_$now",
            role = AiRole.USER,
            text = clean,
            timestamp = now
        )

        // Immediately save user message and session metadata so nothing is lost if the app closes
        val savedAfterUser = AiChatStore.updateSession(ctx, targetProjectId, targetSessionId) { existing ->
            val base = existing ?: AiChatSession(
                id = targetSessionId,
                title = AiChatStore.titleFromPrompt(clean, fallbackTitle),
                createdAt = now,
                updatedAt = now,
                messages = emptyList(),
                draft = ""
            )
            val resolvedTitle = if (base.messages.isEmpty()) {
                AiChatStore.titleFromPrompt(clean, fallbackTitle)
            } else {
                base.title.ifBlank { AiChatStore.titleFromPrompt(clean, fallbackTitle) }
            }
            base.copy(
                title = resolvedTitle,
                updatedAt = now,
                messages = base.messages + userMsg,
                draft = ""
            )
        }.let { state ->
            val pinned = state.copy(activeSessionId = targetSessionId)
            AiChatStore.save(ctx, targetProjectId, pinned)
            pinned
        }

        val activeKind = _uiState.value.aiPrefs.activeProvider
        val effectiveLang = com.zenvu.app.shindozk.ui.theme.StudioLanguage.resolveEffectiveCode(
            _uiState.value.settings.language
        )
        val strings = com.zenvu.app.shindozk.ui.theme.studioStringsFor(effectiveLang)

        _uiState.update {
            it.copy(
                aiSessions = savedAfterUser.sessions,
                activeAiSessionId = targetSessionId,
                aiMessages = savedAfterUser.sessions.firstOrNull { s -> s.id == targetSessionId }?.messages
                    ?: (it.aiMessages + userMsg),
                aiDraft = "",
                isAiThinking = true,
                aiStatusText = strings.statusConnecting(activeKind.displayName)
            )
        }

        aiJob = viewModelScope.launch {
            try {
                val result = aiAgentService.runAgentTurn(
                    userPrompt = clean,
                    history = historySnapshot,
                    prefs = _uiState.value.aiPrefs,
                    bridge = editorBridge,
                    langCode = effectiveLang,
                    onToolExecuted = { record ->
                        _uiState.update { cur ->
                            if (cur.currentProject?.id == targetProjectId && cur.activeAiSessionId == targetSessionId) {
                                cur.copy(aiStatusText = strings.statusExecuting(record.summary))
                            } else cur
                        }
                    }
                )
                val replyTime = System.currentTimeMillis()
                val assistantMsg = AiChatMessage(
                    id = "a_$replyTime",
                    role = AiRole.ASSISTANT,
                    text = result.replyText,
                    toolCalls = result.executedTools,
                    providerLabel = result.providerLabel,
                    timestamp = replyTime
                )
                val savedAfterReply = AiChatStore.updateSession(ctx, targetProjectId, targetSessionId) { existing ->
                    val base = existing ?: AiChatSession(
                        id = targetSessionId,
                        title = AiChatStore.titleFromPrompt(clean, fallbackTitle),
                        createdAt = now,
                        updatedAt = replyTime
                    )
                    base.copy(
                        updatedAt = replyTime,
                        messages = base.messages + assistantMsg
                    )
                }
                _uiState.update { cur ->
                    if (cur.currentProject?.id != targetProjectId) {
                        cur
                    } else if (cur.activeAiSessionId == targetSessionId) {
                        cur.copy(
                            aiSessions = savedAfterReply.sessions,
                            aiMessages = savedAfterReply.sessions.firstOrNull { s -> s.id == targetSessionId }?.messages
                                ?: (cur.aiMessages + assistantMsg),
                            isAiThinking = false,
                            aiStatusText = ""
                        )
                    } else {
                        cur.copy(aiSessions = savedAfterReply.sessions)
                    }
                }
                soundFx.play(SoundFx.SUCCESS)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errTime = System.currentTimeMillis()
                val errMsg = AiChatMessage(
                    id = "e_$errTime",
                    role = AiRole.ASSISTANT,
                    text = e.localizedMessage ?: strings.errorFallbackAi,
                    isError = true,
                    providerLabel = activeKind.displayName,
                    timestamp = errTime
                )
                val savedAfterErr = AiChatStore.updateSession(ctx, targetProjectId, targetSessionId) { existing ->
                    val base = existing ?: AiChatSession(
                        id = targetSessionId,
                        title = AiChatStore.titleFromPrompt(clean, fallbackTitle),
                        createdAt = now,
                        updatedAt = errTime
                    )
                    base.copy(
                        updatedAt = errTime,
                        messages = base.messages + errMsg
                    )
                }
                _uiState.update { cur ->
                    if (cur.currentProject?.id != targetProjectId) {
                        cur
                    } else if (cur.activeAiSessionId == targetSessionId) {
                        cur.copy(
                            aiSessions = savedAfterErr.sessions,
                            aiMessages = savedAfterErr.sessions.firstOrNull { s -> s.id == targetSessionId }?.messages
                                ?: (cur.aiMessages + errMsg),
                            isAiThinking = false,
                            aiStatusText = ""
                        )
                    } else {
                        cur.copy(aiSessions = savedAfterErr.sessions)
                    }
                }
            }
        }
    }

    private fun loadSettings(): ZenvuSettings {
        val p = ctx.getSharedPreferences(ExportEstimator.PREFS, Context.MODE_PRIVATE)
        var pid = p.getString("profileId", "") ?: ""
        if (pid.isEmpty()) {
            pid = "ZV-" + UUID.randomUUID().toString().take(8).uppercase()
            p.edit().putString("profileId", pid).apply()
        }
        val storedLang = p.getString("lang", "auto") ?: "auto"
        val normalizedLang = com.zenvu.app.shindozk.ui.theme.StudioLanguage.normalizePref(storedLang)
        val effLang = com.zenvu.app.shindozk.ui.theme.StudioLanguage.resolveEffectiveCode(normalizedLang)
        val defaultCreator = com.zenvu.app.shindozk.ui.theme.studioStringsFor(effLang).defaultCreatorName
        val defaultBio = when (effLang) {
            "pt" -> "Visualizers GPU em tempo real"
            "es" -> "Visualizadores GPU en tiempo real"
            "fr" -> "Visualiseurs GPU en temps réel"
            "de" -> "Echtzeit-GPU-Visualisierungen"
            "it" -> "Visualizzatori GPU in tempo reale"
            "nl" -> "Realtime GPU-visualisaties"
            "tr" -> "Gerçek zamanlı GPU görselleştiricileri"
            "ja" -> "リアルタイム GPU ビジュアライザー"
            "ko" -> "실시간 GPU 비주얼라이저"
            "zh" -> "实时 GPU 音频可视化"
            "ru" -> "GPU-визуализаторы в реальном времени"
            "ar" -> "مرئيات GPU في الوقت الفعلي"
            "hi" -> "रियल-टाइम GPU विज़ुअलाइज़र"
            "id" -> "Visualizer GPU waktu nyata"
            else -> "Real-time GPU visualizers"
        }

        return ZenvuSettings(
            accentIndex = p.getInt("accent", 0),
            themeMode = p.getInt("theme_mode", 0),
            previewRes = p.getInt("preview_res", 720),
            preview30Fps = p.getBoolean("preview_30fps", false),
            soundEnabled = p.getBoolean("sound", true),
            language = normalizedLang,
            profileName = p.getString("profileName", defaultCreator) ?: defaultCreator,
            profileBio = p.getString("profileBio", defaultBio) ?: defaultBio,
            profileId = pid,
            defaultAspectRatio = p.getInt("default_aspect_ratio", Config.RATIO_9_16)
                .coerceIn(0, Config.RATIO_NAMES.lastIndex),
            defaultVisualizerStyle = p.getInt("default_style", Config.STYLE_NCS)
                .coerceIn(0, Config.STYLE_NAMES.lastIndex),
            defaultPaletteIndex = p.getInt("default_palette", 0)
                .coerceIn(0, Config.PALETTE_NAMES.lastIndex),
            defaultExport1080p = p.getBoolean("default_export_1080p", false),
            defaultExportFps = if (p.getInt("default_export_fps", 30) == 60) 60 else 30,
            defaultGlowEnabled = p.getBoolean("default_glow", true),
            defaultParticlesEnabled = p.getBoolean("default_particles", true),
            defaultTimelineZoom = p.getFloat("default_timeline_zoom", 1.0f).coerceIn(0.6f, 3.0f),
            showFloatingAiButton = p.getBoolean("show_floating_ai", true),
            hapticEnabled = p.getBoolean("haptic_enabled", true),
            keepScreenOn = p.getBoolean("keep_screen_on", true),
            confirmDeleteProject = p.getBoolean("confirm_delete", true),
            autoCloudSync = p.getBoolean("auto_cloud_sync", false),
            autoPlayOnOpen = p.getBoolean("auto_play_open", false)
        )
    }

    private fun loadProjectThumbnails() {
        viewModelScope.launch(Dispatchers.IO) {
            val map = mutableMapOf<String, Bitmap>()
            for (proj in projectList) {
                ProjectStore.loadThumb(ctx, proj)?.let { bmp ->
                    map[proj.id] = bmp
                }
            }
            _uiState.update { it.copy(projectThumbs = map) }
        }
    }

    fun attachGlPreview(view: GlPreviewView?) {
        if (view != null && glPreviewRef === view) return
        glPreviewRef = view
        if (view != null) {
            view.audioEngine = audioEngine
            view.positionProvider = object : GlPreviewView.PlaybackPositionProvider {
                override fun getPlaybackPositionMs(): Long = currentPlaybackPositionMs()
                override fun isPlayingNow(): Boolean = _uiState.value.isPlaying
            }
            syncGlViewState()
        }
    }

    private fun syncGlViewState() {
        val st = _uiState.value
        val v = glPreviewRef ?: return
        v.configSnapshot = st.config.copy()
        v.customBg = st.customBgBitmap
        v.customCover = st.customCoverBitmap
        v.previewScale = when (st.settings.previewRes) {
            480 -> 0.55f
            720 -> 0.78f
            else -> 1.0f
        }
        v.maxFps = if (st.settings.preview30Fps) 30 else 60
    }

    fun refreshPreviewSnapshot() {
        viewModelScope.launch(Dispatchers.Default) {
            val snap = glPreviewRef?.captureSnapshot()
            if (snap != null) {
                _uiState.update { it.copy(previewSnapshot = snap) }
            }
        }
    }

    fun playSfx(id: Int) {
        soundFx.play(id)
    }

    // --- Projects ---

    fun createNewProject(presetIndex: Int? = null, startDemo: Boolean = false): ProjectStore.Project {
        soundFx.play(SoundFx.OPEN)
        val stSettings = _uiState.value.settings
        val proj = ProjectStore.create(ctx, projectList, stSettings.defaultAspectRatio)
        val seed = ColorUtils.resolveDynamicSeed(ctx, stSettings.accentIndex)
        val cfg = Config()
        cfg.aspectRatio = stSettings.defaultAspectRatio
        cfg.export1080p = stSettings.defaultExport1080p
        cfg.exportFps = stSettings.defaultExportFps
        if (presetIndex != null) {
            cfg.applyPreset(presetIndex, seed)
        } else {
            cfg.style = stSettings.defaultVisualizerStyle.coerceIn(0, Config.STYLE_NAMES.lastIndex)
            cfg.applyPalette(stSettings.defaultPaletteIndex.coerceIn(0, Config.PALETTE_NAMES.lastIndex), seed)
            cfg.glowEnabled = stSettings.defaultGlowEnabled
            cfg.particlesEnabled = stSettings.defaultParticlesEnabled
        }
        // Clean CapCut default: new blank project starts with NO example text/effects clutter
        if (presetIndex == null && !startDemo) {
            cfg.showText = false
            cfg.titleText = ""
            cfg.artistText = ""
            cfg.effectClips = ""
        }
        cfg.saveTo(ctx, ProjectStore.cfgPrefs(proj))
        proj.style = cfg.style
        proj.aspectRatio = cfg.aspectRatio
        proj.title = cfg.titleText
        proj.artist = cfg.artistText
        ProjectStore.save(ctx, projectList)

        openProjectInternal(proj, cfg, startDemoAfter = startDemo)
        return proj
    }

    fun openProject(proj: ProjectStore.Project) {
        soundFx.play(SoundFx.OPEN)
        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        val cfg = Config()
        cfg.loadFrom(ctx, seed, ProjectStore.cfgPrefs(proj))
        openProjectInternal(proj, cfg, startDemoAfter = false)
    }

    private fun openProjectInternal(
        proj: ProjectStore.Project,
        cfg: Config,
        startDemoAfter: Boolean
    ) {
        stopPlaybackOnly()
        audioEngine.clear()
        undoStack.clear()
        redoStack.clear()
        bgBitmapPath = ""
        centerBitmapPath = ""

        val bgBmp = decodeFileSafe(cfg.bgMediaPath, 1080)
        val centerBmp = decodeFileSafe(cfg.centerImagePath, 720)
        bgBitmapPath = cfg.bgMediaPath
        centerBitmapPath = cfg.centerImagePath

        val clips = EffectClip.parse(cfg.effectClips)
        val savedChat = AiChatStore.load(ctx, proj.id)
        val activeSession = savedChat.activeSession
        aiJob?.cancel()

        _uiState.update {
            it.copy(
                projects = projectList.toList(),
                currentProject = proj,
                config = cfg,
                isPlaying = false,
                positionMs = 0L,
                durationMs = proj.durationMs,
                trimStartMs = 0L,
                trimEndMs = proj.durationMs,
                trackTitle = if (proj.trackUri.isNotBlank() || startDemoAfter) proj.title else "",
                trackArtist = if (proj.trackUri.isNotBlank() || startDemoAfter) proj.artist else "",
                hasAudio = proj.trackUri.isNotBlank() || startDemoAfter,
                isDemo = startDemoAfter,
                analyzing = false,
                analysisProgress = 0f,
                timelinePeaks = FloatArray(AudioEngine.TIMELINE_PEAKS),
                effectClips = clips,
                activeTool = -1,
                selectedEffectIndex = -1,
                isFullscreen = false,
                canUndo = false,
                canRedo = false,
                customBgBitmap = bgBmp,
                customCoverBitmap = centerBmp,
                previewSnapshot = null,
                timelineZoom = it.settings.defaultTimelineZoom.coerceIn(0.6f, 5.0f),
                aiSessions = savedChat.sessions,
                activeAiSessionId = savedChat.activeSessionId,
                aiMessages = activeSession?.messages.orEmpty(),
                aiDraft = activeSession?.draft.orEmpty(),
                isAiThinking = false,
                aiStatusText = ""
            )
        }
        syncGlViewState()
        glPreviewRef?.resetSceneState()

        if (startDemoAfter) {
            startDemoTrack(autoPlay = true)
        } else if (proj.trackUri.isNotBlank()) {
            loadAudioUri(
                Uri.parse(proj.trackUri),
                autoPlay = _uiState.value.settings.autoPlayOnOpen,
                preserveTitles = true
            )
        }
    }

    fun closeCurrentProjectAndSave() {
        val st = _uiState.value
        val closingProj = st.currentProject ?: return
        val closingCfg = st.config.copy()
        saveCurrentProject(captureThumbnail = true)
        if (st.settings.autoCloudSync && st.authUser != null) {
            viewModelScope.launch(Dispatchers.IO) {
                cloudSyncRepository.syncProject(closingProj, closingCfg)
            }
        }
        stopPlaybackOnly()
        audioEngine.clear()
        _uiState.update {
            it.copy(
                currentProject = null,
                isPlaying = false,
                activeTool = -1,
                selectedEffectIndex = -1,
                isFullscreen = false
            )
        }
    }

    fun saveCurrentProject(captureThumbnail: Boolean = false) {
        val st = _uiState.value
        val proj = st.currentProject ?: return
        val cfg = st.config
        cfg.effectClips = EffectClip.serialize(st.effectClips)
        cfg.saveTo(ctx, ProjectStore.cfgPrefs(proj))
        cfg.save(ctx)

        proj.style = cfg.style
        proj.aspectRatio = cfg.aspectRatio
        proj.title = cfg.titleText
        proj.artist = cfg.artistText
        proj.durationMs = st.durationMs
        proj.trackUri = audioEngine.sourceUri?.toString() ?: ""
        ProjectStore.touch(projectList, proj)
        ProjectStore.save(ctx, projectList)
        persistActiveAiDraft()
        _uiState.update { it.copy(projects = projectList.toList()) }

        if (captureThumbnail) {
            val view = glPreviewRef
            if (view != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    val bmp = view.captureSnapshot()
                    if (bmp != null) {
                        ProjectStore.saveThumb(ctx, proj, bmp)
                        val loaded = ProjectStore.loadThumb(ctx, proj)
                        if (loaded != null) {
                            _uiState.update { cur ->
                                cur.copy(projectThumbs = cur.projectThumbs + (proj.id to loaded))
                            }
                        }
                    }
                }
            }
        }
    }

    fun renameProject(proj: ProjectStore.Project, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        proj.name = trimmed
        ProjectStore.touch(projectList, proj)
        ProjectStore.save(ctx, projectList)
        _uiState.update { cur ->
            cur.copy(
                projects = projectList.toList(),
                currentProject = if (cur.currentProject?.id == proj.id) proj.copy() else cur.currentProject
            )
        }
        soundFx.play(SoundFx.CHIP)
    }

    fun duplicateProject(proj: ProjectStore.Project) {
        soundFx.play(SoundFx.OPEN)
        val copyProj = ProjectStore.create(ctx, projectList, proj.aspectRatio)
        val effLang = com.zenvu.app.shindozk.ui.theme.StudioLanguage.resolveEffectiveCode(_uiState.value.settings.language)
        val copyWord = com.zenvu.app.shindozk.ui.theme.studioStringsFor(effLang).home.copySuffix
        copyProj.name = "${proj.name} ($copyWord)"
        copyProj.trackUri = proj.trackUri
        copyProj.title = proj.title
        copyProj.artist = proj.artist
        copyProj.durationMs = proj.durationMs
        copyProj.style = proj.style
        copyProj.aspectRatio = proj.aspectRatio

        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        val cfg = Config().apply { loadFrom(ctx, seed, ProjectStore.cfgPrefs(proj)) }
        cfg.saveTo(ctx, ProjectStore.cfgPrefs(copyProj))

        val thumb = ProjectStore.loadThumb(ctx, proj)
        if (thumb != null) ProjectStore.saveThumb(ctx, copyProj, thumb)
        AiChatStore.copy(ctx, proj.id, copyProj.id)

        ProjectStore.sort(projectList)
        ProjectStore.save(ctx, projectList)
        _uiState.update { cur ->
            val thumbs = if (thumb != null) cur.projectThumbs + (copyProj.id to thumb) else cur.projectThumbs
            cur.copy(projects = projectList.toList(), projectThumbs = thumbs)
        }
    }

    fun deleteProject(proj: ProjectStore.Project) {
        soundFx.play(SoundFx.DELETE)
        ProjectStore.remove(ctx, projectList, proj)
        _uiState.update { cur ->
            cur.copy(
                projects = projectList.toList(),
                projectThumbs = cur.projectThumbs - proj.id
            )
        }
    }

    // --- Audio Loading & Playback ---

    fun startDemoTrack(autoPlay: Boolean = true) {
        stopPlaybackOnly()
        audioEngine.startDemo(object : AudioEngine.Callback {
            override fun onMetadataReady(title: String, artist: String, durationMs: Long, albumArt: Bitmap?) {
                _uiState.update { cur ->
                    val nextCfg = cur.config.copy(
                        showText = true,
                        titleText = title,
                        artistText = artist
                    )
                    cur.copy(
                        config = nextCfg,
                        trackTitle = title,
                        trackArtist = artist,
                        durationMs = durationMs,
                        trimStartMs = 0L,
                        trimEndMs = durationMs,
                        hasAudio = true,
                        isDemo = true,
                        analyzing = false,
                        analysisProgress = 1f,
                        positionMs = 0L
                    )
                }
                syncGlViewState()
                saveCurrentProject(captureThumbnail = false)
            }

            override fun onTimelineUpdated(peaks: FloatArray) {
                _uiState.update { it.copy(timelinePeaks = peaks) }
            }

            override fun onAnalysisProgress(progress: Float) {}
            override fun onAnalysisDone() {}
        })
        if (autoPlay) {
            audioEngine.playDemo(0L)
            _uiState.update { it.copy(isPlaying = true) }
        }
    }

    fun loadAudioUri(uri: Uri, autoPlay: Boolean = true, preserveTitles: Boolean = false) {
        stopPlaybackOnly()
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Throwable) {
        }

        _uiState.update { it.copy(analyzing = true, analysisProgress = 0f, isDemo = false, hasAudio = true) }

        audioEngine.loadUri(ctx, uri, object : AudioEngine.Callback {
            override fun onMetadataReady(title: String, artist: String, durationMs: Long, albumArt: Bitmap?) {
                _uiState.update { cur ->
                    val shouldUpdateText = !preserveTitles ||
                        cur.config.titleText.isBlank() ||
                        cur.config.titleText.equals("ZENVU", ignoreCase = true) ||
                        cur.config.titleText.equals("Midnight Pulse", ignoreCase = true)
                    val nextCfg = if (shouldUpdateText) {
                        cur.config.copy(
                            titleText = title,
                            artistText = artist.ifBlank { "Audio Visualizer" }
                        )
                    } else cur.config

                    val coverBmp = if (nextCfg.centerImagePath.isBlank() && albumArt != null) albumArt else cur.customCoverBitmap
                    val bgBmp = if (nextCfg.bgMediaPath.isBlank() && nextCfg.useAlbumArtAsBg && albumArt != null) albumArt else cur.customBgBitmap

                    cur.copy(
                        config = nextCfg,
                        trackTitle = title,
                        trackArtist = artist,
                        durationMs = durationMs,
                        trimStartMs = 0L,
                        trimEndMs = durationMs,
                        customCoverBitmap = coverBmp,
                        customBgBitmap = bgBmp,
                        positionMs = 0L
                    )
                }
                syncGlViewState()
                saveCurrentProject(captureThumbnail = false)
            }

            override fun onTimelineUpdated(peaks: FloatArray) {
                _uiState.update { it.copy(timelinePeaks = peaks) }
            }

            override fun onAnalysisProgress(progress: Float) {
                _uiState.update { it.copy(analysisProgress = progress) }
            }

            override fun onAnalysisDone() {
                _uiState.update { it.copy(analyzing = false, analysisProgress = 1f) }
            }
        })

        prepareMediaPlayer(uri, autoPlay)
    }

    private fun prepareMediaPlayer(uri: Uri, autoPlay: Boolean) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                player?.release()
            } catch (_: Throwable) {
            }
            val mp = MediaPlayer()
            try {
                mp.setDataSource(ctx, uri)
                mp.isLooping = _uiState.value.config.loopAudio
                mp.setOnPreparedListener { ready ->
                    val dur = ready.duration.toLong().coerceAtLeast(0L)
                    if (dur > 0L) {
                        _uiState.update { cur ->
                            cur.copy(
                                durationMs = dur,
                                trimEndMs = if (cur.trimEndMs <= 0L || cur.trimEndMs > dur) dur else cur.trimEndMs
                            )
                        }
                    }
                    if (autoPlay) {
                        ready.start()
                        _uiState.update { it.copy(isPlaying = true) }
                    }
                }
                mp.setOnCompletionListener {
                    if (!_uiState.value.config.loopAudio) {
                        _uiState.update { it.copy(isPlaying = false, positionMs = _uiState.value.trimStartMs) }
                    }
                }
                mp.prepareAsync()
                player = mp
            } catch (_: Throwable) {
                try { mp.release() } catch (_: Throwable) {}
                player = null
            }
        }
    }

    fun togglePlayPause() {
        val st = _uiState.value
        if (!st.hasAudio && !st.isDemo) {
            startDemoTrack(autoPlay = true)
            soundFx.play(SoundFx.CHIP)
            return
        }
        if (st.isPlaying) {
            pausePlayback()
        } else {
            resumePlayback()
        }
    }

    fun pausePlayback() {
        if (_uiState.value.isDemo) {
            audioEngine.pauseDemo()
        } else {
            try {
                if (player?.isPlaying == true) player?.pause()
            } catch (_: Throwable) {
            }
        }
        _uiState.update { it.copy(isPlaying = false) }
        soundFx.play(SoundFx.TICK)
    }

    fun resumePlayback() {
        val st = _uiState.value
        if (st.isDemo) {
            val pos = st.positionMs.coerceIn(st.trimStartMs, max(st.trimStartMs + 100L, st.trimEndMs))
            audioEngine.playDemo(pos)
            _uiState.update { it.copy(isPlaying = true) }
        } else {
            val mp = player ?: return
            try {
                mp.isLooping = st.config.loopAudio
                if (st.positionMs < st.trimStartMs || st.positionMs >= st.trimEndMs) {
                    mp.seekTo(st.trimStartMs.toInt())
                }
                mp.start()
                _uiState.update { it.copy(isPlaying = true) }
            } catch (_: Throwable) {
            }
        }
        soundFx.play(SoundFx.CHIP)
    }

    fun seekTo(posMs: Long) {
        val st = _uiState.value
        val dur = max(1000L, st.durationMs)
        val clamped = posMs.coerceIn(0L, dur)
        if (st.isDemo) {
            audioEngine.seekDemo(clamped)
        } else {
            try {
                player?.seekTo(clamped.toInt())
            } catch (_: Throwable) {
            }
        }
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun setTrimRange(startMs: Long, endMs: Long) {
        val dur = max(1000L, _uiState.value.durationMs)
        val s = startMs.coerceIn(0L, dur - 1000L)
        val e = endMs.coerceIn(s + 1000L, dur)
        _uiState.update { it.copy(trimStartMs = s, trimEndMs = e) }
    }

    private fun currentPlaybackPositionMs(): Long {
        val st = _uiState.value
        return when {
            st.isDemo && st.isPlaying -> audioEngine.getDemoPositionMs()
            !st.isDemo && st.isPlaying -> try {
                player?.currentPosition?.toLong() ?: st.positionMs
            } catch (_: Throwable) {
                st.positionMs
            }
            else -> st.positionMs
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch(Dispatchers.Main) {
            while (isActive) {
                val st = _uiState.value
                if (st.isPlaying) {
                    val pos = currentPlaybackPositionMs()
                    val end = if (st.trimEndMs > st.trimStartMs + 500L) st.trimEndMs else st.durationMs
                    if (end > 0L && pos >= end) {
                        if (st.config.loopAudio) {
                            seekTo(st.trimStartMs)
                        } else {
                            pausePlayback()
                            seekTo(st.trimStartMs)
                        }
                    } else {
                        _uiState.update { it.copy(positionMs = pos) }
                    }
                }
                delay(33L)
            }
        }
    }

    private fun stopPlaybackOnly() {
        audioEngine.stopDemo()
        try {
            player?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
        _uiState.update { it.copy(isPlaying = false) }
    }

    // --- Config Editing & Undo/Redo ---

    fun updateConfig(recordUndo: Boolean = true, mutator: (Config) -> Unit) {
        val curCfg = _uiState.value.config
        if (recordUndo) {
            val now = System.currentTimeMillis()
            if (undoStack.isEmpty() || now - lastUndoPushAt > 420L) {
                if (undoStack.size >= 40) undoStack.removeFirst()
                undoStack.addLast(curCfg.copy())
                redoStack.clear()
                lastUndoPushAt = now
            }
        }
        val next = curCfg.copy().apply(mutator)
        _uiState.update {
            it.copy(
                config = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        syncGlViewState()
        saveCurrentProject(captureThumbnail = false)
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.config.copy())
        val clips = EffectClip.parse(prev.effectClips)
        _uiState.update {
            it.copy(
                config = prev,
                effectClips = clips,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                selectedEffectIndex = -1
            )
        }
        syncGlViewState()
        saveCurrentProject(captureThumbnail = false)
        soundFx.play(SoundFx.TICK)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.config.copy())
        val clips = EffectClip.parse(next.effectClips)
        _uiState.update {
            it.copy(
                config = next,
                effectClips = clips,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                selectedEffectIndex = -1
            )
        }
        syncGlViewState()
        saveCurrentProject(captureThumbnail = false)
        soundFx.play(SoundFx.TICK)
    }

    fun setActiveTool(tool: Int) {
        val next = if (_uiState.value.activeTool == tool) -1 else tool
        _uiState.update { it.copy(activeTool = next) }
        soundFx.play(if (next >= 0) SoundFx.SHEET_OPEN else SoundFx.SHEET_CLOSE)
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
        soundFx.play(SoundFx.CHIP)
    }

    fun adjustTimelineZoom(deltaFactor: Float) {
        _uiState.update { cur ->
            val next = (cur.timelineZoom * deltaFactor).coerceIn(0.6f, 5.0f)
            cur.copy(timelineZoom = next)
        }
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(0.6f, 5.0f)) }
    }

    fun applyVisualPreset(presetIndex: Int) {
        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        updateConfig(recordUndo = true) { cfg ->
            cfg.applyPreset(presetIndex, seed)
        }
        soundFx.play(SoundFx.SUCCESS)
    }

    fun randomizeVisualizer() {
        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        val cur = _uiState.value.config
        val stylePool = Config.STYLE_NAMES.indices.filter { it != cur.style }
        val palettePool = Config.PALETTE_NAMES.indices.filter { it != cur.paletteIndex }
        val particlePool = Config.PARTICLE_NAMES.indices.filter { it != cur.particleStyle }

        val nextStyle = stylePool.random()
        val nextPalette = palettePool.random()
        val nextParticle = particlePool.random()

        updateConfig(recordUndo = true) { cfg ->
            cfg.style = nextStyle
            cfg.applyPalette(nextPalette, seed)
            cfg.particleStyle = nextParticle
            cfg.particlesEnabled = true
            cfg.glowEnabled = true
        }
        soundFx.play(SoundFx.CHIP)
    }

    fun resetVisualizerToDefaults() {
        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        updateConfig(recordUndo = true) { cfg ->
            val keepTitle = cfg.titleText
            val keepArtist = cfg.artistText
            val keepBgPath = cfg.bgMediaPath
            val keepBgKind = cfg.bgMediaKind
            val keepCover = cfg.centerImagePath
            val keepLogo = cfg.logoPath
            val keepLogoEnabled = cfg.logoEnabled
            val keepRatio = cfg.aspectRatio
            val keepClips = cfg.effectClips

            val fresh = Config().apply { applyPalette(0, seed) }
            cfg.style = fresh.style
            cfg.paletteIndex = fresh.paletteIndex
            cfg.primaryColor = fresh.primaryColor
            cfg.secondaryColor = fresh.secondaryColor
            cfg.bgColor = fresh.bgColor
            cfg.sensitivity = fresh.sensitivity
            cfg.barThickness = fresh.barThickness
            cfg.smoothing = fresh.smoothing
            cfg.scale = fresh.scale
            cfg.verticalOffset = fresh.verticalOffset
            cfg.rotationSpeed = fresh.rotationSpeed
            cfg.barCount = fresh.barCount
            cfg.glowEnabled = fresh.glowEnabled
            cfg.glowStrength = fresh.glowStrength
            cfg.particlesEnabled = fresh.particlesEnabled
            cfg.particleStyle = fresh.particleStyle
            cfg.particleDensity = fresh.particleDensity
            cfg.particleSpeed = fresh.particleSpeed
            cfg.particleBurst = fresh.particleBurst
            cfg.bassShake = fresh.bassShake
            cfg.shakeStrength = fresh.shakeStrength
            cfg.zoomPunch = fresh.zoomPunch
            cfg.chromaticEnabled = fresh.chromaticEnabled
            cfg.chromaticStrength = fresh.chromaticStrength
            cfg.beatSensitivity = fresh.beatSensitivity
            cfg.shockwave = fresh.shockwave
            cfg.shockwaveStrength = fresh.shockwaveStrength
            cfg.colorOnBeat = fresh.colorOnBeat
            cfg.beatFlash = fresh.beatFlash
            cfg.grainEnabled = fresh.grainEnabled
            cfg.grainAmount = fresh.grainAmount

            cfg.titleText = keepTitle
            cfg.artistText = keepArtist
            cfg.bgMediaPath = keepBgPath
            cfg.bgMediaKind = keepBgKind
            cfg.centerImagePath = keepCover
            cfg.logoPath = keepLogo
            cfg.logoEnabled = keepLogoEnabled
            cfg.aspectRatio = keepRatio
            cfg.effectClips = keepClips
        }
        soundFx.play(SoundFx.TICK)
    }

    fun applyEffectCombo(comboIndex: Int) {
        val st = _uiState.value
        val dur = max(4000L, st.durationMs)
        val pos = st.positionMs.coerceIn(0L, dur - 500L)
        val spanEnd = min(dur, pos + 4000L)

        val nextClips = st.effectClips.toMutableList()
        when (comboIndex) {
            0 -> {
                nextClips.add(EffectClip(EffectClip.ZOOM, 0L, dur, intensity = 0.30f))
                nextClips.add(EffectClip(EffectClip.SHAKE, 0L, dur, intensity = 0.30f))
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_SPARKS
                    cfg.particleBurst = true
                    cfg.particleDensity = 0.30f
                    cfg.bassShake = true
                    cfg.shakeStrength = 0.30f
                    cfg.zoomPunch = 0.30f
                    cfg.shockwave = true
                    cfg.shockwaveStrength = 0.30f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.30f
                    cfg.beatFlash = true
                    cfg.grainEnabled = false
                    cfg.effectClips = serialized
                }
                _uiState.update { it.copy(effectClips = nextClips, selectedEffectIndex = nextClips.lastIndex) }
            }
            1 -> {
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_BOKEH
                    cfg.particleBurst = false
                    cfg.particleDensity = 0.30f
                    cfg.bassShake = false
                    cfg.zoomPunch = 0.30f
                    cfg.shockwave = false
                    cfg.chromaticEnabled = false
                    cfg.beatFlash = false
                    cfg.grainEnabled = true
                    cfg.grainAmount = 0.30f
                    cfg.effectClips = serialized
                }
            }
            2 -> {
                nextClips.add(EffectClip(EffectClip.GLITCH, 0L, dur, intensity = 0.30f))
                nextClips.add(EffectClip(EffectClip.CHROMA, 0L, dur, intensity = 0.30f))
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_STARS
                    cfg.particleBurst = true
                    cfg.particleDensity = 0.30f
                    cfg.bassShake = true
                    cfg.shakeStrength = 0.30f
                    cfg.zoomPunch = 0.30f
                    cfg.shockwave = true
                    cfg.shockwaveStrength = 0.30f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.30f
                    cfg.beatFlash = false
                    cfg.grainEnabled = true
                    cfg.grainAmount = 0.30f
                    cfg.effectClips = serialized
                }
                _uiState.update { it.copy(effectClips = nextClips, selectedEffectIndex = nextClips.lastIndex) }
            }
        }
        soundFx.play(SoundFx.SUCCESS)
    }

    fun getCacheSizeBytes(): Long = folderSize(ctx.cacheDir)

    fun getAiChatsSizeBytes(): Long = AiChatStore.totalSizeBytes(ctx)

    fun getAiChatsSessionCount(): Int = AiChatStore.totalSessionCount(ctx)

    fun getProjectsStorageBytes(): Long {
        var total = 0L
        try {
            val prefsDir = File(ctx.applicationInfo.dataDir, "shared_prefs")
            prefsDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("zenvu_proj_") || f.name == "zenvu_projects.xml") {
                    total += f.length()
                }
            }
            ctx.filesDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("thumb_") || f.name.startsWith("zenvu_media")) {
                    total += folderSize(f)
                }
            }
        } catch (_: Throwable) {
        }
        return total
    }

    fun clearAllAiChats(): Long {
        val freed = AiChatStore.clearAll(ctx)
        _uiState.update {
            it.copy(
                aiSessions = emptyList(),
                activeAiSessionId = "",
                aiMessages = emptyList(),
                aiDraft = ""
            )
        }
        soundFx.play(SoundFx.DELETE)
        return freed
    }

    fun clearAppCache(): Long {
        val before = folderSize(ctx.cacheDir)
        try {
            ctx.cacheDir.listFiles()?.forEach { child ->
                if (child.name != "zenvu_sfx") {
                    child.deleteRecursively()
                }
            }
        } catch (_: Throwable) {
        }
        val after = folderSize(ctx.cacheDir)
        soundFx.play(SoundFx.DELETE)
        return (before - after).coerceAtLeast(0L)
    }

    private fun folderSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        var total = 0L
        file.listFiles()?.forEach { total += folderSize(it) }
        return total
    }

    // --- Effect Clips (CapCut Multi-Track) ---

    fun addEffectClip(type: Int, fullTrack: Boolean = true) {
        val st = _uiState.value
        val dur = max(4000L, st.durationMs)
        val start = if (fullTrack) 0L else st.positionMs.coerceIn(0L, dur - 500L)
        val end = dur

        val nextList = st.effectClips.toMutableList()
        nextList.add(EffectClip(type, start, max(start + 450L, end), intensity = 0.30f))
        val serialized = EffectClip.serialize(nextList)

        updateConfig(recordUndo = true) { cfg ->
            cfg.effectClips = serialized
        }
        _uiState.update { it.copy(effectClips = nextList, selectedEffectIndex = nextList.lastIndex) }
        soundFx.play(SoundFx.SUCCESS)
    }

    fun selectEffectClip(index: Int) {
        _uiState.update { it.copy(selectedEffectIndex = index) }
        if (index >= 0) soundFx.play(SoundFx.TICK)
    }

    fun updateEffectClips(
        updated: List<EffectClip>,
        selectedIndex: Int = _uiState.value.selectedEffectIndex,
        recordUndo: Boolean = false
    ) {
        val serialized = EffectClip.serialize(updated)
        updateConfig(recordUndo = recordUndo) { cfg ->
            cfg.effectClips = serialized
        }
        _uiState.update { it.copy(effectClips = updated.toList(), selectedEffectIndex = selectedIndex) }
    }

    fun splitSelectedEffectAtPlayhead() {
        val st = _uiState.value
        val idx = st.selectedEffectIndex
        if (idx !in st.effectClips.indices) return
        val clip = st.effectClips[idx]
        val pos = st.positionMs
        if (pos <= clip.startMs + 300L || pos >= clip.endMs - 300L) return

        val next = st.effectClips.toMutableList()
        val oldEnd = clip.endMs
        next[idx] = clip.copy(endMs = pos)
        next.add(idx + 1, clip.copy(startMs = pos, endMs = oldEnd))
        updateEffectClips(next, selectedIndex = idx + 1, recordUndo = true)
        soundFx.play(SoundFx.CHIP)
    }

    fun duplicateSelectedEffect() {
        val st = _uiState.value
        val idx = st.selectedEffectIndex
        if (idx !in st.effectClips.indices) return
        val clip = st.effectClips[idx]
        val dur = max(4000L, st.durationMs)
        val len = (clip.endMs - clip.startMs).coerceAtLeast(500L)
        val newStart = clip.endMs.coerceAtMost(dur - 400L)
        val newEnd = min(dur, newStart + len)
        val next = st.effectClips.toMutableList().apply {
            add(clip.copy(startMs = newStart, endMs = max(newStart + 400L, newEnd)))
        }
        updateEffectClips(next, selectedIndex = next.lastIndex, recordUndo = true)
        soundFx.play(SoundFx.CHIP)
    }

    fun deleteSelectedEffect() {
        val st = _uiState.value
        val idx = st.selectedEffectIndex
        if (idx !in st.effectClips.indices) return
        val next = st.effectClips.toMutableList().apply { removeAt(idx) }
        updateEffectClips(next, selectedIndex = -1, recordUndo = true)
        soundFx.play(SoundFx.DELETE)
    }

    // --- Media Imports ---

    fun importBackgroundImage(uri: Uri) {
        copyStreamToInternal(uri, "backgrounds", "bg_${System.currentTimeMillis()}.jpg") { file ->
            if (file != null) {
                val bmp = decodeFileSafe(file.absolutePath, 1080)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.bgMediaKind = Config.BG_MEDIA_NONE
                    cfg.bgMediaPath = file.absolutePath
                    cfg.useBgImage = true
                }
                _uiState.update { it.copy(customBgBitmap = bmp) }
                syncGlViewState()
                soundFx.play(SoundFx.SUCCESS)
            }
        }
    }

    fun importBackgroundVideoOrGif(uri: Uri, isVideo: Boolean) {
        val ext = if (isVideo) "mp4" else "gif"
        copyStreamToInternal(uri, "backgrounds", "bg_media_${System.currentTimeMillis()}.$ext") { file ->
            if (file != null) {
                updateConfig(recordUndo = true) { cfg ->
                    cfg.bgMediaKind = if (isVideo) Config.BG_MEDIA_VIDEO else Config.BG_MEDIA_GIF
                    cfg.bgMediaPath = file.absolutePath
                    cfg.useBgImage = true
                }
                _uiState.update { it.copy(customBgBitmap = null) }
                syncGlViewState()
                soundFx.play(SoundFx.SUCCESS)
            }
        }
    }

    fun clearBackgroundMedia() {
        val albumBg = if (_uiState.value.config.useAlbumArtAsBg) audioEngine.albumArt else null
        updateConfig(recordUndo = true) { cfg ->
            cfg.bgMediaKind = Config.BG_MEDIA_NONE
            cfg.bgMediaPath = ""
        }
        _uiState.update { it.copy(customBgBitmap = albumBg) }
        syncGlViewState()
        soundFx.play(SoundFx.DELETE)
    }

    fun importCenterCover(uri: Uri) {
        copyStreamToInternal(uri, "centers", "center_${System.currentTimeMillis()}.png") { file ->
            if (file != null) {
                val bmp = decodeFileSafe(file.absolutePath, 720)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.centerImagePath = file.absolutePath
                    cfg.showCenterCover = true
                }
                _uiState.update { it.copy(customCoverBitmap = bmp) }
                syncGlViewState()
                soundFx.play(SoundFx.SUCCESS)
            }
        }
    }

    fun clearCenterCover() {
        val albumCover = audioEngine.albumArt
        updateConfig(recordUndo = true) { cfg ->
            cfg.centerImagePath = ""
        }
        _uiState.update { it.copy(customCoverBitmap = albumCover) }
        syncGlViewState()
        soundFx.play(SoundFx.DELETE)
    }

    fun importLogoWatermark(uri: Uri) {
        copyStreamToInternal(uri, "logos", "logo_${System.currentTimeMillis()}.png") { file ->
            if (file != null) {
                updateConfig(recordUndo = true) { cfg ->
                    cfg.logoPath = file.absolutePath
                    cfg.logoEnabled = true
                }
                syncGlViewState()
                soundFx.play(SoundFx.SUCCESS)
            }
        }
    }

    fun clearLogoWatermark() {
        updateConfig(recordUndo = true) { cfg ->
            cfg.logoPath = ""
            cfg.logoEnabled = false
        }
        syncGlViewState()
        soundFx.play(SoundFx.DELETE)
    }

    private fun copyStreamToInternal(uri: Uri, folder: String, filename: String, onDone: (File?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var outFile: File? = null
            try {
                val dir = File(ctx.filesDir, folder)
                if (!dir.exists()) dir.mkdirs()
                val dest = File(dir, filename)
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
                if (dest.exists() && dest.length() > 0L) {
                    outFile = dest
                }
            } catch (_: Throwable) {
                outFile = null
            }
            withContext(Dispatchers.Main) {
                onDone(outFile)
            }
        }
    }

    private fun decodeFileSafe(path: String, maxDim: Int): Bitmap? {
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.exists()) return null
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            while (max(opts.outWidth, opts.outHeight) / sample > maxDim) sample *= 2
            opts.inJustDecodeBounds = false
            opts.inSampleSize = sample
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Throwable) {
            null
        }
    }

    // --- MediaStore Audio Query ---

    fun loadDeviceAudioLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(loadingAudioLibrary = true) }
            val result = mutableListOf<AudioMediaItem>()
            try {
                val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                val projection = arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DURATION
                )
                val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
                val sort = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                ctx.contentResolver.query(uri, projection, selection, null, sort)?.use { c ->
                    val idIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    while (c.moveToNext() && result.size < 160) {
                        val dur = c.getLong(durIdx)
                        if (dur < 2000L) continue
                        val id = c.getLong(idIdx)
                        val title = c.getString(titleIdx)?.trim().orEmpty().ifBlank { "Faixa de Áudio" }
                        val artistRaw = c.getString(artistIdx)?.trim().orEmpty()
                        val artist = if (artistRaw == "<unknown>") "Artista desconhecido" else artistRaw
                        val contentUri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString())
                        result.add(AudioMediaItem(contentUri, title, artist, dur))
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {
            }
            _uiState.update { it.copy(audioItems = result, loadingAudioLibrary = false) }
        }
    }

    // --- Export Service ---

    fun startExport(durationCapMs: Long) {
        saveCurrentProject(captureThumbnail = true)
        val st = _uiState.value
        val proj = st.currentProject
        val cfg = st.config
        val startMs = if (st.trimStartMs > 0L) st.trimStartMs else 0L
        val trimSpan = if (st.trimEndMs > startMs) st.trimEndMs - startMs else st.durationMs
        val maxMs = if (durationCapMs > 0L) min(durationCapMs, max(3000L, trimSpan)) else max(3000L, trimSpan)

        val intent = Intent(ctx, ExportService::class.java).apply {
            action = ExportService.ACTION_START
            putExtra(ExportService.EXTRA_CFG_PREFS, if (proj != null) ProjectStore.cfgPrefs(proj) else "")
            putExtra(ExportService.EXTRA_TRACK, audioEngine.sourceUri?.toString())
            putExtra(ExportService.EXTRA_MAX_MS, maxMs)
            putExtra(ExportService.EXTRA_START_MS, startMs)
            putExtra(ExportService.EXTRA_BG_PATH, cfg.bgMediaPath)
            putExtra(ExportService.EXTRA_PROJECT, proj?.id.orEmpty())
        }
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
        soundFx.play(SoundFx.EXPORT)
    }

    fun cancelExport() {
        val intent = Intent(ctx, ExportService::class.java).apply {
            action = ExportService.ACTION_CANCEL
        }
        ctx.startService(intent)
        soundFx.play(SoundFx.DELETE)
    }

    fun resetExportState() {
        ExportService.resetCompletedState()
    }

    // --- Settings & Profile ---

    fun updateSettings(mutator: (ZenvuSettings) -> ZenvuSettings) {
        val next = mutator(_uiState.value.settings)
        soundFx.enabled = next.soundEnabled
        val p = ctx.getSharedPreferences(ExportEstimator.PREFS, Context.MODE_PRIVATE).edit()
        p.putInt("accent", next.accentIndex)
        p.putInt("theme_mode", next.themeMode)
        p.putInt("preview_res", next.previewRes)
        p.putBoolean("preview_30fps", next.preview30Fps)
        p.putBoolean("sound", next.soundEnabled)
        p.putString("lang", next.language)
        p.putString("profileName", next.profileName)
        p.putString("profileBio", next.profileBio)
        p.putString("profileId", next.profileId)
        p.putInt("default_aspect_ratio", next.defaultAspectRatio)
        p.putInt("default_style", next.defaultVisualizerStyle)
        p.putInt("default_palette", next.defaultPaletteIndex)
        p.putBoolean("default_export_1080p", next.defaultExport1080p)
        p.putInt("default_export_fps", next.defaultExportFps)
        p.putBoolean("default_glow", next.defaultGlowEnabled)
        p.putBoolean("default_particles", next.defaultParticlesEnabled)
        p.putFloat("default_timeline_zoom", next.defaultTimelineZoom)
        p.putBoolean("show_floating_ai", next.showFloatingAiButton)
        p.putBoolean("haptic_enabled", next.hapticEnabled)
        p.putBoolean("keep_screen_on", next.keepScreenOn)
        p.putBoolean("confirm_delete", next.confirmDeleteProject)
        p.putBoolean("auto_cloud_sync", next.autoCloudSync)
        p.putBoolean("auto_play_open", next.autoPlayOnOpen)
        p.apply()

        _uiState.update { it.copy(settings = next) }
        syncGlViewState()
    }

    fun resetSettingsToDefaults() {
        val cur = _uiState.value.settings
        updateSettings {
            ZenvuSettings(
                profileName = cur.profileName,
                profileBio = cur.profileBio,
                profileId = cur.profileId,
                language = cur.language
            )
        }
        soundFx.play(SoundFx.CHIP)
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        cloudObserverJob?.cancel()
        aiJob?.cancel()
        stopPlaybackOnly()
        audioEngine.release()
        soundFx.release()
    }
}

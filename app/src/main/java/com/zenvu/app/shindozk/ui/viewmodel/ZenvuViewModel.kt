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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val accentIndex: Int = 0, // 0 = Material You (Dinâmico)
    val themeMode: Int = 0,   // 0 = Sistema, 1 = Escuro, 2 = Claro
    val previewRes: Int = 720,
    val preview30Fps: Boolean = false,
    val soundEnabled: Boolean = true,
    val language: String = "Português (BR)",
    val profileName: String = "Criador Zenvu",
    val profileBio: String = "Visualizers GPU em tempo real",
    val profileId: String = ""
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
    val trackTitle: String = "Sem áudio",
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
    val timelineZoom: Float = 1f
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

    private val _uiState = MutableStateFlow(ZenvuUiState())
    val uiState: StateFlow<ZenvuUiState> = _uiState.asStateFlow()

    val exportSnapshot: StateFlow<ExportProgressSnapshot> = ExportService.snapshot

    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null
    private val undoStack = ArrayDeque<Config>()
    private val redoStack = ArrayDeque<Config>()
    private var lastUndoPushAt = 0L

    private var glPreviewRef: GlPreviewView? = null
    private var bgBitmapPath: String = ""
    private var centerBitmapPath: String = ""
    private var projectList = mutableListOf<ProjectStore.Project>()

    init {
        val loadedSettings = loadSettings()
        soundFx.enabled = loadedSettings.soundEnabled
        projectList = ProjectStore.load(ctx)

        val gpuRaw = GpuInfo.renderer().ifBlank { "OpenGL ES 3.0" }
        _uiState.update {
            it.copy(
                projects = projectList.toList(),
                settings = loadedSettings,
                gpuLabel = gpuRaw
            )
        }
        loadProjectThumbnails()
        startTicker()
    }

    private fun loadSettings(): ZenvuSettings {
        val p = ctx.getSharedPreferences(ExportEstimator.PREFS, Context.MODE_PRIVATE)
        var pid = p.getString("profileId", "") ?: ""
        if (pid.isEmpty()) {
            pid = "ZV-" + UUID.randomUUID().toString().take(8).uppercase()
            p.edit().putString("profileId", pid).apply()
        }
        return ZenvuSettings(
            accentIndex = p.getInt("accent", 0),
            themeMode = p.getInt("theme_mode", 0),
            previewRes = p.getInt("preview_res", 720),
            preview30Fps = p.getBoolean("preview_30fps", false),
            soundEnabled = p.getBoolean("sound", true),
            language = p.getString("lang", "Português (BR)") ?: "Português (BR)",
            profileName = p.getString("profileName", "Criador Zenvu") ?: "Criador Zenvu",
            profileBio = p.getString("profileBio", "Visualizers GPU em tempo real") ?: "Visualizers GPU em tempo real",
            profileId = pid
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
        val proj = ProjectStore.create(ctx, projectList)
        val seed = ColorUtils.resolveDynamicSeed(ctx, _uiState.value.settings.accentIndex)
        val cfg = Config()
        if (presetIndex != null) {
            cfg.applyPreset(presetIndex, seed)
        } else {
            cfg.applyPalette(0, seed)
        }
        cfg.saveTo(ctx, ProjectStore.cfgPrefs(proj))
        proj.style = cfg.style
        proj.aspectRatio = cfg.aspectRatio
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
                trackTitle = proj.title.ifBlank { cfg.titleText },
                trackArtist = proj.artist.ifBlank { cfg.artistText },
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
                customCoverBitmap = centerBmp
            )
        }
        syncGlViewState()
        glPreviewRef?.resetSceneState()

        if (startDemoAfter) {
            startDemoTrack(autoPlay = true)
        } else if (proj.trackUri.isNotBlank()) {
            loadAudioUri(Uri.parse(proj.trackUri), autoPlay = false, preserveTitles = true)
        }
    }

    fun closeCurrentProjectAndSave() {
        val proj = _uiState.value.currentProject ?: return
        saveCurrentProject(captureThumbnail = true)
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
        copyProj.name = "${proj.name} (cópia)"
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
                    val nextCfg = cur.config.copy(titleText = title, artistText = artist)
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
                // Drop Intenso
                nextClips.add(EffectClip(EffectClip.ZOOM, pos, max(pos + 600L, spanEnd)))
                nextClips.add(EffectClip(EffectClip.SHAKE, pos, max(pos + 600L, spanEnd)))
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_SPARKS
                    cfg.particleBurst = true
                    cfg.bassShake = true
                    cfg.shakeStrength = 0.90f
                    cfg.zoomPunch = 1.0f
                    cfg.shockwave = true
                    cfg.shockwaveStrength = 0.95f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.65f
                    cfg.beatFlash = true
                    cfg.grainEnabled = false
                    cfg.effectClips = serialized
                }
                _uiState.update { it.copy(effectClips = nextClips, selectedEffectIndex = nextClips.lastIndex) }
            }
            1 -> {
                // Clean Lo-Fi
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_BOKEH
                    cfg.particleBurst = false
                    cfg.bassShake = false
                    cfg.zoomPunch = 0.25f
                    cfg.shockwave = false
                    cfg.chromaticEnabled = false
                    cfg.beatFlash = false
                    cfg.grainEnabled = true
                    cfg.grainAmount = 0.35f
                    cfg.effectClips = serialized
                }
            }
            2 -> {
                // Glitch Club
                nextClips.add(EffectClip(EffectClip.GLITCH, pos, max(pos + 600L, spanEnd)))
                nextClips.add(EffectClip(EffectClip.CHROMA, pos, max(pos + 600L, spanEnd)))
                val serialized = EffectClip.serialize(nextClips)
                updateConfig(recordUndo = true) { cfg ->
                    cfg.particlesEnabled = true
                    cfg.particleStyle = Config.PARTICLE_STARS
                    cfg.particleBurst = true
                    cfg.bassShake = true
                    cfg.shakeStrength = 0.70f
                    cfg.zoomPunch = 0.80f
                    cfg.shockwave = true
                    cfg.shockwaveStrength = 0.80f
                    cfg.chromaticEnabled = true
                    cfg.chromaticStrength = 0.95f
                    cfg.beatFlash = false
                    cfg.grainEnabled = true
                    cfg.grainAmount = 0.25f
                    cfg.effectClips = serialized
                }
                _uiState.update { it.copy(effectClips = nextClips, selectedEffectIndex = nextClips.lastIndex) }
            }
        }
        soundFx.play(SoundFx.SUCCESS)
    }

    fun getCacheSizeBytes(): Long = folderSize(ctx.cacheDir)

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

    fun addEffectClip(type: Int, fullTrack: Boolean = false) {
        val st = _uiState.value
        val dur = max(4000L, st.durationMs)
        val pos = st.positionMs.coerceIn(0L, dur - 500L)
        val start = if (fullTrack) 0L else pos
        val end = if (fullTrack) dur else min(dur, pos + 2500L)

        val nextList = st.effectClips.toMutableList()
        nextList.add(EffectClip(type, start, max(start + 450L, end)))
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

    fun updateEffectClips(updated: List<EffectClip>, selectedIndex: Int = _uiState.value.selectedEffectIndex, recordUndo: Boolean = false) {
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
        next.add(idx + 1, EffectClip(clip.type, pos, oldEnd))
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
            add(EffectClip(clip.type, newStart, max(newStart + 400L, newEnd)))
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

    // --- Media Imports (Zero broad storage permissions via PickVisualMedia / OpenDocument) ---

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
        p.apply()

        _uiState.update { it.copy(settings = next) }
        syncGlViewState()
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        stopPlaybackOnly()
        audioEngine.release()
        soundFx.release()
    }
}

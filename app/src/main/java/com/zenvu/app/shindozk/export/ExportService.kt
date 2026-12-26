package com.zenvu.app.shindozk.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.core.AudioEngine
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class ExportRunState {
    IDLE, RUNNING, DONE, ERROR
}

data class ExportProgressSnapshot(
    val state: ExportRunState = ExportRunState.IDLE,
    val percent: Int = 0,
    val status: String = "",
    val uri: Uri? = null,
    val displayPath: String = "",
    val startedAtMs: Long = 0L,
    val elapsedMs: Long = 0L,
    val runningMaxMs: Long = 0L,
    val runningFps: Int = 30,
    val running1080p: Boolean = false,
    val projectId: String = ""
)

/**
 * Serviço em primeiro plano (`mediaProcessing`) que executa a renderização MP4
 * via OpenGL ES 3.0 em background com notificação de progresso e StateFlow observável.
 */
class ExportService : Service() {

    companion object {
        const val ACTION_START = "com.zenvu.app.shindozk.export.START"
        const val ACTION_CANCEL = "com.zenvu.app.shindozk.export.CANCEL"

        const val EXTRA_CFG_PREFS = "cfgPrefs"
        const val EXTRA_TRACK = "track"
        const val EXTRA_MAX_MS = "maxMs"
        const val EXTRA_BG_PATH = "bgPath"
        const val EXTRA_START_MS = "startMs"
        const val EXTRA_PROJECT = "projectId"

        private const val CHANNEL = "zenvu_export"
        private const val NOTIF_ID = 42

        private val _snapshot = MutableStateFlow(ExportProgressSnapshot())
        val snapshot: StateFlow<ExportProgressSnapshot> = _snapshot.asStateFlow()

        fun resetCompletedState() {
            val cur = _snapshot.value
            if (cur.state == ExportRunState.DONE || cur.state == ExportRunState.ERROR) {
                _snapshot.value = ExportProgressSnapshot()
            }
        }
    }

    private var nm: NotificationManager? = null
    private var exporter: VideoExporter? = null
    private var audio: AudioEngine? = null
    @Volatile private var cancelled = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val ch = NotificationChannel(CHANNEL, "Exportação de vídeo", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Progresso da renderização dos vídeos do Zenvu"
            setShowBadge(false)
        }
        nm?.createNotificationChannel(ch)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY

        if (ACTION_CANCEL == intent.action) {
            cancelled = true
            exporter?.cancel()
            val cur = _snapshot.value
            _snapshot.value = cur.copy(status = "Cancelando…")
            postProgress(cur.percent, "Cancelando…")
            return START_NOT_STICKY
        }

        val cfgPrefs = intent.getStringExtra(EXTRA_CFG_PREFS).orEmpty()
        val track = intent.getStringExtra(EXTRA_TRACK)
        val maxMs = intent.getLongExtra(EXTRA_MAX_MS, 15_000L)
        val bgPath = intent.getStringExtra(EXTRA_BG_PATH)
        val startMs = intent.getLongExtra(EXTRA_START_MS, 0L)
        val projectId = intent.getStringExtra(EXTRA_PROJECT).orEmpty()

        cancelled = false
        val startNow = SystemClock.elapsedRealtime()
        _snapshot.value = ExportProgressSnapshot(
            state = ExportRunState.RUNNING,
            percent = 0,
            status = "Preparando…",
            startedAtMs = startNow,
            runningMaxMs = maxMs,
            projectId = projectId
        )

        startForeground(NOTIF_ID, buildNotification(0, "Preparando…", true, projectId))

        Thread({
            runExport(cfgPrefs, track, maxMs, bgPath, startMs, projectId)
        }, "zenvu-export").start()
        return START_NOT_STICKY
    }

    private fun runExport(
        cfgPrefs: String,
        track: String?,
        maxMs: Long,
        bgPath: String?,
        startMs: Long,
        projectId: String
    ) {
        try {
            val seed = ColorUtils.resolveDynamicSeed(this, 0)
            val cfg = Config()
            if (cfgPrefs.isNotEmpty()) {
                cfg.loadFrom(this, seed, cfgPrefs)
            } else {
                cfg.load(this, seed)
            }

            _snapshot.value = _snapshot.value.copy(
                runningMaxMs = maxMs,
                runningFps = if (cfg.exportFps == 60) 60 else 30,
                running1080p = cfg.export1080p
            )

            val eng = AudioEngine()
            audio = eng
            if (track.isNullOrEmpty()) {
                eng.startDemo(null)
            } else {
                val analyzed = CountDownLatch(1)
                eng.loadUri(this, Uri.parse(track), object : AudioEngine.Callback {
                    override fun onMetadataReady(title: String, artist: String, durationMs: Long, albumArt: Bitmap?) {}
                    override fun onTimelineUpdated(peaks: FloatArray) {}
                    override fun onAnalysisProgress(progress: Float) {
                        val pct = (progress.coerceIn(0f, 1f) * 4f).roundToInt()
                        val msg = "Analisando áudio… ${(progress * 100f).roundToInt()}%"
                        _snapshot.value = _snapshot.value.copy(percent = pct, status = msg)
                        postProgress(pct, msg, projectId)
                    }

                    override fun onAnalysisDone() {
                        analyzed.countDown()
                    }
                })
                while (!analyzed.await(500, TimeUnit.MILLISECONDS)) {
                    if (cancelled) break
                }
            }
            if (cancelled) {
                finishCancelled()
                return
            }

            val bg: Bitmap? = decodeSampledBitmap(bgPath, 1920)
            val centerIsGif = cfg.centerImagePath.lowercase(Locale.US).endsWith(".gif")
            val customCover: Bitmap? = if (!centerIsGif && cfg.centerImagePath.isNotEmpty()) {
                decodeSampledBitmap(cfg.centerImagePath, 1080)
            } else null

            if (eng.title.trim().isNotEmpty() &&
                (cfg.titleText.trim().isEmpty() || cfg.titleText.trim().equals("ZENVU", ignoreCase = true))
            ) {
                cfg.titleText = eng.title
            }
            if (eng.artist.trim().isNotEmpty() &&
                (cfg.artistText.trim().isEmpty() || cfg.artistText.trim().equals("Audio Visualizer", ignoreCase = true))
            ) {
                cfg.artistText = eng.artist
            }

            val vidExp = VideoExporter()
            exporter = vidExp
            val done = CountDownLatch(1)

            try {
                vidExp.exportAsync(this, eng, cfg, bg, customCover, maxMs, startMs, object : VideoExporter.Callback {
                    private var lastNotified = -1
                    override fun onProgress(percent: Int, status: String) {
                        val pct = 4 + (percent * 0.96f).roundToInt()
                        _snapshot.value = _snapshot.value.copy(percent = pct, status = status)
                        if (pct != lastNotified) {
                            lastNotified = pct
                            postProgress(pct, status, projectId)
                        }
                    }

                    override fun onComplete(savedUri: Uri?, displayPath: String) {
                        val elapsed = if (_snapshot.value.startedAtMs > 0L) {
                            SystemClock.elapsedRealtime() - _snapshot.value.startedAtMs
                        } else 0L
                        _snapshot.value = _snapshot.value.copy(
                            state = ExportRunState.DONE,
                            percent = 100,
                            status = "Vídeo exportado",
                            uri = savedUri,
                            displayPath = displayPath,
                            elapsedMs = elapsed
                        )
                        showFinalNotification(savedUri, displayPath, true)
                        done.countDown()
                    }

                    override fun onError(message: String) {
                        _snapshot.value = _snapshot.value.copy(
                            state = ExportRunState.ERROR,
                            status = message
                        )
                        if (!cancelled) showFinalNotification(null, message, false)
                        done.countDown()
                    }
                })
                done.await()
            } finally {
                if (bg != null && !bg.isRecycled) bg.recycle()
                if (customCover != null && !customCover.isRecycled) customCover.recycle()
            }
        } catch (t: Throwable) {
            val msg = t.message ?: "Erro inesperado."
            _snapshot.value = _snapshot.value.copy(state = ExportRunState.ERROR, status = msg)
        } finally {
            audio?.release()
            audio = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun decodeSampledBitmap(path: String?, maxSide: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val file = File(path)
            if (!file.exists() || !file.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val srcMax = maxOf(bounds.outWidth, bounds.outHeight)
            if (srcMax <= 0) return null
            var sample = 1
            while (srcMax / sample > maxSide * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun finishCancelled() {
        _snapshot.value = _snapshot.value.copy(
            state = ExportRunState.ERROR,
            percent = 0,
            status = "Exportação cancelada"
        )
        postProgress(0, "Cancelada")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun postProgress(pct: Int, status: String, projectId: String = _snapshot.value.projectId) {
        try {
            nm?.notify(NOTIF_ID, buildNotification(pct, status, true, projectId))
        } catch (_: Throwable) {
        }
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(pct: Int, status: String, ongoing: Boolean, projectId: String): Notification {
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (ongoing) {
                putExtra(MainActivity.EXTRA_OPEN_EXPORT, true)
                putExtra(MainActivity.EXTRA_PROJECT_ID, projectId)
            }
        }
        val contentPi = PendingIntent.getActivity(
            this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = Intent(this, ExportService::class.java).setAction(ACTION_CANCEL)
        val cancelPi = PendingIntent.getService(
            this, 2, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        b.setContentTitle(if (ongoing) "Exportando vídeo (OpenGL ES 3.0)" else "Zenvu")
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_stat_zenvu)
            .setContentIntent(contentPi)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setProgress(100, pct.coerceIn(0, 100), false)
        if (ongoing) {
            b.addAction(
                Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Cancelar", cancelPi).build()
            )
        }
        return b.build()
    }

    @Suppress("DEPRECATION")
    private fun showFinalNotification(uri: Uri?, text: String, success: Boolean) {
        try {
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
            b.setContentTitle(if (success) "Vídeo exportado" else "Exportação encerrada")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_stat_zenvu)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)

            val open = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            b.setContentIntent(
                PendingIntent.getActivity(this, 3, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            if (success && uri != null) {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val sharePi = PendingIntent.getActivity(
                    this, 4, Intent.createChooser(share, "Compartilhar vídeo"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                b.addAction(Notification.Action.Builder(android.R.drawable.ic_menu_share, "Compartilhar", sharePi).build())
            }
            nm?.notify(NOTIF_ID + 1, b.build())
        } catch (_: Throwable) {
        }
    }
}

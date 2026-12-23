package com.zenvu.app.shindozk.export;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;

import com.zenvu.app.shindozk.R;
import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.ui.MainActivity;
import com.zenvu.app.shindozk.ui.components.Theme;

import java.util.concurrent.CountDownLatch;

/**
 * Serviço em primeiro plano que renderiza o vídeo mesmo com a folha de exportação
 * fechada, mostrando o progresso em uma notificação.
 */
public final class ExportService extends Service {

    public static final String ACTION_START = "com.zenvu.app.shindozk.export.START";
    public static final String ACTION_CANCEL = "com.zenvu.app.shindozk.export.CANCEL";

    public static final String EXTRA_CFG_PREFS = "cfgPrefs";
    public static final String EXTRA_TRACK = "track";
    public static final String EXTRA_MAX_MS = "maxMs";
    public static final String EXTRA_BG_PATH = "bgPath";
    public static final String EXTRA_START_MS = "startMs";
    public static final String EXTRA_PROJECT = "projectId";

    public static final int STATE_IDLE = 0;
    public static final int STATE_RUNNING = 1;
    public static final int STATE_DONE = 2;
    public static final int STATE_ERROR = 3;

    public interface Listener {
        void onProgress(int pct, String status);
        void onDone(Uri uri, String path);
        void onError(String message);
    }

    // Estado observável (a folha de exportação se conecta quando aberta)
    public static volatile Listener listener;
    public static volatile int state = STATE_IDLE;
    public static volatile int lastPct = 0;
    public static volatile String lastStatus = "";
    public static volatile Uri lastUri;
    public static volatile String lastPath = "";
    public static volatile long startedAt = 0;
    public static volatile long lastElapsedMs = 0;

    static final String CHANNEL = "zenvu_export";
    static final int NOTIF_ID = 42;

    NotificationManager nm;
    VideoExporter exporter;
    AudioEngine audio;
    boolean cancelled = false;
    static volatile String exportProjectId = "";
    // Parâmetros da exportação em andamento (a folha reaberta mostra os valores reais)
    public static volatile long runningMaxMs = 0;
    public static volatile int runningFps = 30;
    public static volatile boolean running1080p = false;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createChannel();
    }

    void createChannel() {
        if (Build.VERSION.SDK_INT < 26 || nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Exportação de vídeo",
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Progresso da renderização dos vídeos do Zenvu");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_CANCEL.equals(intent.getAction())) {
            cancelled = true;
            if (exporter != null) exporter.cancel();
            lastStatus = "Cancelando…";
            postProgress(lastPct, lastStatus);
            return START_NOT_STICKY;
        }

        startForeground(NOTIF_ID, buildNotification(0, "Preparando…", true));
        state = STATE_RUNNING;
        lastPct = 0;
        lastStatus = "Preparando…";
        startedAt = android.os.SystemClock.elapsedRealtime();
        lastElapsedMs = 0;
        notifyListener(0, "Preparando…");

        final String cfgPrefs = intent.getStringExtra(EXTRA_CFG_PREFS);
        final String track = intent.getStringExtra(EXTRA_TRACK);
        final long maxMs = intent.getLongExtra(EXTRA_MAX_MS, 15000);
        final String bgPath = intent.getStringExtra(EXTRA_BG_PATH);
        final long startMs = intent.getLongExtra(EXTRA_START_MS, 0);
        exportProjectId = intent.getStringExtra(EXTRA_PROJECT);
        if (exportProjectId == null) exportProjectId = "";

        new Thread(() -> runExport(cfgPrefs, track, maxMs, bgPath, startMs), "zenvu-export").start();
        return START_NOT_STICKY;
    }

    void runExport(String cfgPrefs, String track, long maxMs, String bgPath, long startMs) {
        try {
            Config cfg = new Config();
            cfg.loadFrom(this, new Theme(this), cfgPrefs);
            runningMaxMs = maxMs;
            runningFps = cfg.exportFps == 60 ? 60 : 30;
            running1080p = cfg.export1080p;

            audio = new AudioEngine();
            if (track == null || track.isEmpty()) {
                audio.startDemo(null);
            } else {
                final CountDownLatch analyzed = new CountDownLatch(1);
                audio.loadUri(this, Uri.parse(track), new AudioEngine.Callback() {
                    @Override
                    public void onMetadataReady(String title, String artist, long dur, Bitmap art) { }
                    @Override
                    public void onTimelineUpdated(float[] peaks) { }
                    @Override
                    public void onAnalysisProgress(float p) {
                        int pct = Math.round(Math.max(0f, Math.min(1f, p)) * 4f);
                        postProgress(pct, "Analisando áudio… " + Math.round(p * 100) + "%");
                    }
                    @Override
                    public void onAnalysisDone() { analyzed.countDown(); }
                });
                while (!analyzed.await(500, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                    if (cancelled) break;
                }
            }
            if (cancelled) {
                finishCancelled();
                return;
            }

            Bitmap bg = null;
            if (bgPath != null) {
                try { bg = BitmapFactory.decodeFile(bgPath); } catch (Throwable ignored) { }
            }

            // Se o texto ainda estiver no padrão, usa o nome real da faixa e do artista
            // (projetos antigos não tinham esses campos salvos nas preferências).
            if (audio.title != null && !audio.title.trim().isEmpty()
                    && (cfg.titleText == null || cfg.titleText.trim().isEmpty()
                        || cfg.titleText.trim().equalsIgnoreCase("ZENVU"))) {
                cfg.titleText = audio.title;
            }
            if (audio.artist != null && !audio.artist.trim().isEmpty()
                    && (cfg.artistText == null || cfg.artistText.trim().isEmpty()
                        || cfg.artistText.trim().equalsIgnoreCase("Audio Visualizer"))) {
                cfg.artistText = audio.artist;
            }

            exporter = new VideoExporter();
            final CountDownLatch done = new CountDownLatch(1);
            exporter.exportAsync(this, audio, cfg, bg, null, maxMs, startMs, new VideoExporter.Callback() {
                int lastNotified = -1;

                @Override
                public void onProgress(int percent, String status) {
                    int pct = 4 + Math.round(percent * 0.96f);
                    notifyListener(pct, status);
                    if (pct != lastNotified) {
                        lastNotified = pct;
                        postProgress(pct, status);
                    }
                }

                @Override
                public void onComplete(Uri uri, String path) {
                    state = STATE_DONE;
                    lastPct = 100;
                    lastPath = path;
                    lastUri = uri;
                    lastStatus = "Vídeo exportado";
                    if (startedAt > 0) {
                        lastElapsedMs = android.os.SystemClock.elapsedRealtime() - startedAt;
                    }
                    if (listener != null) listener.onDone(uri, path);
                    showFinalNotification(uri, path, true);
                    done.countDown();
                }

                @Override
                public void onError(String message) {
                    state = STATE_ERROR;
                    lastStatus = message;
                    if (listener != null) listener.onError(message);
                    if (!cancelled) showFinalNotification(null, message, false);
                    done.countDown();
                }
            });
            done.await();
        } catch (Throwable t) {
            state = STATE_ERROR;
            lastStatus = t.getMessage() != null ? t.getMessage() : "Erro inesperado.";
            if (listener != null) listener.onError(lastStatus);
        } finally {
            if (audio != null) audio.release();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
    }

    void finishCancelled() {
        state = STATE_ERROR;
        lastStatus = "Exportação cancelada";
        if (listener != null) listener.onError(lastStatus);
        postProgress(0, "Cancelada");
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    void notifyListener(int pct, String status) {
        lastPct = pct;
        lastStatus = status;
        Listener l = listener;
        if (l != null) l.onProgress(pct, status);
    }

    void postProgress(int pct, String status) {
        if (nm == null) return;
        try {
            nm.notify(NOTIF_ID, buildNotification(pct, status, true));
        } catch (Throwable ignored) { }
    }

    Notification buildNotification(int pct, String status, boolean ongoing) {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (ongoing) {
            // Toque na notificação: abre o projeto em edição com a folha de exportação
            open.putExtra(MainActivity.EXTRA_OPEN_EXPORT, true);
            open.putExtra(MainActivity.EXTRA_PROJECT_ID, exportProjectId);
        }
        PendingIntent content = PendingIntent.getActivity(this, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent cancel = new Intent(this, ExportService.class).setAction(ACTION_CANCEL);
        PendingIntent cancelPi = PendingIntent.getService(this, 2, cancel,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setContentTitle(ongoing ? "Exportando vídeo" : "Zenvu")
                .setContentText(status)
                .setSmallIcon(R.drawable.ic_stat_zenvu)
                .setContentIntent(content)
                .setOnlyAlertOnce(true)
                .setOngoing(ongoing)
                .setProgress(100, Math.max(0, Math.min(100, pct)), false);
        if (ongoing) {
            b.addAction(new Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel, "Cancelar", cancelPi).build());
        }
        return b.build();
    }

    void showFinalNotification(Uri uri, String text, boolean success) {
        if (nm == null) return;
        try {
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL)
                    : new Notification.Builder(this);
            b.setContentTitle(success ? "Vídeo exportado" : "Exportação encerrada")
                    .setContentText(text)
                    .setSmallIcon(R.drawable.ic_stat_zenvu)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true);

            Intent open = new Intent(this, MainActivity.class)
                    .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            b.setContentIntent(PendingIntent.getActivity(this, 3, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            if (success && uri != null) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("video/mp4");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                PendingIntent sharePi = PendingIntent.getActivity(this, 4,
                        Intent.createChooser(share, "Compartilhar vídeo"),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                b.addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_share, "Compartilhar", sharePi).build());
            }
            nm.notify(NOTIF_ID + 1, b.build());
        } catch (Throwable ignored) { }
    }
}

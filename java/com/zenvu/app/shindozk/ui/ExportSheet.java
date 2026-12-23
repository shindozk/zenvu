package com.zenvu.app.shindozk.ui;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.core.GpuInfo;
import com.zenvu.app.shindozk.core.SoundFx;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.data.ProjectStore;
import com.zenvu.app.shindozk.export.ExportEstimator;
import com.zenvu.app.shindozk.export.ExportService;
import com.zenvu.app.shindozk.export.VideoExporter;
import com.zenvu.app.shindozk.ui.components.M3;
import com.zenvu.app.shindozk.ui.components.Theme;

/**
 * Folha de exportação: opções completas, prévia do vídeo e progresso.
 */
final class ExportSheet {

    static final int DUR_FULL = 0;
    static final int DUR_30 = 1;
    static final int DUR_60 = 2;

    final MainActivity host;
    final Theme theme;
    final Config cfg;
    final AudioEngine audio;

    Dialog dialog;
    LinearLayout body;
    LinearLayout footer;
    int durationChoice = DUR_FULL;
    boolean exporting = false;
    boolean done = false;
    Uri resultUri;
    String resultPath = "";

    ExportSheet(MainActivity host) {
        this.host = host;
        this.theme = host.theme;
        this.cfg = host.cfg;
        this.audio = host.audio;
    }

    int dp(float v) { return Theme.dp(host, v); }
    void s(int sound) { host.s(sound); }

    boolean isShowing() {
        return dialog != null && dialog.isShowing();
    }

    void show() {
        dialog = new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout panel = M3.column(host);
        panel.setBackground(Theme.topRounded(theme.surfaceContainerHigh, dp(32)));
        panel.setPadding(dp(20), dp(10), dp(20), dp(22));

        View handle = M3.sheetHandle(host, theme);
        LinearLayout.LayoutParams lpHandle = new LinearLayout.LayoutParams(dp(36), dp(5));
        lpHandle.gravity = Gravity.CENTER_HORIZONTAL;
        lpHandle.bottomMargin = dp(14);
        panel.addView(handle, lpHandle);

        LinearLayout header = M3.row(host);
        panel.addView(header);
        LinearLayout titles = M3.column(host);
        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        boolean running = ExportService.state == ExportService.STATE_RUNNING;
        titles.addView(M3.headlineMedium(host, running ? "Exportando vídeo" : "Exportar vídeo",
                theme.onSurface));
        titles.addView(M3.editorial(host, running
                        ? "acompanhe o progresso da renderização"
                        : "escolha o formato e gere seu vídeo",
                13, theme.primary));
        header.addView(M3.iconButton(host, theme, Theme.ICON_CLOSE, theme.onSurfaceVariant,
                v -> { s(SoundFx.TAP); dialog.dismiss(); }));

        body = M3.column(host);
        int screenH = host.getResources().getDisplayMetrics().heightPixels;
        MaxScroll scroll = new MaxScroll(host, (int) (screenH * 0.55f));
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout.LayoutParams lpScroll = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpScroll.topMargin = dp(12);
        scroll.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, lpScroll);

        footer = M3.column(host);
        panel.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenW = host.getResources().getDisplayMetrics().widthPixels;
            w.setLayout(screenW, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        dialog.setOnDismissListener(d -> {
            if (ExportService.listener == currentListener) ExportService.listener = null;
            if (host.exportSheet == this) host.exportSheet = null;
        });
        dialog.show();

        if (ExportService.state == ExportService.STATE_RUNNING) {
            attachListener();
            buildProgress(ExportService.lastPct, ExportService.lastStatus);
        } else {
            buildSetup();
        }
    }

    /* ========================================================================
       ESTADO: CONFIGURAÇÃO
       ======================================================================== */
    void buildSetup() {
        body.removeAllViews();
        footer.removeAllViews();

        body.addView(previewCard());

        // Resolução
        section("Resolução");
        LinearLayout resRow = M3.row(host);
        resRow.addView(resolutionCard("720p", "HD · 1280×720", !cfg.export1080p, () -> {
            cfg.export1080p = false;
            s(SoundFx.CHIP);
            buildSetup();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams lpRes2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpRes2.leftMargin = dp(8);
        resRow.addView(resolutionCard("1080p", "Full HD · 1920×1080", cfg.export1080p, () -> {
            cfg.export1080p = true;
            s(SoundFx.CHIP);
            buildSetup();
        }), lpRes2);
        body.addView(resRow);

        // FPS
        section("Quadros por segundo");
        LinearLayout fpsRow = M3.row(host);
        fpsRow.addView(optionPill("30 fps · suave", cfg.exportFps != 60, () -> {
            cfg.exportFps = 30;
            s(SoundFx.CHIP);
            buildSetup();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams lpFps = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpFps.leftMargin = dp(8);
        fpsRow.addView(optionPill("60 fps · fluido", cfg.exportFps == 60, () -> {
            cfg.exportFps = 60;
            s(SoundFx.CHIP);
            buildSetup();
        }), lpFps);
        body.addView(fpsRow);

        // Duração
        section("Duração");
        LinearLayout durRow = M3.row(host);
        String[] durNames = {"Completa", "30 s", "60 s"};
        for (int i = 0; i < 3; i++) {
            final int choice = i;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(8);
            durRow.addView(optionPill(durNames[i], durationChoice == i, () -> {
                durationChoice = choice;
                s(SoundFx.CHIP);
                buildSetup();
            }), lp);
        }
        body.addView(durRow);

        // Informações
        section("Detalhes");
        infoRow("Formato", "MP4 · H.264 + AAC");
        infoRow("Proporção", Config.RATIO_LABELS[cfg.aspectRatio]);
        if (host.rangeEndMs > host.rangeStartMs) {
            infoRow("Trecho", host.fmt(host.rangeStartMs) + " – "
                    + host.fmt(host.rangeEndMs));
        }
        infoRow("Destino", "Galeria · Movies/Zenvu");
        infoRow("Duração do vídeo", "~" + host.fmt(exportDurationMs()));
        infoRow("Quadros", framesCount() + " quadros");
        infoRow("GPU", gpuLabel());
        infoRow("Tempo estimado", "~" + ExportEstimator.formatDuration(estimateMs()));
        infoRow("Tamanho estimado", "~" + estimatedSizeMb() + " MB");

        // Botão principal
        TextView render = M3.filledButton(host, theme, "Renderizar vídeo");
        render.setTextColor(theme.onSecondary);
        render.setBackground(Theme.rippleRound(theme.lime, dp(24),
                Theme.withAlpha(theme.onSecondary, 60)));
        render.setPadding(dp(20), dp(14), dp(20), dp(14));
        render.setOnClickListener(v -> {
            s(SoundFx.EXPORT);
            startExport();
        });
        LinearLayout.LayoutParams lpRender = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpRender.topMargin = dp(14);
        footer.addView(render, lpRender);
    }

    View previewCard() {
        FrameLayout frame = new FrameLayout(host);
        LinearLayout.LayoutParams lpFrame = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
        lpFrame.bottomMargin = dp(4);
        frame.setLayoutParams(lpFrame);
        final float r = dp(20);
        frame.setBackground(Theme.roundRect(theme.surfaceContainerLowest, r));
        frame.setClipToOutline(true);
        frame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });

        Bitmap snap = host.preview != null ? host.preview.snapshot() : null;
        if (snap != null) {
            ImageView iv = new ImageView(host);
            iv.setImageBitmap(snap);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(iv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Theme.withAlpha(theme.primary, 60), Theme.withAlpha(theme.tertiary, 40)});
            frame.setBackground(gd);
        }

        TextView chip = M3.labelSmall(host, Config.RATIO_NAMES[cfg.aspectRatio] + " · "
                + host.fmt(exportDurationMs()), theme.onSurface);
        chip.setBackground(Theme.roundRect(Theme.withAlpha(0xFF000000, 150), dp(9)));
        chip.setPadding(dp(8), dp(4), dp(8), dp(4));
        FrameLayout.LayoutParams lpChip = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpChip.gravity = Gravity.BOTTOM | Gravity.END;
        lpChip.rightMargin = dp(8);
        lpChip.bottomMargin = dp(8);
        frame.addView(chip, lpChip);

        return frame;
    }

    View resolutionCard(String title, String sub, boolean selected, final Runnable onClick) {
        LinearLayout card = M3.column(host);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(selected
                ? Theme.rippleRound(theme.lime, dp(16), Theme.withAlpha(theme.onSecondary, 50))
                : Theme.rippleRoundStroke(0, dp(16), theme.outlineVariant, dp(1),
                Theme.withAlpha(theme.onSurface, 30)));
        M3.pressSpring(card);
        card.setOnClickListener(v -> onClick.run());

        TextView t = M3.titleSmall(host, title, selected ? theme.onSecondary : theme.onSurface);
        card.addView(t);
        TextView s = M3.labelSmall(host, sub, selected
                ? Theme.withAlpha(theme.onSecondary, 190) : theme.onSurfaceVariant);
        card.addView(s);
        return card;
    }

    View optionPill(String label, boolean selected, final Runnable onClick) {
        TextView pill = M3.labelMedium(host, label, selected ? theme.onSecondary : theme.onSurfaceVariant);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(10), dp(11), dp(10), dp(11));
        pill.setBackground(selected
                ? Theme.rippleRound(theme.lime, dp(14), Theme.withAlpha(theme.onSecondary, 50))
                : Theme.rippleRoundStroke(theme.surfaceContainerHigh, dp(14), theme.outlineVariant,
                dp(1), Theme.withAlpha(theme.onSurface, 30)));
        pill.setOnClickListener(v -> onClick.run());
        return pill;
    }

    void section(String label) {
        body.addView(M3.sectionHeader(host, theme, label));
    }

    void infoRow(String label, String value) {
        LinearLayout row = M3.row(host);
        row.setPadding(dp(2), dp(5), dp(2), dp(5));
        row.addView(M3.bodySmall(host, label, theme.onSurfaceVariant),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(M3.labelSmall(host, value, theme.onSurface));
        body.addView(row);
    }

    long exportDurationMs() {
        long d = (host.rangeEndMs > host.rangeStartMs)
                ? host.rangeEndMs - host.rangeStartMs
                : Math.max(1000, host.durationMs);
        if (durationChoice == DUR_30) d = Math.min(d, 30000);
        else if (durationChoice == DUR_60) d = Math.min(d, 60000);
        return Math.max(1000, d);
    }

    int estimatedBitrate() {
        if (cfg.export1080p) return cfg.exportFps == 60 ? 12_000_000 : 8_000_000;
        return 5_000_000;
    }

    long estimatedSizeMb() {
        long bytes = (long) estimatedBitrate() * Math.max(1, exportDurationMs()) / 8000L;
        return Math.max(1, bytes / (1024 * 1024));
    }

    int framesCount() {
        return ExportEstimator.totalFrames(exportDurationMs(),
                cfg.exportFps == 60 ? 60 : 30);
    }

    long estimateMs() {
        return ExportEstimator.estimateMs(host, cfg, exportDurationMs());
    }

    String gpuLabel() {
        String gpu = GpuInfo.renderer();
        if (gpu == null || gpu.isEmpty()) {
            gpu = Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : Build.HARDWARE;
            if (gpu == null || gpu.isEmpty()) gpu = "GPU do aparelho";
        }
        return gpu;
    }

    /* ========================================================================
       ESTADO: EXPORTANDO
       ======================================================================== */
    void startExport() {
        if (ExportService.state == ExportService.STATE_RUNNING) return;

        // Notificações no Android 13+
        if (Build.VERSION.SDK_INT >= 33
                && host.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            host.requestPermissions(
                    new String[]{"android.permission.POST_NOTIFICATIONS"}, 2001);
        }

        host.saveCurrentProject();

        String bgPath = null;
        if (host.customBg != null && !host.customBg.isRecycled()) {
            try {
                java.io.File f = new java.io.File(host.getCacheDir(), "export_bg.png");
                java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                host.customBg.compress(Bitmap.CompressFormat.PNG, 90, out);
                out.close();
                bgPath = f.getAbsolutePath();
            } catch (Throwable ignored) { }
        }

        attachListener();
        Intent i = new Intent(host, ExportService.class)
                .setAction(ExportService.ACTION_START)
                .putExtra(ExportService.EXTRA_CFG_PREFS, ProjectStore.cfgPrefs(host.current))
                .putExtra(ExportService.EXTRA_TRACK, host.trackUri == null ? "" : host.trackUri.toString())
                .putExtra(ExportService.EXTRA_PROJECT, host.current == null ? "" : host.current.id)
                .putExtra(ExportService.EXTRA_MAX_MS, exportDurationMs());
        i.putExtra(ExportService.EXTRA_START_MS, Math.max(0, host.rangeStartMs));
        if (bgPath != null) i.putExtra(ExportService.EXTRA_BG_PATH, bgPath);
        host.startForegroundService(i);

        buildProgress(0, "Preparando…");
    }

    ExportService.Listener currentListener;

    void attachListener() {
        currentListener = new ExportService.Listener() {
            @Override
            public void onProgress(int pct, String status) {
                host.runOnUiThread(() -> {
                    updateProgress(pct, status);
                    host.refreshExportButton();
                });
            }

            @Override
            public void onDone(Uri uri, String path) {
                host.runOnUiThread(() -> {
                    resultUri = uri;
                    resultPath = path;
                    s(SoundFx.SUCCESS);
                    buildDone();
                    host.refreshExportButton();
                });
            }

            @Override
            public void onError(String message) {
                host.runOnUiThread(() -> {
                    s(SoundFx.ERROR);
                    buildError(message);
                    host.refreshExportButton();
                });
            }
        };
        ExportService.listener = currentListener;
    }

    TextView progressPct;
    TextView progressStatus;
    ProgressBar progressBar;
    TextView etaValue;
    long progressT0 = 0;
    int progressP0 = 0;

    void buildProgress(int pct, String status) {
        body.removeAllViews();
        footer.removeAllViews();

        progressPct = M3.displayLarge(host, pct + "%", theme.onSurface);
        progressPct.setGravity(Gravity.CENTER);
        body.addView(progressPct);

        progressStatus = M3.bodySmall(host, status, theme.onSurfaceVariant);
        progressStatus.setGravity(Gravity.CENTER);
        progressStatus.setPadding(0, dp(4), 0, dp(16));
        body.addView(progressStatus);

        progressBar = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(pct);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(theme.lime));
        progressBar.setProgressBackgroundTintList(
                android.content.res.ColorStateList.valueOf(theme.surfaceContainerHighest));
        body.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        LinearLayout etaRow = M3.row(host);
        etaRow.setPadding(dp(2), dp(8), dp(2), dp(4));
        etaRow.addView(M3.bodySmall(host, "Tempo restante", theme.onSurfaceVariant),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        etaValue = M3.labelSmall(host, "calculando…", theme.onSurface);
        etaRow.addView(etaValue);
        body.addView(etaRow);

        progressT0 = android.os.SystemClock.elapsedRealtime();
        progressP0 = Math.max(0, pct);

        infoRow("Resolução", ExportService.running1080p ? "1920×1080" : "1280×720");
        infoRow("Quadros por segundo", ExportService.runningFps + " fps");
        long runMs = ExportService.runningMaxMs > 0 ? ExportService.runningMaxMs : exportDurationMs();
        infoRow("Duração", "~" + host.fmt(runMs));
        infoRow("Quadros", ExportEstimator.totalFrames(runMs, ExportService.runningFps)
                + " quadros");

        TextView hint = M3.editorial(host,
                "pode fechar esta folha: a exportação continua em segundo plano.",
                12, theme.onSurfaceVariant);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(14), 0, 0);
        body.addView(hint);

        TextView cancel = M3.outlinedButton(host, theme, "Cancelar exportação");
        cancel.setTextColor(theme.error);
        cancel.setBackground(Theme.rippleRoundStroke(0, dp(20), Theme.withAlpha(theme.error, 120),
                dp(1), Theme.withAlpha(theme.error, 40)));
        cancel.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.startService(new Intent(host, ExportService.class)
                    .setAction(ExportService.ACTION_CANCEL));
            progressStatus.setText("Cancelando…");
        });
        LinearLayout.LayoutParams lpCancel = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpCancel.topMargin = dp(14);
        footer.addView(cancel, lpCancel);
    }

    void updateProgress(int pct, String status) {
        if (progressPct != null) progressPct.setText(pct + "%");
        if (progressStatus != null) progressStatus.setText(status);
        if (progressBar != null) progressBar.setProgress(pct);

        if (etaValue != null && pct >= 4 && pct < 100) {
            long now = android.os.SystemClock.elapsedRealtime();
            if (progressT0 == 0 || pct < progressP0) {
                progressT0 = now;
                progressP0 = pct;
            } else if (pct > progressP0 && now - progressT0 > 2500) {
                long remain = (long) ((now - progressT0) * (100 - pct)
                        / (double) (pct - progressP0));
                etaValue.setText("~" + ExportEstimator.formatDuration(remain));
            }
        } else if (etaValue != null && pct >= 100) {
            etaValue.setText("0 s");
        }
    }

    void buildDone() {
        body.removeAllViews();
        footer.removeAllViews();

        FrameLayout icon = new FrameLayout(host);
        icon.setBackground(Theme.rippleCircle(Theme.withAlpha(theme.lime, 40), 0));
        M3.IconView check = new M3.IconView(host, Theme.ICON_CHECK, theme.lime);
        FrameLayout.LayoutParams lpCheck = new FrameLayout.LayoutParams(dp(30), dp(30));
        lpCheck.gravity = Gravity.CENTER;
        icon.addView(check, lpCheck);
        LinearLayout.LayoutParams lpIcon = new LinearLayout.LayoutParams(dp(64), dp(64));
        lpIcon.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(icon, lpIcon);

        TextView title = M3.titleLarge(host, "Vídeo exportado", theme.onSurface);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(2));
        body.addView(title);

        TextView path = M3.bodySmall(host, resultPath, theme.onSurfaceVariant);
        path.setGravity(Gravity.CENTER);
        path.setPadding(0, 0, 0, dp(16));
        body.addView(path);

        if (ExportService.lastElapsedMs > 0) {
            TextView meta = M3.bodySmall(host, "Exportado em "
                    + ExportEstimator.formatDuration(ExportService.lastElapsedMs),
                    theme.onSurfaceVariant);
            meta.setGravity(Gravity.CENTER);
            meta.setPadding(0, 0, 0, dp(16));
            body.addView(meta);
        }

        LinearLayout actions = M3.row(host);
        TextView share = M3.tonalButton(host, theme, "Compartilhar");
        share.setOnClickListener(v -> {
            s(SoundFx.TAP);
            shareVideo(resultUri);
        });
        actions.addView(share, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = M3.filledButton(host, theme, "Concluir");
        close.setOnClickListener(v -> {
            s(SoundFx.TAP);
            dialog.dismiss();
        });
        LinearLayout.LayoutParams lpClose = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpClose.leftMargin = dp(8);
        actions.addView(close, lpClose);
        footer.addView(actions);
    }

    void buildError(String message) {
        body.removeAllViews();
        footer.removeAllViews();
        TextView title = M3.titleLarge(host, "Não foi possível exportar", theme.error);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(4));
        body.addView(title);

        TextView msg = M3.bodySmall(host, message, theme.onSurfaceVariant);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, 0, 0, dp(16));
        body.addView(msg);

        TextView retry = M3.filledButton(host, theme, "Tentar novamente");
        retry.setOnClickListener(v -> {
            s(SoundFx.TAP);
            buildSetup();
        });
        footer.addView(retry, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    void shareVideo(Uri uri) {
        if (uri == null) return;
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("video/mp4");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            host.startActivity(Intent.createChooser(send, "Compartilhar vídeo"));
        } catch (Exception e) {
            host.toast("Não foi possível compartilhar.");
        }
    }

    /** ScrollView com altura máxima (a folha acompanha o conteúdo, sem passar do limite). */
    static class MaxScroll extends ScrollView {
        final int maxH;

        MaxScroll(android.content.Context c, int maxH) {
            super(c);
            this.maxH = maxH;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST));
        }
    }
}

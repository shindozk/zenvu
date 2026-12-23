package com.zenvu.app.shindozk.ui;

import android.app.Dialog;
import android.content.ContentUris;
import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zenvu.app.shindozk.core.SoundFx;
import com.zenvu.app.shindozk.ui.components.M3;
import com.zenvu.app.shindozk.ui.components.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Seletor de áudio do aparelho: lista as músicas do armazenamento interno/externo
 * (MediaStore) com busca, e também abre o seletor de arquivos do sistema.
 */
final class AudioPickerSheet {

    interface OnPick { void onPick(Uri uri); }

    static final class Track {
        final Uri uri;
        final String title;
        final String artist;
        final long durationMs;

        Track(Uri uri, String title, String artist, long durationMs) {
            this.uri = uri;
            this.title = title;
            this.artist = artist;
            this.durationMs = durationMs;
        }
    }

    final MainActivity host;
    final Theme theme;
    final OnPick onPick;

    Dialog dialog;
    LinearLayout listBox;
    TextView countLabel;
    EditText searchField;
    String query = "";
    int queryGeneration = 0;

    AudioPickerSheet(MainActivity host, OnPick onPick) {
        this.host = host;
        this.theme = host.theme;
        this.onPick = onPick;
    }

    int dp(float v) { return Theme.dp(host, v); }
    void s(int sound) { host.s(sound); }

    boolean isShowing() {
        return dialog != null && dialog.isShowing();
    }

    void dismiss() {
        if (dialog != null) dialog.dismiss();
    }

    void show() {
        dialog = new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout panel = M3.column(host);
        panel.setBackground(Theme.topRounded(theme.surfaceContainerHigh, dp(30)));
        panel.setPadding(dp(20), dp(10), dp(20), dp(18));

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
        titles.addView(M3.headlineMedium(host, "Escolha um áudio", theme.onSurface));
        titles.addView(M3.editorial(host, "do armazenamento do aparelho", 13, theme.primary));
        header.addView(M3.iconButton(host, theme, Theme.ICON_CLOSE, theme.onSurfaceVariant,
                v -> { s(SoundFx.TAP); dialog.dismiss(); }));

        // Busca
        searchField = new EditText(host);
        searchField.setHint("Buscar música ou artista");
        searchField.setTextSize(13);
        searchField.setSingleLine(true);
        searchField.setTextColor(theme.onSurface);
        searchField.setHintTextColor(theme.onSurfaceVariant);
        searchField.setBackground(Theme.roundRectStroke(theme.surfaceContainerHighest, dp(14),
                theme.outlineVariant, dp(1)));
        searchField.setPadding(dp(14), dp(9), dp(14), dp(9));
        LinearLayout.LayoutParams lpSearch = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpSearch.topMargin = dp(14);
        panel.addView(searchField, lpSearch);

        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] pending = new Runnable[1];
        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                query = e.toString().trim();
                if (pending[0] != null) handler.removeCallbacks(pending[0]);
                pending[0] = () -> reload();
                handler.postDelayed(pending[0], 260);
            }
        });

        // Abrir o seletor de arquivos (armazenamento interno/externo/nuvem)
        TextView browsed = M3.outlinedButton(host, theme, "Procurar arquivo…");
        browsed.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickAudioForNewProject();
        });
        LinearLayout.LayoutParams lpBrowsed = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpBrowsed.topMargin = dp(10);
        panel.addView(browsed, lpBrowsed);

        countLabel = M3.labelSmall(host, "", theme.onSurfaceVariant);
        countLabel.setPadding(dp(2), dp(14), 0, dp(8));
        panel.addView(countLabel);

        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        int screenH = host.getResources().getDisplayMetrics().heightPixels;
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (screenH * 0.42f)));

        listBox = M3.column(host);
        scroll.addView(listBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenW = host.getResources().getDisplayMetrics().widthPixels;
            w.setLayout(screenW, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        dialog.show();

        reload();
    }

    /** Chamado depois do usuário decidir a permissão de áudio. */
    void onPermissionResult() {
        if (isShowing()) reload();
    }

    void reload() {
        if (listBox == null) return;
        final int gen = ++queryGeneration;
        final String q = query;
        listBox.removeAllViews();
        countLabel.setText("Procurando áudios…");
        listBox.addView(M3.bodySmall(host, "Lendo o armazenamento…", theme.onSurfaceVariant));

        new Thread(() -> {
            final List<Track> tracks = queryTracks(q);
            host.runOnUiThread(() -> {
                if (gen == queryGeneration && isShowing()) renderTracks(tracks);
            });
        }, "zenvu-audio-query").start();
    }

    List<Track> queryTracks(String q) {
        List<Track> out = new ArrayList<>();
        Cursor c = null;
        try {
            ContentResolver cr = host.getContentResolver();
            Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            String[] proj = {
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.DISPLAY_NAME
            };
            StringBuilder sel = new StringBuilder(MediaStore.Audio.Media.IS_MUSIC + "!=0");
            String[] args = null;
            if (q != null && !q.isEmpty()) {
                sel.append(" AND (").append(MediaStore.Audio.Media.TITLE).append(" LIKE ? OR ")
                        .append(MediaStore.Audio.Media.ARTIST).append(" LIKE ?)");
                args = new String[]{"%" + q + "%", "%" + q + "%"};
            }
            c = cr.query(uri, proj, sel.toString(), args,
                    MediaStore.Audio.Media.DATE_ADDED + " DESC");
            if (c == null) return out;
            int idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
            int titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
            int artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
            int durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
            int nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME);
            while (c.moveToNext() && out.size() < 120) {
                long id = c.getLong(idCol);
                String title = c.getString(titleCol);
                if (title == null || title.trim().isEmpty()) title = c.getString(nameCol);
                String artist = c.getString(artistCol);
                if (artist == null || artist.trim().isEmpty()
                        || "<unknown>".equalsIgnoreCase(artist)) artist = "Artista desconhecido";
                long dur = c.getLong(durCol);
                out.add(new Track(ContentUris.withAppendedId(uri, id), title, artist, dur));
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) { }
        }
        return out;
    }

    void renderTracks(List<Track> tracks) {
        listBox.removeAllViews();
        countLabel.setText(host.hasAudioPermission()
                ? tracks.size() + (tracks.size() == 1 ? " música encontrada" : " músicas encontradas")
                : "Permissão de áudio necessária");

        if (!host.hasAudioPermission()) {
            LinearLayout card = M3.column(host);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(Theme.roundRect(theme.surfaceContainerHighest, dp(18)));
            card.addView(M3.titleSmall(host, "Acesso aos áudios", theme.onSurface));
            TextView info = M3.bodySmall(host,
                    "Permita o acesso para listar as músicas do aparelho aqui.",
                    theme.onSurfaceVariant);
            info.setPadding(0, dp(4), 0, dp(12));
            card.addView(info);
            TextView allow = M3.filledButton(host, theme, "Permitir acesso");
            allow.setOnClickListener(v -> {
                s(SoundFx.TAP);
                host.requestAudioPermission();
            });
            card.addView(allow);
            listBox.addView(card);
        }

        if (tracks.isEmpty()) {
            TextView empty = M3.bodySmall(host, host.hasAudioPermission()
                            ? "Nenhum áudio encontrado. Use \"Procurar arquivo…\" para abrir um arquivo."
                            : "Você também pode usar \"Procurar arquivo…\" sem permissão.",
                    theme.onSurfaceVariant);
            empty.setPadding(dp(2), dp(10), 0, 0);
            listBox.addView(empty);
            return;
        }

        int[] tiles = {theme.violet, theme.salmon, theme.cyan, theme.lime};
        for (int i = 0; i < tracks.size(); i++) {
            Track t = tracks.get(i);
            LinearLayout row = M3.row(host);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            row.setBackground(Theme.rippleRound(0, dp(16), Theme.withAlpha(theme.onSurface, 30)));

            FrameLayout tile = new FrameLayout(host);
            GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Theme.withAlpha(tiles[i % tiles.length], 170),
                            Theme.withAlpha(theme.surfaceContainerHighest, 200)});
            gd.setCornerRadius(dp(12));
            tile.setBackground(gd);
            M3.IconView icon = new M3.IconView(host, Theme.ICON_AUDIO, 0xFFFFFFFF);
            FrameLayout.LayoutParams lpIcon = new FrameLayout.LayoutParams(dp(18), dp(18));
            lpIcon.gravity = Gravity.CENTER;
            tile.addView(icon, lpIcon);
            row.addView(tile, new LinearLayout.LayoutParams(dp(42), dp(42)));

            LinearLayout col = M3.column(host);
            LinearLayout.LayoutParams lpCol = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpCol.leftMargin = dp(12);
            row.addView(col, lpCol);

            TextView title = M3.titleSmall(host, t.title, theme.onSurface);
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(title);

            TextView meta = M3.bodySmall(host, t.artist + " · " + host.fmt(t.durationMs),
                    theme.onSurfaceVariant);
            meta.setSingleLine(true);
            meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(meta);

            row.setOnClickListener(v -> pick(t.uri));

            LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpRow.bottomMargin = dp(2);
            listBox.addView(row, lpRow);
        }
    }

    void pick(Uri uri) {
        s(SoundFx.OPEN);
        dismiss();
        if (onPick != null) onPick.onPick(uri);
    }
}

package com.zenvu.app.shindozk.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zenvu.app.shindozk.core.SoundFx;
import com.zenvu.app.shindozk.data.EffectClip;
import com.zenvu.app.shindozk.ui.components.M3;
import com.zenvu.app.shindozk.ui.components.Theme;

/**
 * Biblioteca de efeitos no estilo CapCut: busca, categorias e grade de cartões
 * com prévia animada de cada efeito.
 */
final class EffectLibrary {

    static final String[] CATEGORIES = {"Todos", "Movimento", "Luz", "Distorção", "Estilo"};
    static final int[] EFFECT_CATEGORY = {
            1, // Shake      -> Movimento
            1, // Zoom       -> Movimento
            2, // Flash      -> Luz
            3, // Cromático  -> Distorção
            1, // Giro       -> Movimento
            4, // Partículas -> Estilo
            2, // Cor        -> Luz
            3, // Glitch     -> Distorção
            3, // Onda       -> Distorção
            1  // Dolly      -> Movimento
    };

    final MainActivity host;
    final Theme theme;
    Dialog dialog;
    LinearLayout grid;
    LinearLayout tabs;
    String query = "";
    int category = 0;
    android.graphics.Bitmap frame;

    EffectLibrary(MainActivity host) {
        this.host = host;
        this.theme = host.theme;
    }

    int dp(float v) { return Theme.dp(host, v); }
    void s(int sound) { host.s(sound); }

    void show() {
        frame = host.preview != null ? host.preview.snapshot() : null;
        dialog = new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout panel = M3.column(host);
        panel.setBackground(Theme.topRounded(theme.surfaceContainerHigh, dp(32)));
        panel.setPadding(dp(18), dp(10), dp(18), dp(16));

        View handle = M3.sheetHandle(host, theme);
        LinearLayout.LayoutParams lpHandle = new LinearLayout.LayoutParams(dp(36), dp(5));
        lpHandle.gravity = Gravity.CENTER_HORIZONTAL;
        lpHandle.bottomMargin = dp(12);
        panel.addView(handle, lpHandle);

        LinearLayout header = M3.row(host);
        panel.addView(header);
        LinearLayout titles = M3.column(host);
        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.addView(M3.headlineMedium(host, "Efeitos", theme.onSurface));
        titles.addView(M3.editorial(host, "adicione como bloco na linha do tempo",
                13, theme.primary));
        header.addView(M3.iconButton(host, theme, Theme.ICON_BEAT, theme.onSurfaceVariant, v -> {
            dialog.dismiss();
            host.openSheet(MainActivity.TOOL_FX);
        }));
        header.addView(M3.iconButton(host, theme, Theme.ICON_CLOSE, theme.onSurfaceVariant,
                v -> dialog.dismiss()));

        // Busca
        EditText search = new EditText(host);
        search.setHint("Buscar efeitos");
        search.setTextSize(13);
        search.setSingleLine(true);
        search.setHintTextColor(theme.onSurfaceVariant);
        search.setTextColor(theme.onSurface);
        search.setBackground(Theme.roundRectStroke(theme.surfaceContainerHighest, dp(22),
                theme.outlineVariant, dp(1)));
        search.setPadding(dp(16), dp(8), dp(16), dp(8));
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable e) {
                query = e.toString().trim().toLowerCase(java.util.Locale.getDefault());
                rebuildGrid();
            }
        });
        LinearLayout.LayoutParams lpSearch = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpSearch.topMargin = dp(12);
        panel.addView(search, lpSearch);

        // Categorias (abas sublinhadas, como no CapCut)
        HorizontalScrollView tabsScroll = new HorizontalScrollView(host);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        panel.addView(tabsScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tabs = M3.row(host);
        tabs.setPadding(0, dp(10), 0, dp(4));
        tabsScroll.addView(tabs, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        buildTabs();

        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        grid = M3.column(host);
        scroll.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenW = host.getResources().getDisplayMetrics().widthPixels;
            int screenH = host.getResources().getDisplayMetrics().heightPixels;
            w.setLayout(screenW, (int) (screenH * 0.78f));
            w.setGravity(Gravity.BOTTOM);
        }
        dialog.show();
        rebuildGrid();
    }

    void buildTabs() {
        if (tabs == null) return;
        tabs.removeAllViews();
        for (int i = 0; i < CATEGORIES.length; i++) {
            final int cat = i;
            LinearLayout tab = M3.column(host);
            tab.setGravity(Gravity.CENTER);

            TextView tv = M3.labelMedium(host, CATEGORIES[i],
                    i == category ? theme.onSurface : theme.onSurfaceVariant);
            tab.addView(tv);

            View bar = new View(host);
            boolean sel = i == category;
            bar.setBackground(Theme.roundRect(sel ? theme.lime : 0x00000000, dp(2)));
            LinearLayout.LayoutParams lpBar = new LinearLayout.LayoutParams(dp(22), dp(3));
            lpBar.topMargin = dp(5);
            tab.addView(bar, lpBar);

            tab.setOnClickListener(v -> {
                s(SoundFx.CHIP);
                category = cat;
                buildTabs();
                rebuildGrid();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(18);
            tabs.addView(tab, lp);
        }
    }

    void rebuildGrid() {
        if (grid == null) return;
        grid.removeAllViews();

        java.util.List<Integer> visible = new java.util.ArrayList<>();
        for (int i = 0; i < EffectClip.NAMES.length; i++) {
            if (category != 0 && EFFECT_CATEGORY[i] != category) continue;
            if (!query.isEmpty()
                    && !EffectClip.NAMES[i].toLowerCase(java.util.Locale.getDefault()).contains(query)) continue;
            visible.add(i);
        }

        if (visible.isEmpty()) {
            grid.addView(M3.bodySmall(host, "Nenhum efeito encontrado.", theme.onSurfaceVariant));
            return;
        }

        for (int i = 0; i < visible.size(); i += 3) {
            LinearLayout row = M3.row(host);
            row.setGravity(Gravity.TOP);

            for (int j = 0; j < 3; j++) {
                int idx = i + j;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = dp(6);
                lp.leftMargin = dp(6);
                if (idx < visible.size()) row.addView(effectCard(visible.get(idx)), lp);
                else row.addView(new View(host), lp);
            }
            LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpRow.topMargin = dp(12);
            grid.addView(row, lpRow);
        }
    }

    View effectCard(final int type) {
        LinearLayout card = M3.column(host);
        M3.pressSpring(card);

        FrameLayout thumb = new FrameLayout(host);
        final float r = dp(16);
        thumb.setBackground(Theme.roundRect(theme.surfaceContainerHighest, r));
        thumb.setClipToOutline(true);
        thumb.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });
        thumb.addView(new EffectPreviewView(host, type, frame), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        card.addView(thumb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(96)));

        TextView name = M3.labelSmall(host, EffectClip.NAMES[type], theme.onSurface);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(6), 0, 0);
        card.addView(name);

        card.setOnClickListener(v -> {
            if (host.durationMs <= 0) {
                host.toast("Adicione uma música primeiro");
                dialog.dismiss();
                host.openSheet(MainActivity.TOOL_MEDIA);
                return;
            }
            long dur = Math.max(1000, host.durationMs);
            host.pushUndo();
            host.effectClips.add(new EffectClip(type, 0, dur));
            if (host.timeline != null) host.timeline.setEffects(host.effectClips);
            host.persistEffects();
            s(SoundFx.SUCCESS);
            dialog.dismiss();
        });
        return card;
    }

    /* ========================================================================
       PRÉVIA ANIMADA DO EFEITO
       ======================================================================== */
    static class EffectPreviewView extends View {
        final int type;
        final android.graphics.Bitmap frame;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint overlay = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF dst = new RectF();
        final long t0 = System.nanoTime();

        EffectPreviewView(Context c, int type, android.graphics.Bitmap frame) {
            super(c);
            this.type = type;
            this.frame = frame;
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeCap(Paint.Cap.ROUND);
        }

        void drawBase(Canvas c, int w, int h) {
            if (frame != null && !frame.isRecycled()) {
                float sc = Math.max(w / (float) frame.getWidth(), h / (float) frame.getHeight());
                float dw = frame.getWidth() * sc, dh = frame.getHeight() * sc;
                dst.set((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
                c.drawBitmap(frame, null, dst, p);
            } else {
                p.setShader(new android.graphics.LinearGradient(0, 0, w, h,
                        0xFF3B1D6E, 0xFF22D3EE, android.graphics.Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
                p.setShader(null);
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = (System.nanoTime() - t0) / 1_000_000_000f;
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f, cy = h / 2f;
            float u = Math.min(w, h);

            p.setAlpha(255);
            p.setColorFilter(null);

            c.save();
            float sc = 1f;
            switch (type) {
                case EffectClip.SHAKE:
                    c.translate((float) Math.sin(t * 42f) * u * 0.05f,
                            (float) Math.cos(t * 33f) * u * 0.05f);
                    break;
                case EffectClip.ZOOM:
                    sc = 1f + 0.14f * Math.abs((float) Math.sin(t * 2.2f));
                    break;
                case EffectClip.SPIN:
                    c.rotate(t * 22f, cx, cy);
                    break;
                case EffectClip.DOLLY:
                    sc = 1f - 0.12f * Math.abs((float) Math.sin(t * 1.6f));
                    break;
                case EffectClip.WAVE:
                    c.skew(0.18f * (float) Math.sin(t * 2f), 0);
                    break;
                case EffectClip.GLITCH:
                    c.translate((float) Math.sin(t * 30f) * u * 0.03f, 0);
                    break;
            }
            c.scale(sc, sc, cx, cy);
            drawBase(c, w, h);
            c.restore();

            switch (type) {
                case EffectClip.CHROMA:
                case EffectClip.GLITCH: {
                    int off = (int) (u * 0.03f);
                    p.setColorFilter(new android.graphics.PorterDuffColorFilter(
                            0xFFFF3355, android.graphics.PorterDuff.Mode.MULTIPLY));
                    p.setAlpha(120);
                    c.save(); c.translate(-off, 0); drawBase(c, w, h); c.restore();
                    p.setColorFilter(new android.graphics.PorterDuffColorFilter(
                            0xFF33DDFF, android.graphics.PorterDuff.Mode.MULTIPLY));
                    c.save(); c.translate(off, 0); drawBase(c, w, h); c.restore();
                    p.setColorFilter(null);
                    p.setAlpha(255);
                    break;
                }
                case EffectClip.FLASH: {
                    float f = Math.max(0f, (float) Math.sin(t * 3f));
                    f = f * f * f * f * f;
                    c.drawColor(Theme.withAlpha(0xFFFFFFFF, (int) (f * 160)));
                    break;
                }
                case EffectClip.COLOR: {
                    int hue = Color.HSVToColor(new float[]{(t * 90f) % 360f, 0.7f, 1f});
                    p.setColorFilter(new android.graphics.PorterDuffColorFilter(
                            hue, android.graphics.PorterDuff.Mode.SRC_ATOP));
                    p.setAlpha(150);
                    drawBase(c, w, h);
                    p.setColorFilter(null);
                    p.setAlpha(255);
                    break;
                }
                case EffectClip.BURST: {
                    for (int k = 0; k < 10; k++) {
                        float ph = ((t * 0.8f + k * 0.13f) % 1f);
                        float r = u * (0.10f + ph * 0.40f);
                        double ang = k * 0.9 + t * 0.6;
                        overlay.setColor(Theme.withAlpha(k % 2 == 0 ? 0xFF22D3EE : 0xFF8B5CF6,
                                (int) (200 * (1 - ph))));
                        c.drawCircle(cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r,
                                u * 0.02f, overlay);
                    }
                    break;
                }
            }

            // selo de efeito
            overlay.setColor(Theme.withAlpha(0xFF000000, 70));
            dst.set(0, h - u * 0.12f, w, h);
            c.drawRect(dst, overlay);

            postInvalidateOnAnimation();
        }
    }
}

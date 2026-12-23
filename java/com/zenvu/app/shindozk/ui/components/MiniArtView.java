package com.zenvu.app.shindozk.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import com.zenvu.app.shindozk.data.Config;

/**
 * Miniatura animada usada nas grades dos painéis:
 * estilos de visualizador, partículas, paletas e proporções.
 */
public final class MiniArtView extends View {

    public static final int STYLE = 0;
    public static final int PARTICLE = 1;
    public static final int PALETTE = 2;
    public static final int RATIO = 3;

    final Theme theme;
    final int kind;
    final int index;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF rf = new RectF();
    final long t0 = System.nanoTime();

    public MiniArtView(Context c, Theme theme, int kind, int index) {
        super(c);
        this.theme = theme;
        this.kind = kind;
        this.index = index;
        p.setStrokeCap(Paint.Cap.ROUND);
        tp.setStrokeCap(Paint.Cap.ROUND);
    }

    float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override
    protected void onDraw(Canvas c) {
        float t = (System.nanoTime() - t0) / 1_000_000_000f;
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float u = Math.min(w, h);

        switch (kind) {
            case STYLE: drawStyle(c, t, cx, cy, u); break;
            case PARTICLE: drawParticles(c, t, cx, cy, u, w, h); break;
            case PALETTE: drawPalette(c, cx, cy, u); break;
            case RATIO: drawRatio(c, cx, cy, w, h); break;
        }

        if (kind == STYLE || kind == PARTICLE) postInvalidateOnAnimation();
    }

    void drawStyle(Canvas c, float t, float cx, float cy, float u) {
        int c1 = 0xFF7DE8E0;
        int c2 = 0xFFC9A7FF;
        switch (index) {
            case 0: { // NCS radial
                int bars = 26;
                for (int i = 0; i < bars; i++) {
                    double a = i * Math.PI * 2 / bars;
                    float len = u * (0.10f + 0.10f * (0.5f + 0.5f * (float) Math.sin(t * 3 + i * 0.6f)));
                    float r0 = u * 0.16f;
                    p.setColor(Theme.blend(c1, c2, i / (float) bars));
                    p.setStrokeWidth(u * 0.022f);
                    c.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                            cx + (float) Math.cos(a) * (r0 + len), cy + (float) Math.sin(a) * (r0 + len), p);
                }
                p.setColor(Theme.withAlpha(c2, 170));
                c.drawCircle(cx, cy, u * 0.09f, p);
                break;
            }
            case 1: { // TrapNation: camadas
                for (int layer = 0; layer < 3; layer++) {
                    int bars = 18;
                    float r0 = u * (0.10f + layer * 0.075f);
                    for (int i = 0; i < bars; i++) {
                        double a = i * Math.PI * 2 / bars + layer * 0.2f;
                        float len = u * 0.07f * (0.4f + 0.6f * (float) Math.abs(
                                Math.sin(t * (1.6f + layer * 0.5f) + i * 0.8f)));
                        p.setColor(Theme.withAlpha(layer == 0 ? c1 : c2, 200 - layer * 45));
                        p.setStrokeWidth(u * 0.02f);
                        c.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                                cx + (float) Math.cos(a) * (r0 + len), cy + (float) Math.sin(a) * (r0 + len), p);
                    }
                }
                break;
            }
            case 2: { // ChillNation: onda
                for (int k = 0; k < 2; k++) {
                    path.reset();
                    for (int i = 0; i <= 40; i++) {
                        float x = u * 0.10f + (u * 0.80f) * i / 40f;
                        float y = cy + (float) Math.sin(i * 0.28f + t * 1.6f + k * 1.4f) * u * 0.11f
                                * (float) Math.sin(i / 40f * Math.PI);
                        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(u * (k == 0 ? 0.03f : 0.018f));
                    p.setColor(Theme.withAlpha(k == 0 ? c1 : c2, k == 0 ? 170 : 230));
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.FILL);
                }
                break;
            }
            case 3: { // Barras
                int bars = 13;
                float bw = u * 0.045f;
                for (int i = 0; i < bars; i++) {
                    float v = 0.25f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * 2.4f + i * 0.7f));
                    float x = cx - u * 0.32f + i * u * 0.053f;
                    p.setColor(Theme.blend(c1, c2, i / (float) bars));
                    rf.set(x, cy + u * 0.22f - u * 0.44f * v, x + bw, cy + u * 0.22f);
                    c.drawRoundRect(rf, bw / 2, bw / 2, p);
                }
                break;
            }
            case 4: { // Órbita
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u * 0.012f);
                p.setColor(Theme.withAlpha(c2, 120));
                c.drawCircle(cx, cy, u * 0.20f, p);
                p.setColor(Theme.withAlpha(c1, 90));
                c.drawCircle(cx, cy, u * 0.30f, p);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) {
                    double a = t * (0.9 + i * 0.35) + i * 2.1;
                    float r = u * (0.20f + i * 0.05f);
                    p.setColor(i % 2 == 0 ? c1 : c2);
                    c.drawCircle(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r,
                            u * 0.035f, p);
                }
                p.setColor(Theme.withAlpha(c2, 200));
                c.drawCircle(cx, cy, u * 0.06f, p);
                break;
            }
            case 6: { // Anéis
                for (int ring = 0; ring < 4; ring++) {
                    float r = u * (0.10f + ring * 0.07f)
                            * (0.9f + 0.25f * (float) Math.sin(t * 2f + ring));
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(u * (0.016f - ring * 0.002f));
                    p.setColor(Theme.withAlpha(ring % 2 == 0 ? c1 : c2, 210 - ring * 35));
                    c.drawCircle(cx, cy, r, p);
                    p.setStyle(Paint.Style.FILL);
                }
                p.setColor(Theme.withAlpha(c2, 200));
                c.drawCircle(cx, cy, u * 0.04f, p);
                break;
            }
            default: { // Espelho
                int bars = 9;
                float bw = u * 0.04f;
                for (int i = 0; i < bars; i++) {
                    float v = 0.2f + 0.8f * (0.5f + 0.5f * (float) Math.sin(t * 2.2f + i * 0.6f));
                    float x = cx + i * u * 0.048f;
                    float hh = u * 0.28f * v;
                    p.setColor(Theme.blend(c1, c2, i / (float) bars));
                    rf.set(x, cy - hh, x + bw, cy + hh);
                    c.drawRoundRect(rf, bw / 2, bw / 2, p);
                    rf.set(2 * cx - x - bw, cy - hh, 2 * cx - x, cy + hh);
                    c.drawRoundRect(rf, bw / 2, bw / 2, p);
                }
                break;
            }
        }
    }

    void drawParticles(Canvas c, float t, float cx, float cy, float u, int w, int h) {
        int c1 = 0xFF7DE8E0;
        int c2 = 0xFFC9A7FF;
        switch (index) {
            case 0: // Poeira
                for (int i = 0; i < 18; i++) {
                    float x = ((i * 37) % 100) / 100f * w;
                    float y = (((i * 61) % 100) / 100f + t * 0.04f * (1 + i % 3)) % 1f * h;
                    p.setColor(Theme.withAlpha(0xFFFFFFFF, 60 + (i % 4) * 30));
                    c.drawCircle(x, h - y, u * 0.012f, p);
                }
                break;
            case 1: // Faíscas
                for (int i = 0; i < 16; i++) {
                    double a = i * 2.4 + t * 0.5;
                    float len = u * (0.08f + 0.22f * (0.5f + 0.5f * (float) Math.sin(t * 3 + i)));
                    p.setColor(Theme.blend(c1, c2, i / 16f));
                    p.setStrokeWidth(u * 0.014f);
                    c.drawLine(cx, cy, cx + (float) Math.cos(a) * len, cy + (float) Math.sin(a) * len, p);
                }
                break;
            case 4: // Chuva
                for (int i = 0; i < 14; i++) {
                    float x = ((i * 43) % 100) / 100f * w;
                    float y = (((i * 67) % 100) / 100f + t * 0.35f) % 1f * h;
                    p.setColor(Theme.withAlpha(c1, 110));
                    p.setStrokeWidth(u * 0.008f);
                    c.drawLine(x, y, x, y + u * 0.06f, p);
                }
                break;
            case 5: // Órbita
                for (int i = 0; i < 9; i++) {
                    double a = t * 0.8 + i * 0.7;
                    float r = u * (0.12f + (i % 4) * 0.055f);
                    p.setColor(Theme.blend(c1, c2, i / 9f));
                    c.drawCircle(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r,
                            u * 0.018f, p);
                }
                break;
            case 6: // Confete
                for (int i = 0; i < 12; i++) {
                    float x = ((i * 37) % 100) / 100f * w;
                    float y = (((i * 53) % 100) / 100f + t * 0.12f) % 1f * h;
                    p.setColor(Theme.blend(c1, c2, (i % 4) / 4f));
                    c.save();
                    c.rotate(i * 30 + t * 90, x, y);
                    c.drawRect(x - u * 0.02f, y - u * 0.008f, x + u * 0.02f, y + u * 0.008f, p);
                    c.restore();
                }
                break;
            case 2: // Bokeh
                for (int i = 0; i < 6; i++) {
                    float x = w * (0.2f + 0.6f * (0.5f + 0.5f * (float) Math.sin(t * 0.5f + i * 1.7f)));
                    float y = h * (0.25f + 0.5f * (0.5f + 0.5f * (float) Math.cos(t * 0.4f + i)));
                    p.setColor(Theme.withAlpha(i % 2 == 0 ? c1 : c2, 55));
                    c.drawCircle(x, y, u * (0.06f + 0.03f * (i % 3)), p);
                }
                break;
            case 3: // Estrelas
            default:
                for (int i = 0; i < 12; i++) {
                    float x = ((i * 53) % 100) / 100f * w;
                    float y = ((i * 29) % 100) / 100f * h;
                    float r = u * (0.012f + 0.012f * (float) Math.abs(Math.sin(t * 2 + i)));
                    p.setColor(Theme.withAlpha(0xFFFFFFFF, 120 + (i % 3) * 45));
                    p.setStrokeWidth(u * 0.008f);
                    c.drawLine(x - r, y, x + r, y, p);
                    c.drawLine(x, y - r, x, y + r, p);
                }
                break;
        }
    }

    void drawPalette(Canvas c, float cx, float cy, float u) {
        int i = Math.max(0, Math.min(Config.PALETTE_PRIMARY.length - 1, index));
        int c1 = Config.PALETTE_PRIMARY[i];
        int c2 = Config.PALETTE_SECONDARY[i];
        android.graphics.LinearGradient lg = new android.graphics.LinearGradient(
                cx - u * 0.3f, cy - u * 0.3f, cx + u * 0.3f, cy + u * 0.3f, c1, c2,
                android.graphics.Shader.TileMode.CLAMP);
        p.setShader(lg);
        c.drawCircle(cx, cy, u * 0.30f, p);
        p.setShader(null);
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx - u * 0.10f, cy - u * 0.10f, u * 0.08f, p);
    }

    void drawRatio(Canvas c, float cx, float cy, int w, int h) {
        float maxW = w * 0.62f, maxH = h * 0.62f;
        float rw, rh;
        if (index == 1) { rw = maxW; rh = maxW * 9f / 16f; }
        else if (index == 2) { rw = maxH; rh = maxH; }
        else { rh = maxH; rw = maxH * 9f / 16f; }
        rf.set(cx - rw / 2, cy - rh / 2, cx + rw / 2, cy + rh / 2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.6f));
        p.setColor(theme.outline);
        c.drawRoundRect(rf, dp(6), dp(6), p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Theme.withAlpha(theme.primary, 40));
        c.drawRoundRect(rf, dp(6), dp(6), p);
    }
}

package com.zenvu.app.shindozk.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.data.EffectClip;

import java.util.ArrayList;
import java.util.List;

/**
 * Linha do tempo estilo CapCut Mobile:
 * - Régua adaptativa com zoom por pinça e arraste
 * - Clipe de áudio com forma de onda e alças de corte (in/out)
 * - Trilha de efeitos com clipes posicionáveis (mover, redimensionar, remover)
 * - Playhead arrastável (scrub)
 */
public final class TimelineView extends View {

    public interface Listener {
        void onSeekStart();
        void onSeek(long posMs);
        void onSeekEnd(long posMs);
        void onTrackTap(int trackIndex); // 0 = áudio
        void onRangeChanged(long startMs, long endMs);
        void onEffectTap(int index);
        void onEffectChanged(int index, long startMs, long endMs);
        void onAddEffect();
        /** Chamado antes de começar uma edição contínua (arrastar/redimensionar). */
        void onEditStart();
    }

    static final int MODE_NONE = 0;
    static final int MODE_SCRUB = 1;
    static final int MODE_TRIM_LEFT = 2;
    static final int MODE_TRIM_RIGHT = 3;
    static final int MODE_PAN = 4;
    static final int MODE_PINCH = 5;
    static final int MODE_FX_MOVE = 6;
    static final int MODE_FX_TRIM_L = 7;
    static final int MODE_FX_TRIM_R = 8;
    static final int MODE_FX_ADD = 9;

    final Theme theme;
    final Listener listener;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();

    float[] peaks = new float[AudioEngine.TIMELINE_PEAKS];
    long durationMs = 0;
    long positionMs = 0;
    boolean hasTrack = false;
    String trackLabel = "Adicionar música";

    long trimStartMs = 0;
    long trimEndMs = 0;

    final List<EffectClip> effects = new ArrayList<>();
    final List<List<Integer>> lanes = new ArrayList<>();
    int selectedEffect = -1;
    float lastMoveX = 0f;

    // Zoom / rolagem
    float zoom = 1f;
    long scrollMs = 0;

    int mode = MODE_NONE;
    float downX = 0f, downY = 0f;
    boolean moved = false;
    float pinchStartDist = 0f;
    float pinchStartZoom = 1f;
    long pinchFocusMs = 0;

    final float dp;

    float rulerY;
    float audioTop, audioBottom;
    float efxTop, efxBottom;

    public TimelineView(Context ctx, Theme theme, Listener listener) {
        super(ctx);
        this.theme = theme;
        this.listener = listener;
        this.dp = ctx.getResources().getDisplayMetrics().density;
        tp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
    }

    public void setPeaks(float[] newPeaks) {
        if (newPeaks != null) {
            this.peaks = newPeaks;
            invalidate();
        }
    }

    public void setState(boolean hasTrack, long posMs, long durMs,
                         String trackLabel, String fxLabel, String bgLabel) {
        boolean newTrack = durMs != this.durationMs;
        this.hasTrack = hasTrack;
        if (!scrubbing()) this.positionMs = posMs;
        this.durationMs = durMs;
        if (trackLabel != null) this.trackLabel = trackLabel;

        if (trimEndMs <= 0 || trimEndMs > durMs || newTrack) {
            trimStartMs = 0;
            trimEndMs = durMs;
        }
        if (newTrack) {
            zoom = 1f;
            scrollMs = 0;
        }
        invalidate();
    }

    public void setPosition(long posMs) {
        if (!scrubbing() && this.positionMs != posMs) {
            this.positionMs = posMs;
            invalidate();
        }
    }

    public void setRange(long startMs, long endMs) {
        this.trimStartMs = Math.max(0, startMs);
        this.trimEndMs = endMs > 0 ? endMs : durationMs;
        invalidate();
    }

    public void setEffects(List<EffectClip> list) {
        effects.clear();
        if (list != null) effects.addAll(list);
        if (selectedEffect >= effects.size()) selectedEffect = -1;
        packLanes();
        invalidate();
    }

    /** Distribui os clipes em linhas, uma por bloco sobreposto (igual ao CapCut). */
    void packLanes() {
        lanes.clear();
        java.util.List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < effects.size(); i++) order.add(i);
        java.util.Collections.sort(order, (a, b) ->
                Long.compare(effects.get(a).startMs, effects.get(b).startMs));
        for (int idx : order) {
            EffectClip e = effects.get(idx);
            boolean placed = false;
            for (List<Integer> lane : lanes) {
                int last = lane.get(lane.size() - 1);
                if (effects.get(last).endMs <= e.startMs + 60) {
                    lane.add(idx);
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                List<Integer> l = new ArrayList<>();
                l.add(idx);
                lanes.add(l);
            }
        }
    }

    float rowH() { return 32 * dp; }

    /** Zoom por botões (+/−), mantendo o playhead no centro. */
    public void zoomBy(float factor) {
        zoom = Math.max(1f, Math.min(6f, zoom * factor));
        if (zoom <= 1.001f) {
            scrollMs = 0;
        } else {
            scrollMs = Math.round(positionMs - visibleMs() / 2f);
            scrollMs = Math.max(0, Math.min(maxScroll(), scrollMs));
        }
        invalidate();
    }

    boolean scrubbing() { return mode == MODE_SCRUB; }

    /* ========================================================================
       GEOMETRIA
       ======================================================================== */
    float padL() { return 44 * dp; }
    float padR() { return 16 * dp; }
    float laneW() { return Math.max(1f, getWidth() - padL() - padR()); }

    long visibleMs() {
        long d = Math.max(1000, durationMs);
        return Math.max(1000, Math.round(d / zoom));
    }

    long maxScroll() {
        return Math.max(0, Math.max(1000, durationMs) - visibleMs());
    }

    float xOf(long ms) {
        float u = (ms - scrollMs) / (float) visibleMs();
        return padL() + u * laneW();
    }

    long msOf(float x) {
        float u = Math.max(0f, Math.min(1f, (x - padL()) / laneW()));
        return Math.round(scrollMs + u * visibleMs());
    }

    /* ========================================================================
       DESENHO
       ======================================================================== */
    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float padL = padL(), padR = padR(), laneW = laneW();

        // Linhas compactas (proporções do CapCut), ancoradas no topo
        float audioH = Math.max(48 * dp, Math.min(76 * dp, (h - 30 * dp) * 0.34f));
        float fxH = Math.max(36 * dp, Math.min(58 * dp, (h - 30 * dp) * 0.22f));
        float rulerH = 22 * dp;
        float yOff = 10 * dp;

        rulerY = yOff + rulerH;
        audioTop = rulerY + 8 * dp;
        audioBottom = audioTop + audioH;
        efxTop = audioBottom + 6 * dp;
        int rows = Math.max(1, lanes.size());
        efxBottom = efxTop + rows * rowH();

        // ---- Régua adaptativa ----
        tp.setTextSize(10f * dp);
        tp.setColor(Theme.withAlpha(theme.onSurfaceVariant, 200));
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setFakeBoldText(false);

        long step = chooseStep();
        long first = (scrollMs / step) * step;
        p.setStrokeWidth(1 * dp);
        for (long t = first; t <= scrollMs + visibleMs() + step; t += step) {
            if (t < 0 || t > durationMs) continue;
            float x = xOf(t);
            if (x < padL - 2 * dp || x > padL + laneW + 2 * dp) continue;
            p.setColor(Theme.withAlpha(theme.outlineVariant, 190));
            c.drawLine(x, rulerY - 7 * dp, x, rulerY - 1 * dp, p);
            tp.setTextAlign(Paint.Align.CENTER);
            c.drawText(formatShort(t), x, rulerY - 10 * dp, tp);

            long half = step / 2;
            if (half > 0) {
                float sx = xOf(t + half);
                if (sx < padL + laneW) {
                    p.setColor(Theme.withAlpha(theme.outlineVariant, 95));
                    c.drawLine(sx, rulerY - 4 * dp, sx, rulerY - 1 * dp, p);
                }
            }
        }

        // ---- Pista de áudio ----
        rf.set(padL, audioTop, padL + laneW, audioBottom);

        if (!hasTrack) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(theme.surfaceContainer);
            c.drawRoundRect(rf, 14 * dp, 14 * dp, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * dp);
            p.setColor(Theme.withAlpha(theme.primary, 120));
            c.drawRoundRect(rf, 14 * dp, 14 * dp, p);

            tp.setTextSize(12f * dp);
            tp.setColor(theme.primary);
            tp.setTextAlign(Paint.Align.CENTER);
            float ty = (audioTop + audioBottom) * 0.5f - (tp.descent() + tp.ascent()) * 0.5f;
            c.drawText("+  Adicionar música", padL + laneW * 0.5f, ty, tp);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.withAlpha(theme.primaryContainer, 210));
            c.drawRoundRect(rf, 14 * dp, 14 * dp, p);

            float midY = (audioTop + audioBottom) * 0.5f;
            float maxAmp = (audioBottom - audioTop) * 0.36f;

            float inX0 = Math.max(padL, xOf(trimStartMs));
            float inX1 = Math.min(padL + laneW, xOf(trimEndMs));

            // Forma de onda
            int bars = Math.max(24, Math.round(laneW / (3.4f * dp)));
            float stepX = laneW / bars;
            float bw = Math.max(1.4f * dp, stepX * 0.52f);
            for (int i = 0; i < bars; i++) {
                float u = (i + 0.5f) / bars;
                long tMs = scrollMs + Math.round(u * visibleMs());
                if (tMs < 0 || tMs > durationMs) continue;
                int pi = (int) Math.min(peaks.length - 1,
                        Math.round((tMs / (float) Math.max(1, durationMs)) * (peaks.length - 1)));
                float amp = Math.max(0.08f, peaks[pi]) * maxAmp;
                float bx = padL + i * stepX;
                boolean inside = tMs >= trimStartMs && tMs <= trimEndMs;
                boolean played = tMs <= positionMs;
                int col;
                if (!inside) col = Theme.withAlpha(theme.onSurface, 45);
                else if (played) col = theme.primary;
                else col = Theme.withAlpha(theme.onPrimaryContainer, 140);
                p.setColor(col);
                rf.set(bx, midY - amp, bx + bw, midY + amp);
                c.drawRoundRect(rf, bw * 0.5f, bw * 0.5f, p);
            }

            // Fora do recorte
            if (inX0 > padL) {
                p.setColor(0x66000000);
                c.drawRoundRect(padL, audioTop, inX0, audioBottom, 14 * dp, 14 * dp, p);
            }
            if (inX1 < padL + laneW) {
                p.setColor(0x66000000);
                c.drawRoundRect(inX1, audioTop, padL + laneW, audioBottom, 14 * dp, 14 * dp, p);
            }

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * dp);
            p.setColor(Theme.withAlpha(theme.primary, 150));
            c.drawRoundRect(rf, 14 * dp, 14 * dp, p);

            // Nome da faixa
            tp.setTextSize(9.5f * dp);
            tp.setFakeBoldText(true);
            String label = clipText(trackLabel, tp, laneW * 0.45f);
            float lw = tp.measureText(label) + 12 * dp;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.withAlpha(theme.surfaceContainerLowest, 200));
            rf.set(padL + 8 * dp, audioTop + 6 * dp, padL + 8 * dp + lw, audioTop + 20 * dp);
            c.drawRoundRect(rf, 5 * dp, 5 * dp, p);
            tp.setColor(theme.onSurface);
            tp.setTextAlign(Paint.Align.LEFT);
            c.drawText(label, padL + 14 * dp, audioTop + 16.5f * dp, tp);
            tp.setFakeBoldText(false);

            drawHandle(c, Math.max(padL, inX0));
            drawHandle(c, Math.min(padL + laneW, inX1));

            tp.setTextSize(9f * dp);
            tp.setColor(Theme.withAlpha(theme.onSurface, 200));
            tp.setTextAlign(Paint.Align.RIGHT);
            c.drawText(formatShort(Math.max(0, trimEndMs - trimStartMs)),
                    Math.min(padL + laneW, inX1) - 16 * dp, audioTop + 16 * dp, tp);
        }

        // ---- Trilhas de efeitos (uma linha por bloco sobreposto) ----
        for (int lane = 0; lane < rows; lane++) {
            float top = efxTop + lane * rowH();
            float bottom = top + rowH() - 3 * dp;
            rf.set(padL, top, padL + laneW, bottom);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.withAlpha(theme.surfaceContainer, 220));
            c.drawRoundRect(rf, 9 * dp, 9 * dp, p);
        }

        if (effects.isEmpty()) {
            tp.setTextSize(11f * dp);
            tp.setColor(Theme.withAlpha(theme.onSurfaceVariant, 210));
            tp.setTextAlign(Paint.Align.CENTER);
            float ty = efxTop + rowH() * 0.5f - (tp.descent() + tp.ascent()) * 0.5f;
            c.drawText("+  Adicionar efeito, partícula ou animação", padL + laneW * 0.5f, ty, tp);
        } else {
            tp.setTextSize(10f * dp);
            tp.setFakeBoldText(true);
            tp.setTextAlign(Paint.Align.LEFT);
            for (int lane = 0; lane < rows; lane++) {
                float top = efxTop + lane * rowH();
                float bottom = top + rowH() - 3 * dp;
                for (int gi : lanes.get(lane)) {
                    EffectClip e = effects.get(gi);
                    float x0 = Math.max(padL, xOf(e.startMs));
                    float x1 = Math.min(padL + laneW, xOf(e.endMs));
                    if (x1 <= padL || x0 >= padL + laneW || x1 - x0 < 2) continue;
                    boolean sel = gi == selectedEffect;
                    rf.set(x0 + 1, top + 2 * dp, Math.max(x0 + 12 * dp, x1 - 1), bottom - 2 * dp);
                    p.setColor(Theme.withAlpha(e.color(), sel ? 255 : 220));
                    c.drawRoundRect(rf, 8 * dp, 8 * dp, p);
                    if (sel) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(1.6f * dp);
                        p.setColor(0xFFFFFFFF);
                        c.drawRoundRect(rf, 8 * dp, 8 * dp, p);
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(theme.lime);
                        c.drawRoundRect(rf.left + 1, rf.top + 3 * dp, rf.left + 6 * dp,
                                rf.bottom - 3 * dp, 3 * dp, 3 * dp, p);
                        c.drawRoundRect(rf.right - 6 * dp, rf.top + 3 * dp, rf.right - 1,
                                rf.bottom - 3 * dp, 3 * dp, 3 * dp, p);
                    }
                    tp.setColor(0xFF1A1023);
                    c.drawText(clipText(e.name(), tp, rf.width() - 14 * dp),
                            rf.left + 8 * dp, rf.centerY() - (tp.descent() + tp.ascent()) * 0.5f, tp);
                }
            }
            tp.setFakeBoldText(false);
        }

        // ---- Trilho lateral (tipos de trilha) ----
        drawRailIcon(c, Theme.ICON_AUDIO, audioTop, audioBottom);
        drawRailIcon(c, Theme.ICON_PARTICLES, efxTop, efxBottom);

        // ---- Playhead (altura total, como no CapCut) ----
        float phX = xOf(positionMs);
        if (phX >= padL - 2 * dp && phX <= padL + laneW + 2 * dp) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * dp);
            p.setColor(theme.paper);
            c.drawLine(phX, rulerY - 12 * dp, phX, h, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(theme.paper);
            rf.set(phX - 5 * dp, rulerY - 14 * dp, phX + 5 * dp, rulerY - 2 * dp);
            c.drawRoundRect(rf, 3 * dp, 3 * dp, p);
        }
    }

    final Theme.IconDrawable railAudio = new Theme.IconDrawable(Theme.ICON_AUDIO, 0xFF000000);
    final Theme.IconDrawable railFx = new Theme.IconDrawable(Theme.ICON_PARTICLES, 0xFF000000);

    void drawRailIcon(Canvas c, int type, float top, float bottom) {
        float size = 26 * dp;
        float cx = 8 * dp;
        float cy = (top + bottom) * 0.5f;
        rf.set(cx, cy - size / 2f, cx + size, cy + size / 2f);

        p.setStyle(Paint.Style.FILL);
        p.setColor(Theme.withAlpha(theme.surfaceContainerHigh, 235));
        c.drawRoundRect(rf, 8 * dp, 8 * dp, p);

        Theme.IconDrawable icon = type == Theme.ICON_AUDIO ? railAudio : railFx;
        icon.setColor(theme.onSurfaceVariant);
        float is = size * 0.62f;
        icon.setBounds(Math.round(cx + (size - is) / 2f), Math.round(cy - is / 2f),
                Math.round(cx + (size + is) / 2f), Math.round(cy + is / 2f));
        icon.draw(c);
    }

    void drawHandle(Canvas c, float x) {
        float halfW = 6 * dp;
        rf.set(x, audioTop + 5 * dp, x + halfW * 2, audioBottom - 5 * dp);

        p.setStyle(Paint.Style.FILL);
        p.setColor(theme.lime);
        c.drawRoundRect(rf, 5 * dp, 5 * dp, p);

        p.setColor(Theme.withAlpha(theme.onSecondary, 200));
        p.setStrokeWidth(1.4f * dp);
        float cx = rf.centerX();
        c.drawLine(cx - 1.6f * dp, rf.top + 8 * dp, cx - 1.6f * dp, rf.bottom - 8 * dp, p);
        c.drawLine(cx + 1.6f * dp, rf.top + 8 * dp, cx + 1.6f * dp, rf.bottom - 8 * dp, p);
    }

    long chooseStep() {
        long[] steps = {1000, 2000, 5000, 10000, 15000, 30000, 60000, 120000};
        float minPx = 58 * dp;
        long vis = visibleMs();
        for (long st : steps) {
            if (st / (float) vis * laneW() >= minPx) return st;
        }
        return steps[steps.length - 1];
    }

    /* ========================================================================
       TOQUE
       ======================================================================== */
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        float x = ev.getX();
        float y = ev.getY();

        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downX = x;
                downY = y;
                moved = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);

                // Trilha de efeitos
                if (y >= efxTop - 2 * dp && y <= efxBottom + 2 * dp) {
                    lastMoveX = x;
                    int hit = -1;
                    int lane = (int) ((y - efxTop) / rowH());
                    if (lane >= 0 && lane < lanes.size()) {
                        for (int gi : lanes.get(lane)) {
                            float x0 = xOf(effects.get(gi).startMs);
                            float x1 = xOf(effects.get(gi).endMs);
                            if (x >= x0 - 12 * dp && x <= x1 + 12 * dp) { hit = gi; break; }
                        }
                    }
                    if (hit < 0) {
                        for (int i = 0; i < effects.size(); i++) {
                            float x0 = xOf(effects.get(i).startMs);
                            float x1 = xOf(effects.get(i).endMs);
                            if (x >= x0 - 12 * dp && x <= x1 + 12 * dp) { hit = i; break; }
                        }
                    }
                    if (hit >= 0) {
                        selectedEffect = hit;
                        EffectClip e = effects.get(hit);
                        float x0 = xOf(e.startMs), x1 = xOf(e.endMs);
                        boolean wide = (x1 - x0) > 64 * dp;
                        if (wide && Math.abs(x - x0) < 18 * dp) mode = MODE_FX_TRIM_L;
                        else if (wide && Math.abs(x - x1) < 18 * dp) mode = MODE_FX_TRIM_R;
                        else mode = MODE_FX_MOVE;
                        if (listener != null) listener.onEditStart();
                        invalidate();
                    } else {
                        mode = MODE_FX_ADD;
                    }
                    return true;
                }

                if (hasTrack && durationMs > 0) {
                    float lx = xOf(trimStartMs);
                    float rx = xOf(trimEndMs);
                    if (Math.abs(x - lx) < 22 * dp && y >= audioTop - 6 * dp && y <= audioBottom + 6 * dp) {
                        mode = MODE_TRIM_LEFT;
                        if (listener != null) listener.onEditStart();
                        return true;
                    }
                    if (Math.abs(x - rx) < 22 * dp && y >= audioTop - 6 * dp && y <= audioBottom + 6 * dp) {
                        mode = MODE_TRIM_RIGHT;
                        if (listener != null) listener.onEditStart();
                        return true;
                    }
                }
                if (y <= rulerY && zoom > 1.001f) {
                    mode = MODE_PAN;
                    return true;
                }
                if (hasTrack && durationMs > 0 && y >= audioTop - 8 * dp && y <= audioBottom + 8 * dp) {
                    mode = MODE_SCRUB;
                    if (listener != null) listener.onSeekStart();
                    long target = msOf(x);
                    positionMs = target;
                    invalidate();
                    if (listener != null) listener.onSeek(target);
                    return true;
                }
                return true;
            }

            case MotionEvent.ACTION_POINTER_DOWN: {
                if (ev.getPointerCount() >= 2 && durationMs > 0) {
                    pinchStartDist = dist(ev);
                    pinchStartZoom = zoom;
                    pinchFocusMs = msOf((ev.getX(0) + ev.getX(1)) * 0.5f);
                    mode = MODE_PINCH;
                }
                return true;
            }

            case MotionEvent.ACTION_MOVE: {
                if (Math.abs(x - downX) > 6 * dp || Math.abs(y - downY) > 6 * dp) moved = true;

                if (mode == MODE_PINCH && ev.getPointerCount() >= 2) {
                    float d = dist(ev);
                    if (pinchStartDist > 1f) {
                        zoom = Math.max(1f, Math.min(6f, pinchStartZoom * (d / pinchStartDist)));
                        float focusX = (ev.getX(0) + ev.getX(1)) * 0.5f;
                        scrollMs = Math.round(pinchFocusMs - ((focusX - padL()) / laneW()) * visibleMs());
                        scrollMs = Math.max(0, Math.min(maxScroll(), scrollMs));
                        invalidate();
                    }
                    return true;
                }
                if (mode == MODE_FX_MOVE || mode == MODE_FX_TRIM_L || mode == MODE_FX_TRIM_R) {
                    if (!moved || selectedEffect < 0 || selectedEffect >= effects.size()) return true;
                    EffectClip e = effects.get(selectedEffect);
                    long dur = Math.max(1000, durationMs);
                    if (mode == MODE_FX_MOVE) {
                        long delta = Math.round((x - lastMoveX) / laneW() * visibleMs());
                        long len = Math.max(1000, e.endMs - e.startMs);
                        long st = Math.max(0, Math.min(dur - len, e.startMs + delta));
                        e.startMs = st;
                        e.endMs = st + len;
                        lastMoveX = x;
                    } else if (mode == MODE_FX_TRIM_L) {
                        e.startMs = Math.max(0, Math.min(e.endMs - 1000, msOf(x)));
                    } else {
                        e.endMs = Math.min(dur, Math.max(e.startMs + 1000, msOf(x)));
                    }
                    if (listener != null) listener.onEffectChanged(selectedEffect, e.startMs, e.endMs);
                    invalidate();
                    return true;
                }
                if (mode == MODE_TRIM_LEFT) {
                    long t = Math.max(0, Math.min(trimEndMs - 1000, msOf(x)));
                    trimStartMs = t;
                    if (listener != null) listener.onRangeChanged(trimStartMs, trimEndMs);
                    invalidate();
                    return true;
                }
                if (mode == MODE_TRIM_RIGHT) {
                    long t = Math.min(durationMs, Math.max(trimStartMs + 1000, msOf(x)));
                    trimEndMs = t;
                    if (listener != null) listener.onRangeChanged(trimStartMs, trimEndMs);
                    invalidate();
                    return true;
                }
                if (mode == MODE_PAN) {
                    float dx = x - downX;
                    downX = x;
                    scrollMs -= Math.round(dx / laneW() * visibleMs());
                    scrollMs = Math.max(0, Math.min(maxScroll(), scrollMs));
                    invalidate();
                    return true;
                }
                if (mode == MODE_SCRUB) {
                    long target = msOf(x);
                    positionMs = target;
                    invalidate();
                    if (listener != null) listener.onSeek(target);
                    return true;
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (mode == MODE_SCRUB) {
                    long target = msOf(x);
                    positionMs = target;
                    if (listener != null) listener.onSeekEnd(target);
                    if (!moved && !hasTrack && listener != null) listener.onTrackTap(0);
                } else if (mode == MODE_TRIM_LEFT || mode == MODE_TRIM_RIGHT) {
                    if (listener != null) listener.onRangeChanged(trimStartMs, trimEndMs);
                } else if (mode == MODE_FX_ADD) {
                    if (!moved && listener != null) listener.onAddEffect();
                } else if ((mode == MODE_FX_MOVE || mode == MODE_FX_TRIM_L || mode == MODE_FX_TRIM_R)
                        && !moved && listener != null) {
                    listener.onEffectTap(selectedEffect);
                } else if (mode == MODE_FX_MOVE || mode == MODE_FX_TRIM_L || mode == MODE_FX_TRIM_R) {
                    packLanes();
                } else if (!moved && listener != null && ev.getActionMasked() == MotionEvent.ACTION_UP
                        && y >= audioTop - 8 * dp && y <= audioBottom + 8 * dp) {
                    listener.onTrackTap(0);
                }
                mode = MODE_NONE;
                return true;
            }
        }
        return true;
    }

    static float dist(MotionEvent ev) {
        if (ev.getPointerCount() < 2) return 0f;
        float dx = ev.getX(0) - ev.getX(1);
        float dy = ev.getY(0) - ev.getY(1);
        return (float) Math.hypot(dx, dy);
    }

    static String clipText(String s, Paint p, float maxW) {
        if (s == null) return "";
        if (p.measureText(s) <= maxW) return s;
        int end = s.length();
        while (end > 3 && p.measureText(s.substring(0, end) + "…") > maxW) end--;
        return s.substring(0, end) + "…";
    }

    public static String formatShort(long ms) {
        long sec = Math.max(0, ms / 1000);
        return String.format("%d:%02d", sec / 60, sec % 60);
    }
}

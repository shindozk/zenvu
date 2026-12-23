package com.zenvu.app.shindozk.ui.components;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;

/**
 * Sistema de design Material You (MD3) puro em modo escuro de estúdio.
 * No Android 12+ (API 31+), lê a paleta dinâmica real do papel de parede do usuário.
 */
public final class Theme {

    // Superfícies tonais (estúdio violeta profundo)
    public int background;
    public int surfaceContainerLowest;
    public int surfaceContainerLow;
    public int surfaceContainer;
    public int surfaceContainerHigh;
    public int surfaceContainerHighest;

    // Acentos expressivos
    public int primary;
    public int onPrimary;
    public int primaryContainer;
    public int onPrimaryContainer;
    public int secondary;
    public int onSecondary;
    public int secondaryContainer;
    public int onSecondaryContainer;
    public int tertiary;

    // Tipografia e bordas sutis
    public int onSurface;
    public int onSurfaceVariant;
    public int outline;
    public int outlineVariant;
    public int error;

    // Cores de marca (nomes mantidos por compatibilidade; agora na paleta escura
    // com acento violeta vivo, como nas referências de UI de editor de vídeo).
    public int paper = 0xFFFFFFFF;
    public int onPaper = 0xFF0B0B0F;
    public int lime = 0xFF7C4DFF;      // acento principal (seleção)
    public int salmon = 0xFF7C4DFF;     // acento de ação (reproduzir/exportar)
    public int cyan = 0xFF4DD8FF;
    public int violet = 0xFF7C4DFF;

    public final boolean isDynamic;

    public Theme(Context ctx) {
        // Tema escuro premium: carvão profundo + violeta vivo
        background = 0xFF0B0B0F;
        surfaceContainerLowest = 0xFF070709;
        surfaceContainerLow = 0xFF121216;
        surfaceContainer = 0xFF18181D;
        surfaceContainerHigh = 0xFF202027;
        surfaceContainerHighest = 0xFF2A2A33;

        primary = 0xFF7C4DFF;
        onPrimary = 0xFFFFFFFF;
        primaryContainer = 0xFF2B1D52;
        onPrimaryContainer = 0xFFDDD1FF;

        secondary = 0xFF4D8BFF;
        onSecondary = 0xFFFFFFFF;
        secondaryContainer = 0xFF16244A;
        onSecondaryContainer = 0xFFCFDEFF;

        tertiary = 0xFFFF6FAE;

        onSurface = 0xFFF5F5F7;
        onSurfaceVariant = 0xFF9A9AA5;
        outline = 0xFF6E6E7A;
        outlineVariant = 0xFF2E2E38;
        error = 0xFFFF6B6B;

        // Acento escolhido nas configurações (aplicado em todo o app)
        int accent = 0;
        try {
            accent = ctx.getSharedPreferences("zenvu_settings", Context.MODE_PRIVATE)
                    .getInt("accent", 0);
        } catch (Throwable ignored) { }
        applyAccent(accent);

        isDynamic = false;
    }

    public static final String[] ACCENT_NAMES = {"Violeta", "Azul", "Rosa", "Verde"};
    public static final int[] ACCENT_COLORS = {
            0xFF7C4DFF, 0xFF4D8BFF, 0xFFFF5C8A, 0xFF3DDC97
    };

    /** Recolore o acento do app inteiro (chamado no construtor). */
    public void applyAccent(int index) {
        int i = Math.max(0, Math.min(ACCENT_COLORS.length - 1, index));
        int a = ACCENT_COLORS[i];
        primary = a;
        lime = a;
        salmon = a;
        violet = a;
        secondary = i == 0 ? 0xFF4D8BFF : ACCENT_COLORS[(i + 1) % ACCENT_COLORS.length];
        primaryContainer = blend(0xFF000000, a, 0.22f);
        onPrimaryContainer = blend(0xFFFFFFFF, a, 0.30f);
        secondaryContainer = blend(0xFF000000, secondary, 0.25f);
        onSecondaryContainer = blend(0xFFFFFFFF, secondary, 0.35f);
    }

    private static int getSysColor(Context ctx, int resId, int fallback) {
        try {
            return ctx.getColor(resId);
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static int blend(int c1, int c2, float ratio) {
        float inv = 1f - ratio;
        int a = Math.round(Color.alpha(c1) * inv + Color.alpha(c2) * ratio);
        int r = Math.round(Color.red(c1) * inv + Color.red(c2) * ratio);
        int g = Math.round(Color.green(c1) * inv + Color.green(c2) * ratio);
        int b = Math.round(Color.blue(c1) * inv + Color.blue(c2) * ratio);
        return Color.argb(a, r, g, b);
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }

    public static int dp(Context ctx, float d) {
        return Math.round(d * ctx.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable roundRect(int fill, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    public static GradientDrawable roundRectStroke(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable gd = roundRect(fill, radiusPx);
        gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static GradientDrawable topRounded(int fill, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        gd.setCornerRadii(new float[]{radiusPx, radiusPx, radiusPx, radiusPx, 0, 0, 0, 0});
        return gd;
    }

    public static Drawable rippleRound(int fill, float radiusPx, int rippleColor) {
        GradientDrawable bg = roundRect(fill, radiusPx);
        GradientDrawable mask = roundRect(0xFFFFFFFF, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, mask);
    }

    public static Drawable rippleRoundStroke(int fill, float radiusPx, int stroke, int strokePx, int rippleColor) {
        GradientDrawable bg = roundRectStroke(fill, radiusPx, stroke, strokePx);
        GradientDrawable mask = roundRect(0xFFFFFFFF, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, mask);
    }

    public static Drawable rippleCircle(int fill, int rippleColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(fill);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(0xFFFFFFFF);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, mask);
    }

    /* ========================================================================
       ÍCONES VETORIAIS (estilo Material Symbols Rounded, desenhados em Canvas)
       ======================================================================== */
    public static final int ICON_PLAY       = 1;
    public static final int ICON_PAUSE      = 2;
    public static final int ICON_BACK_5     = 3;
    public static final int ICON_FWD_5      = 4;
    public static final int ICON_FULLSCREEN = 5;
    public static final int ICON_EXIT_FULL  = 6;
    public static final int ICON_AUDIO      = 7;
    public static final int ICON_STYLE      = 8;
    public static final int ICON_PALETTE    = 9;
    public static final int ICON_BEAT       = 10;
    public static final int ICON_PARTICLES  = 11;
    public static final int ICON_BG         = 12;
    public static final int ICON_TEXT       = 13;
    public static final int ICON_RATIO      = 14;
    public static final int ICON_EXPORT     = 15;
    public static final int ICON_CHECK      = 16;
    public static final int ICON_CLOSE      = 17;
    public static final int ICON_PLUS       = 18;
    public static final int ICON_RESET      = 19;
    public static final int ICON_LOGO       = 20;
    public static final int ICON_PRESETS    = 21;
    public static final int ICON_BACK       = 22;
    public static final int ICON_MORE       = 23;
    public static final int ICON_TRASH      = 24;
    public static final int ICON_EDIT       = 25;
    public static final int ICON_COPY       = 26;
    public static final int ICON_VOLUME     = 27;
    public static final int ICON_VOLUME_OFF = 28;
    public static final int ICON_FOLDER     = 29;
    public static final int ICON_UNDO       = 30;
    public static final int ICON_REDO       = 31;

    public static class IconDrawable extends Drawable {
        private final int type;
        private int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        public IconDrawable(int type, int color) {
            this.type = type;
            this.color = color;
            p.setColor(color);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        public void setColor(int c) {
            this.color = c;
            p.setColor(c);
            invalidateSelf();
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            float s = Math.min(w, h);
            float ox = b.left + (w - s) * 0.5f;
            float oy = b.top + (h - s) * 0.5f;
            float sw = s * 0.085f;
            p.setColor(color);
            p.setStrokeWidth(sw);

            c.save();
            c.translate(ox, oy);
            switch (type) {
                case ICON_PLAY:
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.31f, s * 0.21f);
                    path.lineTo(s * 0.78f, s * 0.50f);
                    path.lineTo(s * 0.31f, s * 0.79f);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case ICON_PAUSE:
                    p.setStyle(Paint.Style.FILL);
                    rf.set(s * 0.27f, s * 0.22f, s * 0.43f, s * 0.78f);
                    c.drawRoundRect(rf, s * 0.06f, s * 0.06f, p);
                    rf.set(s * 0.57f, s * 0.22f, s * 0.73f, s * 0.78f);
                    c.drawRoundRect(rf, s * 0.06f, s * 0.06f, p);
                    break;
                case ICON_BACK_5:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.20f, s * 0.22f, s * 0.80f, s * 0.82f);
                    c.drawArc(rf, -65, 290, false, p);
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.48f, s * 0.12f);
                    path.lineTo(s * 0.34f, s * 0.24f);
                    path.lineTo(s * 0.50f, s * 0.33f);
                    path.close();
                    c.drawPath(path, p);
                    p.setTextSize(s * 0.30f);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setFakeBoldText(true);
                    c.drawText("5", s * 0.50f, s * 0.63f, p);
                    break;
                case ICON_FWD_5:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.20f, s * 0.22f, s * 0.80f, s * 0.82f);
                    c.drawArc(rf, -115, -290, false, p);
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.52f, s * 0.12f);
                    path.lineTo(s * 0.66f, s * 0.24f);
                    path.lineTo(s * 0.50f, s * 0.33f);
                    path.close();
                    c.drawPath(path, p);
                    p.setTextSize(s * 0.30f);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setFakeBoldText(true);
                    c.drawText("5", s * 0.50f, s * 0.63f, p);
                    break;
                case ICON_FULLSCREEN:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.20f, s * 0.38f, s * 0.20f, s * 0.20f, p);
                    c.drawLine(s * 0.20f, s * 0.20f, s * 0.38f, s * 0.20f, p);
                    c.drawLine(s * 0.62f, s * 0.20f, s * 0.80f, s * 0.20f, p);
                    c.drawLine(s * 0.80f, s * 0.20f, s * 0.80f, s * 0.38f, p);
                    c.drawLine(s * 0.80f, s * 0.62f, s * 0.80f, s * 0.80f, p);
                    c.drawLine(s * 0.80f, s * 0.80f, s * 0.62f, s * 0.80f, p);
                    c.drawLine(s * 0.38f, s * 0.80f, s * 0.20f, s * 0.80f, p);
                    c.drawLine(s * 0.20f, s * 0.80f, s * 0.20f, s * 0.62f, p);
                    break;
                case ICON_EXIT_FULL:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.38f, s * 0.20f, s * 0.38f, s * 0.38f, p);
                    c.drawLine(s * 0.38f, s * 0.38f, s * 0.20f, s * 0.38f, p);
                    c.drawLine(s * 0.62f, s * 0.20f, s * 0.62f, s * 0.38f, p);
                    c.drawLine(s * 0.62f, s * 0.38f, s * 0.80f, s * 0.38f, p);
                    c.drawLine(s * 0.62f, s * 0.80f, s * 0.62f, s * 0.62f, p);
                    c.drawLine(s * 0.62f, s * 0.62f, s * 0.80f, s * 0.62f, p);
                    c.drawLine(s * 0.38f, s * 0.80f, s * 0.38f, s * 0.62f, p);
                    c.drawLine(s * 0.38f, s * 0.62f, s * 0.20f, s * 0.62f, p);
                    break;
                case ICON_AUDIO:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.44f, s * 0.66f, s * 0.44f, s * 0.22f, p);
                    c.drawLine(s * 0.44f, s * 0.22f, s * 0.78f, s * 0.16f, p);
                    c.drawLine(s * 0.78f, s * 0.16f, s * 0.78f, s * 0.58f, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(s * 0.33f, s * 0.69f, s * 0.13f, p);
                    c.drawCircle(s * 0.67f, s * 0.61f, s * 0.13f, p);
                    break;
                case ICON_STYLE:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.18f, s * 0.58f, s * 0.18f, s * 0.42f, p);
                    c.drawLine(s * 0.34f, s * 0.74f, s * 0.34f, s * 0.26f, p);
                    c.drawLine(s * 0.50f, s * 0.84f, s * 0.50f, s * 0.16f, p);
                    c.drawLine(s * 0.66f, s * 0.70f, s * 0.66f, s * 0.30f, p);
                    c.drawLine(s * 0.82f, s * 0.56f, s * 0.82f, s * 0.44f, p);
                    break;
                case ICON_PALETTE:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawCircle(s * 0.50f, s * 0.50f, s * 0.33f, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(s * 0.38f, s * 0.42f, s * 0.065f, p);
                    c.drawCircle(s * 0.56f, s * 0.36f, s * 0.065f, p);
                    c.drawCircle(s * 0.64f, s * 0.53f, s * 0.065f, p);
                    c.drawCircle(s * 0.44f, s * 0.63f, s * 0.065f, p);
                    break;
                case ICON_BEAT:
                    p.setStyle(Paint.Style.STROKE);
                    path.reset();
                    path.moveTo(s * 0.12f, s * 0.52f);
                    path.lineTo(s * 0.28f, s * 0.52f);
                    path.lineTo(s * 0.39f, s * 0.24f);
                    path.lineTo(s * 0.54f, s * 0.78f);
                    path.lineTo(s * 0.67f, s * 0.36f);
                    path.lineTo(s * 0.75f, s * 0.52f);
                    path.lineTo(s * 0.88f, s * 0.52f);
                    c.drawPath(path, p);
                    break;
                case ICON_PARTICLES:
                    p.setStyle(Paint.Style.FILL);
                    drawSparkle(c, s * 0.44f, s * 0.46f, s * 0.24f);
                    drawSparkle(c, s * 0.74f, s * 0.28f, s * 0.12f);
                    c.drawCircle(s * 0.73f, s * 0.70f, s * 0.06f, p);
                    c.drawCircle(s * 0.26f, s * 0.76f, s * 0.045f, p);
                    break;
                case ICON_BG:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.16f, s * 0.20f, s * 0.84f, s * 0.80f);
                    c.drawRoundRect(rf, s * 0.10f, s * 0.10f, p);
                    path.reset();
                    path.moveTo(s * 0.22f, s * 0.68f);
                    path.lineTo(s * 0.40f, s * 0.46f);
                    path.lineTo(s * 0.55f, s * 0.62f);
                    path.lineTo(s * 0.66f, s * 0.50f);
                    path.lineTo(s * 0.78f, s * 0.68f);
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(s * 0.65f, s * 0.35f, s * 0.06f, p);
                    break;
                case ICON_TEXT:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.20f, s * 0.25f, s * 0.80f, s * 0.25f, p);
                    c.drawLine(s * 0.50f, s * 0.25f, s * 0.50f, s * 0.78f, p);
                    c.drawLine(s * 0.36f, s * 0.78f, s * 0.64f, s * 0.78f, p);
                    break;
                case ICON_RATIO:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.16f, s * 0.24f, s * 0.84f, s * 0.76f);
                    c.drawRoundRect(rf, s * 0.09f, s * 0.09f, p);
                    c.drawLine(s * 0.30f, s * 0.46f, s * 0.30f, s * 0.37f, p);
                    c.drawLine(s * 0.30f, s * 0.37f, s * 0.40f, s * 0.37f, p);
                    c.drawLine(s * 0.70f, s * 0.54f, s * 0.70f, s * 0.63f, p);
                    c.drawLine(s * 0.70f, s * 0.63f, s * 0.60f, s * 0.63f, p);
                    break;
                case ICON_EXPORT:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.50f, s * 0.18f, s * 0.50f, s * 0.62f, p);
                    c.drawLine(s * 0.32f, s * 0.36f, s * 0.50f, s * 0.18f, p);
                    c.drawLine(s * 0.68f, s * 0.36f, s * 0.50f, s * 0.18f, p);
                    path.reset();
                    path.moveTo(s * 0.20f, s * 0.58f);
                    path.lineTo(s * 0.20f, s * 0.78f);
                    path.lineTo(s * 0.80f, s * 0.78f);
                    path.lineTo(s * 0.80f, s * 0.58f);
                    c.drawPath(path, p);
                    break;
                case ICON_CHECK:
                    p.setStyle(Paint.Style.STROKE);
                    path.reset();
                    path.moveTo(s * 0.20f, s * 0.52f);
                    path.lineTo(s * 0.41f, s * 0.72f);
                    path.lineTo(s * 0.80f, s * 0.30f);
                    c.drawPath(path, p);
                    break;
                case ICON_CLOSE:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.26f, s * 0.26f, s * 0.74f, s * 0.74f, p);
                    c.drawLine(s * 0.74f, s * 0.26f, s * 0.26f, s * 0.74f, p);
                    break;
                case ICON_PLUS:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.50f, s * 0.20f, s * 0.50f, s * 0.80f, p);
                    c.drawLine(s * 0.20f, s * 0.50f, s * 0.80f, s * 0.50f, p);
                    break;
                case ICON_RESET:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.22f, s * 0.22f, s * 0.78f, s * 0.78f);
                    c.drawArc(rf, -45, 280, false, p);
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.22f, s * 0.22f);
                    path.lineTo(s * 0.22f, s * 0.44f);
                    path.lineTo(s * 0.42f, s * 0.36f);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case ICON_PRESETS:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.16f, s * 0.16f, s * 0.45f, s * 0.45f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    rf.set(s * 0.55f, s * 0.16f, s * 0.84f, s * 0.45f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    rf.set(s * 0.16f, s * 0.55f, s * 0.45f, s * 0.84f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    rf.set(s * 0.55f, s * 0.55f, s * 0.84f, s * 0.84f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    break;
                case ICON_LOGO:
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(s * 0.075f);
                    c.drawCircle(s * 0.50f, s * 0.50f, s * 0.24f, p);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        float r1 = s * 0.34f;
                        float r2 = (i % 2 == 0) ? s * 0.46f : s * 0.41f;
                        c.drawLine(
                                s * 0.50f + (float) Math.cos(a) * r1,
                                s * 0.50f + (float) Math.sin(a) * r1,
                                s * 0.50f + (float) Math.cos(a) * r2,
                                s * 0.50f + (float) Math.sin(a) * r2, p);
                    }
                    break;
                case ICON_BACK:
                    p.setStyle(Paint.Style.STROKE);
                    path.reset();
                    path.moveTo(s * 0.62f, s * 0.26f);
                    path.lineTo(s * 0.38f, s * 0.50f);
                    path.lineTo(s * 0.62f, s * 0.74f);
                    c.drawPath(path, p);
                    break;
                case ICON_MORE:
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(s * 0.50f, s * 0.28f, s * 0.07f, p);
                    c.drawCircle(s * 0.50f, s * 0.50f, s * 0.07f, p);
                    c.drawCircle(s * 0.50f, s * 0.72f, s * 0.07f, p);
                    break;
                case ICON_TRASH:
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.22f, s * 0.30f, s * 0.78f, s * 0.30f, p);
                    c.drawLine(s * 0.42f, s * 0.30f, s * 0.42f, s * 0.20f, p);
                    c.drawLine(s * 0.42f, s * 0.20f, s * 0.58f, s * 0.20f, p);
                    c.drawLine(s * 0.58f, s * 0.20f, s * 0.58f, s * 0.30f, p);
                    path.reset();
                    path.moveTo(s * 0.30f, s * 0.30f);
                    path.lineTo(s * 0.35f, s * 0.80f);
                    path.lineTo(s * 0.65f, s * 0.80f);
                    path.lineTo(s * 0.70f, s * 0.30f);
                    c.drawPath(path, p);
                    break;
                case ICON_EDIT:
                    p.setStyle(Paint.Style.STROKE);
                    path.reset();
                    path.moveTo(s * 0.24f, s * 0.76f);
                    path.lineTo(s * 0.30f, s * 0.56f);
                    path.lineTo(s * 0.64f, s * 0.22f);
                    path.lineTo(s * 0.78f, s * 0.36f);
                    path.lineTo(s * 0.44f, s * 0.70f);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case ICON_COPY:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.18f, s * 0.26f, s * 0.62f, s * 0.70f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    rf.set(s * 0.38f, s * 0.34f, s * 0.82f, s * 0.78f);
                    c.drawRoundRect(rf, s * 0.08f, s * 0.08f, p);
                    break;
                case ICON_VOLUME:
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.18f, s * 0.42f);
                    path.lineTo(s * 0.30f, s * 0.42f);
                    path.lineTo(s * 0.44f, s * 0.28f);
                    path.lineTo(s * 0.44f, s * 0.72f);
                    path.lineTo(s * 0.30f, s * 0.58f);
                    path.lineTo(s * 0.18f, s * 0.58f);
                    path.close();
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.40f, s * 0.32f, s * 0.66f, s * 0.68f);
                    c.drawArc(rf, -50, 100, false, p);
                    rf.set(s * 0.40f, s * 0.20f, s * 0.82f, s * 0.80f);
                    c.drawArc(rf, -50, 100, false, p);
                    break;
                case ICON_VOLUME_OFF:
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.16f, s * 0.42f);
                    path.lineTo(s * 0.28f, s * 0.42f);
                    path.lineTo(s * 0.42f, s * 0.28f);
                    path.lineTo(s * 0.42f, s * 0.72f);
                    path.lineTo(s * 0.28f, s * 0.58f);
                    path.lineTo(s * 0.16f, s * 0.58f);
                    path.close();
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(s * 0.58f, s * 0.38f, s * 0.82f, s * 0.62f, p);
                    c.drawLine(s * 0.82f, s * 0.38f, s * 0.58f, s * 0.62f, p);
                    break;
                case ICON_UNDO:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.22f, s * 0.30f, s * 0.78f, s * 0.86f);
                    c.drawArc(rf, 210, -240, false, p);
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.12f, s * 0.46f);
                    path.lineTo(s * 0.34f, s * 0.36f);
                    path.lineTo(s * 0.33f, s * 0.58f);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case ICON_REDO:
                    p.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.22f, s * 0.30f, s * 0.78f, s * 0.86f);
                    c.drawArc(rf, -30, 240, false, p);
                    p.setStyle(Paint.Style.FILL);
                    path.reset();
                    path.moveTo(s * 0.88f, s * 0.46f);
                    path.lineTo(s * 0.66f, s * 0.36f);
                    path.lineTo(s * 0.67f, s * 0.58f);
                    path.close();
                    c.drawPath(path, p);
                    break;
                case ICON_FOLDER:
                    p.setStyle(Paint.Style.STROKE);
                    path.reset();
                    path.moveTo(s * 0.16f, s * 0.30f);
                    path.lineTo(s * 0.42f, s * 0.30f);
                    path.lineTo(s * 0.50f, s * 0.40f);
                    path.lineTo(s * 0.84f, s * 0.40f);
                    path.lineTo(s * 0.84f, s * 0.74f);
                    path.lineTo(s * 0.16f, s * 0.74f);
                    path.close();
                    c.drawPath(path, p);
                    break;
            }
            c.restore();
        }

        private void drawSparkle(Canvas c, float cx, float cy, float r) {
            path.reset();
            path.moveTo(cx, cy - r);
            path.quadTo(cx + r * 0.16f, cy - r * 0.16f, cx + r, cy);
            path.quadTo(cx + r * 0.16f, cy + r * 0.16f, cx, cy + r);
            path.quadTo(cx - r * 0.16f, cy + r * 0.16f, cx - r, cy);
            path.quadTo(cx - r * 0.16f, cy - r * 0.16f, cx, cy - r);
            path.close();
            c.drawPath(path, p);
        }

        @Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}

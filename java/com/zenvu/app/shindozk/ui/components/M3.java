package com.zenvu.app.shindozk.ui.components;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Componentes Material 3 desenhados com o framework do Android
 * (sem Material Components / AndroidX).
 * Escala de forma e tipografia seguindo a especificação do Material 3.
 */
public final class M3 {

    /* Escala de formas do Material 3 */
    public static final int SHAPE_XS = 4;
    public static final int SHAPE_S = 8;
    public static final int SHAPE_M = 12;
    public static final int SHAPE_L = 16;
    public static final int SHAPE_XL = 28;

    public static int dp(Context c, float v) { return Theme.dp(c, v); }

    public static Typeface medium() { return Typeface.create("sans-serif-medium", Typeface.NORMAL); }
    public static Typeface regular() { return Typeface.create("sans-serif", Typeface.NORMAL); }
    public static Typeface editorial() { return Typeface.create("serif", Typeface.ITALIC); }
    public static Typeface black() { return Typeface.create("sans-serif-black", Typeface.NORMAL); }

    /* ========================================================================
       TIPOGRAFIA
       ======================================================================== */
    public static TextView text(Context c, String s, float sp, int color, boolean medium, float lineSpacing) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(medium ? medium() : regular());
        t.setLineSpacing(dp(c, lineSpacing), 1f);
        return t;
    }

    public static TextView displaySmall(Context c, String s, int color) {
        TextView t = text(c, s, 38, color, true, 0);
        t.setLetterSpacing(-0.03f);
        return t;
    }

    /** Número/manchete gigante do M3 Expressive. */
    public static TextView displayLarge(Context c, String s, int color) {
        TextView t = text(c, s, 46, color, true, 0);
        t.setLetterSpacing(-0.04f);
        return t;
    }

    /** Acento editorial em serifa itálica (mistura de tipos do M3 Expressive). */
    public static TextView editorial(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, false, 0);
        t.setTypeface(editorial());
        return t;
    }

    public static TextView headlineMedium(Context c, String s, int color) {
        TextView t = text(c, s, 28, color, true, 0);
        t.setLetterSpacing(-0.02f);
        return t;
    }

    public static TextView titleLarge(Context c, String s, int color) {
        return text(c, s, 22, color, true, 0);
    }

    public static TextView titleMedium(Context c, String s, int color) {
        return text(c, s, 17, color, true, 0);
    }

    public static TextView titleSmall(Context c, String s, int color) {
        return text(c, s, 15, color, true, 0);
    }

    public static TextView bodyMedium(Context c, String s, int color) {
        return text(c, s, 14, color, false, 2);
    }

    public static TextView bodySmall(Context c, String s, int color) {
        return text(c, s, 12, color, false, 1);
    }

    public static TextView labelLarge(Context c, String s, int color) {
        return text(c, s, 14, color, true, 0);
    }

    public static TextView labelMedium(Context c, String s, int color) {
        return text(c, s, 12, color, true, 0);
    }

    public static TextView labelSmall(Context c, String s, int color) {
        return text(c, s, 11, color, true, 0);
    }

    /* ========================================================================
       BOTÕES
       ======================================================================== */
    static TextView buttonBase(Context c, Theme t, String label, int fill, int textColor,
                               boolean outlined, int ripple) {
        TextView b = new TextView(c);
        b.setText(label);
        b.setTextSize(14);
        b.setTypeface(medium());
        b.setTextColor(textColor);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 40));
        b.setPadding(dp(c, 22), dp(c, 10), dp(c, 22), dp(c, 10));
        b.setBackground(outlined
                ? Theme.rippleRoundStroke(fill, dp(c, 20), t.outlineVariant, dp(c, 1), ripple)
                : Theme.rippleRound(fill, dp(c, 20), ripple));
        b.setClickable(true);
        pressSpring(b);
        return b;
    }

    /** Botão preenchido (filled) do M3. */
    public static TextView filledButton(Context c, Theme t, String label) {
        return buttonBase(c, t, label, t.primary, t.onPrimary, false, Theme.withAlpha(t.onPrimary, 60));
    }

    /** Botão tonal do M3. */
    public static TextView tonalButton(Context c, Theme t, String label) {
        return buttonBase(c, t, label, t.secondaryContainer, t.onSecondaryContainer, false,
                Theme.withAlpha(t.onSecondaryContainer, 60));
    }

    /** Botão contornado do M3. */
    public static TextView outlinedButton(Context c, Theme t, String label) {
        return buttonBase(c, t, label, 0, t.primary, true, Theme.withAlpha(t.primary, 40));
    }

    /** Botão de texto do M3. */
    public static TextView textButton(Context c, Theme t, String label) {
        TextView b = buttonBase(c, t, label, 0, t.primary, false, Theme.withAlpha(t.primary, 40));
        return b;
    }

    /* ========================================================================
       CHIPS
       ======================================================================== */
    public static TextView filterChip(Context c, Theme t, String label, boolean selected) {
        TextView chip = new TextView(c);
        chip.setText((selected ? "\u2713  " : "") + label);
        chip.setTextSize(12);
        chip.setTypeface(medium());
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        chip.setTextColor(selected ? t.onSecondaryContainer : t.onSurfaceVariant);
        chip.setBackground(selected
                ? Theme.rippleRound(t.secondaryContainer, dp(c, SHAPE_S), Theme.withAlpha(t.onSecondaryContainer, 60))
                : Theme.rippleRoundStroke(0, dp(c, SHAPE_S), t.outlineVariant, dp(c, 1), Theme.withAlpha(t.onSurface, 30)));
        chip.setClickable(true);
        pressSpring(chip);
        return chip;
    }

    public static TextView assistChip(Context c, Theme t, String label, int iconColor) {
        TextView chip = new TextView(c);
        chip.setText(label);
        chip.setTextSize(12);
        chip.setTypeface(medium());
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        chip.setTextColor(t.onSurfaceVariant);
        chip.setBackground(Theme.rippleRoundStroke(0, dp(c, SHAPE_S), t.outlineVariant, dp(c, 1),
                Theme.withAlpha(iconColor, 40)));
        chip.setClickable(true);
        return chip;
    }

    /* ========================================================================
       ÍCONES
       ======================================================================== */
    public static class IconView extends View {
        public Theme.IconDrawable icon;

        public IconView(Context c, int type, int color) {
            super(c);
            setIcon(type, color);
        }

        public void setIcon(int type, int color) {
            icon = new Theme.IconDrawable(type, color);
            setBackground(icon);
            invalidate();
        }
    }

    /** Botão de ícone do M3 (40dp, circular). */
    public static View iconButton(Context c, Theme t, int iconType, int color, View.OnClickListener l) {
        int size = dp(c, 40);
        IconView icon = new IconView(c, iconType, color);
        icon.setLayoutParams(new android.widget.FrameLayout.LayoutParams(dp(c, 22), dp(c, 22),
                Gravity.CENTER));

        android.widget.FrameLayout wrap = new android.widget.FrameLayout(c);
        wrap.setBackground(Theme.rippleCircle(0, Theme.withAlpha(color, 40)));
        wrap.addView(icon);
        wrap.setOnClickListener(l);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        wrap.setTag(icon);
        return wrap;
    }

    /* ========================================================================
       DIVERSOS
       ======================================================================== */
    public static TextView sectionHeader(Context c, Theme t, String label) {
        TextView tv = labelMedium(c, label.toUpperCase(java.util.Locale.getDefault()), t.primary);
        tv.setPadding(dp(c, 4), dp(c, 16), 0, dp(c, 8));
        return tv;
    }

    public static View divider(Context c, Theme t) {
        View v = new View(c);
        v.setBackgroundColor(Theme.withAlpha(t.outlineVariant, 140));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1)));
        lp.topMargin = dp(c, 8);
        lp.bottomMargin = dp(c, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static View sheetHandle(Context c, Theme t) {
        View handle = new View(c);
        handle.setBackground(Theme.roundRect(t.outlineVariant, dp(c, 3)));
        return handle;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /* ========================================================================
       GRADE DE CARTÕES (seletores com prévia)
       ======================================================================== */
    public static class GridItem {
        public final View preview;
        public final String label;
        public final boolean selected;
        public final Runnable onClick;

        public GridItem(View preview, String label, boolean selected, Runnable onClick) {
            this.preview = preview;
            this.label = label;
            this.selected = selected;
            this.onClick = onClick;
        }
    }

    public static LinearLayout grid(Context c, Theme t, java.util.List<GridItem> items,
                                    int cols, float previewHdp) {
        LinearLayout col = column(c);
        for (int i = 0; i < items.size(); i += cols) {
            LinearLayout row = row(c);
            row.setGravity(Gravity.TOP);
            for (int j = 0; j < cols; j++) {
                int idx = i + j;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.rightMargin = dp(c, 4);
                lp.leftMargin = dp(c, 4);
                if (idx < items.size()) row.addView(gridCard(c, t, items.get(idx), previewHdp), lp);
                else row.addView(new View(c), lp);
            }
            LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpRow.topMargin = dp(c, 10);
            col.addView(row, lpRow);
        }
        return col;
    }

    static View gridCard(Context c, Theme t, GridItem item, float previewHdp) {
        LinearLayout card = column(c);
        pressSpring(card);

        final float r = dp(c, 16);
        android.widget.FrameLayout frame = new android.widget.FrameLayout(c);
        frame.setBackground(item.selected
                ? Theme.roundRectStroke(Theme.withAlpha(t.surfaceContainerHighest, 220), r, t.primary, dp(c, 2))
                : Theme.roundRect(Theme.withAlpha(t.surfaceContainerHighest, 220), r));
        frame.setClipToOutline(true);
        frame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });
        frame.addView(item.preview, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        card.addView(frame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, previewHdp)));

        TextView label = labelSmall(c, item.label, item.selected ? t.primary : t.onSurfaceVariant);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setPadding(dp(c, 2), dp(c, 5), dp(c, 2), 0);
        card.addView(label);

        card.setOnClickListener(v -> item.onClick.run());
        return card;
    }

    /* ========================================================================
       M3 EXPRESSIVE: formas e movimento
       ======================================================================== */

    /** Forma "squircle" (superelipse n=4) do Material 3 Expressive. */
    public static class SquircleDrawable extends android.graphics.drawable.Drawable {
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Path path = new android.graphics.Path();
        final int color1, color2;
        final boolean gradient;

        public SquircleDrawable(int fill) {
            this(fill, fill, false);
        }

        public SquircleDrawable(int c1, int c2) {
            this(c1, c2, true);
        }

        SquircleDrawable(int c1, int c2, boolean gradient) {
            this.color1 = c1;
            this.color2 = c2;
            this.gradient = gradient;
            p.setColor(c1);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            if (gradient) {
                p.setShader(new android.graphics.LinearGradient(b.left, b.top, b.right, b.bottom,
                        color1, color2, android.graphics.Shader.TileMode.CLAMP));
            }
            path.reset();
            float cx = b.centerX(), cy = b.centerY();
            float a = b.width() / 2f, bb = b.height() / 2f;
            int steps = 96;
            for (int i = 0; i <= steps; i++) {
                double t = i * 2 * Math.PI / steps;
                double ct = Math.cos(t), st = Math.sin(t);
                double x = Math.signum(ct) * Math.pow(Math.abs(ct), 0.5) * a;
                double y = Math.signum(st) * Math.pow(Math.abs(st), 0.5) * bb;
                if (i == 0) path.moveTo(cx + (float) x, cy + (float) y);
                else path.lineTo(cx + (float) x, cy + (float) y);
            }
            path.close();
            c.drawPath(path, p);
        }

        @Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    public static android.graphics.drawable.Drawable squircle(Context c, int fill) {
        return new SquircleDrawable(fill);
    }

    public static android.graphics.drawable.Drawable rippleSquircle(Context c, int fill, int ripple) {
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(ripple), new SquircleDrawable(fill), null);
    }

    /** Mola do M3 Expressive para toques: encolhe e volta com overshoot. */
    public static void pressSpring(final View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.955f).scaleY(0.955f).setDuration(90).start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(3f))
                            .setDuration(300).start();
                    break;
            }
            return false;
        });
    }

    /** Entrada em cascata (fade + subida com mola). */
    public static void enterStagger(View v, int index) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 18));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(40L * index)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.2f))
                .setDuration(380).start();
    }

    /* ========================================================================
       LIQUID GLASS (M3 Expressive): vidro fosco com borda refrativa e glow interno
       ======================================================================== */
    public static class GlassDrawable extends android.graphics.drawable.Drawable {
        final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Paint glow = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Paint stroke = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Path path = new android.graphics.Path();
        final android.graphics.RectF rf = new android.graphics.RectF();
        final float radiusPx;
        final int tint;
        final int borderAlpha;

        public GlassDrawable(float radiusPx, int tint, int borderAlpha) {
            this.radiusPx = radiusPx;
            this.tint = tint;
            this.borderAlpha = borderAlpha;
            stroke.setStyle(android.graphics.Paint.Style.STROKE);
            stroke.setStrokeWidth(1.2f);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            rf.set(b);
            path.reset();
            path.addRoundRect(rf, radiusPx, radiusPx, android.graphics.Path.Direction.CW);

            // Preenchimento translúcido com leve gradiente (vidro fosco)
            fill.setShader(new android.graphics.LinearGradient(b.left, b.top, b.right, b.bottom,
                    Theme.withAlpha(tint, 26), Theme.withAlpha(tint, 7),
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(path, fill);

            // Glow interno no canto superior esquerdo (refração suave)
            glow.setShader(new android.graphics.RadialGradient(
                    b.left + b.width() * 0.25f, b.top - b.height() * 0.2f,
                    Math.max(b.width(), b.height()) * 1.05f,
                    new int[]{Theme.withAlpha(0xFFFFFFFF, 20), 0x00FFFFFF},
                    null, android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(path, glow);

            // Borda refrativa: mais clara em cima, quase some embaixo
            stroke.setShader(new android.graphics.LinearGradient(b.left, b.top, b.right, b.bottom,
                    Theme.withAlpha(0xFFFFFFFF, borderAlpha),
                    Theme.withAlpha(0xFFFFFFFF, Math.max(6, borderAlpha / 5)),
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(path, stroke);
        }

        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { fill.setColorFilter(cf); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Superfície de vidro líquido (com ripple opcional). */
    public static android.graphics.drawable.Drawable glass(Context c, float radiusDp, boolean interactive) {
        GlassDrawable g = new GlassDrawable(dp(c, radiusDp), 0xFFFFFFFF, 60);
        if (!interactive) return g;
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Theme.withAlpha(0xFFFFFFFF, 40)),
                g, Theme.roundRect(0xFFFFFFFF, dp(c, radiusDp)));
    }

    /** Vidro líquido escuro, para overlays sobre áreas claras. */
    public static android.graphics.drawable.Drawable glassDark(Context c, float radiusDp, boolean interactive) {
        GlassDrawable g = new GlassDrawable(dp(c, radiusDp), 0xFF000000, 46);
        if (!interactive) return g;
        return new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Theme.withAlpha(0xFFFFFFFF, 30)),
                g, Theme.roundRect(0xFFFFFFFF, dp(c, radiusDp)));
    }

    /** Espaçador flexível. */
    public static View spacer(Context c, int weight) {
        View v = new View(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1);
        lp.weight = weight;
        v.setLayoutParams(lp);
        return v;
    }
}

package com.zenvu.app.shindozk.ui;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.core.SoundFx;
import com.zenvu.app.shindozk.core.VisualizerRenderer;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.ui.components.M3;
import com.zenvu.app.shindozk.ui.components.MiniArtView;
import com.zenvu.app.shindozk.ui.components.Theme;

/**
 * Conteúdo dos painéis de edição (bottom sheet) do editor.
 * É o próprio contêiner rolável onde os controles são montados.
 */
final class EditorPanels extends LinearLayout {

    final MainActivity host;
    final Theme theme;
    final Config cfg;
    final AudioEngine audio;
    final VisualizerRenderer renderer;

    EditorPanels(MainActivity host) {
        super(host);
        this.host = host;
        this.theme = host.theme;
        this.cfg = host.cfg;
        this.audio = host.audio;
        this.renderer = host.renderer;
        setOrientation(VERTICAL);
    }

    int dp(float v) { return Theme.dp(host, v); }
    void s(int sound) { host.s(sound); }
    void toast(String t) { host.toast(t); }
    void invalidatePreview() {
        if (host.preview != null) host.preview.invalidate();
        if (logoPreview != null) logoPreview.invalidate();
    }
    String fmt(long ms) { return host.fmt(ms); }
    void closeSheet() { host.closeSheet(); }
    void fallbackToDemo() { host.fallbackToDemo(); }

    void build(int type) {
        removeAllViews();
        logoPreview = null;
        host.etTitle = null;
        host.etArtist = null;
        switch (type) {
            case MainActivity.TOOL_MEDIA: buildMediaSheet(); break;
            case MainActivity.TOOL_VISUAL: buildVisualSheet(); break;
            case MainActivity.TOOL_FX: buildFxSheet(); break;
            case MainActivity.TOOL_TEXT: buildTextSheet(); break;
            case MainActivity.TOOL_BG: buildBgSheet(); break;
            case MainActivity.TOOL_LOGO: buildLogoSheet(); break;
            case MainActivity.TOOL_FORMAT: buildFormatSheet(); break;
        }
    }

    /* ========================================================================
       MÍDIA: música do projeto + resumo
       ======================================================================== */
    void buildMediaSheet() {
        boolean has = audio.sourceUri != null;

        TextView add = M3.filledButton(host, theme, has ? "Trocar música" : "+  Adicionar música");
        add.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickAudio();
        });
        LinearLayout.LayoutParams lpAdd = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpAdd.bottomMargin = dp(4);
        addView(add, lpAdd);

        sectionLabel("Faixa atual");
        LinearLayout card = M3.row(host);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(Theme.roundRect(theme.surfaceContainerHighest, dp(16)));
        addView(card);

        FrameLayout art = new FrameLayout(host);
        art.setBackground(Theme.roundRect(Theme.withAlpha(theme.violet, 95), dp(12)));
        M3.IconView icon = new M3.IconView(host, Theme.ICON_AUDIO, 0xFFFFFFFF);
        FrameLayout.LayoutParams lpIcon = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER);
        art.addView(icon, lpIcon);
        card.addView(art, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout col = M3.column(host);
        LinearLayout.LayoutParams lpCol = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpCol.leftMargin = dp(12);
        card.addView(col, lpCol);
        col.addView(M3.titleSmall(host, has ? audio.title : "Nenhuma música", theme.onSurface));
        String artist = audio.artist == null || audio.artist.trim().isEmpty() ? "" : audio.artist + "  ·  ";
        col.addView(M3.bodySmall(host, has ? artist + fmt(audio.durationMs)
                : "o visual usa uma animação de espera", theme.onSurfaceVariant));

        sectionLabel("Detalhes do projeto");
        infoLine("Proporção", Config.RATIO_LABELS[cfg.aspectRatio]);
        infoLine("Duração", fmt(Math.max(1000, host.durationMs)));
        infoLine("Visualizador", Config.STYLE_NAMES[cfg.style]);
        infoLine("Exportação", (cfg.export1080p ? "1080p" : "720p") + " · " + cfg.exportFps + " fps");

        TextView formats = M3.bodySmall(host,
                "Formatos aceitos: MP3, WAV, M4A, AAC, OGG e FLAC.", theme.onSurfaceVariant);
        formats.setPadding(0, dp(12), 0, 0);
        addView(formats);
    }

    void infoLine(String label, String value) {
        LinearLayout row = M3.row(host);
        row.setPadding(dp(2), dp(5), dp(2), dp(5));
        row.addView(M3.bodySmall(host, label, theme.onSurfaceVariant),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(M3.labelSmall(host, value, theme.onSurface));
        addView(row);
    }

    /* ========================================================================
       VISUAL: estilo, paleta, ajustes e capa central
       ======================================================================== */
    void buildVisualSheet() {
        sectionLabel("Visualizador");
        java.util.List<M3.GridItem> styles = new java.util.ArrayList<>();
        for (int i = 0; i < Config.STYLE_NAMES.length; i++) {
            final int idx = i;
            styles.add(new M3.GridItem(new MiniArtView(host, theme, MiniArtView.STYLE, i),
                    Config.STYLE_NAMES[i], cfg.style == i, () -> {
                        s(SoundFx.CHIP);
                        cfg.style = idx;
                        host.renderer.resetState();
                        host.openSheet(MainActivity.TOOL_VISUAL);
                        host.updateTimelineState();
                    }));
        }
        addView(M3.grid(host, theme, styles, 3, 82));

        sectionLabel("Paleta");
        java.util.List<M3.GridItem> palettes = new java.util.ArrayList<>();
        for (int i = 0; i < Config.PALETTE_NAMES.length; i++) {
            final int idx = i;
            palettes.add(new M3.GridItem(new MiniArtView(host, theme, MiniArtView.PALETTE, i),
                    Config.PALETTE_NAMES[i], cfg.paletteIndex == i, () -> {
                        s(SoundFx.CHIP);
                        cfg.applyPalette(idx, theme);
                        host.renderer.resetState();
                        host.openSheet(MainActivity.TOOL_VISUAL);
                        host.updateTimelineState();
                    }));
        }
        addView(M3.grid(host, theme, palettes, 3, 70));
        sectionText("A paleta \"Material You\" segue as cores do sistema (Android 12+).");

        sectionLabel("Ajustes do visual");
        addSlider("Escala", 0.6f, 1.4f, cfg.scale, v -> cfg.scale = v);
        addSlider("Deslocamento vertical", -0.3f, 0.3f, cfg.verticalOffset, v -> cfg.verticalOffset = v);
        addSlider("Rotação", 0f, 1.5f, cfg.rotationSpeed, v -> cfg.rotationSpeed = v);
        addSlider("Sensibilidade", 0.4f, 2f, cfg.sensitivity, v -> cfg.sensitivity = v);
        addSlider("Suavização", 0.2f, 0.92f, cfg.smoothing, v -> cfg.smoothing = v);
        addSlider("Espessura das barras", 0.5f, 1.8f, cfg.barThickness, v -> cfg.barThickness = v);

        sectionLabel("Capa central");
        addSwitch("Mostrar capa no centro", cfg.showCenterCover, v -> cfg.showCenterCover = v);
        addSlider("Tamanho da capa", 0.6f, 1.4f, cfg.centerSize, v -> cfg.centerSize = v);

        boolean hasCenter = cfg.centerImagePath != null && !cfg.centerImagePath.isEmpty();
        LinearLayout centerRow = M3.row(host);
        addView(centerRow);

        TextView pickCenter = M3.tonalButton(host, theme,
                hasCenter ? "Trocar imagem/GIF" : "Imagem ou GIF no centro");
        pickCenter.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickCenterImage();
        });
        centerRow.addView(pickCenter, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (hasCenter) {
            TextView rmCenter = M3.outlinedButton(host, theme, "Remover");
            rmCenter.setOnClickListener(v -> {
                s(SoundFx.TAP);
                cfg.centerImagePath = "";
                host.openSheet(MainActivity.TOOL_VISUAL);
                invalidatePreview();
            });
            LinearLayout.LayoutParams lpRm = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpRm.leftMargin = dp(8);
            centerRow.addView(rmCenter, lpRm);
        }
        sectionText(hasCenter
                ? "Sua mídia substitui a capa no centro do visualizador (GIF anima no vídeo)."
                : "PNG, JPG ou GIF para personalizar o centro do visualizador.");

        TextView reset = M3.outlinedButton(host, theme, "Restaurar estilo padrão");
        reset.setOnClickListener(v -> {
            s(SoundFx.TAP);
            cfg.applyPreset(0, theme);
            host.renderer.resetState();
            host.openSheet(MainActivity.TOOL_VISUAL);
            host.updateTimelineState();
        });
        LinearLayout.LayoutParams lpReset = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpReset.topMargin = dp(16);
        addView(reset, lpReset);
    }

    /* ========================================================================
       EFEITOS: biblioteca, partículas, reações, brilho e textura
       ======================================================================== */
    void buildFxSheet() {
        TextView lib = M3.filledButton(host, theme, "Biblioteca de efeitos");
        lib.setOnClickListener(v -> {
            s(SoundFx.TAP);
            new EffectLibrary(host).show();
        });
        addView(lib, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sectionText("O efeito escolhido entra como bloco na linha do tempo.");

        sectionLabel("Partículas");
        java.util.List<M3.GridItem> particles = new java.util.ArrayList<>();
        particles.add(new M3.GridItem(new View(host), "Nenhum", !cfg.particlesEnabled, () -> {
            s(SoundFx.CHIP);
            cfg.particlesEnabled = false;
            host.removeParticleBlocks();
            host.openSheet(MainActivity.TOOL_FX);
            host.updateTimelineState();
        }));
        for (int i = 0; i < Config.PARTICLE_NAMES.length; i++) {
            final int idx = i;
            particles.add(new M3.GridItem(new MiniArtView(host, theme, MiniArtView.PARTICLE, i),
                    Config.PARTICLE_NAMES[i], cfg.particlesEnabled && cfg.particleStyle == i, () -> {
                        s(SoundFx.CHIP);
                        cfg.particleStyle = idx;
                        cfg.particlesEnabled = true;
                        host.ensureParticleBlock();
                        host.openSheet(MainActivity.TOOL_FX);
                        host.updateTimelineState();
                    }));
        }
        addView(M3.grid(host, theme, particles, 3, 70));
        if (cfg.particlesEnabled) {
            addSlider("Densidade", 0.2f, 1.5f, cfg.particleDensity, v -> cfg.particleDensity = v);
            addSlider("Velocidade", 0.3f, 2f, cfg.particleSpeed, v -> cfg.particleSpeed = v);
            addSwitch("Explosão na batida", cfg.particleBurst, v -> cfg.particleBurst = v);
        }

        sectionLabel("Reação à batida");
        addSwitch("Bass shake (tremor no grave)", cfg.bassShake, v -> cfg.bassShake = v);
        if (cfg.bassShake) addSlider("Força do shake", 0f, 1.5f, cfg.shakeStrength, v -> cfg.shakeStrength = v);
        addSlider("Zoom punch", 0f, 1.5f, cfg.zoomPunch, v -> cfg.zoomPunch = v);
        addSlider("Sensibilidade da batida", 0.2f, 1f, cfg.beatSensitivity, v -> cfg.beatSensitivity = v);
        addSwitch("Flash na batida", cfg.beatFlash, v -> cfg.beatFlash = v);

        sectionLabel("Brilho e cor");
        addSwitch("Glow", cfg.glowEnabled, v -> cfg.glowEnabled = v);
        if (cfg.glowEnabled) addSlider("Força do glow", 0f, 1.5f, cfg.glowStrength, v -> cfg.glowStrength = v);
        addSwitch("Aberração cromática no grave", cfg.chromaticEnabled, v -> cfg.chromaticEnabled = v);
        if (cfg.chromaticEnabled) addSlider("Força da aberração", 0f, 1.5f, cfg.chromaticStrength, v -> cfg.chromaticStrength = v);
        addSwitch("Ondas de choque", cfg.shockwave, v -> cfg.shockwave = v);
        if (cfg.shockwave) addSlider("Força das ondas", 0f, 1.5f, cfg.shockwaveStrength, v -> cfg.shockwaveStrength = v);
        addSwitch("Cor reativa", cfg.colorOnBeat, v -> cfg.colorOnBeat = v);
        addSwitch("Texto pulsa", cfg.textBeat, v -> cfg.textBeat = v);

        sectionLabel("Textura");
        addSwitch("Grão de filme", cfg.grainEnabled, v -> cfg.grainEnabled = v);
        if (cfg.grainEnabled) addSlider("Intensidade do grão", 0.05f, 1f, cfg.grainAmount, v -> cfg.grainAmount = v);
    }

    void buildTextSheet() {
        addSwitch("Mostrar texto", cfg.showText, v -> cfg.showText = v);

        sectionLabel("Título");
        host.etTitle = addTextField(cfg.titleText, "Título do vídeo");
        host.etTitle.addTextChangedListener(new SimpleWatcher(s -> {
            host.pushUndo();
            cfg.titleText = s;
        }));

        sectionLabel("Artista");
        host.etArtist = addTextField(cfg.artistText, "Artista / canal");
        host.etArtist.addTextChangedListener(new SimpleWatcher(s -> {
            host.pushUndo();
            cfg.artistText = s;
        }));

        sectionLabel("Fonte");
        java.util.List<M3.GridItem> fonts = new java.util.ArrayList<>();
        for (int i = 0; i < Config.TEXT_FONT_NAMES.length; i++) {
            final int idx = i;
            TextView aa = M3.text(host, "Aa", 24, theme.onSurface, false, 0);
            aa.setGravity(android.view.Gravity.CENTER);
            aa.setTypeface(android.graphics.Typeface.create(Config.TEXT_FONT_FAMILIES[i],
                    Config.TEXT_FONT_ITALIC[i] ? android.graphics.Typeface.ITALIC
                            : android.graphics.Typeface.NORMAL));
            fonts.add(new M3.GridItem(aa, Config.TEXT_FONT_NAMES[i], cfg.textFont == i, () -> {
                s(SoundFx.CHIP);
                cfg.textFont = idx;
                host.openSheet(MainActivity.TOOL_TEXT);
            }));
        }
        addView(M3.grid(host, theme, fonts, 4, 58));

        sectionLabel("Animação do texto");
        java.util.List<M3.GridItem> anims = new java.util.ArrayList<>();
        for (int i = 0; i < Config.TEXT_ANIM_NAMES.length; i++) {
            final int idx = i;
            anims.add(new M3.GridItem(new TextAnimPreview(host, theme, i),
                    Config.TEXT_ANIM_NAMES[i], cfg.textAnim == i, () -> {
                        s(SoundFx.CHIP);
                        cfg.textAnim = idx;
                        host.openSheet(MainActivity.TOOL_TEXT);
                    }));
        }
        addView(M3.grid(host, theme, anims, 3, 56));

        sectionLabel("Estilo do texto");
        addView(new ChipRow(Config.TEXT_STYLE_NAMES, cfg.textStyle, i -> cfg.textStyle = i));

        sectionLabel("Posição");
        addView(new ChipRow(Config.TEXT_POS_NAMES, cfg.textPosition, i -> cfg.textPosition = i));
        addSlider("Tamanho do texto", 0.6f, 1.6f, cfg.textSize, v -> cfg.textSize = v);
    }

    /** Prévia animada de uma animação de texto. */
    static class TextAnimPreview extends View {
        final Theme theme;
        final int anim;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final long t0 = System.nanoTime();

        TextAnimPreview(android.content.Context c, Theme theme, int anim) {
            super(c);
            this.theme = theme;
            this.anim = anim;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = (System.nanoTime() - t0) / 1_000_000_000f;
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f + p.getTextSize() * 0.35f;
            p.setTextSize(Math.min(w, h) * 0.34f);
            p.setColor(theme.onSurface);
            p.setAlpha(255);
            p.setShadowLayer(0, 0, 0, 0);

            float sc = 1f, dx = 0f, rot = 0f;
            switch (anim) {
                case 1: sc = 1f + 0.12f * Math.abs((float) Math.sin(t * 3f)); break;
                case 2: sc = 1f + 0.10f * Math.abs((float) Math.sin(t * 4.5f)); break;
                case 3: p.setAlpha(120 + (int) (130 * Math.abs(Math.sin(t * 1.6f)))); break;
                case 4: dx = (float) Math.sin(t * 1.6f) * w * 0.10f; break;
                case 5:
                    float f = 0.5f + 0.5f * Math.abs((float) Math.sin(t * 4f));
                    p.setColor(Theme.blend(theme.primary, theme.lime, f));
                    p.setShadowLayer(8f * f, 0, 0, Theme.withAlpha(theme.primary, (int) (180 * f)));
                    break;
                case 6: dx = (float) Math.sin(t * 37f) * w * 0.04f; break;
                case 7: rot = (float) Math.sin(t * 2f) * 8f; break;
                case 8: sc = 1f + 0.18f * Math.abs((float) Math.sin(t * 1.4f)); break;
                default: break;
            }
            c.save();
            c.translate(dx, 0);
            c.rotate(rot, cx, cy);
            c.scale(sc, sc, cx, cy);
            c.drawText("Aa", cx, cy, p);
            c.restore();
            postInvalidateOnAnimation();
        }
    }

    void buildBgSheet() {
        sectionLabel("Imagem de fundo");
        addSwitch("Usar imagem de fundo", cfg.useBgImage, v -> cfg.useBgImage = v);
        addSwitch("Usar capa do áudio como fundo", cfg.useAlbumArtAsBg, v -> cfg.useAlbumArtAsBg = v);
        addSwitch("Fundo animado", cfg.animatedBg, v -> cfg.animatedBg = v);

        LinearLayout row = M3.row(host);
        addView(row);

        TextView pick = M3.tonalButton(host, theme, "Escolher imagem");
        pick.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickBackground();
        });
        row.addView(pick, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clear = M3.outlinedButton(host, theme, "Remover");
        clear.setOnClickListener(v -> {
            s(SoundFx.TAP);
            if (host.customBg != null) { host.customBg.recycle(); host.customBg = null; }
            if (host.preview != null) invalidatePreview();
        });
        LinearLayout.LayoutParams lpClear = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpClear.leftMargin = dp(8);
        row.addView(clear, lpClear);

        sectionLabel("Vídeo ou GIF de fundo");
        LinearLayout mediaRow = M3.row(host);
        addView(mediaRow);

        TextView pickMedia = M3.tonalButton(host, theme,
                cfg.bgMediaKind == Config.BG_MEDIA_NONE ? "Escolher vídeo/GIF" : "Trocar mídia");
        pickMedia.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickBgMedia();
        });
        mediaRow.addView(pickMedia, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE) {
            TextView rmMedia = M3.outlinedButton(host, theme, "Remover");
            rmMedia.setOnClickListener(v -> {
                s(SoundFx.TAP);
                cfg.bgMediaPath = "";
                cfg.bgMediaKind = Config.BG_MEDIA_NONE;
                host.openSheet(MainActivity.TOOL_BG);
            });
            LinearLayout.LayoutParams lpRm = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpRm.leftMargin = dp(8);
            mediaRow.addView(rmMedia, lpRm);
        }

        addSwitch("Repetir vídeo/GIF de fundo", cfg.bgMediaLoop, v -> cfg.bgMediaLoop = v);

        if (cfg.bgMediaKind != Config.BG_MEDIA_NONE) {
            sectionText(cfg.bgMediaKind == Config.BG_MEDIA_VIDEO
                    ? "Vídeo de fundo aplicado (mudo)."
                    : "GIF de fundo aplicado.");
        }

        sectionLabel("Reação à batida");
        addSwitch("Zoom do fundo na batida", cfg.bgBeatZoom, v -> cfg.bgBeatZoom = v);
        if (cfg.bgBeatZoom) addSlider("Força do zoom", 0f, 1.5f, cfg.bgBeatStrength, v -> cfg.bgBeatStrength = v);

        sectionLabel("Ajustes");
        addSlider("Desfoque do fundo", 0f, 1f, cfg.bgBlur, v -> cfg.bgBlur = v);
        addSlider("Escurecer fundo", 0f, 0.9f, cfg.bgDim, v -> cfg.bgDim = v);
        addSlider("Vinheta", 0f, 1f, cfg.vignette, v -> cfg.vignette = v);
    }

    void buildLogoSheet() {
        boolean hasLogo = cfg.logoPath != null && !cfg.logoPath.isEmpty();

        // Prévia ao vivo: moldura do vídeo com a marca no canto escolhido
        logoPreview = new LogoPreviewView(host, theme, cfg);
        LinearLayout.LayoutParams lpPrev = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
        lpPrev.bottomMargin = dp(4);
        addView(logoPreview, lpPrev);

        addSwitch("Mostrar marca d'água", cfg.logoEnabled, v -> cfg.logoEnabled = v);

        LinearLayout row = M3.row(host);
        row.setPadding(0, dp(8), 0, dp(10));
        TextView pick = M3.filledButton(host, theme, hasLogo ? "Trocar imagem" : "Escolher imagem");
        pick.setOnClickListener(v -> {
            s(SoundFx.TAP);
            host.pickLogo();
        });
        row.addView(pick, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (hasLogo) {
            TextView remove = M3.outlinedButton(host, theme, "Remover");
            remove.setOnClickListener(v -> {
                s(SoundFx.TAP);
                cfg.logoPath = "";
                cfg.logoEnabled = false;
                host.openSheet(MainActivity.TOOL_LOGO);
            });
            LinearLayout.LayoutParams lpRemove = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lpRemove.leftMargin = dp(8);
            row.addView(remove, lpRemove);
        }
        addView(row);

        if (!hasLogo) {
            sectionText("Use um PNG com fundo transparente para a marca se integrar ao vídeo.");
            return;
        }

        sectionLabel("Posição no vídeo");
        addView(new PositionPicker());

        sectionLabel("Ajustes da marca");
        addSlider("Tamanho", 0.5f, 2.2f, cfg.logoSize, v -> cfg.logoSize = v);
        addSlider("Opacidade", 0.15f, 1f, cfg.logoOpacity, v -> cfg.logoOpacity = v);
        addSlider("Cantos arredondados", 0f, 1f, cfg.logoCorner, v -> cfg.logoCorner = v);

        sectionText("A prévia acima mostra a marca no canto e no tamanho reais do vídeo.");
    }

    LogoPreviewView logoPreview;

    /** Prévia ao vivo da marca d'água sobre a moldura do vídeo. */
    static class LogoPreviewView extends View {
        final Theme theme;
        final Config cfg;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path clip = new Path();
        final RectF rf = new RectF();
        final RectF frame = new RectF();
        Bitmap logo;
        String logoPath;

        LogoPreviewView(android.content.Context c, Theme theme, Config cfg) {
            super(c);
            this.theme = theme;
            this.cfg = cfg;
            setBackground(Theme.roundRect(theme.surfaceContainerLowest, Theme.dp(c, 18)));
            loadLogo();
        }

        void loadLogo() {
            String path = cfg.logoPath == null ? "" : cfg.logoPath;
            if (path.equals(logoPath)) return;
            logoPath = path;
            logo = null;
            if (!path.isEmpty()) {
                try { logo = BitmapFactory.decodeFile(path); } catch (Throwable ignored) { }
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            loadLogo();
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = Theme.dp(getContext(), 12);
            float aspect = cfg.getAspectFloat();
            float fw = w - 2 * pad, fh = fw / aspect;
            if (fh > h - 2 * pad) { fh = h - 2 * pad; fw = fh * aspect; }
            float fx = (w - fw) / 2f, fy = (h - fh) / 2f;
            frame.set(fx, fy, fx + fw, fy + fh);
            float r = Theme.dp(getContext(), 10);

            // Xadrez de transparência dentro da moldura
            c.save();
            clip.reset();
            clip.addRoundRect(frame, r, r, Path.Direction.CW);
            c.clipPath(clip);
            p.setStyle(Paint.Style.FILL);
            p.setColor(theme.surfaceContainerHighest);
            c.drawRect(frame, p);
            float cell = Theme.dp(getContext(), 9);
            p.setColor(Theme.withAlpha(theme.onSurface, 12));
            int cols = (int) Math.ceil(fw / cell);
            int rows = (int) Math.ceil(fh / cell);
            for (int yy = 0; yy < rows; yy++) {
                for (int xx = (yy % 2); xx < cols; xx += 2) {
                    c.drawRect(fx + xx * cell, fy + yy * cell,
                            Math.min(fx + fw, fx + (xx + 1) * cell),
                            Math.min(fy + fh, fy + (yy + 1) * cell), p);
                }
            }

            if (logo == null || logo.isRecycled()) {
                p.setColor(theme.onSurfaceVariant);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(Theme.dp(getContext(), 11));
                c.drawText("sem logo", fx + fw / 2f, fy + fh / 2f + p.getTextSize() * 0.35f, p);
            } else {
                float margin = Math.min(fw, fh) * 0.045f;
                float maxSide = Math.min(fw, fh) * 0.16f * cfg.logoSize;
                float scale = Math.min(maxSide / Math.max(1, logo.getWidth()),
                        maxSide / Math.max(1, logo.getHeight()));
                float lw = logo.getWidth() * scale;
                float lh = logo.getHeight() * scale;
                boolean left = cfg.logoPosition == Config.LOGO_TOP_LEFT
                        || cfg.logoPosition == Config.LOGO_BOTTOM_LEFT;
                boolean top = cfg.logoPosition == Config.LOGO_TOP_LEFT
                        || cfg.logoPosition == Config.LOGO_TOP_RIGHT;
                float x = left ? fx + margin : fx + fw - margin - lw;
                float y = top ? fy + margin : fy + fh - margin - lh;
                rf.set(x, y, x + lw, y + lh);

                p.setFilterBitmap(true);
                float alpha = Math.max(0.05f, Math.min(1f, cfg.logoOpacity));
                p.setAlpha((int) (alpha * (cfg.logoEnabled ? 255 : 90)));
                float radius = Math.min(lw, lh) * 0.5f * Math.max(0f, Math.min(1f, cfg.logoCorner));
                if (radius > 0.5f) {
                    clip.reset();
                    clip.addRoundRect(rf, radius, radius, Path.Direction.CW);
                    c.save();
                    c.clipPath(clip);
                    c.drawBitmap(logo, null, rf, p);
                    c.restore();
                } else {
                    c.drawBitmap(logo, null, rf, p);
                }
                p.setAlpha(255);
            }
            c.restore();

            // Borda da moldura
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Theme.dp(getContext(), 1));
            p.setColor(theme.outlineVariant);
            c.drawRoundRect(frame, r, r, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** Escolha visual do canto da marca (grade 2×2). */
    class PositionPicker extends LinearLayout {
        final View[] cards = new View[4];

        PositionPicker() {
            super(host);
            setOrientation(VERTICAL);
            for (int row = 0; row < 2; row++) {
                LinearLayout line = M3.row(host);
                line.setGravity(Gravity.TOP);
                for (int col = 0; col < 2; col++) {
                    final int idx = row * 2 + col;
                    LinearLayout cell = M3.column(host);

                    FrameLayout card = new FrameLayout(host);
                    card.setPadding(dp(4), dp(4), dp(4), dp(4));
                    card.addView(new CornerArt(host, theme, idx), new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
                    card.setOnClickListener(v -> {
                        s(SoundFx.CHIP);
                        cfg.logoPosition = idx;
                        refresh();
                        if (logoPreview != null) logoPreview.invalidate();
                    });
                    cards[idx] = card;
                    cell.addView(card, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

                    TextView label = M3.labelSmall(host, Config.LOGO_POS_NAMES[idx],
                            theme.onSurfaceVariant);
                    label.setGravity(Gravity.CENTER);
                    cell.addView(label);

                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    lp.leftMargin = dp(4);
                    lp.rightMargin = dp(4);
                    line.addView(cell, lp);
                }
                LinearLayout.LayoutParams lpLine = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lpLine.topMargin = dp(8);
                addView(line, lpLine);
            }
            refresh();
        }

        void refresh() {
            for (int i = 0; i < 4; i++) {
                boolean sel = i == cfg.logoPosition;
                cards[i].setBackground(sel
                        ? Theme.roundRectStroke(Theme.withAlpha(theme.primaryContainer, 130),
                        dp(14), theme.primary, dp(2))
                        : Theme.roundRect(theme.surfaceContainerHighest, dp(14)));
            }
        }
    }

    /** Miniatura de um canto da moldura. */
    static class CornerArt extends View {
        final Theme theme;
        final int pos;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();

        CornerArt(android.content.Context c, Theme theme, int pos) {
            super(c);
            this.theme = theme;
            this.pos = pos;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pad = Theme.dp(getContext(), 4);
            rf.set(pad, pad, w - pad, h - pad);
            float r = Theme.dp(getContext(), 7);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Theme.dp(getContext(), 1));
            p.setColor(Theme.withAlpha(theme.outlineVariant, 170));
            c.drawRoundRect(rf, r, r, p);

            float dot = Math.min(rf.width(), rf.height()) * 0.30f;
            boolean left = pos == Config.LOGO_TOP_LEFT || pos == Config.LOGO_BOTTOM_LEFT;
            boolean top = pos == Config.LOGO_TOP_LEFT || pos == Config.LOGO_TOP_RIGHT;
            float x = left ? rf.left + dot * 0.4f : rf.right - dot * 1.4f;
            float y = top ? rf.top + dot * 0.4f : rf.bottom - dot * 1.4f;

            p.setStyle(Paint.Style.FILL);
            p.setColor(theme.primary);
            c.drawRoundRect(x, y, x + dot, y + dot, dot * 0.3f, dot * 0.3f, p);
        }
    }

    void buildFormatSheet() {
        sectionLabel("Proporção do vídeo");
        java.util.List<M3.GridItem> items = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            items.add(new M3.GridItem(new MiniArtView(host, theme, MiniArtView.RATIO, i),
                    Config.RATIO_NAMES[i], cfg.aspectRatio == i, () -> {
                        s(SoundFx.CHIP);
                        cfg.aspectRatio = idx;
                        host.previewBox.setAspect(cfg.getAspectFloat());
                        TextView chip = host.findRatioChip();
                        if (chip != null) chip.setText(Config.RATIO_NAMES[idx]);
                        host.openSheet(MainActivity.TOOL_FORMAT);
                    }));
        }
        addView(M3.grid(host, theme, items, 3, 78));

        sectionLabel("Exportação");
        addView(new ChipRow(new String[]{"720p", "1080p"},
                cfg.export1080p ? 1 : 0, i -> cfg.export1080p = (i == 1)));

        sectionLabel("Quadros por segundo");
        addView(new ChipRow(new String[]{"30 fps", "60 fps"},
                cfg.exportFps == 60 ? 1 : 0, i -> cfg.exportFps = (i == 1 ? 60 : 30)));

        sectionLabel("Desempenho do preview");
        int res = host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0).getInt("preview_res", 960);
        int resIdx = res >= 1080 ? 0 : (res >= 720 ? 1 : 2);
        addView(new ChipRow(new String[]{"Alta", "Equilibrada", "Desempenho"}, resIdx, i -> {
            int[] sides = {1080, 720, 480};
            host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0).edit()
                    .putInt("preview_res", sides[i]).apply();
        }));
        addSwitch("Limitar preview a 30 fps",
                host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0).getBoolean("preview_30fps", false),
                v -> host.getSharedPreferences(MainActivity.SETTINGS_PREFS, 0).edit()
                        .putBoolean("preview_30fps", v).apply());

        TextView summary = M3.bodySmall(host, "Saída: " + cfg.getExportWidth() + "×" + cfg.getExportHeight()
                + " · " + cfg.exportFps + " fps", theme.onSurfaceVariant);
        summary.setPadding(0, dp(8), 0, 0);
        addView(summary);
    }

    void sectionLabel(String text) {
        TextView t = M3.editorial(host, text, 16, theme.primary);
        t.setPadding(dp(2), dp(16), 0, dp(8));
        addView(t);
    }

    void sectionText(String text) {
        TextView t = M3.bodySmall(host, text, theme.onSurfaceVariant);
        t.setPadding(0, dp(2), 0, dp(2));
        addView(t);
    }

    void addSwitch(String label, boolean value, BoolChange cb) {
        LinearLayout row = M3.row(host);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView t = M3.bodyMedium(host, label, theme.onSurface);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(host);
        sw.setChecked(value);
        sw.setThumbTintList(new ColorStateList(
                new int[][]{ {android.R.attr.state_checked}, {} },
                new int[]{theme.primary, theme.outline}));
        sw.setTrackTintList(new ColorStateList(
                new int[][]{ {android.R.attr.state_checked}, {} },
                new int[]{Theme.withAlpha(theme.primary, 110), theme.surfaceContainerHighest}));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            host.pushUndo();
            s(isChecked ? SoundFx.TOGGLE_ON : SoundFx.TOGGLE_OFF);
            cb.onChange(isChecked);
            if (host.preview != null) invalidatePreview();
        });
        row.addView(sw);
        addView(row);
    }

    void addSlider(String label, float min, float max, float value, FloatChange cb) {
        LinearLayout col = M3.column(host);
        col.setPadding(0, dp(8), 0, dp(2));

        LinearLayout row = M3.row(host);

        TextView t = M3.bodySmall(host, label, theme.onSurface);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView val = M3.labelSmall(host, trim(value), theme.onSecondary);
        val.setBackground(Theme.roundRect(theme.lime, dp(8)));
        val.setPadding(dp(8), dp(2), dp(8), dp(2));
        row.addView(val);

        col.addView(row);

        SeekBar sb = new SeekBar(host);
        sb.setMax(1000);
        float frac = (value - min) / (max - min);
        sb.setProgress(Math.round(Math.max(0f, Math.min(1f, frac)) * 1000f));
        sb.setProgressTintList(ColorStateList.valueOf(theme.primary));
        sb.setThumbTintList(ColorStateList.valueOf(theme.primary));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(theme.surfaceContainerHighest));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float v = min + (max - min) * (progress / 1000f);
                val.setText(trim(v));
                cb.onChange(v);
                if (host.preview != null) invalidatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { host.pushUndo(); }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { s(SoundFx.SLIDER); }
        });
        col.addView(sb);
        addView(col);
    }

    String trim(float v) {
        return String.format(java.util.Locale.US, "%.2f", v);
    }

    EditText addTextField(String value, String hint) {
        EditText et = new EditText(host);
        et.setText(value);
        et.setHint(hint);
        et.setTextSize(13);
        et.setSingleLine(true);
        et.setTextColor(theme.onSurface);
        et.setHintTextColor(theme.onSurfaceVariant);
        et.setBackground(Theme.roundRectStroke(theme.surfaceContainerHighest, dp(12),
                theme.outlineVariant, dp(1)));
        et.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        addView(et, lp);
        return et;
    }

    class ChipRow extends HorizontalScrollView {
        final TextView[] chips;
        int selected;
        final ChipPick pick;

        ChipRow(String[] names, int selected, ChipPick pick) {
            super(host);
            this.selected = selected;
            this.pick = pick;
            setHorizontalScrollBarEnabled(false);
            setOverScrollMode(View.OVER_SCROLL_NEVER);

            LinearLayout row = M3.row(host);
            chips = new TextView[names.length];
            for (int i = 0; i < names.length; i++) {
                final int idx = i;
                TextView t = M3.filterChip(host, theme, names[i], i == selected);
                t.setOnClickListener(v -> {
                    host.pushUndo();
                    s(SoundFx.CHIP);
                    this.selected = idx;
                    refresh();
                    pick.onPick(idx);
                });
                chips[i] = t;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(8);
                row.addView(t, lp);
            }
            addView(row, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        }

        void refresh() {
            for (int i = 0; i < chips.length; i++) {
                boolean sel = i == selected;
                chips[i].setTextColor(sel ? theme.onSecondaryContainer : theme.onSurfaceVariant);
                chips[i].setBackground(sel
                        ? Theme.rippleRound(theme.secondaryContainer, dp(M3.SHAPE_S),
                        Theme.withAlpha(theme.onSecondaryContainer, 60))
                        : Theme.rippleRoundStroke(0, dp(M3.SHAPE_S), theme.outlineVariant, dp(1),
                        Theme.withAlpha(theme.onSurface, 30)));
            }
        }
    }

    interface ChipPick { void onPick(int index); }

    interface BoolChange { void onChange(boolean value); }

    interface FloatChange { void onChange(float value); }

    static class SimpleWatcher implements android.text.TextWatcher {
        interface Sink { void put(String s); }
        final Sink sink;
        SimpleWatcher(Sink s) { sink = s; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void afterTextChanged(android.text.Editable e) { sink.put(e.toString()); }
    }
}

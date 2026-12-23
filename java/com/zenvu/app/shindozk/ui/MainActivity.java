package com.zenvu.app.shindozk.ui;

/*
 * Zenvu - estúdio de visualizer de áudio (NCS / TrapNation / ChillNation).
 * Material You (dynamic color) + Material 3 desenhado no framework.
 * Tela inicial de projetos estilo CapCut + editor com timeline.
 * Apenas Java + Android Framework (sem AndroidX, sem Kotlin, sem bibliotecas externas).
 */

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.zenvu.app.shindozk.core.AudioEngine;
import com.zenvu.app.shindozk.core.GpuInfo;
import com.zenvu.app.shindozk.core.SoundFx;
import com.zenvu.app.shindozk.core.VisualizerRenderer;
import com.zenvu.app.shindozk.data.Config;
import com.zenvu.app.shindozk.data.EffectClip;
import com.zenvu.app.shindozk.data.ProjectStore;
import com.zenvu.app.shindozk.export.ExportService;
import com.zenvu.app.shindozk.R;
import com.zenvu.app.shindozk.ui.components.M3;
import com.zenvu.app.shindozk.ui.components.Theme;
import com.zenvu.app.shindozk.ui.components.TimelineView;

public class MainActivity extends Activity {

    /* ========================================================================
       CONSTANTES
       ======================================================================== */
    static final int REQ_AUDIO = 1001;
    static final int REQ_BG = 1002;
    static final int REQ_LOGO = 1003;
    static final int REQ_BG_MEDIA = 1004;
    static final int REQ_CENTER_IMAGE = 1005;
    static final int REQ_AUDIO_PERM = 2002;

    static final int TOOL_MEDIA = 0;
    static final int TOOL_VISUAL = 1;
    static final int TOOL_FX = 2;
    static final int TOOL_TEXT = 3;
    static final int TOOL_BG = 4;
    static final int TOOL_LOGO = 5;
    static final int TOOL_FORMAT = 6;

    static final String[] TOOL_LABELS = {
            "Mídia", "Visual", "Efeitos", "Texto", "Fundo", "Marca", "Formato"
    };
    static final int[] TOOL_ICONS = {
            Theme.ICON_AUDIO, Theme.ICON_STYLE, Theme.ICON_BEAT, Theme.ICON_TEXT,
            Theme.ICON_BG, Theme.ICON_LOGO, Theme.ICON_RATIO
    };

    static final String[] TOOL_HINTS = {
            "sua música e os detalhes do projeto",
            "visualizador, paleta e ajustes",
            "efeitos, partículas, pulso e brilho",
            "título, artista, fontes e animações",
            "fundo, mídia e vinheta",
            "sua logo no vídeo, com transparência",
            "proporção, qualidade e quadros"
    };

    static final String SETTINGS_PREFS = "zenvu_settings";
    static final int TIMELINE_DEFAULT_DP = 350;

    /** Abertura pelo toque na notificação de exportação. */
    public static final String EXTRA_OPEN_EXPORT = "open_export";
    public static final String EXTRA_PROJECT_ID = "project_id";

    /* ========================================================================
       ESTADO
       ======================================================================== */
    Theme theme;
    Config cfg;
    AudioEngine audio;
    VisualizerRenderer renderer;
    TimelineView timeline;
    MediaPlayer player;
    SoundFx sfx;

    List<ProjectStore.Project> projects = new ArrayList<>();
    ProjectStore.Project current;
    boolean inEditor = false;
    boolean inSubScreen = false;
    AudioPickerSheet audioPicker;
    boolean pendingNewProject = false;

    boolean playing = false;
    long positionMs = 0;
    long durationMs = 0;
    long rangeStartMs = 0;
    long rangeEndMs = 0;
    final java.util.List<com.zenvu.app.shindozk.data.EffectClip> effectClips = new ArrayList<>();
    Uri trackUri;
    Bitmap customBg;
    int bottomInset = 0;

    /* ========================================================================
       VIEWS (editor)
       ======================================================================== */
    FrameLayout root;
    AspectBox previewBox;
    PreviewView preview;
    TextView timeNow, timeTotal, chipTrack, chipSub, projectTitle;
    LinearLayout exportBtn;
    M3.IconView exportIcon;
    TextView exportLabel;
    boolean lastExportRunning = false;
    ExportSheet exportSheet;
    M3.IconView playIcon;
    TextView playLabel;
    LinearLayout toolsRow;
    HorizontalScrollView toolsBar;
    LinearLayout sheet;
    LinearLayout sheetContent;
    EditorPanels panels;
    ScrollView sheetScroll;
    TextView sheetTitle;
    TextView sheetSubtitle;
    View scrim;
    boolean sheetOpen = false;
    int openTool = -1;
    EditText etTitle, etArtist;
    final List<ToolItem> tools = new ArrayList<>();

    final Handler ui = new Handler(Looper.getMainLooper());

    /* ---------------- Desfazer / refazer ---------------- */
    final java.util.ArrayDeque<java.util.Map<String, ?>> undoStack = new java.util.ArrayDeque<>();
    final java.util.ArrayDeque<java.util.Map<String, ?>> redoStack = new java.util.ArrayDeque<>();
    long lastUndoPush = 0;
    boolean restoring = false;
    java.util.Map<String, ?> sheetSnapshot = null;
    FrameLayout undoBtn, redoBtn;

    /* ========================================================================
       CICLO DE VIDA
       ======================================================================== */
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        theme = new Theme(this);
        cfg = new Config();
        cfg.load(this, theme);
        audio = new AudioEngine();
        renderer = new VisualizerRenderer();
        projects = ProjectStore.load(this);
        sfx = new SoundFx(this);
        sfx.enabled = getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).getBoolean("sound", true);

        // Lê a GPU fora da thread da interface (usada nas estimativas de exportação)
        new Thread(GpuInfo::renderer, "zenvu-gpu-info").start();

        if (saved != null) pendingNewProject = saved.getBoolean("pendingNewProject", false);

        applyWindowColors();
        showHome();
        handleOpenIntent(getIntent());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("pendingNewProject", pendingNewProject);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenIntent(intent);
    }

    /** Abre o projeto e a folha de exportação quando veio da notificação. */
    void handleOpenIntent(Intent intent) {
        if (intent == null) return;
        // Atalho de teste/automação: abre uma tela direto (adb am start --es screen profile)
        String screen = intent.getStringExtra("screen");
        if ("profile".equals(screen)) { intent.removeExtra("screen"); showProfile(); return; }
        if ("settings".equals(screen)) { intent.removeExtra("screen"); showSettings(); return; }
        if (!intent.getBooleanExtra(EXTRA_OPEN_EXPORT, false)) return;
        intent.removeExtra(EXTRA_OPEN_EXPORT);
        String pid = intent.getStringExtra(EXTRA_PROJECT_ID);
        if (pid != null && (current == null || !pid.equals(current.id))) {
            for (ProjectStore.Project p : projects) {
                if (pid.equals(p.id)) {
                    if (current != null) saveCurrentProject();
                    openProject(p);
                    break;
                }
            }
        }
        if (inEditor) openExport();
    }

    void applyWindowColors() {
        Window w = getWindow();
        w.setStatusBarColor(theme.background);
        w.setNavigationBarColor(theme.background);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (inEditor) saveCurrentProject();
        else cfg.save(this);
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        stopPlayback();
        if (audio != null) audio.release();
        if (sfx != null) sfx.release();
        if (customBg != null) { customBg.recycle(); customBg = null; }
        // A exportação continua em segundo plano; o usuário pode cancelá-la no diálogo.
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (inSubScreen) {
            backToHome();
            return;
        }
        if (inEditor) {
            if (sheetOpen) { closeSheet(); return; }
            closeEditor();
            return;
        }
        super.onBackPressed();
    }

    void s(int sound) {
        if (sfx != null) sfx.play(sound);
    }

    /* ========================================================================
       TELA INICIAL (projetos)
       ======================================================================== */
    void showHome() {
        inEditor = false;
        ui.removeCallbacksAndMessages(null);
        stopPlayback();
        sheetOpen = false;
        preview = null;
        setContentView(new HomeScreen(this));
    }

    void refreshHome() {
        if (!inEditor) setContentView(new HomeScreen(this));
    }

    /** Abre a página de configurações (tela cheia, estilo do app). */
    public void showSettings() {
        inSubScreen = true;
        setContentView(new SettingsScreen(this));
    }

    /** Abre o perfil do usuário (tela cheia, estilo do app). */
    public void showProfile() {
        inSubScreen = true;
        setContentView(new ProfileScreen(this));
    }

    /** Volta da sub-tela para a home. */
    public void backToHome() {
        inSubScreen = false;
        showHome();
    }

    /* ========================================================================
       TELA INICIAL - Bento Grid + Liquid Glass (Material 3 Expressive)
       ======================================================================== */

    /* ========================================================================
       AÇÕES DE PROJETO
       ======================================================================== */
    void newProject() {
        if (audioPicker != null && audioPicker.isShowing()) return;
        audioPicker = new AudioPickerSheet(this, uri -> {
            audioPicker = null;
            createProjectWithAudio(uri);
        });
        audioPicker.show();
    }

    /** Abre o seletor de arquivos do sistema para escolher o áudio de um projeto novo. */
    void pickAudioForNewProject() {
        pendingNewProject = true;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        startActivityForResult(intent, REQ_AUDIO);
    }

    /** Cria o projeto já com a música escolhida e abre o editor. */
    void createProjectWithAudio(Uri uri) {
        if (uri == null) return;
        if (audioPicker != null) {
            audioPicker.dismiss();
            audioPicker = null;
        }
        ProjectStore.Project p = ProjectStore.create(this, projects);
        new Config().saveTo(this, ProjectStore.cfgPrefs(p));
        p.trackUri = uri.toString();
        ProjectStore.save(this, projects);
        openProject(p);
        s(SoundFx.OPEN);
    }

    /* ---------------- Permissão de áudio (MediaStore) ---------------- */

    boolean hasAudioPermission() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_AUDIO"
                : android.Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    void requestAudioPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.READ_MEDIA_AUDIO"}, REQ_AUDIO_PERM);
        } else {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQ_AUDIO_PERM);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grant) {
        super.onRequestPermissionsResult(req, perms, grant);
        if (req == REQ_AUDIO_PERM && audioPicker != null) audioPicker.onPermissionResult();
    }

    void openProject(ProjectStore.Project p) {
        current = p;
        undoStack.clear();
        redoStack.clear();
        sheetSnapshot = null;
        lastUndoPush = 0;
        cfg = new Config();
        cfg.loadFrom(this, theme, ProjectStore.cfgPrefs(p));
        durationMs = p.durationMs;
        positionMs = 0;
        effectClips.clear();
        effectClips.addAll(com.zenvu.app.shindozk.data.EffectClip.parse(cfg.effectClips));
        playing = false;
        customBg = null;
        trackUri = (p.trackUri != null && !p.trackUri.isEmpty()) ? Uri.parse(p.trackUri) : null;
        renderer.resetState();
        inEditor = true;

        buildEditorUI();

        if (trackUri != null) {
            loadTrack(trackUri, false);
        } else {
            clearTrack();
        }
        if (timeline != null) timeline.setEffects(effectClips);
        updateTransport();
        ui.post(ticker);
    }

    void closeEditor() {
        saveCurrentProject();
        current = null;
        showHome();
    }

    void saveCurrentProject() {
        if (current == null) return;
        cfg.saveTo(this, ProjectStore.cfgPrefs(current));
        current.trackUri = trackUri == null ? "" : trackUri.toString();
        current.title = audio != null ? audio.title : "";
        current.artist = audio != null ? audio.artist : "";
        current.durationMs = durationMs;
        current.style = cfg.style;
        current.aspectRatio = cfg.aspectRatio;
        if (preview != null) {
            Bitmap snap = preview.snapshot();
            if (snap != null) {
                ProjectStore.saveThumb(this, current, snap);
                snap.recycle();
            }
        }
        ProjectStore.touch(projects, current);
        ProjectStore.save(this, projects);
    }

    void showProjectMenu(final ProjectStore.Project p) {
        final Dialog d = makeDialog();
        LinearLayout panel = (LinearLayout) d.findViewById(ANDROID_ID_PANEL);

        TextView title = M3.titleMedium(this, p.name, theme.onSurface);
        title.setPadding(dp(4), dp(2), dp(4), dp(10));
        panel.addView(title);

        panel.addView(menuRow(Theme.ICON_EDIT, "Renomear", () -> {
            d.dismiss();
            renameProject(p);
        }));
        panel.addView(menuRow(Theme.ICON_COPY, "Duplicar", () -> {
            d.dismiss();
            duplicateProject(p);
        }));
        panel.addView(menuRow(Theme.ICON_TRASH, "Excluir", () -> {
            d.dismiss();
            confirmDelete(p);
        }));
        d.show();
    }

    View menuRow(int iconType, String label, final Runnable action) {
        LinearLayout row = M3.row(this);
        row.setPadding(dp(6), dp(12), dp(6), dp(12));
        row.setBackground(Theme.rippleRound(0, dp(12), Theme.withAlpha(theme.onSurface, 30)));

        M3.IconView icon = new M3.IconView(this, iconType, theme.onSurfaceVariant);
        row.addView(icon, new LinearLayout.LayoutParams(dp(20), dp(20)));

        TextView t = M3.bodyMedium(this, label, theme.onSurface);
        LinearLayout.LayoutParams lpT = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpT.leftMargin = dp(14);
        row.addView(t, lpT);

        row.setOnClickListener(v -> {
            s(SoundFx.TAP);
            action.run();
        });
        return row;
    }

    void renameProject(final ProjectStore.Project p) {
        final Dialog d = makeDialog();
        LinearLayout panel = (LinearLayout) d.findViewById(ANDROID_ID_PANEL);
        TextView title = M3.titleMedium(this, "Renomear projeto", theme.onSurface);
        title.setPadding(dp(4), 0, dp(4), dp(10));
        panel.addView(title);

        final EditText et = new EditText(this);
        et.setText(p.name);
        et.setSingleLine(true);
        et.setTextSize(14);
        et.setTextColor(theme.onSurface);
        et.setBackground(Theme.roundRectStroke(theme.surfaceContainerHighest, dp(12),
                theme.outlineVariant, dp(1)));
        et.setPadding(dp(12), dp(8), dp(12), dp(8));
        panel.addView(et);

        LinearLayout buttons = M3.row(this);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(12), 0, 0);
        panel.addView(buttons);

        TextView cancel = M3.textButton(this, theme, "Cancelar");
        cancel.setOnClickListener(v -> d.dismiss());
        buttons.addView(cancel);

        TextView ok = M3.filledButton(this, theme, "Salvar");
        LinearLayout.LayoutParams lpOk = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpOk.leftMargin = dp(8);
        ok.setOnClickListener(v -> {
            String name = et.getText().toString().trim();
            if (!name.isEmpty()) p.name = name;
            ProjectStore.save(this, projects);
            d.dismiss();
            s(SoundFx.TAP);
            refreshHome();
        });
        buttons.addView(ok, lpOk);
        d.show();
        et.requestFocus();
    }

    void confirmDelete(final ProjectStore.Project p) {
        final Dialog d = makeDialog();
        LinearLayout panel = (LinearLayout) d.findViewById(ANDROID_ID_PANEL);
        TextView title = M3.titleMedium(this, "Excluir \"" + p.name + "\"?", theme.onSurface);
        title.setPadding(dp(4), 0, dp(4), dp(6));
        panel.addView(title);

        TextView msg = M3.bodySmall(this, "Esta ação não pode ser desfeita.", theme.onSurfaceVariant);
        msg.setPadding(dp(4), 0, dp(4), dp(6));
        panel.addView(msg);

        LinearLayout buttons = M3.row(this);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(12), 0, 0);
        panel.addView(buttons);

        TextView cancel = M3.textButton(this, theme, "Cancelar");
        cancel.setOnClickListener(v -> d.dismiss());
        buttons.addView(cancel);

        TextView del = M3.filledButton(this, theme, "Excluir");
        del.setTextColor(theme.error);
        del.setBackground(Theme.rippleRound(Theme.withAlpha(theme.error, 30), dp(20),
                Theme.withAlpha(theme.error, 60)));
        LinearLayout.LayoutParams lpDel = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpDel.leftMargin = dp(8);
        del.setOnClickListener(v -> {
            ProjectStore.remove(this, projects, p);
            File logo = new File(new File(getFilesDir(), "logos"), p.id + ".png");
            if (logo.exists()) logo.delete();
            d.dismiss();
            s(SoundFx.DELETE);
            refreshHome();
        });
        buttons.addView(del, lpDel);
        d.show();
    }

    void duplicateProject(ProjectStore.Project p) {
        ProjectStore.Project copy = new ProjectStore.Project();
        copy.id = "p" + System.currentTimeMillis() + new java.util.Random().nextInt(90);
        copy.name = p.name + " (cópia)";
        copy.trackUri = p.trackUri;
        copy.title = p.title;
        copy.artist = p.artist;
        copy.durationMs = p.durationMs;
        copy.updatedAt = System.currentTimeMillis();
        copy.style = p.style;
        copy.aspectRatio = p.aspectRatio;

        android.content.SharedPreferences src = getSharedPreferences(
                ProjectStore.cfgPrefs(p), MODE_PRIVATE);
        android.content.SharedPreferences.Editor ed = getSharedPreferences(
                ProjectStore.cfgPrefs(copy), MODE_PRIVATE).edit();
        for (Map.Entry<String, ?> e : src.getAll().entrySet()) {
            Object v = e.getValue();
            if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
            else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
            else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
            else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
            else if (v instanceof String) ed.putString(e.getKey(), (String) v);
        }
        ed.apply();

        java.io.File from = ProjectStore.thumbFile(this, p);
        java.io.File to = ProjectStore.thumbFile(this, copy);
        if (from.exists()) {
            try {
                java.nio.file.Files.copy(from.toPath(), to.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) { }
        }

        projects.add(0, copy);
        ProjectStore.save(this, projects);
        s(SoundFx.SUCCESS);
        refreshHome();
    }

    /* ========================================================================
       DESFAZER / REFAZER
       ======================================================================== */
    /** Estado atual do projeto (configuração salva + efeitos da timeline). */
    java.util.Map<String, ?> captureState() {
        if (current == null) return new java.util.HashMap<String, Object>();
        cfg.effectClips = EffectClip.serialize(effectClips);
        cfg.saveTo(this, ProjectStore.cfgPrefs(current));
        return new java.util.HashMap<String, Object>(
                getSharedPreferences(ProjectStore.cfgPrefs(current), MODE_PRIVATE).getAll());
    }

    void pushUndo() {
        if (restoring || current == null) return;
        long now = System.currentTimeMillis();
        if (now - lastUndoPush < 450) return; // agrupa mudanças rápidas (slider, digitação)
        lastUndoPush = now;
        pushUndoState(captureState());
    }

    void pushUndoState(java.util.Map<String, ?> state) {
        if (state == null || state.isEmpty()) return;
        if (!undoStack.isEmpty() && undoStack.peek().equals(state)) return;
        undoStack.push(state);
        while (undoStack.size() > 40) undoStack.removeLast();
        redoStack.clear();
        refreshUndoButtons();
    }

    void undoStep() {
        if (undoStack.isEmpty()) return;
        java.util.Map<String, ?> currentState = captureState();
        restoreState(undoStack.pop());
        redoStack.push(currentState);
        refreshUndoButtons();
        s(SoundFx.TICK);
    }

    void redoStep() {
        if (redoStack.isEmpty()) return;
        java.util.Map<String, ?> currentState = captureState();
        restoreState(redoStack.pop());
        undoStack.push(currentState);
        refreshUndoButtons();
        s(SoundFx.TICK);
    }

    void restoreState(java.util.Map<String, ?> state) {
        if (current == null || state == null) return;
        restoring = true;
        try {
            android.content.SharedPreferences.Editor ed = getSharedPreferences(
                    ProjectStore.cfgPrefs(current), MODE_PRIVATE).edit();
            ed.clear();
            for (java.util.Map.Entry<String, ?> e : state.entrySet()) {
                Object v = e.getValue();
                if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
                else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
                else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
                else if (v instanceof String) ed.putString(e.getKey(), (String) v);
            }
            ed.apply();

            cfg.loadFrom(this, theme, ProjectStore.cfgPrefs(current));
            effectClips.clear();
            effectClips.addAll(EffectClip.parse(cfg.effectClips));
            if (timeline != null) timeline.setEffects(effectClips);
            if (previewBox != null) previewBox.setAspect(cfg.getAspectFloat());
            if (preview != null) preview.invalidate();
            updateTimelineState();
            if (sheetOpen && openTool >= 0) {
                sheetSnapshot = captureState();
                openSheet(openTool);
            }
        } finally {
            restoring = false;
        }
    }

    void refreshUndoButtons() {
        if (undoBtn != null) undoBtn.setAlpha(undoStack.isEmpty() ? 0.35f : 1f);
        if (redoBtn != null) redoBtn.setAlpha(redoStack.isEmpty() ? 0.35f : 1f);
    }

    /* ========================================================================
       EDITOR
       ======================================================================== */
    void buildEditorUI() {
        root = new FrameLayout(this);
        root.setBackgroundColor(theme.background);
        setContentView(root);

        LinearLayout main = M3.column(this);
        root.addView(main, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        applyInsets(root, main);

        buildTopBar(main);
        buildPreview(main);
        buildTransport(main);
        buildTimeline(main);
        buildTools(main);
        buildSheet();
        sheetOpen = false;
        openTool = -1;
    }

    void applyInsets(final View rootView, final View content) {
        content.setPadding(content.getPaddingLeft(), statusBarHeight(),
                content.getPaddingRight(), content.getPaddingBottom());
        rootView.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            bottomInset = bottom;
            content.setPadding(content.getPaddingLeft(), top,
                    content.getPaddingRight(), bottom);
            return insets;
        });
    }

    int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    /* ---------------- Barra superior ---------------- */
    void buildTopBar(LinearLayout parent) {
        LinearLayout bar = M3.row(this);
        bar.setPadding(dp(12), dp(4), dp(12), dp(2));
        parent.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout back = new FrameLayout(this);
        back.setBackground(Theme.rippleCircle(theme.surfaceContainerHigh,
                Theme.withAlpha(theme.onSurface, 40)));
        M3.pressSpring(back);
        back.setOnClickListener(v -> {
            s(SoundFx.TAP);
            closeEditor();
        });
        M3.IconView backIcon = new M3.IconView(this, Theme.ICON_BACK, theme.onSurface);
        FrameLayout.LayoutParams lpBackIcon = new FrameLayout.LayoutParams(dp(20), dp(20));
        lpBackIcon.gravity = Gravity.CENTER;
        back.addView(backIcon, lpBackIcon);
        bar.addView(back, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout titles = M3.column(this);
        LinearLayout.LayoutParams lpTitles = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpTitles.leftMargin = dp(10);
        bar.addView(titles, lpTitles);

        projectTitle = M3.titleLarge(this, current != null ? current.name : "Projeto",
                theme.onSurface);
        projectTitle.setSingleLine(true);
        projectTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        projectTitle.setOnClickListener(v -> {
            if (current != null) {
                s(SoundFx.TICK);
                renameProject(current);
            }
        });
        titles.addView(projectTitle);

        TextView sub = M3.editorial(this, "toque no nome para renomear", 12, theme.primary);
        sub.setPadding(dp(1), 0, 0, 0);
        titles.addView(sub);

        undoBtn = smallIconButton(Theme.ICON_UNDO, () -> undoStep());
        redoBtn = smallIconButton(Theme.ICON_REDO, () -> redoStep());
        LinearLayout.LayoutParams lpUndo = new LinearLayout.LayoutParams(dp(32), dp(32));
        lpUndo.rightMargin = dp(2);
        bar.addView(undoBtn, lpUndo);
        bar.addView(redoBtn, new LinearLayout.LayoutParams(dp(32), dp(32)));
        refreshUndoButtons();

        View more = M3.iconButton(this, theme, Theme.ICON_MORE, theme.onSurfaceVariant, v -> {
            s(SoundFx.TICK);
            if (current != null) showProjectMenu(current);
        });
        bar.addView(more);

        LinearLayout export = M3.row(this);
        export.setGravity(Gravity.CENTER);
        export.setPadding(dp(12), dp(10), dp(16), dp(10));
        M3.pressSpring(export);
        export.setOnClickListener(v -> {
            s(SoundFx.TAP);
            openExport();
        });
        exportIcon = new M3.IconView(this, Theme.ICON_EXPORT, theme.onPrimary);
        export.addView(exportIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        exportLabel = M3.labelMedium(this, "Exportar", theme.onPrimary);
        LinearLayout.LayoutParams lpExp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpExp.leftMargin = dp(6);
        export.addView(exportLabel, lpExp);
        bar.addView(export);
        exportBtn = export;
        refreshExportButton();
    }

    FrameLayout smallIconButton(int iconType, Runnable action) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(Theme.rippleCircle(0, Theme.withAlpha(theme.onSurface, 40)));
        M3.pressSpring(wrap);
        M3.IconView icon = new M3.IconView(this, iconType, theme.onSurfaceVariant);
        FrameLayout.LayoutParams lpIcon = new FrameLayout.LayoutParams(dp(17), dp(17));
        lpIcon.gravity = Gravity.CENTER;
        wrap.addView(icon, lpIcon);
        wrap.setOnClickListener(v -> action.run());
        return wrap;
    }

    /** Atualiza o botão Exportar: vira "Exportando" (cor mais escura) durante a renderização. */
    void refreshExportButton() {
        if (exportBtn == null || exportLabel == null) return;
        boolean running = ExportService.state == ExportService.STATE_RUNNING;
        lastExportRunning = running;
        int textColor = theme.onPrimary;
        exportLabel.setText(running ? "Exportando" : "Exportar");
        exportLabel.setTextColor(textColor);
        exportIcon.setIcon(Theme.ICON_EXPORT, textColor);
        exportBtn.setBackground(Theme.rippleRound(
                running ? Theme.blend(theme.salmon, 0xFF000000, 0.45f) : theme.salmon,
                dp(22), Theme.withAlpha(textColor, 60)));
    }

    /* ---------------- Preview ---------------- */
    void buildPreview(LinearLayout parent) {
        LinearLayout area = M3.column(this);
        area.setPadding(dp(14), dp(6), dp(14), dp(4));
        parent.addView(area, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout stage = new FrameLayout(this);
        area.addView(stage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        previewBox = new AspectBox(this);
        previewBox.setAspect(cfg.getAspectFloat());
        final float radius = dp(28);
        previewBox.setBackground(Theme.roundRectStroke(theme.surfaceContainerLowest, radius,
                Theme.withAlpha(theme.outlineVariant, 170), dp(1)));
        previewBox.setClipToOutline(true);
        previewBox.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        FrameLayout.LayoutParams lpBox = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lpBox.gravity = Gravity.CENTER;
        stage.addView(previewBox, lpBox);

        preview = new PreviewView(this);
        previewBox.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));


        // ---- Informações abaixo do preview ----
        LinearLayout info = M3.row(this);
        info.setPadding(0, dp(8), 0, 0);
        area.addView(info, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        info.setGravity(Gravity.CENTER);

        TextView ratio = M3.labelSmall(this, Config.RATIO_NAMES[cfg.aspectRatio], theme.onSurface);
        ratio.setPadding(dp(10), dp(6), dp(10), dp(6));
        ratio.setBackground(Theme.rippleRound(Theme.withAlpha(theme.surfaceContainerHighest, 235),
                dp(12), Theme.withAlpha(theme.onSurface, 40)));
        ratio.setOnClickListener(v -> {
            s(SoundFx.CHIP);
            openSheet(TOOL_FORMAT);
        });
        info.addView(ratio, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ratio.setTag("ratioChip");

        // Tela cheia ao lado da proporção
        FrameLayout fsBtn = new FrameLayout(this);
        fsBtn.setBackground(Theme.rippleCircle(Theme.withAlpha(theme.surfaceContainerHighest, 235),
                Theme.withAlpha(theme.onSurface, 50)));
        M3.pressSpring(fsBtn);
        fsBtn.setOnClickListener(v -> {
            s(SoundFx.TAP);
            openFullscreenPreview();
        });
        M3.IconView fsIcon = new M3.IconView(this, Theme.ICON_FULLSCREEN, theme.onSurface);
        FrameLayout.LayoutParams lpFsIcon = new FrameLayout.LayoutParams(dp(16), dp(16));
        lpFsIcon.gravity = Gravity.CENTER;
        fsBtn.addView(fsIcon, lpFsIcon);
        LinearLayout.LayoutParams lpFs = new LinearLayout.LayoutParams(dp(30), dp(30));
        lpFs.leftMargin = dp(8);
        info.addView(fsBtn, lpFs);
    }

    /** Abre o preview em tela cheia (o mesmo preview é movido, sem perder a animação). */
    void openFullscreenPreview() {
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        final FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(0xFF000000);

        final AspectBox ab = new AspectBox(this);
        ab.setAspect(cfg.getAspectFloat());
        FrameLayout.LayoutParams lpAb = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lpAb.gravity = Gravity.CENTER;
        box.addView(ab, lpAb);

        ViewGroup oldParent = (ViewGroup) preview.getParent();
        if (oldParent != null) oldParent.removeView(preview);
        ab.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout close = new FrameLayout(this);
        close.setBackground(Theme.rippleCircle(Theme.withAlpha(0xFFFFFFFF, 30),
                Theme.withAlpha(0xFFFFFFFF, 60)));
        M3.IconView closeIcon = new M3.IconView(this, Theme.ICON_EXIT_FULL, theme.onSurface);
        FrameLayout.LayoutParams lpCloseIcon = new FrameLayout.LayoutParams(dp(20), dp(20));
        lpCloseIcon.gravity = Gravity.CENTER;
        close.addView(closeIcon, lpCloseIcon);
        close.setOnClickListener(v -> {
            s(SoundFx.TAP);
            d.dismiss();
        });
        FrameLayout.LayoutParams lpClose = new FrameLayout.LayoutParams(dp(40), dp(40));
        lpClose.gravity = Gravity.TOP | Gravity.END;
        lpClose.topMargin = dp(28);
        lpClose.rightMargin = dp(16);
        box.addView(close, lpClose);

        d.setContentView(box);
        Window win = d.getWindow();
        if (win != null) {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN);
        }
        s(SoundFx.SHEET_OPEN);
        d.setOnDismissListener(di -> {
            ab.removeView(preview);
            if (previewBox != null) {
                previewBox.addView(preview, 0, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        });
        d.show();
    }

    /* ---------------- Transporte ---------------- */
    void buildTransport(LinearLayout parent) {
        LinearLayout row = M3.row(this);
        row.setPadding(dp(18), dp(2), dp(18), dp(6));
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        timeNow = M3.labelMedium(this, "0:00", theme.onSurface);
        timeNow.setTypeface(Typeface.MONOSPACE);
        row.addView(timeNow, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout back5 = outlineCircle(Theme.ICON_BACK_5);
        back5.setOnClickListener(v -> { s(SoundFx.TICK); seekTo(positionMs - 5000); });
        row.addView(back5, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout playWrap = M3.row(this);
        playWrap.setGravity(Gravity.CENTER);
        playWrap.setPadding(dp(16), dp(12), dp(22), dp(12));
        playWrap.setBackground(Theme.rippleRound(theme.salmon, dp(26),
                Theme.withAlpha(theme.onPrimary, 60)));
        M3.pressSpring(playWrap);
        playWrap.setOnClickListener(v -> {
            s(SoundFx.TAP);
            togglePlay();
        });
        playIcon = new M3.IconView(this, Theme.ICON_PLAY, theme.onPrimary);
        playWrap.addView(playIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        playLabel = M3.labelLarge(this, "Reproduzir", theme.onPrimary);
        LinearLayout.LayoutParams lpPlayLbl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpPlayLbl.leftMargin = dp(8);
        playWrap.addView(playLabel, lpPlayLbl);
        LinearLayout.LayoutParams lpPlayWrap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpPlayWrap.leftMargin = dp(10);
        lpPlayWrap.rightMargin = dp(10);
        row.addView(playWrap, lpPlayWrap);

        FrameLayout fwd5 = outlineCircle(Theme.ICON_FWD_5);
        fwd5.setOnClickListener(v -> { s(SoundFx.TICK); seekTo(positionMs + 5000); });
        row.addView(fwd5, new LinearLayout.LayoutParams(dp(40), dp(40)));

        timeTotal = M3.labelMedium(this, "0:00", theme.onSurfaceVariant);
        timeTotal.setTypeface(Typeface.MONOSPACE);
        timeTotal.setGravity(Gravity.END);
        row.addView(timeTotal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    FrameLayout outlineCircle(int iconType) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(Theme.rippleRoundStroke(0, dp(20), theme.outlineVariant, dp(1),
                Theme.withAlpha(theme.onSurface, 40)));
        M3.pressSpring(wrap);
        M3.IconView icon = new M3.IconView(this, iconType, theme.onSurfaceVariant);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(20), dp(20));
        lp.gravity = Gravity.CENTER;
        wrap.addView(icon, lp);
        return wrap;
    }

    /* ---------------- Linha do tempo ---------------- */
    void buildTimeline(LinearLayout parent) {
        LinearLayout card = M3.column(this);
        card.setBackground(Theme.roundRect(theme.surfaceContainerLow, dp(26)));
        LinearLayout.LayoutParams lpCard = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpCard.setMargins(dp(10), dp(2), dp(10), dp(2));
        parent.addView(card, lpCard);

        // Alça para redimensionar a timeline (arraste para cima/baixo)
        FrameLayout gripWrap = new FrameLayout(this);
        gripWrap.setBackground(Theme.rippleRound(0, dp(14), Theme.withAlpha(theme.onSurface, 20)));
        card.addView(gripWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(30)));

        View gripBar = new View(this);
        gripBar.setBackground(Theme.roundRect(theme.outlineVariant, dp(3)));
        FrameLayout.LayoutParams lpGripBar = new FrameLayout.LayoutParams(dp(46), dp(5));
        lpGripBar.gravity = Gravity.CENTER;
        gripWrap.addView(gripBar, lpGripBar);

        gripWrap.setOnTouchListener(new View.OnTouchListener() {
            float startRawY;
            int startH;
            boolean dragged;

            @Override
            public boolean onTouch(View v, android.view.MotionEvent e) {
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        startRawY = e.getRawY();
                        startH = timeline.getHeight();
                        dragged = false;
                        return true;
                    case android.view.MotionEvent.ACTION_MOVE: {
                        int delta = Math.round(startRawY - e.getRawY());
                        if (Math.abs(delta) > dp(5)) dragged = true;
                        if (!dragged) return true;
                        int h = Math.max(dp(120), Math.min(dp(560), startH + delta));
                        ViewGroup.LayoutParams lp = timeline.getLayoutParams();
                        if (lp.height != h) {
                            lp.height = h;
                            timeline.setLayoutParams(lp);
                        }
                        return true;
                    }
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        if (!dragged) {
                            // toque na parte superior central: volta à altura padrão
                            s(SoundFx.TICK);
                            animateTimelineTo(dp(TIMELINE_DEFAULT_DP));
                        } else {
                            getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                                    .putInt("timeline_h", Math.round(timeline.getHeight()
                                            / getResources().getDisplayMetrics().density)).apply();
                        }
                        return true;
                }
                return false;
            }
        });

        LinearLayout head = M3.row(this);
        head.setPadding(dp(16), dp(6), dp(10), 0);
        card.addView(head);
        head.addView(M3.editorial(this, "linha do tempo", 13, theme.onSurfaceVariant),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView zOut = zoomBtn("\u2212");
        zOut.setOnClickListener(v -> { s(SoundFx.TICK); timeline.zoomBy(0.6f); });
        head.addView(zOut);
        TextView zIn = zoomBtn("+");
        zIn.setOnClickListener(v -> { s(SoundFx.TICK); timeline.zoomBy(1.6f); });
        head.addView(zIn);

        timeline = new TimelineView(this, theme, new TimelineView.Listener() {
            boolean resumeAfterScrub = false;

            @Override
            public void onSeekStart() {
                resumeAfterScrub = playing;
                if (playing) togglePlay();
            }

            @Override
            public void onSeek(long ms) {
                seekTo(ms);
            }

            @Override
            public void onSeekEnd(long ms) {
                seekTo(ms);
                if (resumeAfterScrub) togglePlay();
            }

            @Override
            public void onTrackTap(int trackIndex) {
                s(SoundFx.CHIP);
                openSheet(trackIndex == 0 ? TOOL_MEDIA : (trackIndex == 1 ? TOOL_VISUAL : TOOL_BG));
            }

            @Override
            public void onRangeChanged(long startMs, long endMs) {
                rangeStartMs = startMs;
                rangeEndMs = endMs;
            }

            @Override
            public void onAddEffect() {
                s(SoundFx.CHIP);
                new EffectLibrary(MainActivity.this).show();
            }

            @Override
            public void onEffectTap(int index) {
                s(SoundFx.TICK);
                showEffectOptions(index);
            }

            @Override
            public void onEffectChanged(int index, long startMs, long endMs) {
                persistEffects();
            }

            @Override
            public void onEditStart() {
                pushUndo();
            }
        });
        int savedH = getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).getInt("timeline_h", TIMELINE_DEFAULT_DP);
        card.addView(timeline, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(savedH)));
    }

    void animateTimelineTo(final int targetPx) {
        final ViewGroup.LayoutParams lp = timeline.getLayoutParams();
        android.animation.ValueAnimator va =
                android.animation.ValueAnimator.ofInt(lp.height, targetPx);
        va.setDuration(320);
        va.setInterpolator(new android.view.animation.DecelerateInterpolator());
        va.addUpdateListener(a -> {
            lp.height = (int) a.getAnimatedValue();
            timeline.setLayoutParams(lp);
        });
        va.start();
        getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE).edit()
                .putInt("timeline_h", Math.round(targetPx
                        / getResources().getDisplayMetrics().density)).apply();
    }

    TextView zoomBtn(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(15);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(theme.onSurface);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Theme.rippleRoundStroke(0, dp(16), theme.outlineVariant, dp(1),
                Theme.withAlpha(theme.onSurface, 40)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(32), dp(32));
        lp.leftMargin = dp(6);
        t.setLayoutParams(lp);
        return t;
    }

    /* ---------------- Barra de ferramentas ---------------- */
    void buildTools(LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        parent.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        toolsBar = scroll;

        toolsRow = M3.row(this);
        toolsRow.setPadding(dp(10), dp(6), dp(10), dp(8));
        scroll.addView(toolsRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tools.clear();
        for (int i = 0; i < TOOL_LABELS.length; i++) {
            final int type = i;
            LinearLayout item = M3.row(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(12), dp(9), dp(14), dp(9));

            M3.IconView ic = new M3.IconView(this, TOOL_ICONS[i], theme.onSurfaceVariant);
            item.addView(ic, new LinearLayout.LayoutParams(dp(18), dp(18)));

            TextView tv = M3.labelMedium(this, TOOL_LABELS[i], theme.onSurfaceVariant);
            LinearLayout.LayoutParams lpTv = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpTv.leftMargin = dp(6);
            item.addView(tv, lpTv);

            item.setOnClickListener(v -> {
                s(SoundFx.CHIP);
                if (sheetOpen && openTool == type) {
                    closeSheet();
                } else {
                    openSheet(type);
                }
            });
            M3.pressSpring(item);

            LinearLayout.LayoutParams lpItem = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpItem.rightMargin = dp(8);
            toolsRow.addView(item, lpItem);

            ToolItem ti = new ToolItem();
            ti.type = type;
            ti.container = item;
            ti.icon = ic;
            ti.text = tv;
            tools.add(ti);
        }
        refreshTools();
    }

    void refreshTools() {
        for (ToolItem ti : tools) {
            boolean sel = sheetOpen && ti.type == openTool;
            int fg = sel ? theme.onSecondary : theme.onSurfaceVariant;
            ti.icon.setIcon(TOOL_ICONS[ti.type], fg);
            ti.text.setTextColor(fg);
            ti.container.setBackground(sel
                    ? Theme.roundRect(theme.lime, dp(20))
                    : Theme.roundRect(theme.surfaceContainerHigh, dp(20)));
        }
    }

    static class ToolItem {
        int type;
        LinearLayout container;
        M3.IconView icon;
        TextView text;
    }

    /* ========================================================================
       BOTTOM SHEET
       ======================================================================== */
    void buildSheet() {
        scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        scrim.setAlpha(0f);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> closeSheet());
        root.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        sheet = M3.column(this);
        sheet.setBackground(Theme.topRounded(theme.surfaceContainerHigh, dp(32)));
        sheet.setElevation(dp(18));
        sheet.setPadding(dp(18), dp(8), dp(18), dp(16));
        FrameLayout.LayoutParams lpSheet = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpSheet.gravity = Gravity.BOTTOM;
        root.addView(sheet, lpSheet);

        View handle = M3.sheetHandle(this, theme);
        LinearLayout.LayoutParams lpHandle = new LinearLayout.LayoutParams(dp(36), dp(5));
        lpHandle.gravity = Gravity.CENTER_HORIZONTAL;
        lpHandle.topMargin = dp(4);
        lpHandle.bottomMargin = dp(12);
        sheet.addView(handle, lpHandle);

        LinearLayout header = M3.row(this);
        sheet.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout headerTexts = M3.column(this);
        header.addView(headerTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        sheetTitle = M3.headlineMedium(this, "Estilo", theme.onSurface);
        headerTexts.addView(sheetTitle);

        sheetSubtitle = M3.editorial(this, "", 13, theme.primary);
        headerTexts.addView(sheetSubtitle);

        View close = M3.iconButton(this, theme, Theme.ICON_CLOSE, theme.onSurfaceVariant,
                v -> closeSheet());
        header.addView(close);

        sheetScroll = new ScrollView(this);
        sheetScroll.setVerticalScrollBarEnabled(false);
        sheetScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout.LayoutParams lpScroll = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300));
        lpScroll.topMargin = dp(6);
        sheet.addView(sheetScroll, lpScroll);

        panels = new EditorPanels(this);
        sheetContent = panels;
        sheetScroll.addView(sheetContent, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        sheet.setTranslationY(10000f);
    }

    void openSheet(int type) {
        if (!restoring) {
            if (sheetOpen && openTool == type && sheetSnapshot != null) {
                // Reabriu o mesmo painel depois de uma mudança: guarda o estado anterior
                pushUndoState(sheetSnapshot);
            }
            sheetSnapshot = captureState();
        }
        openTool = type;
        sheetTitle.setText(TOOL_LABELS[type]);
        if (sheetSubtitle != null) sheetSubtitle.setText(TOOL_HINTS[type]);
        panels.build(type);

        int screenH = getResources().getDisplayMetrics().heightPixels;
        ViewGroup.LayoutParams lp = sheetScroll.getLayoutParams();
        lp.height = Math.min((int) (screenH * 0.44f), dp(430));
        sheetScroll.setLayoutParams(lp);

        if (!sheetOpen) {
            sheetOpen = true;
            s(SoundFx.SHEET_OPEN);

            int toolsH = (toolsBar != null && toolsBar.getHeight() > 0
                    ? toolsBar.getHeight() : dp(64)) + bottomInset;
            FrameLayout.LayoutParams sLp = (FrameLayout.LayoutParams) scrim.getLayoutParams();
            sLp.bottomMargin = toolsH;
            sLp.gravity = Gravity.BOTTOM;
            scrim.setLayoutParams(sLp);
            FrameLayout.LayoutParams shLp = (FrameLayout.LayoutParams) sheet.getLayoutParams();
            shLp.bottomMargin = toolsH;
            sheet.setLayoutParams(shLp);

            scrim.setVisibility(View.VISIBLE);
            scrim.animate().alpha(1f).setDuration(180).start();
            sheet.post(() -> sheet.animate().translationY(0f)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(0.6f))
                    .setDuration(340).start());
        }
        refreshTools();
    }

    void closeSheet() {
        if (!sheetOpen) return;
        sheetOpen = false;
        openTool = -1;
        sheetSnapshot = null;
        s(SoundFx.SHEET_CLOSE);
        cfg.saveTo(this, ProjectStore.cfgPrefs(current));
        sheet.animate().translationY(sheet.getHeight() + dp(120))
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .setDuration(180).start();
        scrim.animate().alpha(0f).setDuration(160)
                .withEndAction(() -> scrim.setVisibility(View.GONE)).start();
        refreshTools();
    }


    /* ---------------- ÁUDIO ---------------- */

    void pickAudio() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        startActivityForResult(intent, REQ_AUDIO);
    }

    void pickBackground() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_BG);
    }

    void pickLogo() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_LOGO);
    }

    Bitmap decodeBitmap(Uri uri, int maxDim) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = getContentResolver().openInputStream(uri);
        BitmapFactory.decodeStream(in, null, o);
        if (in != null) in.close();
        int sample = 1;
        while ((o.outWidth / sample > maxDim || o.outHeight / sample > maxDim) && sample < 64) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        in = getContentResolver().openInputStream(uri);
        Bitmap bmp = BitmapFactory.decodeStream(in, null, o);
        if (in != null) in.close();
        return bmp;
    }

    /** Copia a imagem escolhida para o armazenamento do projeto (mantém transparência). */
    void saveLogo(Uri uri) {
        try {
            Bitmap bmp = decodeBitmap(uri, 1024);
            if (bmp == null) {
                toast("Não foi possível abrir a imagem");
                return;
            }
            File dir = new File(getFilesDir(), "logos");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, (current != null ? current.id : "shared") + ".png");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            bmp.recycle();

            cfg.logoPath = out.getAbsolutePath();
            cfg.logoEnabled = true;
            if (current != null) cfg.saveTo(this, ProjectStore.cfgPrefs(current));
            if (preview != null) preview.invalidate();
            refreshLogoSheet();
            toast("Logo adicionada");
        } catch (Exception e) {
            toast("Erro ao salvar a logo: " + e.getMessage());
        }
    }

    void refreshLogoSheet() {
        if (sheetOpen && openTool == TOOL_LOGO) openSheet(TOOL_LOGO);
    }

    void refreshBgSheet() {
        if (sheetOpen && openTool == TOOL_BG) openSheet(TOOL_BG);
    }

    void refreshVisualSheet() {
        if (sheetOpen && openTool == TOOL_VISUAL) openSheet(TOOL_VISUAL);
    }

    /** Escolhe uma imagem ou GIF para o centro do visualizador. */
    void pickCenterImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_CENTER_IMAGE);
    }

    /** Copia a imagem/GIF para o armazenamento do projeto e aplica no centro. */
    void saveCenterImage(Uri uri) {
        try {
            String mime = getContentResolver().getType(uri);
            boolean isGif = mime != null && mime.contains("gif");
            File dir = new File(getFilesDir(), "centers");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, (current != null ? current.id : "shared")
                    + (isGif ? ".gif" : ".png"));

            if (isGif) {
                InputStream in = getContentResolver().openInputStream(uri);
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                in.close();
                fos.close();
            } else {
                Bitmap bmp = decodeBitmap(uri, 1024);
                if (bmp == null) { toast("Não foi possível abrir a imagem"); return; }
                FileOutputStream fos = new FileOutputStream(out);
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.close();
                bmp.recycle();
            }

            cfg.centerImagePath = out.getAbsolutePath();
            cfg.showCenterCover = true;
            if (current != null) cfg.saveTo(this, ProjectStore.cfgPrefs(current));
            if (preview != null) preview.invalidate();
            refreshVisualSheet();
            toast(isGif ? "GIF aplicado ao centro" : "Imagem aplicada ao centro");
        } catch (Exception e) {
            toast("Erro ao salvar a mídia: " + e.getMessage());
        }
    }

    void pickBgMedia() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "image/gif"});
        startActivityForResult(intent, REQ_BG_MEDIA);
    }

    /** Copia o vídeo/GIF escolhido para o armazenamento do projeto. */
    void saveBgMedia(Uri uri) {
        try {
            String mime = getContentResolver().getType(uri);
            boolean isVideo = mime != null && mime.startsWith("video/");
            File dir = new File(getFilesDir(), "backgrounds");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, (current != null ? current.id : "shared")
                    + (isVideo ? ".mp4" : ".gif"));

            InputStream in = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close();
            fos.close();

            cfg.bgMediaPath = out.getAbsolutePath();
            cfg.bgMediaKind = isVideo ? Config.BG_MEDIA_VIDEO : Config.BG_MEDIA_GIF;
            cfg.useBgImage = true;
            if (current != null) cfg.saveTo(this, ProjectStore.cfgPrefs(current));
            if (preview != null) preview.invalidate();
            refreshBgSheet();
            toast(isVideo ? "Vídeo aplicado ao fundo (mudo)" : "GIF aplicado ao fundo");
        } catch (Exception e) {
            toast("Erro ao abrir a mídia: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) {
            if (req == REQ_AUDIO) pendingNewProject = false;
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) { }

        if (req == REQ_AUDIO) {
            if (pendingNewProject || !inEditor) {
                pendingNewProject = false;
                createProjectWithAudio(uri);
            } else {
                loadTrack(uri, true);
            }
        }
        else if (req == REQ_BG) loadBackground(uri);
        else if (req == REQ_LOGO) saveLogo(uri);
        else if (req == REQ_BG_MEDIA) saveBgMedia(uri);
        else if (req == REQ_CENTER_IMAGE) saveCenterImage(uri);
    }

    /* ========================================================================
       ÁUDIO / REPRODUÇÃO
       ======================================================================== */
    final AudioEngine.Callback audioCallback = new AudioEngine.Callback() {
        @Override
        public void onMetadataReady(String title, String artist, long dur, Bitmap art) {
            ui.post(() -> {
                durationMs = dur;
                rangeStartMs = 0;
                rangeEndMs = dur;
                if (timeline != null) timeline.setRange(0, dur);
                if (current != null) {
                    current.title = title;
                    current.artist = artist;
                    current.durationMs = dur;
                    ProjectStore.save(MainActivity.this, projects);
                }
                if (!audio.isDemo) {
                    cfg.titleText = title;
                    cfg.artistText = artist;
                    if (etTitle != null) etTitle.setText(title);
                    if (etArtist != null) etArtist.setText(artist);
                }
                updateTrackChip();
                updateTimelineState();
                updateTransport();
                if (preview != null) preview.invalidate();
            });
        }

        @Override
        public void onTimelineUpdated(float[] peaks) {
            ui.post(() -> { if (timeline != null) timeline.setPeaks(peaks); });
        }

        @Override
        public void onAnalysisProgress(float p) {
            ui.post(() -> {
                if (chipSub == null) return;
                int pct = Math.round(p * 100f);
                chipSub.setText("Analisando áudio… " + pct + "%");
            });
        }

        @Override
        public void onAnalysisDone() {
            ui.post(() -> {
                updateTrackChip();
                updateTimelineState();
            });
        }
    };

    void loadTrack(Uri uri, boolean autoplay) {
        stopPlayer();
        playing = false;
        audio.stopDemo();
        positionMs = 0;
        trackUri = uri;
        if (current != null) {
            current.trackUri = uri.toString();
            ProjectStore.save(this, projects);
        }
        renderer.resetState();
        audio.loadUri(this, uri, audioCallback);
        startPlayer(uri, autoplay);
        updateTrackChip();
        refreshAudioSheet();
    }

    void startPlayer(Uri uri, boolean autoplay) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(this, uri);
            player.setLooping(cfg.loopAudio);
            player.setOnPreparedListener(mp -> {
                if (durationMs <= 0) durationMs = mp.getDuration();
                if (autoplay) {
                    mp.start();
                    playing = true;
                }
                updateTransport();
                updateTimelineState();
            });
            player.setOnCompletionListener(mp -> {
                playing = false;
                positionMs = 0;
                updateTransport();
            });
            player.setOnErrorListener((mp, what, extra) -> {
                toast("Não foi possível reproduzir este áudio.");
                playing = false;
                updateTransport();
                fallbackToDemo();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            toast("Erro ao abrir áudio: " + e.getMessage());
            fallbackToDemo();
        }
    }

    void fallbackToDemo() {
        clearTrack();
    }

    void clearTrack() {
        stopPlayer();
        playing = false;
        positionMs = 0;
        durationMs = 0;
        trackUri = null;
        if (audio != null) audio.clear();
        renderer.resetState();
        updateTransport();
        updateTrackChip();
        updateTimelineState();
        if (preview != null) preview.invalidate();
    }

    void stopPlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
            player = null;
        }
    }

    void stopPlayback() {
        playing = false;
        stopPlayer();
        if (audio != null) {
            audio.pauseDemo();
            audio.stopDemo();
        }
    }

    void togglePlay() {
        if (audio.isDemo) {
            if (audio.isDemoPlaying()) {
                audio.pauseDemo();
                playing = false;
            } else {
                audio.playDemo(positionMs);
                playing = true;
            }
        } else if (player != null) {
            if (player.isPlaying()) {
                player.pause();
                playing = false;
            } else {
                player.start();
                playing = true;
            }
        } else if (trackUri == null) {
            openSheet(TOOL_MEDIA);
            return;
        }
        updateTransport();
    }

    void seekTo(long ms) {
        long dur = Math.max(1000, durationMs);
        long target = Math.max(0, Math.min(dur, ms));
        positionMs = target;
        if (audio.isDemo) {
            audio.seekDemo(target);
        } else if (player != null) {
            try { player.seekTo((int) target); } catch (Exception ignored) { }
        }
        if (timeline != null) timeline.setPosition(target);
        updateTransport();
        if (preview != null) preview.invalidate();
    }

    long currentPosition() {
        if (audio.isDemo) return audio.getDemoPositionMs();
        if (player != null) {
            try { return player.getCurrentPosition(); } catch (Exception e) { return positionMs; }
        }
        return positionMs;
    }

    final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!inEditor || isFinishing() || isDestroyed()) return;
            boolean exportRunning = ExportService.state == ExportService.STATE_RUNNING;
            if (exportRunning != lastExportRunning) {
                refreshExportButton();
                if (preview != null) preview.invalidate();
            }
            if (playing) positionMs = currentPosition();
            if (timeline != null) timeline.setPosition(positionMs);
            updateTransport();
            ui.postDelayed(this, 33);
        }
    };

    void updateTransport() {
        if (playIcon == null) return;
        playIcon.setIcon(playing ? Theme.ICON_PAUSE : Theme.ICON_PLAY, theme.onPrimary);
        if (playLabel != null) playLabel.setText(playing ? "Pausar" : "Reproduzir");
        timeNow.setText(fmt(positionMs));
        timeTotal.setText(fmt(durationMs));
    }

    void updateTrackChip() {
        if (chipTrack == null || chipSub == null) return;
        chipTrack.setText(audio.sourceUri == null ? "Sem áudio" : audio.title);
        String sub;
        if (audio.sourceUri == null) sub = "Toque para adicionar música";
        else if (audio.analyzing) sub = "Analisando…";
        else if (audio.artist == null || audio.artist.trim().isEmpty()) sub = "Toque para trocar";
        else sub = audio.artist + " · toque para trocar";
        chipSub.setText(sub);
    }

    void refreshAudioSheet() {
        if (sheetOpen && openTool == TOOL_MEDIA) openSheet(TOOL_MEDIA);
    }

    void updateTimelineState() {
        if (timeline == null) return;
        String fx = Config.STYLE_NAMES[cfg.style]
                + (cfg.particlesEnabled ? " · " + Config.PARTICLE_NAMES[cfg.particleStyle] : "");
        String bg = cfg.useBgImage
                ? (cfg.useAlbumArtAsBg ? "Capa borrada · vinheta" : "Imagem · vinheta")
                : "Gradiente · vinheta";
        boolean has = audio.sourceUri != null;
        timeline.setState(has, positionMs, Math.max(1000, durationMs),
                has ? audio.title : "Adicionar música", fx, bg);
    }

    /* ========================================================================
       PREVIEW
       ======================================================================== */
    class PreviewView extends View {
        Bitmap buf;
        Canvas bufCanvas;
        long lastNs = 0;
        final RectF dst = new RectF();
        final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);

        PreviewView(android.content.Context c) { super(c); }

        Bitmap snapshot() {
            int vw = getWidth(), vh = getHeight();
            if (vw <= 0 || vh <= 0) return null;
            try {
                Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
                renderer.render(new Canvas(b), vw, vh, audio, cfg, customBg, null,
                        positionMs, 0.016f, playing);
                return b;
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = System.nanoTime();

            // Opções de desempenho
            android.content.SharedPreferences perf =
                    getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE);
            if (perf.getBoolean("preview_30fps", false) && lastNs != 0
                    && (now - lastNs) < 30_000_000L) {
                if (buf != null && !buf.isRecycled()) {
                    dst.set(0, 0, getWidth(), getHeight());
                    c.drawBitmap(buf, null, dst, p);
                }
                postInvalidateOnAnimation();
                return;
            }
            float dt = lastNs == 0 ? 0.016f : (now - lastNs) / 1_000_000_000f;
            lastNs = now;

            int vw = getWidth(), vh = getHeight();
            if (vw <= 0 || vh <= 0) return;

            if (perf.getBoolean("preview_30fps", false)) {
                // Caminho em bitmap (necessário para repetir o quadro entre os limites)
                int maxSide = perf.getInt("preview_res", 960);
                float scale = Math.min(1f, maxSide / (float) Math.max(vw, vh));
                int bw = Math.max(2, Math.round(vw * scale));
                int bh = Math.max(2, Math.round(vh * scale));
                if (buf == null || buf.getWidth() != bw || buf.getHeight() != bh) {
                    if (buf != null) buf.recycle();
                    buf = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                    bufCanvas = new Canvas(buf);
                    renderer.resetState();
                }
                renderer.render(bufCanvas, bw, bh, audio, cfg, customBg, null,
                        positionMs, dt, playing);
                dst.set(0, 0, vw, vh);
                c.drawBitmap(buf, null, dst, p);
            } else {
                // Desenho direto no canvas acelerado pela GPU: bem mais fluido
                renderer.render(c, vw, vh, audio, cfg, customBg, null,
                        positionMs, dt, playing);
            }
            // Durante a exportação a prévia fica coberta pela folha de exportação:
            // parar as animações libera CPU para a renderização do vídeo.
            if (ExportService.state != ExportService.STATE_RUNNING) postInvalidateOnAnimation();
        }
    }

    static class AspectBox extends FrameLayout {
        float aspect = 9f / 16f;

        AspectBox(android.content.Context c) { super(c); }

        void setAspect(float a) { aspect = a; requestLayout(); }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int h = MeasureSpec.getSize(hSpec);
            int outW = w, outH = h;
            if (w > 0 && h > 0) {
                if (w / aspect <= h) outH = Math.round(w / aspect);
                else outW = Math.round(h * aspect);
            }
            super.onMeasure(MeasureSpec.makeMeasureSpec(Math.max(1, outW), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.max(1, outH), MeasureSpec.EXACTLY));
        }
    }

    /* ========================================================================
       VIEWS ANIMADAS (Liquid Glass / M3 Expressive)
       ======================================================================== */

    /** Fundo ambiente: lavagens de cor indigo/violeta + partículas sutis. */

    /* ========================================================================
       PAINEL: ESTILO
       ======================================================================== */

    /* ========================================================================
       PAINEL: CORES
       ======================================================================== */

    /* ========================================================================
       PAINEL: EFEITOS
       ======================================================================== */

    /* ========================================================================
       PAINEL: PARTÍCULAS
       ======================================================================== */

    /* ========================================================================
       PAINEL: TEXTO
       ======================================================================== */

    /* ========================================================================
       PAINEL: FUNDO
       ======================================================================== */

    void loadBackground(Uri uri) {
        new Thread(() -> {
            Bitmap bmp = null;
            try {
                bmp = decodeBitmap(uri, 1440);
            } catch (Exception ignored) { }
            final Bitmap result = bmp;
            ui.post(() -> {
                if (result != null) {
                    if (customBg != null) customBg.recycle();
                    customBg = result;
                    cfg.useBgImage = true;
                    if (preview != null) preview.invalidate();
                    toast("Imagem aplicada ao fundo");
                } else {
                    toast("Não foi possível abrir a imagem");
                }
            });
        }).start();
    }

    /* ========================================================================
       PAINEL: FORMATO
       ======================================================================== */

    TextView findRatioChip() {
        if (previewBox == null) return null;
        for (int i = 0; i < previewBox.getChildCount(); i++) {
            View v = previewBox.getChildAt(i);
            if (v instanceof TextView && "ratioChip".equals(v.getTag())) return (TextView) v;
        }
        return null;
    }

    /* ========================================================================
       COMPONENTES DO PAINEL
       ======================================================================== */









    /* ========================================================================
       DIÁLOGOS
       ======================================================================== */
    static final int ANDROID_ID_PANEL = 0x7f0f0001;

    Dialog makeDialog() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = M3.column(this);
        panel.setId(ANDROID_ID_PANEL);
        panel.setPadding(dp(20), dp(20), dp(20), dp(16));
        panel.setBackground(Theme.roundRect(theme.surfaceContainerHigh, dp(24)));
        d.setContentView(panel);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout((int) (screenW * 0.9f), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }
        return d;
    }

    /* ========================================================================
       EFEITOS NA LINHA DO TEMPO
       ======================================================================== */
    /** Garante um bloco de partículas cobrindo o vídeo inteiro na timeline. */
    void ensureParticleBlock() {
        long dur = Math.max(1000, durationMs);
        for (com.zenvu.app.shindozk.data.EffectClip e : effectClips) {
            if (e.type == com.zenvu.app.shindozk.data.EffectClip.BURST) {
                e.startMs = 0;
                e.endMs = dur;
                if (timeline != null) timeline.setEffects(effectClips);
                persistEffects();
                return;
            }
        }
        effectClips.add(new com.zenvu.app.shindozk.data.EffectClip(
                com.zenvu.app.shindozk.data.EffectClip.BURST, 0, dur));
        if (timeline != null) timeline.setEffects(effectClips);
        persistEffects();
    }

    void removeParticleBlocks() {
        for (int i = effectClips.size() - 1; i >= 0; i--) {
            if (effectClips.get(i).type == com.zenvu.app.shindozk.data.EffectClip.BURST) {
                effectClips.remove(i);
            }
        }
        if (timeline != null) timeline.setEffects(effectClips);
        persistEffects();
    }

    void persistEffects() {
        cfg.effectClips = com.zenvu.app.shindozk.data.EffectClip.serialize(effectClips);
        if (current != null) cfg.saveTo(this, ProjectStore.cfgPrefs(current));
    }

    void showEffectOptions(final int index) {
        if (index < 0 || index >= effectClips.size()) return;
        final com.zenvu.app.shindozk.data.EffectClip e = effectClips.get(index);

        final Dialog d = makeDialog();
        LinearLayout panel = (LinearLayout) d.findViewById(ANDROID_ID_PANEL);

        TextView title = M3.titleMedium(this, e.name(), theme.onSurface);
        title.setPadding(dp(4), 0, dp(4), dp(4));
        panel.addView(title);
        TextView sub = M3.bodySmall(this, fmt(e.startMs) + " – " + fmt(e.endMs)
                + "  ·  arraste o clipe para mover, as bordas para redimensionar", theme.onSurfaceVariant);
        sub.setPadding(dp(4), 0, dp(4), dp(12));
        panel.addView(sub);

        panel.addView(menuRow(Theme.ICON_COPY, "Duplicar efeito", () -> {
            d.dismiss();
            pushUndo();
            EffectClip copy = new EffectClip(e.type, e.startMs, e.endMs);
            effectClips.add(copy);
            timeline.setEffects(effectClips);
            persistEffects();
            s(SoundFx.SUCCESS);
        }));

        if (positionMs > e.startMs + 200 && positionMs < e.endMs - 200) {
            panel.addView(menuRow(Theme.ICON_EDIT, "Dividir no playhead", () -> {
                d.dismiss();
                pushUndo();
                long cut = positionMs;
                effectClips.add(new EffectClip(e.type, cut, e.endMs));
                e.endMs = cut;
                timeline.setEffects(effectClips);
                persistEffects();
                s(SoundFx.SUCCESS);
            }));
        }

        panel.addView(menuRow(Theme.ICON_TRASH, "Remover efeito", () -> {
            d.dismiss();
            pushUndo();
            effectClips.remove(index);
            timeline.setEffects(effectClips);
            persistEffects();
            s(SoundFx.DELETE);
        }));
        d.show();
    }

    /* ========================================================================
       EXPORTAÇÃO
       ======================================================================== */
    void openExport() {
        if (exportSheet != null && exportSheet.isShowing()) return;
        exportSheet = new ExportSheet(this);
        exportSheet.show();
    }

    /* ========================================================================
       UTILIDADES
       ======================================================================== */
    int dp(float v) { return Theme.dp(this, v); }

    String fmt(long ms) {
        if (ms < 0) ms = 0;
        long total = ms / 1000;
        return (total / 60) + ":" + String.format(java.util.Locale.US, "%02d", total % 60);
    }

    void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}

package com.zenvu.app.shindozk.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Armazenamento dos projetos de edição: metadados em JSON (SharedPreferences),
 * configuração de cada projeto em seu próprio arquivo de preferências e
 * miniatura em PNG no armazenamento interno do app.
 */
public final class ProjectStore {

    public static final class Project {
        public String id = "";
        public String name = "";
        public String trackUri = "";
        public String title = "";
        public String artist = "";
        public long durationMs = 0;
        public long updatedAt = 0;
        public int style = 0;
        public int aspectRatio = 0;
    }

    static final String PREFS = "zenvu_projects";
    static final String KEY = "list";

    public static List<Project> load(Context ctx) {
        ArrayList<Project> list = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null);
        if (raw == null) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Project p = new Project();
                p.id = o.optString("id");
                p.name = o.optString("name");
                p.trackUri = o.optString("trackUri");
                p.title = o.optString("title");
                p.artist = o.optString("artist");
                p.durationMs = o.optLong("durationMs");
                p.updatedAt = o.optLong("updatedAt");
                p.style = o.optInt("style");
                p.aspectRatio = o.optInt("aspectRatio");
                if (p.id != null && !p.id.isEmpty()) list.add(p);
            }
        } catch (Exception ignored) { }
        sort(list);
        return list;
    }

    public static void save(Context ctx, List<Project> list) {
        JSONArray arr = new JSONArray();
        for (Project p : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("trackUri", p.trackUri);
                o.put("title", p.title);
                o.put("artist", p.artist);
                o.put("durationMs", p.durationMs);
                o.put("updatedAt", p.updatedAt);
                o.put("style", p.style);
                o.put("aspectRatio", p.aspectRatio);
                arr.put(o);
            } catch (Exception ignored) { }
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply();
    }

    /** Carimbo legível usado no nome dos projetos e dos vídeos exportados. */
    public static String stamp() {
        return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());
    }

    /** Nome padrão de um projeto novo (igual ao do vídeo exportado, sem extensão). */
    public static String defaultName() {
        return "Zenvu_" + stamp();
    }

    public static Project create(Context ctx, List<Project> list) {
        Project p = new Project();
        long now = System.currentTimeMillis();
        p.id = "p" + now + new Random().nextInt(90);
        // Mesmo padrão de nome dos vídeos exportados: Zenvu_<data legível>
        p.name = defaultName();
        p.updatedAt = now;
        list.add(0, p);
        save(ctx, list);
        return p;
    }

    public static void remove(Context ctx, List<Project> list, Project p) {
        list.remove(p);
        save(ctx, list);
        ctx.getSharedPreferences(cfgPrefs(p), Context.MODE_PRIVATE).edit().clear().apply();
        File f = thumbFile(ctx, p);
        if (f.exists()) f.delete();
    }

    public static void touch(List<Project> list, Project p) {
        p.updatedAt = System.currentTimeMillis();
        sort(list);
    }

    static void sort(List<Project> list) {
        Collections.sort(list, new Comparator<Project>() {
            @Override
            public int compare(Project a, Project b) {
                return Long.compare(b.updatedAt, a.updatedAt);
            }
        });
    }

    public static String cfgPrefs(Project p) {
        return "zenvu_cfg_" + p.id;
    }

    public static File thumbFile(Context ctx, Project p) {
        File dir = new File(ctx.getFilesDir(), "thumbs");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, p.id + ".png");
    }

    public static void saveThumb(Context ctx, Project p, Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return;
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            float scale = Math.min(1f, 420f / Math.max(w, h));
            Bitmap scaled = Bitmap.createScaledBitmap(bmp,
                    Math.max(2, Math.round(w * scale)), Math.max(2, Math.round(h * scale)), true);
            FileOutputStream out = new FileOutputStream(thumbFile(ctx, p));
            scaled.compress(Bitmap.CompressFormat.PNG, 90, out);
            out.close();
            if (scaled != bmp) scaled.recycle();
        } catch (Exception ignored) { }
    }

    public static Bitmap loadThumb(Context ctx, Project p) {
        File f = thumbFile(ctx, p);
        if (!f.exists()) return null;
        try {
            return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Exception e) {
            return null;
        }
    }
}

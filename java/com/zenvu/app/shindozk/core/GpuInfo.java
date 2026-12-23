package com.zenvu.app.shindozk.core;

import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;

/**
 * Identifica a GPU do aparelho uma única vez (contexto EGL offscreen) para
 * calibrar as estimativas de tempo de exportação.
 */
public final class GpuInfo {

    private static String renderer;
    private static String vendor;

    private GpuInfo() { }

    /** Nome da GPU, ex.: "Adreno (TM) 730" ou "Mali-G78". Vazio se não deu para ler. */
    public static synchronized String renderer() {
        if (renderer == null) query();
        return renderer;
    }

    public static synchronized String vendor() {
        if (renderer == null) query();
        return vendor;
    }

    /**
     * Fator de desempenho relativo da GPU (1.0 = intermediário):
     * menor = GPU mais rápida. É só um ponto de partida: o app aprende a
     * velocidade real a cada exportação concluída.
     */
    public static float performanceFactor() {
        String r = renderer() == null ? "" : renderer().toLowerCase(java.util.Locale.US);
        if (r.contains("adreno 8") || r.contains("adreno 7")) return 0.80f;
        if (r.contains("adreno 6")) return 0.95f;
        if (r.contains("adreno 5")) return 1.15f;
        if (r.contains("immortalis")) return 0.80f;
        if (r.contains("mali-g8") || r.contains("mali-g7")) return 0.88f;
        if (r.contains("mali-g6")) return 1.00f;
        if (r.contains("mali-g5") || r.contains("mali-t")) return 1.20f;
        if (r.contains("xclipse")) return 0.95f;
        if (r.contains("powervr")) return 1.25f;
        if (r.contains("swiftshader") || r.contains("software")) return 2.20f;

        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8) return 0.92f;
        if (cores >= 6) return 1.02f;
        if (cores >= 4) return 1.20f;
        return 1.40f;
    }

    private static void query() {
        renderer = "";
        vendor = "";
        EGLDisplay display = null;
        EGLContext context = null;
        EGLSurface surface = null;
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            if (display == null || display == EGL14.EGL_NO_DISPLAY) return;
            int[] version = new int[2];
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return;

            int[] attribs = {
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_NONE
            };
            EGLConfig[] configs = new EGLConfig[1];
            int[] num = new int[1];
            if (!EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, num, 0) || num[0] == 0) return;

            int[] ctxAttribs = {EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE};
            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0);
            if (context == null || context == EGL14.EGL_NO_CONTEXT) return;

            int[] surfAttribs = {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE};
            surface = EGL14.eglCreatePbufferSurface(display, configs[0], surfAttribs, 0);
            if (surface == null || surface == EGL14.EGL_NO_SURFACE) return;
            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return;

            String r = GLES20.glGetString(GLES20.GL_RENDERER);
            String v = GLES20.glGetString(GLES20.GL_VENDOR);
            if (r != null) renderer = r.trim();
            if (v != null) vendor = v.trim();
        } catch (Throwable ignored) {
            // sem GPU/EGL disponível: a estimativa usa o número de núcleos
            if (renderer == null) renderer = "";
            if (vendor == null) vendor = "";
        } finally {
            try {
                if (display != null) {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE,
                            EGL14.EGL_NO_CONTEXT);
                    if (surface != null) EGL14.eglDestroySurface(display, surface);
                    if (context != null) EGL14.eglDestroyContext(display, context);
                    EGL14.eglTerminate(display);
                }
            } catch (Throwable ignored) { }
        }
    }
}

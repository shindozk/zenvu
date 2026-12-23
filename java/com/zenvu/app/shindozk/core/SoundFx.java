package com.zenvu.app.shindozk.core;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/**
 * Sons de interface sintetizados em código (sem arquivos de áudio no projeto):
 * pequenos WAVs gerados uma única vez no cache e tocados com SoundPool.
 * Segue o volume de sons do sistema (USAGE_ASSISTANCE_SONIFICATION).
 */
public final class SoundFx {

    public static final int TAP = 0;
    public static final int TICK = 1;
    public static final int TOGGLE_ON = 2;
    public static final int TOGGLE_OFF = 3;
    public static final int CHIP = 4;
    public static final int SHEET_OPEN = 5;
    public static final int SHEET_CLOSE = 6;
    public static final int OPEN = 7;
    public static final int SUCCESS = 8;
    public static final int ERROR = 9;
    public static final int SLIDER = 10;
    public static final int DELETE = 11;
    public static final int EXPORT = 12;

    static final String[] NAMES = {
            "tap", "tick", "on", "off", "chip", "open", "close", "project",
            "success", "error", "slider", "delete", "export"
    };

    static final int SR = 22050;

    SoundPool pool;
    final int[] ids;
    public boolean enabled = true;

    public SoundFx(Context ctx) {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build();
        ids = new int[NAMES.length];

        File dir = new File(ctx.getCacheDir(), "zenvu_sfx");
        if (!dir.exists()) dir.mkdirs();
        for (int i = 0; i < NAMES.length; i++) {
            File f = new File(dir, NAMES[i] + ".wav");
            if (!f.exists() || f.length() < 100) writeWav(f, render(i));
            ids[i] = pool.load(f.getAbsolutePath(), 1);
        }
    }

    public void setEnabled(boolean on) { enabled = on; }

    public void play(int sound) {
        if (!enabled || pool == null || sound < 0 || sound >= ids.length) return;
        try {
            pool.play(ids[sound], 0.55f, 0.55f, 1, 0, 1f);
        } catch (Throwable ignored) { }
    }

    public void release() {
        if (pool != null) {
            try { pool.release(); } catch (Throwable ignored) { }
            pool = null;
        }
    }

    /* ========================================================================
       SÍNTESE
       ======================================================================== */

    static int[] mix(float durSec) {
        return new int[Math.max(1, (int) (durSec * SR))];
    }

    static void sine(int[] out, float startSec, float freq, float durSec, float amp, float decay) {
        int start = (int) (startSec * SR);
        int n = (int) (durSec * SR);
        for (int i = 0; i < n; i++) {
            int idx = start + i;
            if (idx < 0 || idx >= out.length) continue;
            float t = i / (float) SR;
            float env = (float) Math.exp(-t / decay) * (1f - i / (float) n);
            out[idx] += (int) (Math.sin(2 * Math.PI * freq * t) * env * amp * 32000);
        }
    }

    static void sweep(int[] out, float startSec, float f0, float f1, float durSec, float amp, float decay) {
        int start = (int) (startSec * SR);
        int n = (int) (durSec * SR);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            int idx = start + i;
            if (idx < 0 || idx >= out.length) continue;
            float t = i / (float) SR;
            float u = i / (float) n;
            float f = f0 + (f1 - f0) * u;
            phase += 2 * Math.PI * f / SR;
            float env = (float) Math.exp(-t / decay) * (1f - u);
            out[idx] += (int) (Math.sin(phase) * env * amp * 32000);
        }
    }

    static void noise(int[] out, float startSec, float durSec, float amp, float decay) {
        int start = (int) (startSec * SR);
        int n = (int) (durSec * SR);
        Random rng = new Random(7);
        for (int i = 0; i < n; i++) {
            int idx = start + i;
            if (idx < 0 || idx >= out.length) continue;
            float t = i / (float) SR;
            float env = (float) Math.exp(-t / decay) * (1f - i / (float) n);
            out[idx] += (int) ((rng.nextFloat() * 2 - 1) * env * amp * 32000);
        }
    }

    static int[] render(int sound) {
        int[] out;
        switch (sound) {
            case TAP:
                out = mix(0.05f);
                sine(out, 0f, 1050f, 0.03f, 0.30f, 0.006f);
                sine(out, 0f, 2100f, 0.012f, 0.10f, 0.003f);
                break;
            case TICK:
                out = mix(0.03f);
                sine(out, 0f, 2200f, 0.018f, 0.16f, 0.004f);
                break;
            case TOGGLE_ON:
                out = mix(0.13f);
                sine(out, 0f, 540f, 0.06f, 0.22f, 0.02f);
                sine(out, 0.045f, 810f, 0.075f, 0.22f, 0.025f);
                break;
            case TOGGLE_OFF:
                out = mix(0.13f);
                sine(out, 0f, 810f, 0.06f, 0.20f, 0.02f);
                sine(out, 0.045f, 470f, 0.075f, 0.20f, 0.025f);
                break;
            case CHIP:
                out = mix(0.06f);
                sine(out, 0f, 1450f, 0.04f, 0.20f, 0.008f);
                break;
            case SHEET_OPEN:
                out = mix(0.18f);
                sweep(out, 0f, 260f, 980f, 0.16f, 0.16f, 0.05f);
                noise(out, 0f, 0.09f, 0.025f, 0.02f);
                break;
            case SHEET_CLOSE:
                out = mix(0.16f);
                sweep(out, 0f, 900f, 240f, 0.14f, 0.14f, 0.04f);
                break;
            case OPEN:
                out = mix(0.3f);
                sine(out, 0f, 392f, 0.16f, 0.20f, 0.05f);
                sine(out, 0.05f, 587f, 0.2f, 0.18f, 0.06f);
                break;
            case SUCCESS:
                out = mix(0.34f);
                sine(out, 0f, 523f, 0.14f, 0.18f, 0.04f);
                sine(out, 0.07f, 659f, 0.14f, 0.18f, 0.045f);
                sine(out, 0.14f, 784f, 0.18f, 0.2f, 0.06f);
                break;
            case ERROR:
                out = mix(0.18f);
                sine(out, 0f, 190f, 0.09f, 0.30f, 0.03f);
                sine(out, 0.07f, 150f, 0.1f, 0.28f, 0.035f);
                break;
            case SLIDER:
                out = mix(0.025f);
                sine(out, 0f, 2700f, 0.014f, 0.10f, 0.003f);
                break;
            case DELETE:
                out = mix(0.2f);
                sweep(out, 0f, 380f, 110f, 0.18f, 0.3f, 0.05f);
                break;
            case EXPORT:
                out = mix(0.32f);
                sweep(out, 0f, 300f, 1100f, 0.28f, 0.16f, 0.08f);
                sine(out, 0.16f, 880f, 0.12f, 0.12f, 0.04f);
                break;
            default:
                out = mix(0.05f);
                break;
        }
        return out;
    }

    static void writeWav(File f, int[] mix) {
        short[] pcm = new short[mix.length];
        for (int i = 0; i < mix.length; i++) {
            int v = mix[i];
            pcm[i] = (short) Math.max(-32768, Math.min(32767, v));
        }
        int dataLen = pcm.length * 2;
        try (DataOutputStream o = new DataOutputStream(new FileOutputStream(f))) {
            writeAscii(o, "RIFF");
            writeIntLE(o, 36 + dataLen);
            writeAscii(o, "WAVE");
            writeAscii(o, "fmt ");
            writeIntLE(o, 16);
            writeShortLE(o, 1);          // PCM
            writeShortLE(o, 1);          // mono
            writeIntLE(o, SR);
            writeIntLE(o, SR * 2);       // byte rate
            writeShortLE(o, 2);          // block align
            writeShortLE(o, 16);         // bits
            writeAscii(o, "data");
            writeIntLE(o, dataLen);
            for (short s : pcm) {
                o.write(s & 0xFF);
                o.write((s >> 8) & 0xFF);
            }
        } catch (Exception ignored) { }
    }

    static void writeAscii(DataOutputStream o, String s) throws java.io.IOException {
        for (int i = 0; i < s.length(); i++) o.write(s.charAt(i));
    }

    static void writeIntLE(DataOutputStream o, int v) throws java.io.IOException {
        o.write(v & 0xFF);
        o.write((v >> 8) & 0xFF);
        o.write((v >> 16) & 0xFF);
        o.write((v >> 24) & 0xFF);
    }

    static void writeShortLE(DataOutputStream o, int v) throws java.io.IOException {
        o.write(v & 0xFF);
        o.write((v >> 8) & 0xFF);
    }
}

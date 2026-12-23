package com.zenvu.app.shindozk.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Clipe de efeito posicionado na linha do tempo (estilo CapCut).
 * Aplicado pelo renderizador somente durante [startMs, endMs].
 */
public final class EffectClip {

    public static final int SHAKE = 0;
    public static final int ZOOM = 1;
    public static final int FLASH = 2;
    public static final int CHROMA = 3;
    public static final int SPIN = 4;
    public static final int BURST = 5;
    public static final int COLOR = 6;
    public static final int GLITCH = 7;
    public static final int WAVE = 8;
    public static final int DOLLY = 9;

    public static final String[] NAMES = {
            "Shake", "Zoom", "Flash", "Cromático", "Giro", "Partículas", "Cor",
            "Glitch", "Onda", "Dolly"
    };

    public static final int[] COLORS = {
            0xFFC9A7FF, 0xFFD9F26B, 0xFFF2A08C, 0xFF7DE8E0, 0xFFFFB86B, 0xFFB8A1FF, 0xFFF28AB2,
            0xFFFF6B9A, 0xFF8BE8C0, 0xFFFFD166
    };

    public int type;
    public long startMs;
    public long endMs;

    public EffectClip(int type, long startMs, long endMs) {
        this.type = type;
        this.startMs = startMs;
        this.endMs = endMs;
    }

    public String name() {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, type))];
    }

    public int color() {
        return COLORS[Math.max(0, Math.min(COLORS.length - 1, type))];
    }

    /** Formato persistido: "tipo,início,fim;tipo,início,fim". */
    public static List<EffectClip> parse(String raw) {
        List<EffectClip> list = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return list;
        for (String part : raw.split(";")) {
            String[] f = part.split(",");
            if (f.length != 3) continue;
            try {
                list.add(new EffectClip(Integer.parseInt(f[0]),
                        Long.parseLong(f[1]), Long.parseLong(f[2])));
            } catch (Exception ignored) { }
        }
        return list;
    }

    public static String serialize(List<EffectClip> list) {
        StringBuilder b = new StringBuilder();
        for (EffectClip e : list) {
            if (b.length() > 0) b.append(';');
            b.append(e.type).append(',').append(Math.max(0, e.startMs)).append(',').append(e.endMs);
        }
        return b.toString();
    }
}

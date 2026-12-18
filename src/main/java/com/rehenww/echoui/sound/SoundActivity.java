package com.rehenww.echoui.sound;

import net.minecraft.util.Util;

/** Catatan aktivitas suara terakhir per kategori, dipakai meter visual di GUI. */
public final class SoundActivity {
    private static final int N = EchoCategory.values().length;
    private static final long[] LAST = new long[N];
    private static final float[] STRENGTH = new float[N];
    private static final long LIFE_MS = 650L;

    private SoundActivity() {
    }

    public static void hit(EchoSound sound, float volume) {
        int i = sound.category.ordinal();
        LAST[i] = Util.getMeasuringTimeMs();
        STRENGTH[i] = Math.min(1f, Math.max(0.15f, volume));
    }

    /** 0..1, meluruh linear sejak suara terakhir diputar. */
    public static float level(EchoCategory category) {
        int i = category.ordinal();
        long age = Util.getMeasuringTimeMs() - LAST[i];
        if (age >= LIFE_MS || age < 0) {
            return 0f;
        }
        return STRENGTH[i] * (1f - age / (float) LIFE_MS);
    }
}

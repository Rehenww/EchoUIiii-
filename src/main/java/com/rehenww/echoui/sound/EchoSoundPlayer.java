package com.rehenww.echoui.sound;

import com.rehenww.echoui.config.EchoConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Pusat pemutaran suara EchoUI: volume, pitch, variasi acak, mute, dan throttle.
 * Semua lewat satu jalur supaya ringan dan mudah dikontrol.
 */
public final class EchoSoundPlayer {
    private static final long[] LAST_PLAY = new long[EchoSound.values().length];

    private EchoSoundPlayer() {
    }

    // ---------------------------------------------------------------- aturan

    /** Kategori advanced bisa dimatikan; kalau mati, EchoUI tidak menyentuh suara vanilla-nya. */
    public static boolean isCategoryEnabled(EchoCategory category) {
        EchoConfig cfg = EchoConfig.get();
        return switch (category) {
            case COMBAT -> cfg.combatEnabled;
            case ENVIRONMENT -> cfg.environmentEnabled && !cfg.performanceMode;
            default -> true;
        };
    }

    public static boolean shouldReplaceVanilla(EchoSound sound) {
        return EchoConfig.get().replaceVanilla && isCategoryEnabled(sound.category);
    }

    private static boolean audible(EchoSound sound) {
        EchoConfig cfg = EchoConfig.get();
        return !cfg.isMuted(sound) && cfg.master > 0.001f && cfg.categoryVolume(sound.category) > 0.001f;
    }

    private static float volumeOf(EchoSound sound, float mul) {
        EchoConfig cfg = EchoConfig.get();
        return cfg.master * cfg.categoryVolume(sound.category) * sound.volume * mul;
    }

    private static float pitchOf(float mul) {
        EchoConfig cfg = EchoConfig.get();
        float jitter = 1.0f;
        if (cfg.pitchVariation > 0f) {
            jitter += (ThreadLocalRandom.current().nextFloat() * 2f - 1f) * cfg.pitchVariation;
        }
        return MathHelper.clamp(cfg.pitchShift * mul * jitter, 0.5f, 2.0f);
    }

    private static boolean throttle(EchoSound sound) {
        if (sound.gapMs <= 0) {
            return true;
        }
        long now = Util.getMeasuringTimeMs();
        int i = sound.ordinal();
        if (now - LAST_PLAY[i] < sound.gapMs) {
            return false;
        }
        LAST_PLAY[i] = now;
        return true;
    }

    private static void submit(EchoSound sound, SoundInstance instance, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(instance);
        SoundActivity.hit(sound, volume);
    }

    // ---------------------------------------------------------------- API

    public static boolean play(EchoSound sound) {
        return play(sound, 1.0f, 1.0f);
    }

    /** Suara non-posisi (UI, inventory, hotbar, dst). */
    public static boolean play(EchoSound sound, float volMul, float pitchMul) {
        if (!isCategoryEnabled(sound.category) || !audible(sound) || !throttle(sound)) {
            return false;
        }
        float vol = volumeOf(sound, volMul);
        submit(sound, PositionedSoundInstance.master(sound.event(), pitchOf(pitchMul), vol), vol);
        return true;
    }

    /** Suara berposisi di dunia (ambient, dan pengganti suara dunia vanilla). */
    public static boolean playAt(EchoSound sound, SoundCategory category, double x, double y, double z, float volMul) {
        if (!isCategoryEnabled(sound.category) || !audible(sound) || !throttle(sound)) {
            return false;
        }
        float vol = volumeOf(sound, volMul);
        PositionedSoundInstance instance = new PositionedSoundInstance(
                sound.event(), category, vol, pitchOf(1.0f),
                net.minecraft.util.math.random.Random.create(), x, y, z);
        submit(sound, instance, vol);
        return true;
    }

    /** Pratinjau di GUI: mengabaikan mute dan throttle, tapi tetap memakai volume dan pitch saat ini. */
    public static void preview(EchoSound sound) {
        float vol = volumeOf(sound, 1.0f);
        if (vol <= 0.001f) {
            return;
        }
        submit(sound, PositionedSoundInstance.master(sound.event(), pitchOf(1.0f), vol), vol);
    }

    /** Dipanggil mixin: suara vanilla sudah dibatalkan, di sini diganti suara EchoUI. */
    public static void playReplacement(EchoSound target, SoundInstance original) {
        if (original.isRelative()) {
            play(target);
        } else {
            playAt(target, original.getCategory(), original.getX(), original.getY(), original.getZ(), 1.0f);
        }
    }
}

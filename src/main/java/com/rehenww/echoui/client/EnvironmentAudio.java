package com.rehenww.echoui.client;

import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Audio lingkungan (gua, bawah air, angin di ketinggian, malam hari).
 * Hemat: hanya dicek 1x per detik, tanpa scan blok, dan punya cooldown acak per suara.
 */
public final class EnvironmentAudio {
    private static final long[] NEXT_ALLOWED = new long[EchoSound.values().length];
    private static int counter;

    private EnvironmentAudio() {
    }

    public static void tick(MinecraftClient mc) {
        EchoConfig cfg = EchoConfig.get();
        if (!cfg.environmentEnabled || cfg.performanceMode) {
            return;
        }
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;
        if (player == null || world == null || mc.isPaused() || player.isSpectator()) {
            return;
        }
        if (++counter < 20) {
            return;
        }
        counter = 0;

        long now = Util.getMeasuringTimeMs();
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        if (player.isSubmergedInWater()) {
            trigger(EchoSound.ENV_UNDERWATER, player, now, 4500, 7500, 1.0f);
            return;
        }
        if (!world.getDimension().hasSkyLight()) {
            return;
        }

        BlockPos pos = player.getBlockPos();
        int sky = world.getLightLevel(LightType.SKY, pos);

        if (sky <= 2 && pos.getY() < 55) {
            if (rng.nextFloat() < 0.25f) {
                trigger(EchoSound.ENV_CAVE, player, now, 25000, 55000, 1.0f);
            }
        } else if (sky >= 14) {
            if (pos.getY() >= 105) {
                if (rng.nextFloat() < 0.5f) {
                    trigger(EchoSound.ENV_WIND, player, now, 18000, 35000, 1.0f);
                }
            } else {
                long t = world.getTimeOfDay() % 24000L;
                if (t >= 13500L && t <= 22500L && !world.isRaining() && rng.nextFloat() < 0.3f) {
                    trigger(EchoSound.ENV_NIGHT, player, now, 30000, 70000, 1.0f);
                }
            }
        }
    }

    private static void trigger(EchoSound sound, ClientPlayerEntity player, long now, int minMs, int maxMs, float volMul) {
        int i = sound.ordinal();
        if (now < NEXT_ALLOWED[i]) {
            return;
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        NEXT_ALLOWED[i] = now + minMs + rng.nextInt(Math.max(1, maxMs - minMs));

        // geser sedikit dari pemain supaya terasa stereo / alami
        double angle = rng.nextDouble() * Math.PI * 2.0;
        double dist = 2.0 + rng.nextDouble() * 2.0;
        EchoSoundPlayer.playAt(sound, SoundCategory.AMBIENT,
                player.getX() + Math.cos(angle) * dist, player.getEyeY(), player.getZ() + Math.sin(angle) * dist, volMul);
    }
}

package com.rehenww.echoui.client;

import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Suara combat tambahan. Suara pukulan dan terluka diambil alih lewat SoundRemap;
 * di sini hanya peringatan nyawa rendah (detak jantung) yang dicek tiap ~1 detik.
 */
public final class CombatAudio {
    private static final float LOW_HEALTH = 6.0f;
    private static int counter;

    private CombatAudio() {
    }

    public static void tick(MinecraftClient mc) {
        if (!EchoConfig.get().combatEnabled) {
            return;
        }
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.isPaused()) {
            return;
        }
        if (++counter < 22) {
            return;
        }
        counter = 0;
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }
        float hp = player.getHealth();
        if (hp > 0f && hp <= LOW_HEALTH) {
            float louder = 0.6f + (LOW_HEALTH - hp) / LOW_HEALTH * 0.6f;
            EchoSoundPlayer.play(EchoSound.COMBAT_LOW_HEALTH, louder, 1.0f);
        }
    }
}

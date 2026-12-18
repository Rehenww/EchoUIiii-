package com.rehenww.echoui.mixin;

import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import com.rehenww.echoui.sound.SoundRemap;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mengganti suara vanilla tertentu (klik, pickup, xp, serangan, dst) dengan suara EchoUI. */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void echoui$remap(SoundInstance sound, CallbackInfo ci) {
        Identifier id = sound.getId();
        if (!"minecraft".equals(id.getNamespace())) {
            return; // termasuk suara echoui sendiri -> tidak ada loop
        }
        EchoSound target = SoundRemap.lookup(id.getPath());
        if (target == null || !EchoSoundPlayer.shouldReplaceVanilla(target)) {
            return;
        }
        ci.cancel();
        EchoSoundPlayer.playReplacement(target, sound);
    }
}

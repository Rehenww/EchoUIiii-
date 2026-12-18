package com.rehenww.echoui.mixin;

import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.sound.ButtonSounds;
import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mengganti suara klik semua tombol vanilla dan memutar suara hover (opsional). */
@Mixin(ClickableWidget.class)
public abstract class ClickableWidgetMixin {
    @Unique
    private boolean echoui$wasHovered;

    @Inject(method = "playDownSound", at = @At("HEAD"), cancellable = true)
    private void echoui$downSound(SoundManager soundManager, CallbackInfo ci) {
        if (!EchoConfig.get().replaceVanilla) {
            return;
        }
        ci.cancel();
        EchoSoundPlayer.play(ButtonSounds.pick((ClickableWidget) (Object) this));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void echoui$hover(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ClickableWidget self = (ClickableWidget) (Object) this;
        boolean hovered = self.isHovered() && self.active && self.visible;
        if (hovered && !echoui$wasHovered && self instanceof PressableWidget && EchoConfig.get().hoverSounds) {
            EchoSoundPlayer.play(EchoSound.BUTTON_HOVER);
        }
        echoui$wasHovered = hovered;
    }
}

package com.rehenww.echoui.mixin;

import com.rehenww.echoui.client.InventoryAudio;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menangkap klik slot di semua layar inventory/container. */
@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
    @Inject(method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",
            at = @At("HEAD"))
    private void echoui$slotClick(Slot slot, int slotId, int button, SlotActionType actionType, CallbackInfo ci) {
        InventoryAudio.onSlotClick((HandledScreen<?>) (Object) this, slot, slotId, button, actionType);
    }
}

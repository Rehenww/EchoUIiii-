package com.rehenww.echoui.client;

import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/** Suara klik slot inventory, dipanggil dari HandledScreenMixin sebelum klik diproses. */
public final class InventoryAudio {
    private InventoryAudio() {
    }

    public static void onSlotClick(HandledScreen<?> screen, Slot slot, int slotId, int button, SlotActionType type) {
        ItemStack cursor = screen.getScreenHandler().getCursorStack();
        switch (type) {
            case PICKUP, PICKUP_ALL, CLONE -> {
                if (slot == null) {
                    // klik di luar GUI sambil memegang item = membuang
                    if (slotId == -999 && !cursor.isEmpty()) {
                        EchoSoundPlayer.play(EchoSound.INVENTORY_DROP);
                    }
                    return;
                }
                if (isCraftResult(slot)) {
                    if (slot.hasStack()) {
                        EchoSoundPlayer.play(EchoSound.ITEM_CRAFT);
                    }
                    return;
                }
                boolean slotHas = slot.hasStack();
                if (cursor.isEmpty()) {
                    if (slotHas) {
                        EchoSoundPlayer.play(EchoSound.INVENTORY_PICKUP);
                    }
                } else if (!slotHas || ItemStack.areItemsEqual(cursor, slot.getStack())) {
                    EchoSoundPlayer.play(EchoSound.INVENTORY_PLACE);
                } else {
                    EchoSoundPlayer.play(EchoSound.INVENTORY_SWAP);
                }
            }
            case QUICK_MOVE -> {
                if (slot != null && slot.hasStack()) {
                    EchoSoundPlayer.play(isCraftResult(slot) ? EchoSound.ITEM_CRAFT : EchoSound.INVENTORY_SWAP);
                }
            }
            case SWAP -> EchoSoundPlayer.play(EchoSound.INVENTORY_SWAP);
            case THROW -> {
                if (slot != null && slot.hasStack()) {
                    EchoSoundPlayer.play(EchoSound.INVENTORY_DROP);
                }
            }
            default -> {
            }
        }
    }

    private static boolean isCraftResult(Slot slot) {
        return slot.inventory instanceof CraftingResultInventory;
    }
}

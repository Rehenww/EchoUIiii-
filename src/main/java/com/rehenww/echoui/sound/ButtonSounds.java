package com.rehenww.echoui.sound;

import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.TranslatableTextContent;

import java.util.Set;

/** Memilih suara tombol yang tepat berdasarkan jenis dan label widget. */
public final class ButtonSounds {
    private static final Set<String> BACK = Set.of("gui.back", "gui.done", "gui.cancel", "gui.no");
    private static final Set<String> CONFIRM = Set.of(
            "gui.yes", "gui.ok", "gui.proceed", "gui.continue",
            "selectWorld.create", "selectWorld.select", "selectServer.select",
            "menu.returnToGame", "menu.playdemo");

    private ButtonSounds() {
    }

    public static EchoSound pick(ClickableWidget widget) {
        if (widget instanceof CheckboxWidget checkbox) {
            // suara diputar sebelum status berubah, jadi dibalik
            return checkbox.isChecked() ? EchoSound.BUTTON_TOGGLE_OFF : EchoSound.BUTTON_TOGGLE_ON;
        }
        if (widget.getMessage().getContent() instanceof TranslatableTextContent content) {
            String key = content.getKey();
            if (BACK.contains(key)) {
                return EchoSound.BUTTON_BACK;
            }
            if (CONFIRM.contains(key)) {
                return EchoSound.BUTTON_CONFIRM;
            }
        }
        return EchoSound.BUTTON_CLICK;
    }
}

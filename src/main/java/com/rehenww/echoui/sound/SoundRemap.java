package com.rehenww.echoui.sound;

import java.util.HashMap;
import java.util.Map;

/** Peta suara vanilla (namespace minecraft) -> suara EchoUI. */
public final class SoundRemap {
    private static final Map<String, EchoSound> EXACT = new HashMap<>();

    static {
        EXACT.put("ui.button.click", EchoSound.BUTTON_CLICK);
        EXACT.put("ui.toast.in", EchoSound.GUI_TOAST);
        EXACT.put("ui.loom.select_pattern", EchoSound.GUI_SELECT);
        EXACT.put("ui.stonecutter.select_recipe", EchoSound.GUI_SELECT);

        EXACT.put("entity.item.pickup", EchoSound.ITEM_PICKUP);
        EXACT.put("entity.experience_orb.pickup", EchoSound.ITEM_XP);
        EXACT.put("entity.item.break", EchoSound.ITEM_BREAK);
        EXACT.put("entity.player.levelup", EchoSound.ITEM_LEVELUP);

        EXACT.put("entity.player.attack.strong", EchoSound.COMBAT_HIT);
        EXACT.put("entity.player.attack.knockback", EchoSound.COMBAT_HIT);
        EXACT.put("entity.player.attack.weak", EchoSound.COMBAT_HIT);
        EXACT.put("entity.player.attack.crit", EchoSound.COMBAT_CRIT);
    }

    private SoundRemap() {
    }

    public static EchoSound lookup(String path) {
        EchoSound exact = EXACT.get(path);
        if (exact != null) {
            return exact;
        }
        if (path.startsWith("item.armor.equip")) {
            return EchoSound.ITEM_EQUIP;
        }
        if (path.startsWith("entity.player.hurt")) {
            return EchoSound.COMBAT_HURT;
        }
        return null;
    }
}

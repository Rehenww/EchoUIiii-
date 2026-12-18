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

        // armor: tiap bahan punya suara sendiri
        EXACT.put("item.armor.equip_leather", EchoSound.ARMOR_LEATHER);
        EXACT.put("item.armor.equip_chain", EchoSound.ARMOR_CHAIN);
        EXACT.put("item.armor.equip_iron", EchoSound.ARMOR_IRON);
        EXACT.put("item.armor.equip_gold", EchoSound.ARMOR_GOLD);
        EXACT.put("item.armor.equip_diamond", EchoSound.ARMOR_DIAMOND);
        EXACT.put("item.armor.equip_netherite", EchoSound.ARMOR_NETHERITE);
        EXACT.put("item.armor.equip_turtle", EchoSound.ARMOR_TURTLE);
        EXACT.put("item.armor.equip_elytra", EchoSound.ARMOR_ELYTRA);
        EXACT.put("item.shield.block", EchoSound.ARMOR_SHIELD_BLOCK);

        // tools
        EXACT.put("item.axe.strip", EchoSound.TOOL_AXE_STRIP);
        EXACT.put("item.axe.scrape", EchoSound.TOOL_AXE_STRIP);
        EXACT.put("item.axe.wax_off", EchoSound.TOOL_AXE_STRIP);
        EXACT.put("item.shovel.flatten", EchoSound.TOOL_SHOVEL);
        EXACT.put("item.hoe.till", EchoSound.TOOL_HOE);
        EXACT.put("entity.player.attack.sweep", EchoSound.TOOL_SWEEP);
        EXACT.put("entity.arrow.shoot", EchoSound.TOOL_BOW);
        EXACT.put("item.crossbow.shoot", EchoSound.TOOL_CROSSBOW);
        EXACT.put("item.trident.throw", EchoSound.TOOL_TRIDENT);
        EXACT.put("item.flintandsteel.use", EchoSound.TOOL_FLINT_STEEL);
    }

    private SoundRemap() {
    }

    public static EchoSound lookup(String path) {
        EchoSound exact = EXACT.get(path);
        if (exact != null) {
            return exact;
        }
        if (path.startsWith("item.bucket.fill")) {
            return EchoSound.TOOL_BUCKET_FILL;
        }
        if (path.startsWith("item.bucket.empty")) {
            return EchoSound.TOOL_BUCKET_EMPTY;
        }
        if (path.startsWith("item.armor.equip") || path.startsWith("item.armor.unequip")) {
            return EchoSound.ITEM_EQUIP; // equip_generic, armor serigala, dst
        }
        if (path.startsWith("entity.player.hurt")) {
            return EchoSound.COMBAT_HURT;
        }
        return null;
    }
}

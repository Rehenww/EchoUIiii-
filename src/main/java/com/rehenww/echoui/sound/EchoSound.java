package com.rehenww.echoui.sound;

import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Daftar seluruh efek suara EchoUI (52 buah: 25 dasar + 8 advanced + 19 tools dan armor).
 * Kunci event = "{prefix}.{name}", contoh "button.click" -> echoui:button.click di sounds.json.
 */
public enum EchoSound {
    // ---- Inventory (7)
    INVENTORY_OPEN(EchoCategory.INVENTORY, "open", 0.70f, 60),
    INVENTORY_CLOSE(EchoCategory.INVENTORY, "close", 0.70f, 60),
    INVENTORY_PICKUP(EchoCategory.INVENTORY, "pickup", 0.60f, 30),
    INVENTORY_PLACE(EchoCategory.INVENTORY, "place", 0.60f, 30),
    INVENTORY_SWAP(EchoCategory.INVENTORY, "swap", 0.60f, 30),
    INVENTORY_DROP(EchoCategory.INVENTORY, "drop", 0.60f, 40),
    INVENTORY_HOTBAR(EchoCategory.INVENTORY, "hotbar", 0.45f, 25),

    // ---- GUI (6)
    GUI_OPEN(EchoCategory.GUI, "open", 0.60f, 80),
    GUI_CLOSE(EchoCategory.GUI, "close", 0.60f, 80),
    GUI_SLIDER(EchoCategory.GUI, "slider", 0.40f, 60),
    GUI_TOAST(EchoCategory.GUI, "toast", 0.70f, 250),
    GUI_CHAT(EchoCategory.GUI, "chat", 0.50f, 300),
    GUI_SELECT(EchoCategory.GUI, "select", 0.60f, 40),

    // ---- Tombol (6)
    BUTTON_CLICK(EchoCategory.BUTTON, "click", 0.60f, 30),
    BUTTON_HOVER(EchoCategory.BUTTON, "hover", 0.30f, 90),
    BUTTON_BACK(EchoCategory.BUTTON, "back", 0.60f, 40),
    BUTTON_CONFIRM(EchoCategory.BUTTON, "confirm", 0.60f, 40),
    BUTTON_TOGGLE_ON(EchoCategory.BUTTON, "toggle_on", 0.55f, 40),
    BUTTON_TOGGLE_OFF(EchoCategory.BUTTON, "toggle_off", 0.55f, 40),

    // ---- Item (6)
    ITEM_PICKUP(EchoCategory.ITEM, "pickup", 0.50f, 35),
    ITEM_XP(EchoCategory.ITEM, "xp", 0.50f, 45),
    ITEM_BREAK(EchoCategory.ITEM, "break", 0.80f, 80),
    ITEM_EQUIP(EchoCategory.ITEM, "equip", 0.60f, 80),
    ITEM_CRAFT(EchoCategory.ITEM, "craft", 0.70f, 80),
    ITEM_LEVELUP(EchoCategory.ITEM, "levelup", 0.70f, 500),

    // ---- Armor (9)
    ARMOR_LEATHER(EchoCategory.ARMOR, "leather", 0.60f, 80),
    ARMOR_CHAIN(EchoCategory.ARMOR, "chain", 0.60f, 80),
    ARMOR_IRON(EchoCategory.ARMOR, "iron", 0.70f, 80),
    ARMOR_GOLD(EchoCategory.ARMOR, "gold", 0.60f, 80),
    ARMOR_DIAMOND(EchoCategory.ARMOR, "diamond", 0.60f, 80),
    ARMOR_NETHERITE(EchoCategory.ARMOR, "netherite", 0.75f, 80),
    ARMOR_TURTLE(EchoCategory.ARMOR, "turtle", 0.65f, 80),
    ARMOR_ELYTRA(EchoCategory.ARMOR, "elytra", 0.60f, 80),
    ARMOR_SHIELD_BLOCK(EchoCategory.ARMOR, "shield_block", 0.80f, 60),

    // ---- Tools (10)
    TOOL_AXE_STRIP(EchoCategory.TOOL, "axe_strip", 0.70f, 60),
    TOOL_SHOVEL(EchoCategory.TOOL, "shovel", 0.65f, 80),
    TOOL_HOE(EchoCategory.TOOL, "hoe", 0.65f, 80),
    TOOL_SWEEP(EchoCategory.TOOL, "sweep", 0.60f, 60),
    TOOL_BOW(EchoCategory.TOOL, "bow", 0.70f, 80),
    TOOL_CROSSBOW(EchoCategory.TOOL, "crossbow", 0.70f, 80),
    TOOL_TRIDENT(EchoCategory.TOOL, "trident", 0.70f, 80),
    TOOL_BUCKET_FILL(EchoCategory.TOOL, "bucket_fill", 0.65f, 80),
    TOOL_BUCKET_EMPTY(EchoCategory.TOOL, "bucket_empty", 0.65f, 80),
    TOOL_FLINT_STEEL(EchoCategory.TOOL, "flint_steel", 0.65f, 80),

    // ---- Combat (4)
    COMBAT_HIT(EchoCategory.COMBAT, "hit", 0.90f, 60),
    COMBAT_CRIT(EchoCategory.COMBAT, "crit", 0.90f, 60),
    COMBAT_HURT(EchoCategory.COMBAT, "hurt", 0.90f, 120),
    COMBAT_LOW_HEALTH(EchoCategory.COMBAT, "low_health", 0.70f, 500),

    // ---- Lingkungan (4)
    ENV_CAVE(EchoCategory.ENVIRONMENT, "cave", 0.50f, 0),
    ENV_UNDERWATER(EchoCategory.ENVIRONMENT, "underwater", 0.50f, 0),
    ENV_WIND(EchoCategory.ENVIRONMENT, "wind", 0.50f, 0),
    ENV_NIGHT(EchoCategory.ENVIRONMENT, "night", 0.40f, 0);

    private static final Map<String, EchoSound> BY_KEY = new HashMap<>();

    static {
        for (EchoSound s : values()) {
            BY_KEY.put(s.key(), s);
        }
    }

    public final EchoCategory category;
    public final String name;
    /** Volume dasar (campuran) sebelum dikali pengaturan pengguna. */
    public final float volume;
    /** Jeda minimum antar pemutaran, supaya tidak menumpuk saat spam. */
    public final int gapMs;

    private SoundEvent event;

    EchoSound(EchoCategory category, String name, float volume, int gapMs) {
        this.category = category;
        this.name = name;
        this.volume = volume;
        this.gapMs = gapMs;
    }

    public String key() {
        return category.prefix + "." + name;
    }

    public String translationKey() {
        return "echoui.sound." + key();
    }

    public SoundEvent event() {
        if (event == null) {
            // Tidak didaftarkan ke registry -> mod tetap murni client-side dan aman untuk server vanilla.
            event = SoundEvent.of(Identifier.of("echoui", key()));
        }
        return event;
    }

    public static EchoSound byKey(String key) {
        return BY_KEY.get(key);
    }
}

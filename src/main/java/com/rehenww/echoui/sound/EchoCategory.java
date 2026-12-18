package com.rehenww.echoui.sound;

/** Kelompok suara. INVENTORY/GUI/BUTTON/ITEM = V1.0, COMBAT/ENVIRONMENT = V1.1 (Advanced Sound). */
public enum EchoCategory {
    INVENTORY("inventory", false),
    GUI("gui", false),
    BUTTON("button", false),
    ITEM("item", false),
    COMBAT("combat", true),
    ENVIRONMENT("env", true);

    public final String prefix;
    public final boolean advanced;

    EchoCategory(String prefix, boolean advanced) {
        this.prefix = prefix;
        this.advanced = advanced;
    }

    public String translationKey() {
        return "echoui.category." + prefix;
    }
}

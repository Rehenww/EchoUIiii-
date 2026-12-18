package com.rehenww.echoui.sound;

/** Kelompok suara. INVENTORY/GUI/BUTTON/ITEM = V1.0, COMBAT/ENVIRONMENT = V1.1, TOOL/ARMOR = V1.4. */
public enum EchoCategory {
    INVENTORY("inventory", false),
    GUI("gui", false),
    BUTTON("button", false),
    ITEM("item", false),
    TOOL("tool", false),
    ARMOR("armor", false),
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

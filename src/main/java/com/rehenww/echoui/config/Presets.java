package com.rehenww.echoui.config;

import com.rehenww.echoui.sound.EchoCategory;

import java.util.ArrayList;
import java.util.List;

/** Preset bawaan. Urutan pertama (Default) dipakai sebagai nilai reset. */
public final class Presets {
    private Presets() {
    }

    public static List<Profile> builtIn() {
        List<Profile> list = new ArrayList<>();
        list.add(make("Default", 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 0.06f, true, true, false));
        list.add(make("Soft", 0.85f, 0.70f, 0.70f, 0.60f, 0.70f, 0.70f, 0.60f, 0.94f, 0.04f, true, true, false));
        list.add(make("Crisp", 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.12f, 0.05f, true, true, false));
        list.add(make("Deep", 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 0.85f, 0.05f, true, true, false));
        list.add(make("Minimal", 0.80f, 0.60f, 0.60f, 0.60f, 0.60f, 1.00f, 1.00f, 1.00f, 0.03f, false, false, false));
        list.add(make("Battery Saver", 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 0.03f, true, false, true));
        return list;
    }

    private static Profile make(String name, float master, float inv, float gui, float btn, float item,
                                float combat, float env, float pitch, float variation,
                                boolean combatOn, boolean envOn, boolean performance) {
        Profile p = new Profile(name);
        p.master = master;
        p.categoryVolume.put(EchoCategory.INVENTORY.name(), inv);
        p.categoryVolume.put(EchoCategory.GUI.name(), gui);
        p.categoryVolume.put(EchoCategory.BUTTON.name(), btn);
        p.categoryVolume.put(EchoCategory.ITEM.name(), item);
        p.categoryVolume.put(EchoCategory.TOOL.name(), item);
        p.categoryVolume.put(EchoCategory.ARMOR.name(), item);
        p.categoryVolume.put(EchoCategory.COMBAT.name(), combat);
        p.categoryVolume.put(EchoCategory.ENVIRONMENT.name(), env);
        p.pitchShift = pitch;
        p.pitchVariation = variation;
        p.combatEnabled = combatOn;
        p.environmentEnabled = envOn;
        p.performanceMode = performance;
        return p;
    }
}

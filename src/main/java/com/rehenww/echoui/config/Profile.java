package com.rehenww.echoui.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Profil suara: kumpulan pengaturan yang bisa disimpan dan dipasang kembali. */
public final class Profile {
    public String name = "Custom";
    public float master = 1.0f;
    public Map<String, Float> categoryVolume = new LinkedHashMap<>();
    public float pitchShift = 1.0f;
    public float pitchVariation = 0.06f;
    public boolean combatEnabled = true;
    public boolean environmentEnabled = true;
    public boolean performanceMode = false;
    public Set<String> muted = new TreeSet<>();

    public Profile() {
    }

    public Profile(String name) {
        this.name = name;
    }

    public Profile copyAs(String newName) {
        Profile p = new Profile(newName);
        p.master = master;
        p.categoryVolume = new LinkedHashMap<>(categoryVolume);
        p.pitchShift = pitchShift;
        p.pitchVariation = pitchVariation;
        p.combatEnabled = combatEnabled;
        p.environmentEnabled = environmentEnabled;
        p.performanceMode = performanceMode;
        p.muted = new TreeSet<>(muted);
        return p;
    }
}

package com.rehenww.echoui.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.rehenww.echoui.EchoUIClient;
import com.rehenww.echoui.sound.EchoCategory;
import com.rehenww.echoui.sound.EchoSound;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Pengaturan EchoUI, disimpan di config/echoui.json. */
public final class EchoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static EchoConfig instance;

    // ---- volume
    public float master = 1.0f;
    public Map<String, Float> categoryVolume = new LinkedHashMap<>();

    // ---- pitch (V1.1)
    public float pitchShift = 1.0f;
    public float pitchVariation = 0.06f;

    // ---- opsi
    public boolean replaceVanilla = true;
    public boolean hoverSounds = false;
    public boolean combatEnabled = true;
    public boolean environmentEnabled = true;
    public boolean performanceMode = false;
    public boolean animations = true;

    // ---- kustomisasi (V1.2)
    public Set<String> muted = new TreeSet<>();
    public String activeProfile = "Default";
    public List<Profile> userProfiles = new ArrayList<>();

    // ---- tampilan (V1.3)
    public String theme = Theme.ECHO_BLUE.name();

    public static EchoConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("echoui.json");
    }

    /** Folder tempat pengguna menaruh file .ogg sendiri. */
    public static Path customDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("echoui").resolve("custom");
    }

    public static void load() {
        EchoConfig loaded = null;
        Path file = configFile();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, EchoConfig.class);
            } catch (Exception e) {
                EchoUIClient.LOGGER.warn("Config EchoUI rusak, memakai nilai bawaan", e);
            }
        }
        if (loaded == null) {
            loaded = new EchoConfig();
        }
        loaded.sanitize();
        instance = loaded;
        if (!Files.exists(file)) {
            instance.save();
        }
    }

    public void save() {
        try {
            Files.createDirectories(configFile().getParent());
            try (Writer writer = Files.newBufferedWriter(configFile(), StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            EchoUIClient.LOGGER.warn("Gagal menyimpan config EchoUI", e);
        }
    }

    private void sanitize() {
        if (categoryVolume == null) categoryVolume = new LinkedHashMap<>();
        if (muted == null) muted = new TreeSet<>();
        if (userProfiles == null) userProfiles = new ArrayList<>();
        if (activeProfile == null) activeProfile = "Default";
        if (theme == null) theme = Theme.ECHO_BLUE.name();
        for (EchoCategory c : EchoCategory.values()) {
            Float v = categoryVolume.get(c.name());
            categoryVolume.put(c.name(), v == null ? 1.0f : MathHelper.clamp(v, 0f, 1f));
        }
        master = MathHelper.clamp(master, 0f, 1f);
        pitchShift = MathHelper.clamp(pitchShift, 0.5f, 1.5f);
        pitchVariation = MathHelper.clamp(pitchVariation, 0f, 0.3f);
        muted.removeIf(k -> EchoSound.byKey(k) == null);
    }

    // ---------------------------------------------------------------- akses

    public float categoryVolume(EchoCategory c) {
        Float v = categoryVolume.get(c.name());
        return v == null ? 1.0f : v;
    }

    public void setCategoryVolume(EchoCategory c, float v) {
        categoryVolume.put(c.name(), MathHelper.clamp(v, 0f, 1f));
    }

    public boolean isMuted(EchoSound s) {
        return muted.contains(s.key());
    }

    public void setMuted(EchoSound s, boolean value) {
        if (value) {
            muted.add(s.key());
        } else {
            muted.remove(s.key());
        }
    }

    public Theme theme() {
        try {
            return Theme.valueOf(theme);
        } catch (IllegalArgumentException e) {
            return Theme.ECHO_BLUE;
        }
    }

    // ---------------------------------------------------------------- profil

    public List<Profile> allProfiles() {
        List<Profile> all = new ArrayList<>(Presets.builtIn());
        all.addAll(userProfiles);
        return all;
    }

    public boolean isBuiltIn(Profile p) {
        for (Profile b : Presets.builtIn()) {
            if (b.name.equals(p.name)) {
                return true;
            }
        }
        return false;
    }

    public void applyProfile(Profile p) {
        master = p.master;
        categoryVolume = new LinkedHashMap<>(p.categoryVolume);
        pitchShift = p.pitchShift;
        pitchVariation = p.pitchVariation;
        combatEnabled = p.combatEnabled;
        environmentEnabled = p.environmentEnabled;
        performanceMode = p.performanceMode;
        muted = new TreeSet<>(p.muted);
        activeProfile = p.name;
        sanitize();
    }

    public Profile snapshot(String name) {
        Profile p = new Profile(name);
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

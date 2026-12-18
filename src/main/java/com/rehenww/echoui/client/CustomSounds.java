package com.rehenww.echoui.client;

import com.rehenww.echoui.EchoUIClient;
import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.sound.EchoSound;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Import suara custom (V1.2).
 *
 * Pengguna menaruh file "{kunci}.ogg" (contoh "button.click.ogg") di config/echoui/custom/.
 * Saat "Terapkan", mod membuat resource pack "EchoUI-Custom" di folder resourcepacks yang menimpa
 * file suara bawaan, lalu mengaktifkannya dan memuat ulang resource.
 */
public final class CustomSounds {
    public static final String PACK_FOLDER = "EchoUI-Custom";
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final String MCMETA =
            "{\"pack\":{\"pack_format\":34,\"description\":\"EchoUI custom sounds (dibuat otomatis)\"}}";

    private CustomSounds() {
    }

    public static Path sourceDir() {
        return EchoConfig.customDir();
    }

    private static Path packRoot() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK_FOLDER);
    }

    private static Path soundsRoot() {
        return packRoot().resolve("assets").resolve("echoui").resolve("sounds");
    }

    public static Path sourceFile(EchoSound s) {
        return sourceDir().resolve(s.key() + ".ogg");
    }

    /** Daftar kunci suara yang file custom-nya ditemukan. */
    public static List<String> detected() {
        List<String> found = new ArrayList<>();
        for (EchoSound s : EchoSound.values()) {
            if (Files.isRegularFile(sourceFile(s))) {
                found.add(s.key());
            }
        }
        return found;
    }

    /** Membuat folder sumber kalau belum ada, supaya pengguna tahu harus menaruh file di mana. */
    public static void ensureSourceDir() {
        try {
            Files.createDirectories(sourceDir());
        } catch (IOException e) {
            EchoUIClient.LOGGER.warn("Gagal membuat folder custom EchoUI", e);
        }
    }

    /** @return jumlah suara custom yang dipasang */
    public static int apply() throws IOException {
        ensureSourceDir();
        Path root = packRoot();
        Path sounds = soundsRoot();
        Files.createDirectories(sounds);
        Files.writeString(root.resolve("pack.mcmeta"), MCMETA, StandardCharsets.UTF_8);

        int installed = 0;
        for (EchoSound s : EchoSound.values()) {
            Path src = sourceFile(s);
            Path dir = sounds.resolve(s.category.prefix);
            Path v1 = dir.resolve(s.name + "_1.ogg");
            Path v2 = dir.resolve(s.name + "_2.ogg");
            if (Files.isRegularFile(src) && Files.size(src) <= MAX_BYTES && looksLikeOgg(src)) {
                Files.createDirectories(dir);
                Files.copy(src, v1, StandardCopyOption.REPLACE_EXISTING);
                Files.copy(src, v2, StandardCopyOption.REPLACE_EXISTING);
                installed++;
            } else {
                Files.deleteIfExists(v1);
                Files.deleteIfExists(v2);
            }
        }
        enableAndReload();
        return installed;
    }

    /** Menghapus semua suara custom yang terpasang (file sumber di config tidak disentuh). */
    public static void reset() throws IOException {
        Path sounds = soundsRoot();
        if (Files.isDirectory(sounds)) {
            try (Stream<Path> walk = Files.walk(sounds)) {
                List<Path> oggs = walk.filter(p -> p.toString().endsWith(".ogg")).toList();
                for (Path p : oggs) {
                    Files.deleteIfExists(p);
                }
            }
        }
        enableAndReload();
    }

    private static boolean looksLikeOgg(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(4);
            return head.length == 4 && head[0] == 'O' && head[1] == 'g' && head[2] == 'g' && head[3] == 'S';
        } catch (IOException e) {
            return false;
        }
    }

    private static void enableAndReload() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            ResourcePackManager manager = mc.getResourcePackManager();
            manager.scanPacks();
            String id = "file/" + PACK_FOLDER;
            if (!manager.getEnabledIds().contains(id) && manager.enable(id)) {
                // refreshResourcePacks menyimpan options dan memuat ulang resource sendiri
                mc.options.refreshResourcePacks(manager);
                return;
            }
            mc.reloadResources();
        });
    }
}

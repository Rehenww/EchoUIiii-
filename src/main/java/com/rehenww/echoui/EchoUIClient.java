package com.rehenww.echoui;

import com.rehenww.echoui.client.CombatAudio;
import com.rehenww.echoui.client.CustomSounds;
import com.rehenww.echoui.client.EnvironmentAudio;
import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.gui.EchoUIScreen;
import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Titik masuk EchoUI (client-side). */
public class EchoUIClient implements ClientModInitializer {
    public static final String MOD_ID = "echoui";
    public static final Logger LOGGER = LoggerFactory.getLogger("EchoUI");

    private static KeyBinding openKey;
    private static Screen lastScreen;
    private static EchoSound pendingClose;
    private static int lastHotbar = -1;

    @Override
    public void onInitializeClient() {
        EchoConfig.load();
        CustomSounds.ensureSourceDir();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.echoui.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.echoui"));

        ClientTickEvents.END_CLIENT_TICK.register(EchoUIClient::onTick);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> onScreenInit(client, screen));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> EchoConfig.get().save());

        // suara pesan chat / pesan sistem
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                EchoSoundPlayer.play(EchoSound.GUI_CHAT);
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, timestamp) ->
                EchoSoundPlayer.play(EchoSound.GUI_CHAT));

        // /echoui -> buka layar pengaturan (alternatif tombol K dan tombol di menu Sound)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("echoui").executes(context -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new EchoUIScreen(null)));
                    return 1;
                })));

        LOGGER.info("EchoUI siap: {} efek suara", EchoSound.values().length);
    }

    private static void onTick(MinecraftClient mc) {
        while (openKey.wasPressed()) {
            mc.setScreen(new EchoUIScreen(mc.currentScreen));
        }

        // suara tutup layar hanya dimainkan kalau benar-benar kembali ke game (bukan pindah layar)
        if (pendingClose != null) {
            if (mc.currentScreen == null) {
                EchoSoundPlayer.play(pendingClose);
            }
            pendingClose = null;
        }

        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) {
            lastHotbar = -1;
            return;
        }

        int slot = player.getInventory().selectedSlot;
        if (lastHotbar != -1 && slot != lastHotbar && mc.currentScreen == null) {
            EchoSoundPlayer.play(EchoSound.INVENTORY_HOTBAR);
        }
        lastHotbar = slot;

        CombatAudio.tick(mc);
        EnvironmentAudio.tick(mc);
    }

    private static void onScreenInit(MinecraftClient client, Screen screen) {
        // tombol akses cepat di Options > Music & Sounds (praktis untuk layar sentuh)
        if (screen instanceof SoundOptionsScreen) {
            Screens.getButtons(screen).add(ButtonWidget.builder(
                    Text.translatable("echoui.open_button"),
                    button -> client.setScreen(new EchoUIScreen(screen))
            ).dimensions(6, 6, 74, 20).build());
        }

        if (screen == lastScreen) {
            return; // init ulang karena resize, bukan layar baru
        }
        lastScreen = screen;

        EchoSound open;
        EchoSound close;
        if (screen instanceof HandledScreen) {
            open = EchoSound.INVENTORY_OPEN;
            close = EchoSound.INVENTORY_CLOSE;
        } else if (screen instanceof GameMenuScreen || screen instanceof OptionsScreen
                || screen instanceof GameOptionsScreen || screen instanceof AdvancementsScreen
                || screen instanceof EchoUIScreen) {
            open = EchoSound.GUI_OPEN;
            close = EchoSound.GUI_CLOSE;
        } else {
            return;
        }

        EchoSoundPlayer.play(open);
        ScreenEvents.remove(screen).register(removed -> {
            if (lastScreen == removed) {
                lastScreen = null;
            }
            pendingClose = close;
        });
    }
}

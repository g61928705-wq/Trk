package com.meuplayer;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class MeuPlayerClient implements ClientModInitializer {
    public static KeyMapping OPEN_KEY;
    public static KeyMapping PAUSE_KEY;
    public static KeyMapping NEXT_KEY;

    @Override
    public void onInitializeClient() {
        Accounts.INSTANCE.load();
        Config.INSTANCE.load();
        Config.INSTANCE.applyAccount(Accounts.INSTANCE.currentAcc());
        MusicPlayer.INSTANCE.setFolder(FabricLoader.getInstance().getGameDir().resolve("musicas"));
        MusicPlayer.INSTANCE.refresh();
        Playlists.INSTANCE.load(MusicPlayer.INSTANCE.getFolder());

        KeyMapping openKey = OPEN_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.meuplayer.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                KeyMapping.Category.MISC
        ));
        KeyMapping pauseKey = PAUSE_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.meuplayer.pause",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyMapping.Category.MISC
        ));
        KeyMapping nextKey = NEXT_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.meuplayer.next",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new MusicScreen());
                }
            }
            while (nextKey.consumeClick()) {
                if (client.screen == null) MusicPlayer.INSTANCE.next();
            }
            while (pauseKey.consumeClick()) {
                if (client.screen == null) MusicPlayer.INSTANCE.togglePause();
            }
            MusicPlayer.INSTANCE.tick();
            GlobalKeys.tick(client);
        });
    }
}

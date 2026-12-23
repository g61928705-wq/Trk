package com.modtexturas;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class TexturasClient implements ClientModInitializer {
    public static KeyMapping OPEN_KEY;

    @Override
    public void onInitializeClient() {
        Variantes.I.load();
        ViewModel.I.load();
        Util.I.load();
        Util.registerKeys();
        HudRenderCallback.EVENT.register((g, dt) -> Util.I.hud(g));
        KeyMapping open = OPEN_KEY = KeyBindingHelper.registerKeyBinding(
                Compat.newKey("key.modtexturas.open", GLFW.GLFW_KEY_U));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.screen == null) client.setScreen(new TexturasScreen());
            }
            Variantes.I.tick(client);
            Util.I.tick(client);
        });
    }
}

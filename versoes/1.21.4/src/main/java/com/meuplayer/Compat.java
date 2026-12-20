package com.meuplayer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Desenha uma textura do mod; esta classe muda de uma versao do Minecraft pra outra. */
public final class Compat {
    private Compat() {
    }

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    public static void drawImage(GuiGraphics g, String path, int x, int y, int w, int h) {
        ResourceLocation id = CACHE.computeIfAbsent(path, p -> ResourceLocation.fromNamespaceAndPath("meuplayer", p));
        g.blit(RenderType::guiTextured, id, x, y, 0f, 0f, w, h, 800, 500, 800, 500);
    }
}

package com.modtexturas;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Parte que muda de uma versao do Minecraft pra outra. */
public final class Compat {
    private Compat() {
    }

    /** Numero do formato de resource pack desta versao do Minecraft. */
    public static final int PACK_FORMAT = 13;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    public static void drawImage(GuiGraphics g, String path, int x, int y, int w, int h, int rw, int rh, int tw, int th) {
        ResourceLocation id = CACHE.computeIfAbsent(path, p -> new ResourceLocation("modtexturas", p));
        g.blit(id, x, y, w, h, 0f, 0f, rw, rh, tw, th);
    }

    /** Fundo 800x500 do menu (mesmas imagens do Mod Musica). */
    public static void drawBg(GuiGraphics g, int idx, int x, int y, int w, int h) {
        drawImage(g, "textures/gui/bg" + idx + ".png", x, y, w, h, 800, 500, 800, 500);
    }

    public static KeyMapping newKey(String name, int code) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, code, "key.categories.misc");
    }

    /** Cabeca (rosto) de um jogador. */
    public static void drawHead(GuiGraphics g, net.minecraft.client.player.AbstractClientPlayer p, int x, int y, int size) {
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, p.getSkinTextureLocation());
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        net.minecraft.client.gui.GuiComponent.blit(g.ps, x, y, size, size, 8f, 8f, 8, 8, 64, 64);
        net.minecraft.client.gui.GuiComponent.blit(g.ps, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
    }

    /** Poe a hora do dia so no seu jogo (cliente). */
    public static void setTime(net.minecraft.client.multiplayer.ClientLevel l, long t) {
        l.setDayTime(t);
    }

    /** Desenha dali pra frente com tamanho (s) a partir do ponto (x, y). */
    public static void pushScale(GuiGraphics g, float x, float y, float s) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(s, s, 1f);
    }

    public static void popScale(GuiGraphics g) {
        g.pose().popPose();
    }
}

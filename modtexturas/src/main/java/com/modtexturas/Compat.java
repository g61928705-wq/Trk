package com.modtexturas;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Parte que muda de uma versao do Minecraft pra outra. */
public final class Compat {
    private Compat() {
    }

    /** Numero do formato de resource pack desta versao do Minecraft. */
    public static final int PACK_FORMAT = 75;

    private static final Map<String, Identifier> CACHE = new HashMap<>();

    public static void drawImage(GuiGraphics g, String path, int x, int y, int w, int h, int rw, int rh, int tw, int th) {
        Identifier id = CACHE.computeIfAbsent(path, p -> Identifier.fromNamespaceAndPath("modtexturas", p));
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, rw, rh, tw, th);
    }

    /** Fundo 800x500 do menu (mesmas imagens do Mod Musica). */
    public static void drawBg(GuiGraphics g, int idx, int x, int y, int w, int h) {
        drawImage(g, "textures/gui/bg" + idx + ".png", x, y, w, h, 800, 500, 800, 500);
    }

    public static KeyMapping newKey(String name, int code) {
        return new KeyMapping(name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC);
    }

    /** Cabeca (rosto) de um jogador. */
    public static void drawHead(GuiGraphics g, net.minecraft.client.player.AbstractClientPlayer p, int x, int y, int size) {
        net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, p.getSkin(), x, y, size);
    }

    /** Poe a hora do dia so no seu jogo (cliente). */
    public static void setTime(net.minecraft.client.multiplayer.ClientLevel l, long t) {
        l.setTimeFromServer(l.getGameTime(), t, false);
    }

    /** Desenha dali pra frente com tamanho (s) a partir do ponto (x, y). */
    public static void pushScale(GuiGraphics g, float x, float y, float s) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
    }

    public static void popScale(GuiGraphics g) {
        g.pose().popMatrix();
    }
}

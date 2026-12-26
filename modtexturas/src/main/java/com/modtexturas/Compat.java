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

    /** Muda o tamanho de tudo que for desenhado dali pra frente, a partir do centro (cx, cy). */
    public static void pushAbout(GuiGraphics g, float cx, float cy, float s) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(s, s);
        g.pose().translate(-cx, -cy);
    }

    public static void popScale(GuiGraphics g) {
        g.pose().popMatrix();
    }

    private static int fakeId = 0x40000000;

    /** Poe uma entidade so no seu jogo (visual, o servidor nao sabe). */
    public static net.minecraft.world.entity.Entity spawn(net.minecraft.client.multiplayer.ClientLevel l, net.minecraft.world.entity.EntityType<?> t,
                                                          double x, double y, double z, java.util.function.Consumer<net.minecraft.world.entity.Entity> init) {
        net.minecraft.world.entity.Entity e = t.create(l, net.minecraft.world.entity.EntitySpawnReason.LOAD);
        if (e == null) return null;
        e.setPos(x, y, z);
        init.accept(e);
        int id = fakeId++;
        e.setId(id);
        l.addEntity(e);
        return e;
    }

    public static void remove(net.minecraft.client.multiplayer.ClientLevel l, net.minecraft.world.entity.Entity e) {
        l.removeEntity(e.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }

    /** Copia a pose do corpo pras camadas (nas versoes novas ja acompanham as partes). */
    @SuppressWarnings({"rawtypes"})
    public static void overlay(net.minecraft.client.model.HumanoidModel hm) {
    }

    public static net.minecraft.world.item.ItemStack cosmStack(int id, String key) {
        net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STRUCTURE_VOID);
        s.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("modtexturas", "cosm_" + key));
        return s;
    }

    public static void capture(Recorder.Sink s) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        com.mojang.blaze3d.pipeline.RenderTarget rt = mc.getMainRenderTarget();
        com.mojang.blaze3d.platform.NativeImage[] holder = new com.mojang.blaze3d.platform.NativeImage[1];
        net.minecraft.client.Screenshot.takeScreenshot(rt, img -> {
            try (img) {
                s.accept(img.getPixelsABGR(), img.getWidth(), img.getHeight());
            }
        });
    }

    public static net.minecraft.sounds.SoundEvent danceSound(String style) {
        return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("modtexturas", "danca." + style));
    }
}

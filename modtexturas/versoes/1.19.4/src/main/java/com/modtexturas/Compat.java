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

    /** Muda o tamanho de tudo que for desenhado dali pra frente, a partir do centro (cx, cy). */
    public static void pushAbout(GuiGraphics g, float cx, float cy, float s) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0f);
        g.pose().scale(s, s, 1f);
        g.pose().translate(-cx, -cy, 0f);
    }

    public static void popScale(GuiGraphics g) {
        g.pose().popPose();
    }

    private static int fakeId = 0x40000000;

    /** Poe uma entidade so no seu jogo (visual, o servidor nao sabe). */
    public static net.minecraft.world.entity.Entity spawn(net.minecraft.client.multiplayer.ClientLevel l, net.minecraft.world.entity.EntityType<?> t,
                                                          double x, double y, double z, java.util.function.Consumer<net.minecraft.world.entity.Entity> init) {
        net.minecraft.world.entity.Entity e = t.create(l);
        if (e == null) return null;
        e.setPos(x, y, z);
        init.accept(e);
        int id = fakeId++;
        e.setId(id);
        l.putNonPlayerEntity(id, e);
        return e;
    }

    public static void remove(net.minecraft.client.multiplayer.ClientLevel l, net.minecraft.world.entity.Entity e) {
        l.removeEntity(e.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }

    /** Copia a pose do corpo pras camadas (manga, calca, jaqueta, chapeu). */
    @SuppressWarnings({"rawtypes"})
    public static void overlay(net.minecraft.client.model.HumanoidModel hm) {
        if (!(hm instanceof net.minecraft.client.model.PlayerModel)) return;
        net.minecraft.client.model.PlayerModel m = (net.minecraft.client.model.PlayerModel) hm;
        hm.hat.copyFrom(hm.head);
        m.jacket.copyFrom(hm.body);
        if (!hm.leftArm.hasChild("left_sleeve")) {
            m.leftSleeve.copyFrom(hm.leftArm);
            m.rightSleeve.copyFrom(hm.rightArm);
        }
        if (!hm.leftLeg.hasChild("left_pants")) {
            m.leftPants.copyFrom(hm.leftLeg);
            m.rightPants.copyFrom(hm.rightLeg);
        }
    }

    public static net.minecraft.world.item.ItemStack cosmStack(int id, String key) {
        net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STRUCTURE_VOID);
        s.getOrCreateTag().putInt("CustomModelData", id);
        return s;
    }

    public static void capture(Recorder.Sink s) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        try (com.mojang.blaze3d.platform.NativeImage img = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            s.accept(img.getPixelsRGBA(), img.getWidth(), img.getHeight());
        }
    }

    public static net.minecraft.sounds.SoundEvent danceSound(String style) {
        return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(new net.minecraft.resources.ResourceLocation("modtexturas", "danca." + style));
    }
}

package com.modtexturas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Faz o desenho da 1.20 funcionar na 1.19.4 (la nao existe GuiGraphics). */
public final class GuiGraphics {
    private static final class GC extends GuiComponent {
        static final GC I = new GC();

        void grad(PoseStack ps, int x1, int y1, int x2, int y2, int c1, int c2) {
            fillGradient(ps, x1, y1, x2, y2, c1, c2);
        }
    }

    public final PoseStack ps;

    public GuiGraphics(PoseStack ps) {
        this.ps = ps;
    }

    public PoseStack pose() {
        return ps;
    }

    public int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public int guiHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(ps, x1, y1, x2, y2, color);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int c1, int c2) {
        GC.I.grad(ps, x1, y1, x2, y2, c1, c2);
    }

    public int drawString(Font f, String s, int x, int y, int color) {
        return f.drawShadow(ps, s, (float) x, (float) y, color);
    }

    public int drawString(Font f, String s, int x, int y, int color, boolean shadow) {
        return shadow ? f.drawShadow(ps, s, (float) x, (float) y, color) : f.draw(ps, s, (float) x, (float) y, color);
    }

    public int drawString(Font f, Component s, int x, int y, int color) {
        return f.drawShadow(ps, s, (float) x, (float) y, color);
    }

    public int drawString(Font f, Component s, int x, int y, int color, boolean shadow) {
        return shadow ? f.drawShadow(ps, s, (float) x, (float) y, color) : f.draw(ps, s, (float) x, (float) y, color);
    }

    public int drawString(Font f, FormattedCharSequence s, int x, int y, int color) {
        return f.drawShadow(ps, s, (float) x, (float) y, color);
    }

    public void blit(ResourceLocation id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        GuiComponent.blit(ps, x, y, w, h, u, v, rw, rh, tw, th);
    }

    /** Item na tela (nesta versao o tamanho da escala nao muda o item, so o lugar). */
    public void renderItem(ItemStack st, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderGuiItem(ps, st, x, y);
    }

    public void renderItemDecorations(Font f, ItemStack st, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(ps, f, st, x, y);
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        var win = Minecraft.getInstance().getWindow();
        double s = win.getGuiScale();
        RenderSystem.enableScissor((int) (x1 * s), (int) (win.getHeight() - y2 * s), Math.max(0, (int) ((x2 - x1) * s)), Math.max(0, (int) ((y2 - y1) * s)));
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }
}

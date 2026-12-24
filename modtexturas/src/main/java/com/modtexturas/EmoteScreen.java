package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Lista de emotes: clique em um pra dancar (tecla B). */
public class EmoteScreen extends Screen {
    private static int page = 0;

    public EmoteScreen() {
        super(Component.literal("Emotes"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int bw = 110, bh = 20, gap = 4;
        int cols = Math.max(1, Math.min(4, (width - 16) / (bw + gap)));
        int rows = Math.max(1, (height - 76) / (bh + gap));
        int per = cols * rows;
        int pages = (Emotes.NAMES.length + per - 1) / per;
        if (page >= pages) page = 0;
        int totalW = cols * (bw + gap) - gap;
        int x0 = (width - totalW) / 2, y0 = 28;
        for (int i = 0; i < per; i++) {
            int id = page * per + i;
            if (id >= Emotes.NAMES.length) break;
            int cx = x0 + (i % cols) * (bw + gap), cy = y0 + (i / cols) * (bh + gap);
            addRenderableWidget(Button.builder(Component.literal(Emotes.NAMES[id]), b -> {
                Emotes.I.play(id);
                onClose();
            }).bounds(cx, cy, bw, bh).build());
        }
        int by = height - 40;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            page = (page + pages - 1) % pages;
            rebuildWidgets();
        }).bounds(width / 2 - 100, by, 30, bh).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            page = (page + 1) % pages;
            rebuildWidgets();
        }).bounds(width / 2 + 70, by, 30, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Parar emote"), b -> {
            Emotes.I.stop();
            onClose();
        }).bounds(width / 2 - 66, by, 132, bh).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        String t = "Emotes (só você vê) - andar ou clicar cancela";
        g.drawString(font, t, (width - font.width(t)) / 2, 10, 0xFFFFFF);
        String pg = "Página " + (page + 1);
        g.drawString(font, pg, (width - font.width(pg)) / 2, height - 14, 0xAAAAAA);
    }
}

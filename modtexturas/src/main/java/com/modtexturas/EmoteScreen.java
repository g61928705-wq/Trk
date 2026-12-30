package com.modtexturas;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Lista de emotes: clique em um pra dancar (tecla B). */
public class EmoteScreen extends Screen {
    private static int page = 0;
    private final long openAt = System.currentTimeMillis();
    private long last = System.currentTimeMillis();
    private final float[] hov = new float[64];
    private final int[] rx = new int[64], ry = new int[64];
    private int bw = 120, bh = 22, shown = 0, firstId = 0, cols = 1;
    private int px, py, pw, ph;

    public EmoteScreen() {
        super(Component.literal("Emotes"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int accent() {
        return Variantes.ACCENTS[Math.max(0, Math.min(Variantes.I.accent, Variantes.ACCENTS.length - 1))];
    }

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    @Override
    protected void init() {
        int gap = 5;
        cols = Math.max(1, Math.min(4, (width - 40) / (bw + gap)));
        int rows = Math.max(1, (height - 110) / (bh + gap));
        int per = Math.min(cols * rows, 64);
        int pages = (Emotes.SHOWN.length + per - 1) / per;
        if (page >= pages) page = 0;
        int gridW = cols * (bw + gap) - gap;
        int usedRows = Math.min(rows, (Math.min(per, Emotes.SHOWN.length) + cols - 1) / cols);
        int gridH = usedRows * (bh + gap) - gap;
        pw = gridW + 28;
        ph = gridH + 90;
        px = (width - pw) / 2;
        py = Math.max(4, (height - ph) / 2);
        firstId = page * per;
        shown = 0;
        for (int i = 0; i < per; i++) {
            if (firstId + i >= Emotes.SHOWN.length) break;
            int id = Emotes.SHOWN[firstId + i];
            int cx = px + 14 + (i % cols) * (bw + gap), cy = py + 38 + (i / cols) * (bh + gap);
            rx[i] = cx;
            ry[i] = cy;
            shown++;
            ghost(cx, cy, bw, bh, () -> {
                Emotes.I.play(id);
                onClose();
            });
        }
        int by = py + ph - 34;
        ghost(px + 14, by, 28, 20, () -> {
            page = (page + pages - 1) % pages;
            rebuildWidgets();
        });
        ghost(px + pw - 42, by, 28, 20, () -> {
            page = (page + 1) % pages;
            rebuildWidgets();
        });
        ghost(px + pw / 2 - 50, by, 100, 20, () -> {
            Emotes.I.stop();
            onClose();
        });
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int al(int rgb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    private void btn(GuiGraphics g, int x, int y, int w, int h, String t, boolean hv, int ac) {
        g.fill(x + 1, y + h, x + w - 1, y + h + 1, 0x66000000);
        g.fillGradient(x, y, x + w, y + h, hv ? mix(ac, 0xFFFFFF, .2f) : 0xFF3A3A3A, hv ? ac : 0xFF262626);
        g.fill(x + 1, y, x + w - 1, y + 1, 0x38FFFFFF);
        g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2 + 1, hv ? 0xFF000000 : 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x70000000); // fundo simples (sem o desfoque caro do jogo)
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        float age = (now - openAt) / 1000f;
        float open = Math.min(1f, age / 0.25f);
        float ease = open * (2 - open);
        int ac = accent();
        g.fillGradient(0, 0, width, height, al(0x000000, (int) (0x70 * ease)), al(0x000000, (int) (0xB0 * ease)));
        boolean springing = age < 0.7f;
        if (springing) {
            float sp = 1f - (float) (Math.exp(-7.0 * age) * Math.cos(15.0 * age));
            Compat.pushAbout(g, px + pw / 2f, py + ph / 2f, 0.88f + 0.12f * sp);
        }
        g.fill(px - 3, py - 3, px + pw + 3, py + ph + 3, 0x30000000);
        for (int i = 1; i <= 4; i++) {
            g.fill(px - i, py - i, px + pw + i, py - i + 1, al(ac, 0x40 - i * 0x0C));
            g.fill(px - i, py + ph + i - 1, px + pw + i, py + ph + i, al(ac, 0x40 - i * 0x0C));
        }
        g.fill(px, py, px + pw, py + ph, 0xF00A0A0A);
        g.fillGradient(px, py + 3, px + pw, py + 40, al(ac, 0x50), al(ac, 0));
        g.fill(px, py, px + pw, py + 3, ac);
        g.drawString(font, "Emotes", px + 14, py + 12, ac);
        String sub = Emotes.I.active() ? "tocando - B para parar" : "só você vê - andar cancela";
        g.drawString(font, sub, px + pw - 14 - font.width(sub), py + 12, 0xFF888888);
        for (int i = 0; i < shown; i++) {
            boolean h = mx >= rx[i] && mx < rx[i] + bw && my >= ry[i] && my < ry[i] + bh;
            hov[i] += ((h ? 1f : 0f) - hov[i]) * Math.min(1f, dt * 14f);
            float hv = hov[i];
            float pr = Math.max(0f, Math.min(1f, (age - i * 0.02f) / 0.22f));
            float e = pr * (2 - pr);
            if (e < 0.02f) continue;
            int x = rx[i] + (int) ((1 - e) * 14), y = ry[i] - (int) (hv * 1.5f);
            g.fill(x + 1, y + bh, x + bw - 1, y + bh + 2, al(0x000000, (int) (0x60 * e)));
            g.fillGradient(x, y, x + bw, y + bh, al(mix(0x1E1E1E, 0x404040, hv) & 0xFFFFFF, (int) (0xE0 * e)),
                    al(mix(0x151515, 0x2A2A2A, hv) & 0xFFFFFF, (int) (0xE0 * e)));
            g.fill(x + 1, y, x + bw - 1, y + 1, al(0xFFFFFF, (int) ((0x14 + 0x20 * hv) * e)));
            g.fill(x, y + 2, x + 2, y + bh - 2, al(ac, (int) ((0x40 + 0xBF * hv) * e)));
            if (hv > .05f) {
                g.fill(x, y, x + bw, y + 1, al(ac, (int) (hv * 0x80)));
                g.fill(x, y + bh - 1, x + bw, y + bh, al(ac, (int) (hv * 0x80)));
            }
            String n = Emotes.ALL[Emotes.SHOWN[firstId + i]];
            boolean cur = Emotes.I.active() && Emotes.I.current() == Emotes.SHOWN[firstId + i];
            g.drawString(font, n, x + 8 + (int) (hv * 2), y + (bh - 8) / 2 + 1, al(cur ? ac : 0xFFFFFF, (int) (255 * e)));
            if (cur) g.drawString(font, ">", x + bw - 12, y + (bh - 8) / 2 + 1, ac);
        }
        int by = py + ph - 34;
        btn(g, px + 14, by, 28, 20, "<", mx >= px + 14 && mx < px + 42 && my >= by && my < by + 20, ac);
        btn(g, px + pw - 42, by, 28, 20, ">", mx >= px + pw - 42 && mx < px + pw - 14 && my >= by && my < by + 20, ac);
        btn(g, px + pw / 2 - 50, by, 100, 20, "Parar emote", mx >= px + pw / 2 - 50 && mx < px + pw / 2 + 50 && my >= by && my < by + 20, ac);
        String pg = "Página " + (page + 1);
        g.drawString(font, pg, px + (pw - font.width(pg)) / 2, py + ph - 10, 0xFF777777);
        if (springing) Compat.popScale(g);
    }
}

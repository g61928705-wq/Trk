package com.modtexturas;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Menu do Mod Texturas. Os botoes de verdade ficam invisiveis (so pegam o clique)
 * e todo o visual e desenhado por cima no render(), igual ao Mod Musica.
 */
public class TexturasScreen extends Screen {
    private static final int GREEN = 0xFF1ED760;
    private static final int GREEN_HI = 0xFF3BE477;
    private static final int PANEL = 0xFF121212;
    private static final int SIDE = 0xFF0A0A0A;
    private static final int TILE = 0xFF1E1E1E;
    private static final int HOVER = 0xFF2C2C2C;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFE2E2E2;
    private static final int DIM = 0xFFA8A8A8;

    private static final int LIST_W = 140;
    private static final int ROW_H = 20;
    private static final int TILE_W = 74;
    private static final int TILE_H = 86;
    private static final int GAP = 6;

    private static int selItem = 0;
    private static int itemPage = 0;
    private static int varPage = 0;

    private final Variantes V = Variantes.I;
    private final Map<String, String> pend = new LinkedHashMap<>(V.choice);
    private boolean pendingRebuild = false;

    private int x0, y0, pw, ph;
    private int rowsList, cols, rowsGrid;

    public TexturasScreen() {
        super(Component.literal("Mod Texturas"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addRenderableWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    private Variantes.Item cur() {
        if (V.items.isEmpty()) return null;
        if (selItem < 0 || selItem >= V.items.size()) selItem = 0;
        return V.items.get(selItem);
    }

    private int perPageGrid() {
        return Math.max(1, cols * rowsGrid);
    }

    private int pendingCount() {
        int n = 0;
        for (Variantes.Item it : V.items) {
            String a = V.choice.get(it.key());
            String b = pend.get(it.key());
            if ((a == null ? b != null : !a.equals(b))) n++;
        }
        return n;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 300);
        x0 = (width - pw) / 2;
        y0 = (height - ph) / 2;
        rowsList = Math.max(1, (ph - 34 - 30) / ROW_H);
        int rw = pw - LIST_W - 12;
        cols = Math.max(1, (rw + GAP) / (TILE_W + GAP));
        rowsGrid = Math.max(1, (ph - 34 - 36 - 30) / (TILE_H + GAP));

        // lista de itens
        int pages = Math.max(1, (V.items.size() + rowsList - 1) / rowsList);
        if (itemPage >= pages) itemPage = pages - 1;
        for (int r = 0; r < rowsList; r++) {
            int idx = itemPage * rowsList + r;
            if (idx >= V.items.size()) break;
            ghost(x0 + 4, y0 + 34 + r * ROW_H, LIST_W - 8, ROW_H, () -> {
                selItem = idx;
                varPage = 0;
                pendingRebuild = true;
            });
        }
        if (pages > 1) {
            int by = y0 + ph - 24;
            ghost(x0 + 4, by, 30, 18, () -> {
                itemPage = (itemPage + pages - 1) % pages;
                pendingRebuild = true;
            });
            ghost(x0 + LIST_W - 34, by, 30, 18, () -> {
                itemPage = (itemPage + 1) % pages;
                pendingRebuild = true;
            });
        }

        // grade de variantes
        Variantes.Item it = cur();
        int gx = x0 + LIST_W + 8;
        int gy = y0 + 34 + 22;
        if (it != null) {
            int total = it.vars.size() + 1;
            int per = perPageGrid();
            int gpages = Math.max(1, (total + per - 1) / per);
            if (varPage >= gpages) varPage = gpages - 1;
            for (int k = 0; k < per; k++) {
                int e = varPage * per + k;
                if (e >= total) break;
                int cx = gx + (k % cols) * (TILE_W + GAP);
                int cy = gy + (k / cols) * (TILE_H + GAP);
                ghost(cx, cy, TILE_W, TILE_H, () -> {
                    if (e == 0) pend.remove(it.key());
                    else pend.put(it.key(), it.vars.get(e - 1).file);
                });
            }
            if (gpages > 1) {
                int by = y0 + ph - 54;
                ghost(x0 + pw - 70, by, 30, 18, () -> {
                    varPage = (varPage + gpages - 1) % gpages;
                    pendingRebuild = true;
                });
                ghost(x0 + pw - 36, by, 30, 18, () -> {
                    varPage = (varPage + 1) % gpages;
                    pendingRebuild = true;
                });
            }
        }

        // botoes de baixo
        int bb = y0 + ph - 26;
        ghost(x0 + pw - 76, bb, 70, 20, this::onClose);
        ghost(x0 + pw - 76 - 4 - 96, bb, 96, 20, () -> {
            pend.clear();
        });
        ghost(x0 + pw - 76 - 4 - 96 - 4 - 80, bb, 80, 20, () -> {
            V.requestApply(pend);
        });
    }

    private void rfill(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        if (x2 - x < 4 || y2 - y < 4) {
            g.fill(x, y, x2, y2, c);
            return;
        }
        g.fill(x + 1, y, x2 - 1, y2, c);
        g.fill(x, y + 1, x2, y2 - 1, c);
    }

    private String fit(String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && font.width(t + "…") > maxW) t = t.substring(0, t.length() - 1);
        return t + "…";
    }

    private void centered(GuiGraphics g, String s, int cx, int y, int c) {
        g.drawString(font, s, cx - font.width(s) / 2, y, c);
    }

    private boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (pendingRebuild) {
            pendingRebuild = false;
            clearWidgets();
            init();
        }
        super.render(g, mx, my, delta); // os botoes ficam cobertos pelo que e desenhado abaixo

        // fundo e moldura
        g.fill(x0 - 2, y0 - 2, x0 + pw + 2, y0 + ph + 2, 0x66000000);
        g.fill(x0, y0, x0 + pw, y0 + ph, PANEL);
        g.fill(x0, y0, x0 + pw, y0 + 3, GREEN);
        g.fill(x0, y0 + 3, x0 + LIST_W, y0 + ph, SIDE);

        g.drawString(font, Component.literal("Mod Texturas").withStyle(ChatFormatting.BOLD), x0 + 10, y0 + 10, GREEN);
        String sub = "Escolha a textura de cada item e clique em Aplicar";
        g.drawString(font, fit(sub, pw - LIST_W - 20), x0 + LIST_W + 8, y0 + 10, DIM);

        if (V.items.isEmpty()) {
            centered(g, "Nenhuma textura dentro do mod ainda.", x0 + pw / 2, y0 + ph / 2 - 4, DIM);
        }

        // lista de itens
        int pages = Math.max(1, (V.items.size() + rowsList - 1) / rowsList);
        for (int r = 0; r < rowsList; r++) {
            int idx = itemPage * rowsList + r;
            if (idx >= V.items.size()) break;
            Variantes.Item it = V.items.get(idx);
            int ry = y0 + 34 + r * ROW_H;
            boolean sel = idx == selItem;
            boolean hov = in(mx, my, x0 + 4, ry, LIST_W - 8, ROW_H);
            if (sel) rfill(g, x0 + 4, ry, x0 + LIST_W - 4, ry + ROW_H - 2, 0xFF262626);
            else if (hov) rfill(g, x0 + 4, ry, x0 + LIST_W - 4, ry + ROW_H - 2, 0xFF181818);
            if (sel) g.fill(x0 + 4, ry + 2, x0 + 6, ry + ROW_H - 4, GREEN);
            boolean changed = !java.util.Objects.equals(V.choice.get(it.key()), pend.get(it.key()));
            boolean on = pend.get(it.key()) != null;
            String nm = fit(it.nome, LIST_W - 34);
            g.drawString(font, nm, x0 + 12, ry + 5, sel ? WHITE : GRAY);
            if (on) g.fill(x0 + LIST_W - 16, ry + 7, x0 + LIST_W - 10, ry + 13, changed ? 0xFFFFD34D : GREEN);
        }
        if (pages > 1) {
            int by = y0 + ph - 24;
            boolean h1 = in(mx, my, x0 + 4, by, 30, 18);
            boolean h2 = in(mx, my, x0 + LIST_W - 34, by, 30, 18);
            rfill(g, x0 + 4, by, x0 + 34, by + 18, h1 ? HOVER : TILE);
            rfill(g, x0 + LIST_W - 34, by, x0 + LIST_W - 4, by + 18, h2 ? HOVER : TILE);
            centered(g, "<", x0 + 19, by + 5, WHITE);
            centered(g, ">", x0 + LIST_W - 19, by + 5, WHITE);
            centered(g, (itemPage + 1) + "/" + pages, x0 + LIST_W / 2, by + 5, DIM);
        }

        // grade de variantes
        Variantes.Item it = cur();
        int gx = x0 + LIST_W + 8;
        int gy = y0 + 34 + 22;
        if (it != null) {
            g.drawString(font, Component.literal(it.nome).withStyle(ChatFormatting.BOLD), gx, y0 + 34 + 4, WHITE);
            String tp = it.tipo.equals("block") ? "bloco" : "item";
            String info = tp + " · " + it.vars.size() + (it.vars.size() == 1 ? " opção" : " opções");
            g.drawString(font, info, x0 + pw - 8 - font.width(info), y0 + 34 + 4, DIM);

            int total = it.vars.size() + 1;
            int per = perPageGrid();
            int gpages = Math.max(1, (total + per - 1) / per);
            String atual = V.choice.get(it.key());
            String escolhida = pend.get(it.key());
            for (int k = 0; k < per; k++) {
                int e = varPage * per + k;
                if (e >= total) break;
                int cx = gx + (k % cols) * (TILE_W + GAP);
                int cy = gy + (k / cols) * (TILE_H + GAP);
                String file = e == 0 ? null : it.vars.get(e - 1).file;
                boolean picked = java.util.Objects.equals(file, escolhida);
                boolean applied = java.util.Objects.equals(file, atual);
                boolean hov = in(mx, my, cx, cy, TILE_W, TILE_H);
                if (picked) rfill(g, cx - 1, cy - 1, cx + TILE_W + 1, cy + TILE_H + 1, GREEN);
                rfill(g, cx + (picked ? 1 : 0), cy + (picked ? 1 : 0),
                        cx + TILE_W - (picked ? 1 : 0), cy + TILE_H - (picked ? 1 : 0), hov ? HOVER : TILE);
                int ax = cx + (TILE_W - 56) / 2;
                int ay = cy + 6;
                g.fill(ax, ay, ax + 56, ay + 56, 0xFF0C0C0C);
                String name;
                if (e == 0) {
                    centered(g, "Original", cx + TILE_W / 2, ay + 24, DIM);
                    name = "Padrão";
                } else {
                    Variantes.Var v = it.vars.get(e - 1);
                    int s = Math.min(52 / Math.max(1, v.w), 52 / Math.max(1, v.h));
                    int dw, dh;
                    if (s >= 1) {
                        dw = v.w * s;
                        dh = v.h * s;
                    } else {
                        float f = Math.min(52f / v.w, 52f / v.h);
                        dw = Math.max(1, Math.round(v.w * f));
                        dh = Math.max(1, Math.round(v.h * f));
                    }
                    Compat.drawImage(g, v.texPath, ax + (56 - dw) / 2, ay + (56 - dh) / 2, dw, dh, v.w, v.h);
                    name = v.label;
                }
                centered(g, fit(name, TILE_W - 6), cx + TILE_W / 2, cy + 66, picked ? WHITE : GRAY);
                if (applied) centered(g, "em uso", cx + TILE_W / 2, cy + 76, GREEN);
                else if (picked) centered(g, "escolhida", cx + TILE_W / 2, cy + 76, 0xFFFFD34D);
            }
            if (gpages > 1) {
                int by = y0 + ph - 54;
                boolean h1 = in(mx, my, x0 + pw - 70, by, 30, 18);
                boolean h2 = in(mx, my, x0 + pw - 36, by, 30, 18);
                rfill(g, x0 + pw - 70, by, x0 + pw - 40, by + 18, h1 ? HOVER : TILE);
                rfill(g, x0 + pw - 36, by, x0 + pw - 6, by + 18, h2 ? HOVER : TILE);
                centered(g, "<", x0 + pw - 55, by + 5, WHITE);
                centered(g, ">", x0 + pw - 21, by + 5, WHITE);
                g.drawString(font, (varPage + 1) + "/" + gpages, x0 + pw - 76 - font.width((varPage + 1) + "/" + gpages), by + 5, DIM);
            }
        }

        // barra de baixo
        int bb = y0 + ph - 26;
        int n = pendingCount();
        int ax = x0 + pw - 76 - 4 - 96 - 4 - 80;
        String st = n == 0 ? "Nada pendente" : n + (n == 1 ? " pendente" : " pendentes");
        g.drawString(font, fit(st, ax - (x0 + LIST_W + 8) - 6), x0 + LIST_W + 8, bb + 6, n == 0 ? DIM : 0xFFFFD34D);

        boolean ha = in(mx, my, ax, bb, 80, 20);
        rfill(g, ax, bb, ax + 80, bb + 20, n == 0 ? 0xFF2A2A2A : (ha ? GREEN_HI : GREEN));
        centered(g, "Aplicar", ax + 40, bb + 6, n == 0 ? DIM : 0xFF000000);
        int rx = x0 + pw - 76 - 4 - 96;
        boolean hr = in(mx, my, rx, bb, 96, 20);
        rfill(g, rx, bb, rx + 96, bb + 20, hr ? 0xFF404040 : HOVER);
        centered(g, "Tudo original", rx + 48, bb + 6, WHITE);
        int fx = x0 + pw - 76;
        boolean hf = in(mx, my, fx, bb, 70, 20);
        rfill(g, fx, bb, fx + 70, bb + 20, hf ? 0xFF404040 : HOVER);
        centered(g, "Fechar", fx + 35, bb + 6, WHITE);
    }
}

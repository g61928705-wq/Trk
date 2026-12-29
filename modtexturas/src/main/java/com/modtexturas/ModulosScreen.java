package com.modtexturas;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Menu de modulos: cartoes com liga/desliga e engrenagem pra configurar tudo (tecla U). */
public class ModulosScreen extends Screen {
    private static final int WHITE = 0xFFFFFFFF, DIM = 0xFF9A9A9A, GRAY = 0xFFE2E2E2, YEL = 0xFFFFD34D;
    private static final int SIDE = 118, CARD_H = 44, GAP = 7;
    private static final String[] CATS = {"Todos os módulos", "HUD", "Visão", "Jogo", "Avisos", "Combate", "Cosméticos", "Extras"};
    private static final int[] BOX_CAT = {5, 5, 1, 2, 5, 2, 6, 6, 6, 7, 7, 1, 7, 5, 5};
    private static final String[] BOX_DESC = {
            "Nome, vida e armadura de quem você mira.", "Anel de partículas em volta do alvo.",
            "Mostra seu inventário na tela.", "Clima e hora só no seu jogo.", "Animação quando você abate alguém.",
            "Filtro de cor, vinheta e ambiente.", "Aura, coroa, asas e rastro (2D).", "Cosméticos 3D no corpo.",
            "Item 3D na sua mão.", "Grave a tela e salve o vídeo.", "Danças com música de fundo.",
            "Fundo, borda e cor de todos os itens do HUD de uma vez.", "Cor, fundo e animações deste menu.",
            "Mira nova: formato, tamanho, cor e contorno.", "Números de dano, armadura quebrando, vida baixa e brilho da hotbar."};

    private static final class Mod {
        String name, desc;
        int cat;
        Util.F feat;
        int box = -1;
    }

    private static final List<Mod> MODS = new ArrayList<>();

    private static void build() {
        if (!MODS.isEmpty()) return;
        for (Util.F f : Util.FEATS) {
            Mod m = new Mod();
            m.name = f.nome;
            m.desc = f.desc;
            m.cat = f.g + 1;
            m.feat = f;
            MODS.add(m);
        }
        for (int i = 0; i < Util.BOX.length; i++) {
            Mod m = new Mod();
            m.name = Util.BOX_TABS[i];
            m.desc = i < BOX_DESC.length ? BOX_DESC[i] : "";
            m.cat = i < BOX_CAT.length ? BOX_CAT[i] : 7;
            m.box = i;
            MODS.add(m);
        }
    }

    private static int cat = 0;
    private static boolean onlyOn = false;

    private final Util U = Util.I;
    private final Variantes V = Variantes.I;
    private int x0, y0, pw, ph, mainX, mainW, cols, rows, page;
    private EditBox search;
    private String q = "";
    private Mod open = null;
    private final float[] hov = new float[64];
    private final float[] sideHov = new float[16];
    private long lastFrame = System.currentTimeMillis();
    private float dt = 0.016f;
    private final long openAt = System.currentTimeMillis();

    public ModulosScreen() {
        super(Component.literal("Módulos"));
        build();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final int[] MENU_ACC = {0, 0xE0383E, 0x2CC8E6, 0x3DDC6B, 0x9B5CFF, 0xF2B632, 0xFF5FA8, 0x4A8CFF};
    private static final int[] MENU_BG = {0x0E0E10, 0x0A1022, 0x1C0A10, 0x0A1A10, 0x150A22, 0x1A1A1C};
    private static final int[] MENU_OP = {0x99, 0xBF, 0xE6, 0xFF};

    private int accent() {
        if (U.bo("menuRb")) return Util.rainbow() & 0xFFFFFF | 0xFF000000;
        int m = Math.min(U.b("menuAcc"), MENU_ACC.length - 1);
        if (m > 0) return 0xFF000000 | MENU_ACC[m];
        return Variantes.ACCENTS[Math.max(0, Math.min(V.accent, Variantes.ACCENTS.length - 1))];
    }

    private float animSpeed() {
        int a = U.b("menuAnim");
        return a == 0 ? 0f : a == 2 ? 2.2f : 1f;
    }

    private static int wa(int rgb, int a) {
        return ((Math.max(0, Math.min(255, a))) << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static void rfill(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        if (x2 - x < 3 || y2 - y < 3) {
            g.fill(x, y, x2, y2, c);
            return;
        }
        g.fill(x + 1, y, x2 - 1, y2, c);
        g.fill(x, y + 1, x2, y2 - 1, c);
    }

    private static void ring(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        g.fill(x + 1, y, x2 - 1, y + 1, c);
        g.fill(x + 1, y2 - 1, x2 - 1, y2, c);
        g.fill(x, y + 1, x + 1, y2 - 1, c);
        g.fill(x2 - 1, y + 1, x2, y2 - 1, c);
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String fit(String s, int w) {
        return font.plainSubstrByWidth(s, w);
    }

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    private void rebuild() {
        clearWidgets();
        init();
    }

    // ---------------------------------------------------------------- estado dos modulos

    private boolean hasToggle(Mod m) {
        if (m.feat != null) return true;
        Util.Opt[] o = Util.BOX[m.box];
        return o.length > 0 && o[0].ch == null;
    }

    private boolean isOn(Mod m) {
        if (m.feat != null) return U.is(m.feat.id);
        Util.Opt[] o = Util.BOX[m.box];
        return o.length > 0 && o[0].ch == null && U.bo(o[0].id);
    }

    private void flip(Mod m) {
        if (m.feat != null) U.toggle(m.feat.id);
        else if (hasToggle(m)) U.bstep(Util.BOX[m.box][0], 1);
        else open = m;
    }

    private boolean hasGear(Mod m) {
        if (m.box >= 0) return Util.BOX[m.box].length > 1 || !hasToggle(m);
        return U.value(m.feat.id) != null || m.feat.g == 0;
    }

    private List<Mod> shown() {
        List<Mod> out = new ArrayList<>();
        String s = q.toLowerCase();
        for (Mod m : MODS) {
            if (cat != 0 && m.cat != cat) continue;
            if (onlyOn && !isOn(m)) continue;
            if (!s.isEmpty() && !m.name.toLowerCase().contains(s) && !m.desc.toLowerCase().contains(s)) continue;
            out.add(m);
        }
        return out;
    }

    private int activeCount() {
        int n = 0;
        for (Mod m : MODS) if (hasToggle(m) && isOn(m)) n++;
        return n;
    }

    // ---------------------------------------------------------------- init

    @Override
    protected void init() {
        pw = Math.min(width - 12, 660);
        ph = Math.min(height - 10, 340);
        x0 = (width - pw) / 2;
        y0 = (height - ph) / 2;
        mainX = x0 + SIDE;
        mainW = pw - SIDE;
        cols = Math.max(1, (mainW - 20 + GAP) / (150 + GAP));
        rows = Math.max(1, (ph - 44 - 28) / (CARD_H + GAP));

        // lateral
        for (int i = 0; i < CATS.length; i++) {
            final int ci = i;
            ghost(x0 + 4, y0 + 40 + i * 19, SIDE - 8, 18, () -> {
                cat = ci;
                page = 0;
                open = null;
                rebuild();
            });
        }
        ghost(x0 + 4, y0 + ph - 46, SIDE - 8, 18, () -> Minecraft.getInstance().setScreen(new HudEditorScreen(this)));
        ghost(x0 + 4, y0 + ph - 26, SIDE - 8, 18, () -> Minecraft.getInstance().setScreen(new TexturasScreen()));

        if (open != null) {
            initOpen();
            return;
        }
        String old = search == null ? q : search.getValue();
        int sw = Math.min(170, mainW - 190);
        search = new EditBox(font, x0 + pw - 10 - 74 - sw - 6, y0 + 10, sw, 16, Component.literal("Buscar"));
        search.setMaxLength(24);
        search.setHint(Component.literal("Buscar módulo..."));
        search.setValue(old);
        search.setResponder(t -> {
            q = t;
            page = 0;
            clearListWidgets();
        });
        addWidget(search);
        ghost(x0 + pw - 10 - 74, y0 + 10, 74, 16, () -> {
            onlyOn = !onlyOn;
            page = 0;
            rebuild();
        });
        initCards();
    }

    private void clearListWidgets() {
        rebuild();
        if (search != null) setFocused(search);
    }

    private int cardW() {
        return (mainW - 20 - (cols - 1) * GAP) / cols;
    }

    private void initCards() {
        List<Mod> list = shown();
        int per = cols * rows;
        int pages = Math.max(1, (list.size() + per - 1) / per);
        if (page >= pages) page = pages - 1;
        int cw = cardW();
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= list.size()) break;
            final Mod m = list.get(idx);
            int cx = mainX + 10 + (i % cols) * (cw + GAP), cy = y0 + 36 + (i / cols) * (CARD_H + GAP);
            if (hasGear(m)) ghost(cx + cw - 22, cy + 4, 16, 14, () -> {
                open = m;
                rebuild();
            });
            ghost(cx, cy, cw, CARD_H, () -> {
                flip(m);
                if (!hasToggle(m)) rebuild();
            });
        }
        int by = y0 + ph - 24;
        ghost(mainX + mainW - 70, by, 28, 16, () -> {
            if (page > 0) {
                page--;
                rebuild();
            }
        });
        ghost(mainX + mainW - 38, by, 28, 16, () -> {
            if (page < pages - 1) {
                page++;
                rebuild();
            }
        });
    }

    private static final java.util.Set<String> NO_STYLE = java.util.Set.of("hitmarker", "grafico", "ilha", "servOcultar", "hitbox");

    private boolean styled(Mod m) {
        return m.feat != null && m.feat.g == 0 && !NO_STYLE.contains(m.feat.id);
    }

    private static int idxOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return 0;
    }

    private int sizeIdx(Util.Hel h) {
        int bi = 0;
        for (int i = 0; i < Util.SZ_V.length; i++) if (Math.abs(Util.SZ_V[i] - h.s) < Math.abs(Util.SZ_V[bi] - h.s)) bi = i;
        return bi;
    }

    private String[] styleLabels() {
        return new String[]{"Cor do texto", "Tamanho", "Cor do fundo", "Opacidade do fundo"};
    }

    private String styleVal(String id, int r) {
        Util.Hel h = U.helOf(id);
        return switch (r) {
            case 0 -> Util.HCOL_N[idxOf(Util.HCOL_V, h.col)];
            case 1 -> Util.SZ_N[sizeIdx(h)];
            case 2 -> Util.BG_N[Math.min(h.bgc, Util.BG_N.length - 1)];
            default -> Util.BGA_N[Math.min(h.bga, Util.BGA_N.length - 1)];
        };
    }

    private void styleStep(String id, int r, int d) {
        Util.Hel h = U.helOf(id);
        switch (r) {
            case 0 -> h.col = Util.HCOL_V[Math.floorMod(idxOf(Util.HCOL_V, h.col) + d, Util.HCOL_V.length)];
            case 1 -> h.s = Util.SZ_V[Math.max(0, Math.min(Util.SZ_V.length - 1, sizeIdx(h) + d))];
            case 2 -> h.bgc = Math.floorMod(h.bgc + d, Util.BG_N.length);
            default -> h.bga = Math.max(0, Math.min(Util.BGA_N.length - 1, h.bga + d));
        }
        U.save();
    }

    private int optY() {
        return y0 + 44;
    }

    private void initOpen() {
        ghost(mainX + 10, y0 + 8, 60, 18, () -> {
            open = null;
            rebuild();
        });
        int cw = mainW - 20;
        if (open.feat != null) {
            final String id = open.feat.id;
            ghost(mainX + 10, optY(), cw, 20, () -> U.toggle(id));
            int ry = optY() + 22;
            if (U.value(id) != null) {
                ghost(mainX + 10 + cw - 128, ry + 3, 14, 14, () -> U.step(id, -1));
                ghost(mainX + 10 + cw - 18, ry + 3, 14, 14, () -> U.step(id, 1));
                ry += 22;
            }
            if (styled(open)) {
                for (int r = 0; r < 4; r++) {
                    final int rr = r;
                    ghost(mainX + 10 + cw - 128, ry + 3, 14, 14, () -> styleStep(id, rr, -1));
                    ghost(mainX + 10 + cw - 18, ry + 3, 14, 14, () -> styleStep(id, rr, 1));
                    ry += 22;
                }
            }
            if (open.feat.g == 0) ghost(mainX + 10, ry, cw, 20, () -> Minecraft.getInstance().setScreen(new HudEditorScreen(this)));
            return;
        }
        Util.Opt[] opts = Util.BOX[open.box];
        for (int i = 0; i < opts.length; i++) {
            final Util.Opt o = opts[i];
            int cy = optY() + i * 22;
            if (o.ch != null) {
                ghost(mainX + 10 + cw - 128, cy + 3, 14, 14, () -> U.bstep(o, -1));
                ghost(mainX + 10 + cw - 18, cy + 3, 14, 14, () -> U.bstep(o, 1));
                if (o.ch.length > 12) ghost(mainX + 10 + cw - 110, cy + 3, 74, 14, () -> U.bstep(o, 5));
            }
            ghost(mainX + 10, cy, cw, 20, () -> U.bstep(o, 1));
        }
    }

    // ---------------------------------------------------------------- desenho

    private void toggle(GuiGraphics g, int x, int y, boolean on) {
        rfill(g, x, y, x + 24, y + 12, on ? accent() : 0xFF3A3A3A);
        int kx = on ? x + 13 : x + 2;
        rfill(g, kx, y + 2, kx + 9, y + 10, on ? 0xFFFFFFFF : 0xFFB0B0B0);
    }

    private void btn(GuiGraphics g, int x, int y, int w, int h, String s, boolean h2, boolean acc) {
        int base = acc ? accent() : 0xFF262626;
        rfill(g, x, y, x + w, y + h, mix(base, 0xFFFFFFFF, h2 ? 0.18f : 0f));
        ring(g, x, y, x + w, y + h, wa(0xFFFFFF, h2 ? 0x50 : 0x22));
        g.drawString(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2, WHITE);
    }

    private void gearIcon(GuiGraphics g, int x, int y, int c) {
        g.fill(x + 5, y, x + 8, y + 2, c);
        g.fill(x + 5, y + 11, x + 8, y + 13, c);
        g.fill(x, y + 5, x + 2, y + 8, c);
        g.fill(x + 11, y + 5, x + 13, y + 8, c);
        g.fill(x + 3, y + 3, x + 10, y + 10, c);
        g.fill(x + 5, y + 5, x + 8, y + 8, 0xFF141414);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float sp = animSpeed();
        float appear = sp == 0f ? 1f : Math.min(1f, (now - openAt) * sp / 180f);
        g.fill(0, 0, width, height, wa(0, (int) (0x90 * appear)));
        int ac = accent();
        // painel
        rfill(g, x0, y0, x0 + pw, y0 + ph, (MENU_OP[Math.min(U.b("menuOp"), 3)] << 24) | MENU_BG[Math.min(U.b("menuBgc"), MENU_BG.length - 1)]);
        ring(g, x0, y0, x0 + pw, y0 + ph, wa(ac, 0xB0));
        ring(g, x0 + 1, y0 + 1, x0 + pw - 1, y0 + ph - 1, wa(ac, 0x30));
        g.fill(x0 + SIDE, y0 + 6, x0 + SIDE + 1, y0 + ph - 6, 0x22FFFFFF);

        // lateral
        rfill(g, x0 + 8, y0 + 8, x0 + 30, y0 + 30, ac);
        g.drawString(font, "T", x0 + 17, y0 + 15, 0xFFFFFFFF);
        g.drawString(font, Component.literal("Trk Client").withStyle(ChatFormatting.BOLD), x0 + 36, y0 + 11, WHITE);
        g.drawString(font, "Mod Texturas", x0 + 36, y0 + 21, DIM);
        for (int i = 0; i < CATS.length; i++) {
            int ry = y0 + 40 + i * 19;
            boolean h = inside(mx, my, x0 + 4, ry, SIDE - 8, 18);
            sideHov[i] += ((h ? 1f : 0f) - sideHov[i]) * Math.min(1f, dt * 14f);
            boolean sel = cat == i;
            if (sel) {
                rfill(g, x0 + 4, ry, x0 + SIDE - 4, ry + 18, wa(ac, 0x30));
                ring(g, x0 + 4, ry, x0 + SIDE - 4, ry + 18, wa(ac, 0x90));
                g.fill(x0 + 5, ry + 3, x0 + 7, ry + 15, ac);
            } else if (sideHov[i] > 0.02f) {
                rfill(g, x0 + 4, ry, x0 + SIDE - 4, ry + 18, wa(0xFFFFFF, (int) (0x14 * sideHov[i])));
            }
            int n = 0;
            for (Mod m : MODS) if (i == 0 || m.cat == i) n++;
            String lb = fit(CATS[i], SIDE - 44);
            g.drawString(font, lb, x0 + 12, ry + 5, sel ? WHITE : GRAY);
            String ns = String.valueOf(n);
            g.drawString(font, ns, x0 + SIDE - 10 - font.width(ns), ry + 5, DIM);
        }
        g.fill(x0 + 10, y0 + ph - 52, x0 + SIDE - 10, y0 + ph - 51, 0x22FFFFFF);
        btn(g, x0 + 4, y0 + ph - 46, SIDE - 8, 18, "Editar HUD", inside(mx, my, x0 + 4, y0 + ph - 46, SIDE - 8, 18), false);
        btn(g, x0 + 4, y0 + ph - 26, SIDE - 8, 18, "Texturas", inside(mx, my, x0 + 4, y0 + ph - 26, SIDE - 8, 18), false);

        if (open != null) drawOpen(g, mx, my);
        else drawCards(g, mx, my, appear);
    }

    private void drawCards(GuiGraphics g, int mx, int my, float appear) {
        int ac = accent();
        g.drawString(font, Component.literal("Módulos").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 14, WHITE);
        if (search != null) search.render(g, mx, my, 0f);
        boolean ho = inside(mx, my, x0 + pw - 84, y0 + 10, 74, 16);
        btn(g, x0 + pw - 84, y0 + 10, 74, 16, onlyOn ? "Só ativos ✓" : "Só ativos", ho, onlyOn);
        List<Mod> list = shown();
        int per = cols * rows;
        int pages = Math.max(1, (list.size() + per - 1) / per);
        int cw = cardW();
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= list.size()) break;
            Mod m = list.get(idx);
            int cx = mainX + 10 + (i % cols) * (cw + GAP), cy = y0 + 36 + (i / cols) * (CARD_H + GAP);
            float sp = animSpeed();
            float prog = sp == 0f ? 1f : Math.max(0f, Math.min(1f, (System.currentTimeMillis() - openAt - i * 22L) * sp / 200f));
            float ease = prog * (2 - prog);
            cy += (int) ((1 - ease) * 10);
            boolean h = inside(mx, my, cx, cy, cw, CARD_H);
            hov[i] += ((h ? 1f : 0f) - hov[i]) * Math.min(1f, dt * 14f);
            boolean on = hasToggle(m) && isOn(m);
            int bg = mix(on ? 0xFF1B1416 : 0xFF161618, 0xFF2A2A2E, hov[i]);
            rfill(g, cx, cy, cx + cw, cy + CARD_H, wa(bg, (int) (0xF0 * ease)));
            ring(g, cx, cy, cx + cw, cy + CARD_H, on ? wa(ac, (int) (0xA0 * ease)) : wa(0xFFFFFF, (int) ((0x1C + 0x30 * hov[i]) * ease)));
            if (on) g.fillGradient(cx + 1, cy + 1, cx + cw - 1, cy + 14, wa(ac, (int) (0x22 * ease)), 0);
            // icone
            rfill(g, cx + 8, cy + 8, cx + 24, cy + 24, wa(on ? ac : 0x3A3A44, (int) (0xFF * ease)));
            String ini = m.name.isEmpty() ? "?" : m.name.substring(0, 1).toUpperCase();
            g.drawString(font, ini, cx + 16 - font.width(ini) / 2, cy + 12, wa(0xFFFFFF, (int) (255 * ease)));
            g.drawString(font, fit(m.name, cw - 74), cx + 30, cy + 8, wa(0xFFFFFF, (int) (255 * ease)));
            if (hasGear(m)) gearIcon(g, cx + cw - 21, cy + 5, inside(mx, my, cx + cw - 22, cy + 4, 16, 14) ? ac : 0xFF8A8A8A);
            if (hasToggle(m)) toggle(g, cx + cw - 32, cy + 28, on);
            else g.drawString(font, "Configurar", cx + cw - 8 - font.width("Configurar"), cy + 30, YEL);
            // descricao em 2 linhas
            String d1 = fit(m.desc, cw - 44);
            String d2 = m.desc.length() > d1.length() ? fit(m.desc.substring(d1.length()).trim(), cw - 44) : "";
            int dc = wa(0xA8A8A8, (int) (255 * ease));
            g.drawString(font, d1, cx + 8, cy + 27 - (d2.isEmpty() ? 0 : 4), dc);
            if (!d2.isEmpty()) g.drawString(font, d2, cx + 8, cy + 32, dc);
        }
        if (list.isEmpty()) g.drawString(font, "Nenhum módulo encontrado.", mainX + 12, y0 + 50, DIM);
        int by = y0 + ph - 22;
        g.drawString(font, activeCount() + " módulos ativos", mainX + 12, by + 4, DIM);
        String pg = (page + 1) + "/" + pages;
        g.drawString(font, pg, mainX + mainW - 76 - font.width(pg), by + 4, GRAY);
        btn(g, mainX + mainW - 70, by - 2, 28, 16, "<", inside(mx, my, mainX + mainW - 70, by - 2, 28, 16), false);
        btn(g, mainX + mainW - 38, by - 2, 28, 16, ">", inside(mx, my, mainX + mainW - 38, by - 2, 28, 16), false);
    }

    private void optRow(GuiGraphics g, int mx, int my, int cx, int cy, int cw, String label, boolean isToggle, boolean on, String val, int idx, boolean wide) {
        int ac = accent();
        boolean h = inside(mx, my, cx, cy, cw, 20);
        hov[idx] += ((h ? 1f : 0f) - hov[idx]) * Math.min(1f, dt * 14f);
        rfill(g, cx, cy, cx + cw, cy + 20, mix(on ? 0xFF1B1416 : 0xFF161618, 0xFF2A2A2E, hov[idx]));
        ring(g, cx, cy, cx + cw, cy + 20, on ? wa(ac, 0x80) : wa(0xFFFFFF, 0x1C));
        if (isToggle) {
            toggle(g, cx + 6, cy + 4, on);
            g.drawString(font, fit(label, cw - 44), cx + 36, cy + 6, WHITE);
        } else {
            g.drawString(font, fit(label, cw - 150), cx + 8, cy + 6, GRAY);
            btn(g, cx + cw - 128, cy + 3, 14, 14, "<", inside(mx, my, cx + cw - 128, cy + 3, 14, 14), false);
            btn(g, cx + cw - 18, cy + 3, 14, 14, ">", inside(mx, my, cx + cw - 18, cy + 3, 14, 14), false);
            String v = font.plainSubstrByWidth(val, 90);
            g.drawString(font, v, cx + cw - 73 - font.width(v) / 2, cy + 6, YEL);
        }
    }

    private void drawOpen(GuiGraphics g, int mx, int my) {
        btn(g, mainX + 10, y0 + 8, 60, 18, "< Voltar", inside(mx, my, mainX + 10, y0 + 8, 60, 18), false);
        g.drawString(font, Component.literal(open.name).withStyle(ChatFormatting.BOLD), mainX + 80, y0 + 12, WHITE);
        g.drawString(font, fit(open.desc, mainW - 100), mainX + 10, y0 + 30, DIM);
        int cw = mainW - 20, cx = mainX + 10;
        if (open.feat != null) {
            String id = open.feat.id;
            optRow(g, mx, my, cx, optY(), cw, "Ligado", true, U.is(id), null, 40, false);
            int ry = optY() + 22;
            if (U.value(id) != null) {
                optRow(g, mx, my, cx, ry, cw, "Valor", false, false, U.value(id), 41, false);
                ry += 22;
            }
            if (styled(open)) {
                String[] lb = styleLabels();
                for (int r = 0; r < 4; r++) {
                    optRow(g, mx, my, cx, ry, cw, lb[r], false, false, styleVal(id, r), 42 + r, false);
                    ry += 22;
                }
                int pv = U.helOf(id).col;
                g.drawString(font, "Prévia:", cx, ry + 6, DIM);
                int tc = pv == 1 || (pv == 0 && U.bo("hudRb")) ? Util.rainbow() : pv != 0 ? pv : 0xFFFFFFFF;
                g.fill(cx + 44, ry + 2, cx + 44 + font.width(open.name) + 8, ry + 16, 0x90000000);
                g.drawString(font, open.name, cx + 48, ry + 5, tc);
                ry += 22;
            }
            if (open.feat.g == 0) {
                boolean h = inside(mx, my, cx, ry, cw, 20);
                btn(g, cx, ry, cw, 20, "Mover, cor e tamanho no Editar HUD", h, false);
            }
            return;
        }
        Util.Opt[] opts = Util.BOX[open.box];
        for (int i = 0; i < opts.length; i++) {
            Util.Opt o = opts[i];
            int cy = optY() + i * 22;
            if (cy + 20 > y0 + ph - 8) break;
            if (o.ch == null) optRow(g, mx, my, cx, cy, cw, o.label, true, U.bo(o.id), null, i, false);
            else optRow(g, mx, my, cx, cy, cw, o.label, false, false, o.ch[Math.min(U.b(o.id), o.ch.length - 1)], i, o.ch.length > 12);
        }
    }
}

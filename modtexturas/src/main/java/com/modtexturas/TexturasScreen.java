package com.modtexturas;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Menu do Mod Texturas, no mesmo estilo do Mod Musica: barra lateral, fundo com imagem,
 * cores configuraveis, tres tamanhos e animacoes. Os botoes de verdade ficam invisiveis
 * (so pegam o clique) e todo o visual e desenhado por cima no render().
 */
public class TexturasScreen extends Screen {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFE2E2E2;
    private static final int DIM = 0xFFA8A8A8;
    private static final int HOVER = 0xFF2A2A2A;
    private static final int YEL = 0xFFFFD34D;
    private static final int RED = 0xFFFF5555;

    private static final int SIDE_W = 130;
    private static final int ROW_H = 26;
    private static final int BOT_H = 34;
    private static final int TILE_W = 70;
    private static final int TILE_H = 80;
    private static final int GAP = 6;
    private static final String[] SIZES = {"Pequeno", "Médio", "Grande"};
    private static final String[] TABS = {"Geral", "Visual"};
    private static final int SW = 14, SW_GAP = 5, BG_COLS = 10, BG_GAP = 4;

    private static int cat = 0;
    private static int listPage = 0;
    private static long listAt = 0;

    private final Variantes V = Variantes.I;
    private final Map<String, String> pend = new LinkedHashMap<>(V.choice);
    private final float[] rowHov = new float[64];
    private boolean pendingRebuild = false;
    private int view = 0; // 0 lista, 1 detalhe de um item, 2 configuracoes
    private String detailKey = null;
    private int varPage = 0;
    private int tab = 0;
    private long lastFrame = System.currentTimeMillis();
    private float frameDt = 0.016f;
    private final long openAt = System.currentTimeMillis();

    private int x0, y0, pw, ph, mainX, mainW, by, listTop, srow = 17;
    private int perPage, cols, rowsGrid;

    public TexturasScreen() {
        super(Component.literal("Mod Texturas"));
        V.localize();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- cores

    private int green() {
        return Variantes.ACCENTS[Math.max(0, Math.min(V.accent, Variantes.ACCENTS.length - 1))];
    }

    private int greenHi() {
        int c = green();
        int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
        r += (int) ((255 - r) * 0.18);
        gg += (int) ((255 - gg) * 0.18);
        b += (int) ((255 - b) * 0.18);
        return 0xFF000000 | (r << 16) | (gg << 8) | b;
    }

    private int onAccent() {
        int c = green();
        double lum = 0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255);
        return lum > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static int withAlpha(int rgb, int a) {
        return ((Math.max(0, Math.min(255, a))) << 24) | (rgb & 0x00FFFFFF);
    }

    private static int hsv(float h, float sat, float v) {
        float c = v * sat;
        float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
        float m = v - c;
        float r, gg, b;
        switch ((int) (h / 60f) % 6) {
            case 0: r = c; gg = x; b = 0; break;
            case 1: r = x; gg = c; b = 0; break;
            case 2: r = 0; gg = c; b = x; break;
            case 3: r = 0; gg = x; b = c; break;
            case 4: r = x; gg = 0; b = c; break;
            default: r = c; gg = 0; b = x; break;
        }
        return 0xFF000000 | ((int) ((r + m) * 255) << 16) | ((int) ((gg + m) * 255) << 8) | (int) ((b + m) * 255);
    }

    // ---------------------------------------------------------------- utilidades

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    private static void rfill(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        if (x2 - x < 3 || y2 - y < 3) {
            g.fill(x, y, x2, y2, c);
            return;
        }
        g.fill(x + 1, y, x2 - 1, y2, c);
        g.fill(x, y + 1, x2, y2 - 1, c);
    }

    private final float[] sideHov = new float[16];
    private float selY = -1, selV = 0;
    private boolean prevDown = false;
    private final List<long[]> ripples = new ArrayList<>();
    private final float[] tileHov = new float[64];

    private static void ring(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        g.fill(x, y, x2, y + 1, c);
        g.fill(x, y2 - 1, x2, y2, c);
        g.fill(x, y + 1, x + 1, y2 - 1, c);
        g.fill(x2 - 1, y + 1, x2, y2 - 1, c);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }

    /** Botao com degrade, relevo e brilho no topo. */
    private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean hov, boolean accent, boolean enabled, boolean glow) {
        int top, bot, tc;
        if (!enabled) {
            top = 0xFF2C2C2C;
            bot = 0xFF1F1F1F;
            tc = DIM;
        } else if (accent) {
            top = hov ? mix(greenHi(), 0xFFFFFFFF, 0.2f) : greenHi();
            bot = hov ? greenHi() : green();
            tc = onAccent();
        } else {
            top = hov ? 0xFF4A4A4A : 0xFF3A3A3A;
            bot = hov ? 0xFF343434 : 0xFF262626;
            tc = WHITE;
        }
        if (glow) {
            float p = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 320.0));
            for (int i = 1; i <= 3; i++) {
                ring(g, x - i, y - i, x + w + i, y + h + i, withAlpha(green(), (int) ((0x50 - i * 0x14) * (0.5 + 0.5 * p))));
            }
        }
        g.fill(x + 1, y + h, x + w - 1, y + h + 1, 0x66000000);
        g.fillGradient(x, y, x + w, y + h, top, bot);
        g.fill(x + 1, y, x + w - 1, y + 1, 0x38FFFFFF);
        if (hov && enabled) ring(g, x, y, x + w, y + h, 0x30FFFFFF);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + 1, tc);
    }

    private void checker(GuiGraphics g, int x, int y, int w, int h) {
        int s = 6;
        g.fill(x, y, x + w, y + h, 0xFF121212);
        for (int yy = 0; yy < h; yy += s) {
            for (int xx = 0; xx < w; xx += s) {
                if (((xx / s) + (yy / s)) % 2 == 0) {
                    g.fill(x + xx, y + yy, Math.min(x + w, x + xx + s), Math.min(y + h, y + yy + s), 0xFF1A1A1A);
                }
            }
        }
    }

    private void checkBadge(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 11, y + 12, green());
        g.fill(x, y + 1, x + 12, y + 11, green());
        int c = onAccent();
        g.fill(x + 2, y + 6, x + 4, y + 8, c);
        g.fill(x + 3, y + 7, x + 5, y + 9, c);
        g.fill(x + 4, y + 6, x + 6, y + 8, c);
        g.fill(x + 5, y + 5, x + 7, y + 7, c);
        g.fill(x + 6, y + 4, x + 8, y + 6, c);
        g.fill(x + 7, y + 3, x + 9, y + 5, c);
    }

    private int catCount(int c) {
        int n = 0;
        for (Variantes.Item it : V.items) if (c == 0 || it.cat == c) n++;
        return n;
    }

    private String fit(String s, int w) {
        return font.plainSubstrByWidth(s, w);
    }

    private void centered(GuiGraphics g, String s, int cx, int y, int c) {
        g.drawString(font, s, cx - font.width(s) / 2, y, c);
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Variantes.Item> shownCache;
    private int shownCat = -1, shownN = -1;
    private Object shownSrc;

    private List<Variantes.Item> shown() {
        if (shownCache != null && shownCat == cat && shownN == V.items.size() && shownSrc == V.items) return shownCache;
        List<Variantes.Item> out = new ArrayList<>();
        for (Variantes.Item it : V.items) if (cat == 0 || it.cat == cat) out.add(it);
        shownCache = out;
        shownCat = cat;
        shownN = V.items.size();
        shownSrc = V.items;
        return out;
    }

    private Variantes.Item byKey(String key) {
        for (Variantes.Item it : V.items) if (it.key().equals(key)) return it;
        return null;
    }

    private int pendingCount() {
        int n = 0;
        for (Variantes.Item it : V.items) {
            if (!Objects.equals(V.choice.get(it.key()), pend.get(it.key()))) n++;
        }
        return n;
    }

    private void rebuild() {
        pendingRebuild = true;
    }

    // ---------------------------------------------------------------- layout e cliques

    @Override
    protected void init() {
        int sz = V.size;
        double fwd = sz == 0 ? 0.58 : sz == 1 ? 0.78 : 0.94;
        double fht = sz == 0 ? 0.66 : sz == 1 ? 0.80 : 0.92;
        int capW = sz == 0 ? 440 : sz == 1 ? 580 : 820;
        int capH = sz == 0 ? 290 : sz == 1 ? 350 : 470;
        pw = Math.max(Math.min(width - 12, 330), Math.min((int) (width * fwd), capW));
        ph = Math.max(Math.min(height - 12, 220), Math.min((int) (height * fht), capH));
        x0 = (width - pw) / 2;
        y0 = (height - ph) / 2;
        mainX = x0 + SIDE_W;
        mainW = pw - SIDE_W;
        by = y0 + ph - BOT_H;
        listTop = y0 + 46;
        srow = Math.max(12, Math.min(17, (by - 28 - (y0 + 40)) / (Variantes.CATS.length + 3)));
        perPage = Math.max(1, (by - 22 - listTop) / ROW_H);
        cols = Math.max(1, (mainW - 20 + GAP) / (TILE_W + GAP));
        rowsGrid = Math.max(1, (by - 22 - listTop + GAP) / (TILE_H + GAP));

        // barra lateral
        for (int i = 0; i < Variantes.CATS.length; i++) {
            final int ci = i;
            ghost(x0 + 4, y0 + 40 + i * srow, SIDE_W - 8, srow, () -> {
                cat = ci;
                listPage = 0;
                view = 0;
                listAt = System.currentTimeMillis();
                rebuild();
            });
        }
        ghost(x0 + 4, y0 + 40 + Variantes.CATS.length * srow, SIDE_W - 8, srow, () -> {
            view = view == 3 ? 0 : 3;
            varPage = 0;
            listAt = System.currentTimeMillis();
            rebuild();
        });
        ghost(x0 + 4, y0 + 40 + (Variantes.CATS.length + 1) * srow, SIDE_W - 8, srow, () -> {
            view = view == 4 ? 0 : 4;
            utilPage = 0;
            listAt = System.currentTimeMillis();
            rebuild();
        });
        ghost(x0 + 4, y0 + 40 + (Variantes.CATS.length + 2) * srow, SIDE_W - 8, srow, () -> {
            view = view == 5 ? 0 : 5;
            listAt = System.currentTimeMillis();
            rebuild();
        });
        ghost(x0 + 4, by - 24, SIDE_W - 8, 20, () -> {
            view = view == 2 ? 0 : 2;
            listAt = System.currentTimeMillis();
            rebuild();
        });

        // barra de baixo
        int bb = by + 7;
        ghost(x0 + pw - 66, bb, 60, 20, this::onClose);
        ghost(x0 + pw - 66 - 4 - 92, bb, 92, 20, () -> pend.clear());
        ghost(x0 + pw - 66 - 4 - 92 - 4 - 70, bb, 70, 20, () -> V.requestApply(pend));

        if (view == 0) initList();
        else if (view == 1) initDetail();
        else if (view == 3) initHand();
        else if (view == 4) initUtil();
        else if (view == 5) initBox();
        else initSettings();
    }

    private void initPager(int pages, boolean list) {
        if (pages <= 1) return;
        int py = by - 18;
        ghost(x0 + pw - 62, py, 26, 14, () -> {
            if (list) listPage = (listPage + pages - 1) % pages;
            else varPage = (varPage + pages - 1) % pages;
            listAt = System.currentTimeMillis();
            rebuild();
        });
        ghost(x0 + pw - 32, py, 26, 14, () -> {
            if (list) listPage = (listPage + 1) % pages;
            else varPage = (varPage + 1) % pages;
            listAt = System.currentTimeMillis();
            rebuild();
        });
    }

    private void drawPager(GuiGraphics g, int mx, int my, int pages, int page) {
        if (pages <= 1) return;
        int py = by - 18;
        boolean h1 = inside(mx, my, x0 + pw - 62, py, 26, 14);
        boolean h2 = inside(mx, my, x0 + pw - 32, py, 26, 14);
        button(g, x0 + pw - 62, py, 26, 14, "<", h1, false, true, false);
        button(g, x0 + pw - 32, py, 26, 14, ">", h2, false, true, false);
        int shownDots = Math.min(pages, 12);
        int dx = x0 + pw - 70 - shownDots * 8;
        for (int i = 0; i < shownDots; i++) {
            boolean on = i == page || (pages > 12 && i == page * 12 / pages);
            g.fill(dx + i * 8, py + 5, dx + i * 8 + (on ? 6 : 4), py + 9, on ? green() : 0x55FFFFFF);
        }
    }

    private void initList() {
        List<Variantes.Item> list = shown();
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        if (listPage >= pages) listPage = pages - 1;
        for (int r = 0; r < perPage; r++) {
            int idx = listPage * perPage + r;
            if (idx >= list.size()) break;
            Variantes.Item it = list.get(idx);
            ghost(mainX + 6, listTop + r * ROW_H, mainW - 12, ROW_H - 2, () -> {
                view = 1;
                detailKey = it.key();
                varPage = 0;
                listAt = System.currentTimeMillis();
                rebuild();
            });
        }
        initPager(pages, true);
    }

    private int perPageGrid() {
        return Math.max(1, cols * rowsGrid);
    }

    private void initDetail() {
        Variantes.Item it = byKey(detailKey);
        ghost(mainX + 10, y0 + 8, 56, 14, () -> {
            view = 0;
            listAt = System.currentTimeMillis();
            rebuild();
        });
        if (it == null) return;
        if (it.tipo.equals("gui")) {
            ghost(x0 + pw - 104, y0 + 8, 94, 14, () -> {
                V.invLines = !V.invLines;
                V.save();
                V.requestApply(new LinkedHashMap<>(V.choice));
            });
        }
        int total = it.vars.size() + 1;
        int per = perPageGrid();
        int pages = Math.max(1, (total + per - 1) / per);
        if (varPage >= pages) varPage = pages - 1;
        int gx = mainX + 10;
        for (int k = 0; k < per; k++) {
            int e = varPage * per + k;
            if (e >= total) break;
            int cx = gx + (k % cols) * (TILE_W + GAP);
            int cy = listTop + (k / cols) * (TILE_H + GAP);
            ghost(cx, cy, TILE_W, TILE_H, () -> {
                if (e == 0) pend.remove(it.key());
                else pend.put(it.key(), it.vars.get(e - 1).file);
            });
        }
        initPager(pages, false);
    }

    // ---------------------------------------------------------------- mao (view model)

    private static final String[] HAND_STYLES = ViewModel.STYLES;
    private final int[] hsX = new int[5], hsW = new int[5];

    // ---------------------------------------------------------------- Box PvP
    private int boxTab = 0;

    private int boxTabRows() {
        return Util.BOX_TABS.length * 62 > mainW - 20 ? 2 : 1;
    }

    private int boxTabW() {
        int per = (Util.BOX_TABS.length + boxTabRows() - 1) / boxTabRows();
        return Math.min(78, (mainW - 20) / per);
    }

    private int boxTabX(int i) {
        int per = (Util.BOX_TABS.length + boxTabRows() - 1) / boxTabRows();
        return mainX + 10 + (i % per) * boxTabW();
    }

    private int boxTabY(int i) {
        int per = (Util.BOX_TABS.length + boxTabRows() - 1) / boxTabRows();
        return y0 + 28 + (i / per) * 16;
    }

    private int boxOptY() {
        return y0 + 50 + (boxTabRows() - 1) * 16;
    }

    private void initBox() {
        for (int i = 0; i < Util.BOX_TABS.length; i++) {
            final int ti = i;
            ghost(boxTabX(i), boxTabY(i), boxTabW() - 4, 14, () -> {
                boxTab = ti;
                listAt = System.currentTimeMillis();
                rebuild();
            });
        }
        Util.Opt[] opts = Util.BOX[boxTab];
        int cw = mainW - 20;
        for (int i = 0; i < opts.length; i++) {
            final Util.Opt o = opts[i];
            int cy = boxOptY() + i * 22;
            if (o.ch != null) {
                ghost(mainX + 10 + cw - 128, cy + 3, 14, 14, () -> U.bstep(o, -1));
                ghost(mainX + 10 + cw - 18, cy + 3, 14, 14, () -> U.bstep(o, 1));
                if (o.ch.length > 12) ghost(mainX + 10 + cw - 110, cy + 3, 74, 14, () -> U.bstep(o, 5));
            }
            ghost(mainX + 10, cy, cw, 20, () -> U.bstep(o, 1));
        }
    }

    private void drawBox(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.literal("Box PvP").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);
        String sub = "alvo, anel, inventário, clima e hora";
        if (font.width(sub) < mainW - 90) g.drawString(font, sub, x0 + pw - 10 - font.width(sub), y0 + 10, DIM);
        int tw = boxTabW();
        for (int i = 0; i < Util.BOX_TABS.length; i++) {
            boolean hv = inside(mx, my, boxTabX(i), boxTabY(i), tw - 4, 14);
            button(g, boxTabX(i), boxTabY(i), tw - 4, 14, fit(Util.BOX_TABS[i], tw - 10), hv, boxTab == i, true, false);
        }
        Util.Opt[] opts = Util.BOX[boxTab];
        int cw = mainW - 20;
        for (int i = 0; i < opts.length; i++) {
            Util.Opt o = opts[i];
            int cx = mainX + 10, cy = boxOptY() + i * 22;
            float prog = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - listAt - i * 30L) / 220f));
            float ease = prog * (2 - prog);
            if (ease < 0.02f) continue;
            cx += (int) ((1 - ease) * 16);
            boolean hov = inside(mx, my, cx, cy, cw, 20);
            tileHov[i] += ((hov ? 1f : 0f) - tileHov[i]) * Math.min(1f, frameDt * 14f);
            float hv = tileHov[i];
            boolean isOn = o.ch == null && U.bo(o.id);
            g.fillGradient(cx, cy, cx + cw, cy + 20, withAlpha(mix(isOn ? 0x1F3A2A : 0x1E1E1E, 0x3A3A3A, hv) & 0xFFFFFF, (int) (0xCC * ease)),
                    withAlpha(mix(isOn ? 0x14261C : 0x151515, 0x2A2A2A, hv) & 0xFFFFFF, (int) (0xCC * ease)));
            g.fill(cx, cy, cx + cw, cy + 1, withAlpha(0xFFFFFF, (int) ((0x14 + 0x14 * hv) * ease)));
            if (isOn) ring(g, cx, cy, cx + cw, cy + 20, withAlpha(green(), (int) (0x70 * ease)));
            else if (hv > 0.05f) ring(g, cx, cy, cx + cw, cy + 20, withAlpha(0xFFFFFF, (int) (hv * 0x40 * ease)));
            if (o.ch == null) {
                rfill(g, cx + 6, cy + 6, cx + 26, cy + 14, isOn ? green() : 0xFF3A3A3A);
                int kx = isOn ? cx + 18 : cx + 8;
                rfill(g, kx, cy + 7, kx + 6, cy + 13, isOn ? onAccent() : 0xFFB0B0B0);
                g.drawString(font, fit(o.label, cw - 40), cx + 32, cy + 6, withAlpha(isOn ? 0xFFFFFF : 0xE2E2E2, (int) (255 * ease)));
            } else {
                g.drawString(font, fit(o.label, cw - 150), cx + 8, cy + 6, withAlpha(0xE2E2E2, (int) (255 * ease)));
                boolean hm = inside(mx, my, mainX + 10 + cw - 128, cy + 3, 14, 14);
                boolean hp = inside(mx, my, mainX + 10 + cw - 18, cy + 3, 14, 14);
                button(g, mainX + 10 + cw - 128, cy + 3, 14, 14, "<", hm, false, true, false);
                button(g, mainX + 10 + cw - 18, cy + 3, 14, 14, ">", hp, false, true, false);
                centered(g, o.ch.length > 12 ? fit(o.ch[U.b(o.id)], 70) : o.ch[U.b(o.id)], mainX + 10 + cw - 73, cy + 6, YEL);
            }
        }
        net.minecraft.client.Minecraft mcl = net.minecraft.client.Minecraft.getInstance();
        if (boxTab == 0 && mcl.player != null) {
            int py = boxOptY() + opts.length * 22 + 6;
            if (py + 42 < by - 4) {
                g.drawString(font, "Prévia:", mainX + 10, py + 14, DIM);
                U.drawTarget(g, mcl, mcl.player, mainX + 56, py);
            }
        } else if (boxTab == 1) {
            String n = "O anel aparece em volta de quem você mira. São partículas, só você vê.";
            g.drawString(font, fit(n, mainW - 20), mainX + 10, by - 14, DIM);
        } else if (boxTab == 3) {
            String n = "Só muda o seu jogo. Em alguns servidores o clima e a hora podem voltar sozinhos.";
            g.drawString(font, fit(n, mainW - 20), mainX + 10, by - 14, DIM);
        }
    }

    // ---------------------------------------------------------------- utilidades (50 funcoes)
    private int utilTab = 0, utilPage = 0;
    private Util.F utilSel = null;
    private final Util U = Util.I;

    private List<Util.F> utilList() {
        List<Util.F> out = new ArrayList<>();
        for (Util.F f : Util.FEATS) if (f.g == utilTab) out.add(f);
        return out;
    }

    private int utilCols() {
        return mainW >= 300 ? 2 : 1;
    }

    private int utilRows() {
        return Math.max(1, (by - 22 - (y0 + 50)) / 20);
    }

    private int utilCardW() {
        int c = utilCols();
        return (mainW - 20 - (c - 1) * 6) / c;
    }

    private int utilTabW() {
        return Math.min(60, (mainW - 20) / 4);
    }

    private void initUtil() {
        for (int i = 0; i < Util.GRUPOS.length; i++) {
            final int ti = i;
            ghost(mainX + 10 + i * utilTabW(), y0 + 28, utilTabW() - 4, 14, () -> {
                utilTab = ti;
                utilPage = 0;
                listAt = System.currentTimeMillis();
                rebuild();
            });
        }
        ghost(mainX + 76, y0 + 8, 92, 14, () -> net.minecraft.client.Minecraft.getInstance().setScreen(new HudEditorScreen(this)));
        ghost(x0 + pw - 94, y0 + 8, 84, 14, () -> {
            U.allOff();
            rebuild();
        });
        if (mainW >= 280) {
            ghost(x0 + pw - 94 - 4 - 94, y0 + 8, 94, 14, () -> U.clearMarks());
        }
        List<Util.F> list = utilList();
        int per = utilCols() * utilRows();
        int pages = Math.max(1, (list.size() + per - 1) / per);
        if (utilPage >= pages) utilPage = pages - 1;
        int cw = utilCardW();
        for (int i = 0; i < per; i++) {
            int idx = utilPage * per + i;
            if (idx >= list.size()) break;
            Util.F f = list.get(idx);
            int cx = mainX + 10 + (i % utilCols()) * (cw + 6);
            int cy = y0 + 50 + (i / utilCols()) * 20;
            if (U.value(f.id) != null) {
                ghost(cx + cw - 54, cy + 3, 12, 12, () -> U.step(f.id, -1));
                ghost(cx + cw - 14, cy + 3, 12, 12, () -> U.step(f.id, 1));
            }
            ghost(cx, cy, cw, 18, () -> {
                U.toggle(f.id);
                utilSel = f;
            });
        }
        if (pages > 1) {
            int py = by - 18;
            ghost(x0 + pw - 62, py, 26, 14, () -> {
                utilPage = (utilPage + pages - 1) % pages;
                listAt = System.currentTimeMillis();
                rebuild();
            });
            ghost(x0 + pw - 32, py, 26, 14, () -> {
                utilPage = (utilPage + 1) % pages;
                listAt = System.currentTimeMillis();
                rebuild();
            });
        }
    }

    private void drawUtil(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.literal("Utilidades").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);
        button(g, mainX + 76, y0 + 8, 92, 14, "Editor de HUD", inside(mx, my, mainX + 76, y0 + 8, 92, 14), true, true, true);
        boolean ho = inside(mx, my, x0 + pw - 94, y0 + 8, 84, 14);
        button(g, x0 + pw - 94, y0 + 8, 84, 14, "Desligar tudo", ho, false, U.count() > 0, false);
        if (mainW >= 280) {
            boolean hm = inside(mx, my, x0 + pw - 94 - 4 - 94, y0 + 8, 94, 14);
            button(g, x0 + pw - 94 - 4 - 94, y0 + 8, 94, 14, "Apagar locais (" + U.marks.size() + ")", hm, false, !U.marks.isEmpty(), false);
        }
        int tw = utilTabW();
        for (int i = 0; i < Util.GRUPOS.length; i++) {
            int n = 0, total = 0;
            for (Util.F f : Util.FEATS) {
                if (f.g == i) {
                    total++;
                    if (U.is(f.id)) n++;
                }
            }
            boolean hv = inside(mx, my, mainX + 10 + i * tw, y0 + 28, tw - 4, 14);
            button(g, mainX + 10 + i * tw, y0 + 28, tw - 4, 14, Util.GRUPOS[i], hv, utilTab == i, true, false);
            if (n > 0) {
                String nb = String.valueOf(n);
                int bw = font.width(nb) + 6;
                int bx = mainX + 10 + i * tw + tw - 4 - bw + 2;
                rfill(g, bx, y0 + 24, bx + bw, y0 + 34, 0xFFFFD34D);
                g.drawString(font, nb, bx + 3, y0 + 25, 0xFF000000);
            }
        }
        String lig = U.count() + " de " + Util.FEATS.length + " ligadas";
        int lx = mainX + 10 + 4 * tw + 2;
        if (lx + font.width(lig) < x0 + pw - 6) g.drawString(font, lig, lx, y0 + 31, DIM);

        List<Util.F> list = utilList();
        int per = utilCols() * utilRows();
        int pages = Math.max(1, (list.size() + per - 1) / per);
        int cw = utilCardW();
        Util.F hovF = null;
        for (int i = 0; i < per; i++) {
            int idx = utilPage * per + i;
            if (idx >= list.size()) break;
            Util.F f = list.get(idx);
            int cx = mainX + 10 + (i % utilCols()) * (cw + 6);
            int cy = y0 + 50 + (i / utilCols()) * 20;
            float prog = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - listAt - i * 18L) / 200f));
            float ease = prog * (2 - prog);
            if (ease < 0.02f) continue;
            cx += (int) ((1 - ease) * 14);
            boolean hov = inside(mx, my, cx, cy, cw, 18);
            if (hov) hovF = f;
            tileHov[i] += ((hov ? 1f : 0f) - tileHov[i]) * Math.min(1f, frameDt * 14f);
            float hv = tileHov[i];
            boolean on = U.is(f.id);
            g.fillGradient(cx, cy, cx + cw, cy + 18, withAlpha(mix(on ? 0x1F3A2A : 0x1E1E1E, 0x3A3A3A, hv) & 0xFFFFFF, (int) (0xCC * ease)),
                    withAlpha(mix(on ? 0x14261C : 0x151515, 0x2A2A2A, hv) & 0xFFFFFF, (int) (0xCC * ease)));
            g.fill(cx, cy, cx + cw, cy + 1, withAlpha(0xFFFFFF, (int) ((0x14 + 0x14 * hv) * ease)));
            if (on) ring(g, cx, cy, cx + cw, cy + 18, withAlpha(green(), (int) (0x70 * ease)));
            else if (hv > 0.05f) ring(g, cx, cy, cx + cw, cy + 18, withAlpha(0xFFFFFF, (int) (hv * 0x40 * ease)));
            // interruptor
            rfill(g, cx + 5, cy + 5, cx + 25, cy + 13, on ? green() : 0xFF3A3A3A);
            int kx = on ? cx + 17 : cx + 7;
            rfill(g, kx, cy + 6, kx + 6, cy + 12, on ? onAccent() : 0xFFB0B0B0);
            String val = U.value(f.id);
            int right = val != null ? 58 : 4;
            g.drawString(font, fit(f.nome, cw - 30 - right), cx + 30, cy + 5, withAlpha(on ? 0xFFFFFF : 0xE2E2E2, (int) (255 * ease)));
            if (val != null) {
                boolean hm = inside(mx, my, cx + cw - 54, cy + 3, 12, 12);
                boolean hp = inside(mx, my, cx + cw - 14, cy + 3, 12, 12);
                button(g, cx + cw - 54, cy + 3, 12, 12, "-", hm, false, true, false);
                button(g, cx + cw - 14, cy + 3, 12, 12, "+", hp, false, true, false);
                centered(g, val, cx + cw - 34, cy + 5, YEL);
            }
        }
        Util.F show = hovF != null ? hovF : utilSel;
        if (show != null) {
            String d = show.nome + ": " + show.desc;
            g.drawString(font, fit(d, mainW - 100), mainX + 10, by - 14, GRAY);
        } else {
            g.drawString(font, "Toque numa função para ligar ou desligar.", mainX + 10, by - 14, DIM);
        }
        drawPager(g, mx, my, pages, utilPage);
    }

    // ---- Mao (view model): lista de opcoes com caixas de digitar e botao "Repor"

    private static final int HROW = 18;
    private String handSearch = "";
    private net.minecraft.client.gui.components.EditBox searchBox;
    private boolean searchFocus = false;
    private final List<net.minecraft.client.gui.components.EditBox> handBoxes = new ArrayList<>();

    /** Uma linha da lista: tipo 0 = titulo de secao, 1 = estilo, 2 = valor numerico. */
    private static final class HRow {
        final int type, idx;
        final String label;

        HRow(int type, int idx, String label) {
            this.type = type;
            this.idx = idx;
            this.label = label;
        }
    }

    private List<HRow> handRows() {
        if (handCache != null && handSearch.equals(handCacheQ)) return handCache;
        handCacheQ = handSearch;
        handCache = handRows0();
        return handCache;
    }

    private List<HRow> handRows0() {
        List<HRow> all = new ArrayList<>();
        all.add(new HRow(0, -1, "Configuração básica"));
        all.add(new HRow(1, -1, "Estilo do golpe"));
        all.add(new HRow(2, 12, "Velocidade do golpe (%)"));
        String[] sec = {"Posição", "Tamanho", "Rotação", "Giro do golpe"};
        for (int s = 0; s < 4; s++) {
            all.add(new HRow(0, -1, sec[s]));
            for (int k = 0; k < 3; k++) all.add(new HRow(2, s * 3 + k, ViewModel.LABELS[s * 3 + k]));
        }
        String q = handSearch.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty()) return all;
        List<HRow> out = new ArrayList<>();
        for (HRow r : all) if (r.type != 0 && r.label.toLowerCase(java.util.Locale.ROOT).contains(q)) out.add(r);
        return out;
    }

    private int handRowsVisible() {
        return Math.max(1, (by - 22 - handTop()) / HROW);
    }

    private int handBoxW() {
        return Math.min(78, Math.max(48, mainW / 4));
    }

    private int handReporW() {
        return 44;
    }

    private int handBoxX() {
        return x0 + pw - 10 - handReporW() - 4 - 14 - 2 - handBoxW();
    }

    private int handMinusX() {
        return handBoxX() - 2 - 14;
    }

    private int handPlusX() {
        return handBoxX() + handBoxW() + 2;
    }

    private int handReporX() {
        return x0 + pw - 10 - handReporW();
    }

    private int handTop() {
        return y0 + 66;
    }

    private List<HRow> handCache;
    private String handCacheQ;

    private void initHand() {
        ViewModel vm = ViewModel.I;
        handBoxes.clear();
        ghost(mainX + 10, y0 + 26, 70, 14, () -> {
            vm.on = !vm.on;
            vm.save();
        });
        // busca
        String old = searchBox == null ? handSearch : searchBox.getValue();
        int sx = mainX + 86, sw = x0 + pw - 10 - sx;
        searchBox = new net.minecraft.client.gui.components.EditBox(font, sx, y0 + 26, sw, 14, Component.literal("Buscar"));
        searchBox.setMaxLength(24);
        searchBox.setHint(Component.literal("Buscar..."));
        searchBox.setValue(old);
        searchBox.setResponder(t -> {
            if (!t.equals(handSearch)) {
                handSearch = t;
                varPage = 0;
                searchFocus = true;
                rebuild();
            }
        });
        addWidget(searchBox);
        if (searchFocus) {
            searchBox.setFocused(true);
            setFocused(searchBox);
        }
        searchFocus = false;
        List<HRow> rows = handRows();
        int vis = handRowsVisible();
        int pages = Math.max(1, (rows.size() + vis - 1) / vis);
        if (varPage >= pages) varPage = pages - 1;
        for (int r = 0; r < vis; r++) {
            int ri = varPage * vis + r;
            if (ri >= rows.size()) break;
            HRow row = rows.get(ri);
            int ry = handTop() + r * HROW;
            if (row.type == 1) {
                ghost(handMinusX(), ry, x0 + pw - 10 - handMinusX(), 16, () -> {
                    vm.style = (vm.style + 1) % 5;
                    vm.save();
                });
            } else if (row.type == 2) {
                final int idx = row.idx;
                var eb = new net.minecraft.client.gui.components.EditBox(font, handBoxX(), ry, handBoxW(), 16, Component.literal(row.label));
                eb.setMaxLength(8);
                eb.setValue(vm.edit(idx));
                eb.setResponder(t -> {
                    try {
                        String c = t.trim().replace(',', '.');
                        if (c.isEmpty() || c.equals("-") || c.equals(".")) return;
                        if (vm.style != 4) {
                            vm.style = 4;
                            vm.save();
                        }
                        vm.set(idx, Float.parseFloat(c));
                    } catch (NumberFormatException ignored) {
                    }
                });
                addWidget(eb);
                handBoxes.add(eb);
                ghost(handMinusX(), ry, 14, 16, () -> {
                    if (vm.style != 4) vm.style = 4;
                    vm.step(idx, -1);
                    eb.setValue(vm.edit(idx));
                });
                ghost(handPlusX(), ry, 14, 16, () -> {
                    if (vm.style != 4) vm.style = 4;
                    vm.step(idx, 1);
                    eb.setValue(vm.edit(idx));
                });
                ghost(handReporX(), ry, handReporW(), 16, () -> {
                    vm.resetOne(idx);
                    eb.setValue(vm.edit(idx));
                });
            }
        }
        ghost(x0 + pw - 10 - 70, y0 + 8, 70, 14, () -> {
            vm.reset();
            rebuild();
        });
        int pw2 = (x0 + pw - 10 - (mainX + 10) - (ViewModel.PRESET_NAMES.length - 1) * 3) / ViewModel.PRESET_NAMES.length;
        for (int i = 0; i < ViewModel.PRESET_NAMES.length; i++) {
            final int pi = i;
            ghost(mainX + 10 + i * (pw2 + 3), y0 + 44, pw2, 14, () -> {
                vm.preset(pi);
                rebuild();
            });
        }
        initPager(pages, false);
    }

    private void drawHand(GuiGraphics g, int mx, int my) {
        ViewModel vm = ViewModel.I;
        g.drawString(font, Component.literal("Mão (view model)").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);
        boolean hr = inside(mx, my, x0 + pw - 80, y0 + 8, 70, 14);
        button(g, x0 + pw - 80, y0 + 8, 70, 14, "Restaurar", hr, false, true, false);
        boolean ht = inside(mx, my, mainX + 10, y0 + 26, 70, 14);
        button(g, mainX + 10, y0 + 26, 70, 14, vm.on ? "Ligado" : "Desligado", ht, vm.on, true, false);
        if (searchBox != null) searchBox.render(g, mx, my, 0f);
        int pw2 = (x0 + pw - 10 - (mainX + 10) - (ViewModel.PRESET_NAMES.length - 1) * 3) / ViewModel.PRESET_NAMES.length;
        for (int i = 0; i < ViewModel.PRESET_NAMES.length; i++) {
            int px = mainX + 10 + i * (pw2 + 3);
            button(g, px, y0 + 44, pw2, 14, fit(ViewModel.PRESET_NAMES[i], pw2 - 6), inside(mx, my, px, y0 + 44, pw2, 14), vm.isPreset(i), true, false);
        }
        List<HRow> rows = handRows();
        int vis = handRowsVisible();
        int pages = Math.max(1, (rows.size() + vis - 1) / vis);
        int accent = Variantes.ACCENTS[V.accent] | 0xFF000000;
        int bi = 0;
        for (int r = 0; r < vis; r++) {
            int ri = varPage * vis + r;
            if (ri >= rows.size()) break;
            HRow row = rows.get(ri);
            int ry = handTop() + r * HROW;
            if (row.type == 0) {
                g.drawString(font, row.label, mainX + 10, ry + 5, accent);
                g.fill(mainX + 10, ry + 15, x0 + pw - 10, ry + 16, 0x30FFFFFF);
                continue;
            }
            boolean rowHv = inside(mx, my, mainX + 10, ry, x0 + pw - 10 - (mainX + 10), 16);
            if (rowHv) g.fill(mainX + 10, ry, x0 + pw - 10, ry + 16, 0x18FFFFFF);
            else if ((r & 1) == 1) g.fill(mainX + 10, ry, x0 + pw - 10, ry + 16, 0x0AFFFFFF);
            boolean live = vm.style == 4 || row.idx == 12;
            int tc = live ? (rowHv ? WHITE : GRAY) : 0xFF909090;
            int labW = handMinusX() - (mainX + 10) - 6;
            g.drawString(font, fit(row.label, labW), mainX + 10 + 6, ry + 4, tc);
            if (row.type == 1) {
                int w = x0 + pw - 10 - handMinusX();
                boolean hv = inside(mx, my, handMinusX(), ry, w, 16);
                button(g, handMinusX(), ry, w, 16, fit(ViewModel.STYLES[vm.style] + "  (toque pra trocar)", w - 8), hv, false, true, false);
            } else {
                var eb = handBoxes.get(bi++);
                eb.render(g, mx, my, 0f);
                boolean def = vm.isDef(row.idx);
                int rx = handReporX();
                button(g, handMinusX(), ry, 14, 16, "-", inside(mx, my, handMinusX(), ry, 14, 16), false, true, false);
                button(g, handPlusX(), ry, 14, 16, "+", inside(mx, my, handPlusX(), ry, 14, 16), false, true, false);
                boolean hv = inside(mx, my, rx, ry, handReporW(), 16);
                button(g, rx, ry, handReporW(), 16, "Repor", hv, false, !def, false);
            }
        }
        if (vm.style != 4) {
            String note = "Mexeu num valor? O estilo vira Livre sozinho.";
            if (font.width(note) < mainW - 140) g.drawString(font, note, mainX + 10, by - 14, DIM);
        }
        drawPager(g, mx, my, pages, varPage);
    }

    // posicoes das configuracoes
    private int tabX(int i) {
        return mainX + 10 + i * 64;
    }

    private int bgTileW() {
        return (mainW - 20 - (BG_COLS - 1) * BG_GAP) / BG_COLS;
    }

    private int bgTileH() {
        return bgTileW() * 5 / 8;
    }

    private int accY() {
        return y0 + 62;
    }

    private int bgTop() {
        return accY() + 2 * (SW + SW_GAP) + 16;
    }

    private void initSettings() {
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            ghost(tabX(i), y0 + 28, 58, 14, () -> {
                tab = ti;
                rebuild();
            });
        }
        if (tab == 0) {
            for (int i = 0; i < 3; i++) {
                final int si = i;
                ghost(mainX + 10 + i * 76, y0 + 62, 70, 20, () -> {
                    V.size = si;
                    V.save();
                    rebuild();
                });
            }
        } else {
            for (int i = 0; i < Variantes.ACCENTS.length; i++) {
                final int ai = i;
                int sx = mainX + 10 + (i % 10) * (SW + SW_GAP);
                int sy = accY() + (i / 10) * (SW + SW_GAP);
                ghost(sx, sy, SW, SW, () -> {
                    V.accent = ai;
                    V.save();
                });
            }
            int tw = bgTileW(), th = bgTileH();
            for (int i = -1; i < Variantes.BG_COUNT; i++) {
                final int bi = i;
                int k = i + 1;
                int bx = mainX + 10 + (k % BG_COLS) * (tw + BG_GAP);
                int byy = bgTop() + (k / BG_COLS) * (th + BG_GAP);
                ghost(bx, byy, tw, th, () -> {
                    V.bg = bi;
                    V.save();
                });
            }
        }
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (pendingRebuild) {
            pendingRebuild = false;
            clearWidgets();
            init();
        }
        g.fill(0, 0, width, height, 0x70000000); // fundo simples (sem o desfoque caro do jogo)
        long nowMs = System.currentTimeMillis();
        frameDt = Math.min(0.1f, (nowMs - lastFrame) / 1000f);
        lastFrame = nowMs;

        float pulse = (float) (0.5 + 0.5 * Math.sin(nowMs / 900.0));
        float age = (nowMs - openAt) / 1000f;
        boolean springing = age < 0.8f;
        if (springing) {
            float sp = 1f - (float) (Math.exp(-7.0 * age) * Math.cos(15.0 * age));
            Compat.pushAbout(g, x0 + pw / 2f, y0 + ph / 2f, 0.86f + 0.14f * sp);
        }
        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !prevDown && inside(mx, my, x0, y0, pw, ph)) {
            ripples.add(new long[]{mx, my, nowMs});
            if (ripples.size() > 6) ripples.remove(0);
        }
        prevDown = down;
        g.fill(x0 - 6, y0 - 6, x0 + pw + 6, y0 + ph + 6, 0x20000000);
        g.fill(x0 - 4, y0 - 4, x0 + pw + 4, y0 + ph + 4, 0x30000000);
        for (int i = 1; i <= 5; i++) {
            ring(g, x0 - i, y0 - i, x0 + pw + i, y0 + ph + i, withAlpha(green(), (int) ((0x46 - i * 0x0C) * (0.55 + 0.45 * pulse))));
        }
        // fundo
        g.fill(x0, y0, x0 + pw, y0 + ph, 0xFF0A0A0A);
        if (V.bg >= 0) {
            double tz = nowMs / 7000.0;
            float zoom = 1.06f + 0.07f * (float) (0.5 + 0.5 * Math.sin(tz));
            int bw = (int) (pw * zoom), bh = (int) (ph * zoom);
            int bxo = x0 - (int) ((bw - pw) * (0.5 + 0.5 * Math.sin(tz * 0.7))) + (int) ((x0 + pw / 2 - mx) * 0.03);
            int byo = y0 - (int) ((bh - ph) * (0.5 + 0.5 * Math.cos(tz * 0.6))) + (int) ((y0 + ph / 2 - my) * 0.03);
            g.enableScissor(x0, y0, x0 + pw, y0 + ph);
            Compat.drawBg(g, V.bg, bxo, byo, bw, bh);
            g.disableScissor();
        }
        g.fill(mainX, y0, x0 + pw, by, V.bg >= 0 ? 0xB8000000 : 0x66000000);
        g.fill(x0, y0, x0 + SIDE_W, by, V.bg >= 0 ? 0xD0000000 : 0xA6000000);
        g.fillGradient(mainX, y0 + 3, x0 + pw, by, 0x00000000, 0x55000000);
        g.fillGradient(x0, y0 + 3, x0 + SIDE_W, by, (green() & 0x00FFFFFF) | 0x18000000, 0x00000000);
        g.fill(x0 + SIDE_W - 1, y0 + 3, x0 + SIDE_W, by, withAlpha(green(), 0x40));
        g.fill(x0, y0, x0 + pw, y0 + 3, green());
        g.fillGradient(x0, y0 + 3, x0 + pw, y0 + 48, (green() & 0x00FFFFFF) | 0x58000000, green() & 0x00FFFFFF);
        int shx = x0 + (int) ((nowMs / 14) % (pw + 120)) - 60;
        for (int k = 0; k < 3; k++) {
            int a = Math.max(x0, shx - 20 + k * 14), b = Math.min(x0 + pw, shx + 20 - k * 14);
            if (a < b) g.fill(a, y0, b, y0 + 3, (0x30 + k * 0x20) << 24 | 0xFFFFFF);
        }

        for (int k = 0; k < 18; k++) { // brilhos subindo
            int px = mainX + (int) ((k * 53L + nowMs / (40 + k * 3)) % Math.max(1, mainW));
            int py = by - (int) ((nowMs / (22 + k * 2) + k * 37L) % Math.max(1, by - y0));
            int pa = 0x18 + (int) (0x30 * (0.5 + 0.5 * Math.sin(nowMs / 400.0 + k)));
            g.fill(px, py, px + 1 + (k % 2), py + 1 + (k % 2), withAlpha(green(), pa));
        }
        drawSidebar(g, mx, my);
        if (view == 0) drawList(g, mx, my);
        else if (view == 1) drawDetail(g, mx, my);
        else if (view == 3) drawHand(g, mx, my);
        else if (view == 4) drawUtil(g, mx, my);
        else if (view == 5) drawBox(g, mx, my);
        else drawSettings(g, mx, my);
        drawBottom(g, mx, my);

        int bc = (green() & 0x00FFFFFF) | 0x88000000;
        g.fill(x0, y0 + 3, x0 + 1, y0 + ph, bc);
        g.fill(x0 + pw - 1, y0 + 3, x0 + pw, y0 + ph, bc);
        g.fill(x0, y0 + ph - 1, x0 + pw, y0 + ph, bc);
        g.enableScissor(x0, y0, x0 + pw, y0 + ph);
        for (int i = ripples.size() - 1; i >= 0; i--) {
            long[] rp = ripples.get(i);
            float ra = (nowMs - rp[2]) / 480f;
            if (ra >= 1f) {
                ripples.remove(i);
                continue;
            }
            float rr = 4 + 46 * (1 - (1 - ra) * (1 - ra));
            int al = (int) (0x60 * (1 - ra));
            for (int k = 0; k < 36; k++) {
                double an = k * Math.PI / 18;
                int px = (int) (rp[0] + Math.cos(an) * rr), py = (int) (rp[1] + Math.sin(an) * rr);
                g.fill(px, py, px + 2, py + 2, withAlpha(0xFFFFFF, al));
            }
            g.fill((int) rp[0] - 1, (int) rp[1] - 1, (int) rp[0] + 1, (int) rp[1] + 1, withAlpha(green(), al));
        }
        g.disableScissor();
        if (springing) Compat.popScale(g);
        if (springing && age < 0.3f) {
            g.fill(0, 0, width, height, ((int) (0x50 * (1 - age / 0.3f)) & 255) << 24);
        }
    }

    private void sideRow(GuiGraphics g, int idx, int x, int y, int w, int h, String label, String badge, boolean sel, boolean hov, boolean accentText) {
        sideHov[idx] += ((hov ? 1f : 0f) - sideHov[idx]) * Math.min(1f, frameDt * 14f);
        float hv = sideHov[idx];
        if (!sel && hv > 0.02f) {
            rfill(g, x, y, x + w, y + h, withAlpha(0xFFFFFF, (int) (0x16 * hv)));
        }
        int off = (int) (hv * 3);
        int tc = sel ? WHITE : mix(GRAY, WHITE, hv);
        if (accentText && sel) tc = green();
        g.drawString(font, label, x + 8 + off, y + (h - 8) / 2 + 1, tc);
        if (badge != null) {
            int bw = font.width(badge) + 8;
            int bx = x + w - bw - 4;
            rfill(g, bx, y + 3, bx + bw, y + h - 3, sel ? withAlpha(green(), 0x70) : 0x38FFFFFF);
            g.drawString(font, badge, bx + 4, y + (h - 8) / 2 + 1, sel ? onAccentOr(WHITE) : DIM);
        }
    }

    private int onAccentOr(int c) {
        return c;
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        float lp = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 700.0));
        rfill(g, x0 + 9, y0 + 7, x0 + 23, y0 + 21, withAlpha(green(), (int) (0x30 + 0x30 * lp)));
        rfill(g, x0 + 10, y0 + 8, x0 + 22, y0 + 20, green());
        g.fill(x0 + 13, y0 + 11, x0 + 19, y0 + 17, onAccent());
        g.fill(x0 + 15, y0 + 13, x0 + 17, y0 + 15, green());
        g.drawString(font, Component.literal("Mod Texturas").withStyle(ChatFormatting.BOLD), x0 + 28, y0 + 10, green());
        g.drawString(font, V.items.size() + " itens e sons", x0 + 10, y0 + 24, DIM);
        g.fillGradient(x0 + 10, y0 + 35, x0 + SIDE_W - 10, y0 + 36, withAlpha(green(), 0x90), 0x10FFFFFF);

        int hy0 = y0 + 40 + Variantes.CATS.length * srow;
        float tY, tH = srow - 2;
        if (view <= 1) tY = y0 + 40 + cat * srow;
        else if (view == 3) tY = hy0 + 1;
        else if (view == 4) tY = hy0 + srow + 1;
        else if (view == 5) tY = hy0 + 2 * srow + 1;
        else {
            tY = by - 24;
            tH = 20;
        }
        if (selY < 0) selY = tY;
        selV += ((tY - selY) * 300f - selV * 22f) * frameDt;
        selY += selV * frameDt;
        int sy0 = Math.round(selY), sh0 = Math.round(tH);
        for (int k = 0; k < 14; k++) {
            int sx = x0 + 4 + k * ((SIDE_W - 8) / 14);
            g.fill(sx, sy0, Math.min(x0 + SIDE_W - 4, sx + ((SIDE_W - 8) / 14) + 1), sy0 + sh0, withAlpha(green(), (int) (0x44 * (1 - k / 14f))));
        }
        g.fill(x0 + 4, sy0 + 1, x0 + 6, sy0 + sh0 - 1, green());
        for (int i = 0; i < Variantes.CATS.length; i++) {
            int ry = y0 + 40 + i * srow;
            boolean sel = view <= 1 && cat == i;
            boolean hov = inside(mx, my, x0 + 4, ry, SIDE_W - 8, srow);
            sideRow(g, i, x0 + 4, ry, SIDE_W - 8, srow - 2, Variantes.CATS[i], String.valueOf(catCount(i)), sel, hov, false);
        }
        int hy = y0 + 40 + Variantes.CATS.length * srow;
        g.fillGradient(x0 + 10, hy - 2, x0 + SIDE_W - 10, hy - 1, 0x10FFFFFF, withAlpha(green(), 0x60));
        sideRow(g, 10, x0 + 4, hy + 1, SIDE_W - 8, srow - 2, "Mão (view model)", null, view == 3,
                inside(mx, my, x0 + 4, hy, SIDE_W - 8, srow), false);
        int uy = hy + srow;
        sideRow(g, 12, x0 + 4, uy + 1, SIDE_W - 8, srow - 2, "Utilidades", String.valueOf(Util.FEATS.length), view == 4,
                inside(mx, my, x0 + 4, uy, SIDE_W - 8, srow), false);
        int boxY = hy + 2 * srow;
        sideRow(g, 13, x0 + 4, boxY + 1, SIDE_W - 8, srow - 2, "Box PvP", null, view == 5,
                inside(mx, my, x0 + 4, boxY, SIDE_W - 8, srow), false);
        sideRow(g, 11, x0 + 4, by - 24, SIDE_W - 8, 20, "Configurações", null, view == 2,
                inside(mx, my, x0 + 4, by - 24, SIDE_W - 8, 20), true);
    }

    private void drawThumb(GuiGraphics g, Variantes.Item it, String file, int x, int y, int sz) {
        if (file == null) {
            float h = (it.nome.hashCode() & 0x7fffffff) % 360;
            g.fillGradient(x, y, x + sz, y + sz, hsv(h, 0.35f, 0.55f), hsv((h + 55) % 360, 0.45f, 0.28f));
            String L = it.nome.substring(0, 1).toUpperCase();
            g.drawString(font, L, x + (sz - font.width(L)) / 2, y + (sz - 8) / 2, 0xCCFFFFFF);
            return;
        }
        g.fill(x, y, x + sz, y + sz, 0xFF0C0C0C);
        Variantes.Var v = null;
        for (Variantes.Var q : it.vars) if (q.file.equals(file)) v = q;
        if (v == null) return;
        if (it.isSound()) {
            drawBars(g, x + 3, y + sz - 3, sz - 6, green(), false);
            return;
        }
        int inner = sz - 4;
        float f = Math.min(inner / (float) v.fw, inner / (float) v.fh);
        if (f >= 1f) f = (int) f;
        int dw = Math.max(1, Math.round(v.fw * f)), dh = Math.max(1, Math.round(v.fh * f));
        Compat.drawImage(g, v.texPath, x + (sz - dw) / 2, y + (sz - dh) / 2, dw, dh, v.fw, v.fh, v.w, v.h);
    }

    /** Barrinhas de som (parecem um equalizador). */
    private void drawBars(GuiGraphics g, int x, int base, int w, int c, boolean anim) {
        int n = Math.max(3, Math.min(9, w / 4));
        long tm = System.currentTimeMillis();
        for (int b = 0; b < n; b++) {
            int maxH = Math.max(6, w - 4);
            int h;
            if (anim) h = 3 + (int) (Math.abs(Math.sin(tm / 170.0 + b * 1.3)) * (maxH - 3));
            else h = 3 + (int) (Math.abs(Math.sin(b * 1.9 + 0.7)) * (maxH - 3));
            int bx = x + b * (w / n);
            g.fill(bx, base - h, bx + Math.max(2, w / n - 2), base, c);
        }
    }

    private void drawList(GuiGraphics g, int mx, int my) {
        List<Variantes.Item> list = shown();
        g.drawString(font, Component.literal(Variantes.CATS[cat]).withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);
        String count = list.size() + (list.size() == 1 ? " item" : " itens");
        g.drawString(font, count, mainX + 10, y0 + 28, GRAY);
        String hint = "Toque num item para ver as opções";
        if (font.width(hint) < mainW - 20 - font.width(count) - 12) {
            g.drawString(font, hint, x0 + pw - 10 - font.width(hint), y0 + 28, DIM);
        }
        if (list.isEmpty()) {
            centered(g, "Nada por aqui ainda.", mainX + mainW / 2, y0 + ph / 2 - 4, DIM);
            return;
        }
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        for (int r = 0; r < perPage; r++) {
            int idx = listPage * perPage + r;
            if (idx >= list.size()) break;
            Variantes.Item it = list.get(idx);
            int ry = listTop + r * ROW_H;
            float prog = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - listAt - r * 26L) / 220f));
            float ease = prog * (2 - prog);
            int off = (int) ((1 - ease) * 18);
            int al = (int) (ease * 255);
            if (al < 4) continue;
            boolean hov = inside(mx, my, mainX + 6, ry, mainW - 12, ROW_H - 2);
            if (r < rowHov.length) rowHov[r] += ((hov ? 1f : 0f) - rowHov[r]) * Math.min(1f, frameDt * 14f);
            float hv = r < rowHov.length ? rowHov[r] : (hov ? 1f : 0f);
            int rx = mainX + 6 + off + (int) (hv * 2);
            int rx2 = x0 + pw - 6 + off + (int) (hv * 2);
            if (hv > 0.05f) g.fill(rx + 2, ry + ROW_H - 2, rx2 - 2, ry + ROW_H, withAlpha(0x000000, (int) (hv * 0x70 * ease)));
            g.fillGradient(rx + 1, ry, rx2 - 1, ry + ROW_H - 2, withAlpha(mix(0x1E1E1E, 0x3A3A3A, hv) & 0xFFFFFF, (int) (0xC8 * ease)),
                    withAlpha(mix(0x151515, 0x2A2A2A, hv) & 0xFFFFFF, (int) (0xC8 * ease)));
            g.fill(rx + 1, ry, rx2 - 1, ry + 1, withAlpha(0xFFFFFF, (int) ((0x14 + 0x14 * hv) * ease)));
            if (hv > 0.05f) {
                ring(g, rx, ry, rx2, ry + ROW_H - 2, withAlpha(green(), (int) (hv * 0x66 * ease)));
                g.fill(rx, ry + 2, rx + 2, ry + ROW_H - 4, withAlpha(green(), (int) (hv * 255 * ease)));
            }
            String pf = pend.get(it.key());
            boolean changed = !Objects.equals(V.choice.get(it.key()), pf);
            int tx = rx + 6, ty = ry + 2;
            g.fill(tx - 1, ty - 1, tx + 21, ty + 21, withAlpha(changed ? YEL : (pf != null ? green() : 0x666666), (int) (0x90 * ease)));
            drawThumb(g, it, pf, tx, ty, 20);
            g.drawString(font, fit(it.nome, mainW - 140), rx + 32, ry + 4, withAlpha(0xFFFFFF, al));
            String sub;
            Variantes.Var pv = pf == null ? null : V.findVar(it.key(), pf);
            if (pf == null) sub = "Original";
            else {
                sub = pv != null ? pv.label : pf;
            }
            int sc = pf == null ? DIM : (changed ? YEL : green());
            g.drawString(font, fit(sub, mainW - 140), rx + 32, ry + 14, withAlpha(sc, al));
            String n = String.valueOf(it.vars.size());
            int nw = font.width(n) + 10;
            int chev = (int) (hv * 3);
            int nx = rx2 - 18 - nw - chev;
            rfill(g, nx, ry + 6, nx + nw, ry + 18, withAlpha(green(), (int) (0x38 * ease)));
            g.drawString(font, n, nx + 5, ry + 8, withAlpha(0xFFFFFF, al));
            g.drawString(font, ">", rx2 - 12 - chev, ry + 8, withAlpha(hv > 0.3f ? green() : 0x888888, al));
        }
        drawPager(g, mx, my, pages, listPage);
    }

    private void drawDetail(GuiGraphics g, int mx, int my) {
        Variantes.Item it = byKey(detailKey);
        boolean hb = inside(mx, my, mainX + 10, y0 + 8, 56, 14);
        button(g, mainX + 10, y0 + 8, 56, 14, "< Voltar", hb, false, true, false);
        if (it == null) return;
        g.drawString(font, Component.literal(fit(it.nome, mainW - 90)).withStyle(ChatFormatting.BOLD), mainX + 74, y0 + 11, WHITE);
        if (it.tipo.equals("gui")) {
            boolean hl = inside(mx, my, x0 + pw - 104, y0 + 8, 94, 14);
            button(g, x0 + pw - 104, y0 + 8, 94, 14, V.invLines ? "Linhas: sim" : "Linhas: não", hl, V.invLines, true, false);
        }
        String info = it.vars.size() + (it.vars.size() == 1 ? " opção" : " opções") + " · toque para escolher";
        g.drawString(font, fit(info, mainW - 20), mainX + 10, y0 + 28, GRAY);

        int total = it.vars.size() + 1;
        int per = perPageGrid();
        int pages = Math.max(1, (total + per - 1) / per);
        String atual = V.choice.get(it.key());
        String escolhida = pend.get(it.key());
        int gx = mainX + 10;
        for (int k = 0; k < per; k++) {
            int e = varPage * per + k;
            if (e >= total) break;
            int cx = gx + (k % cols) * (TILE_W + GAP);
            int cy = listTop + (k / cols) * (TILE_H + GAP);
            float prog = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - listAt - k * 30L) / 220f));
            float ease = prog * (2 - prog);
            if (ease < 0.05f) continue;
            int dy = (int) ((1 - ease) * 10);
            cy += dy;
            String file = e == 0 ? null : it.vars.get(e - 1).file;
            boolean picked = Objects.equals(file, escolhida);
            boolean applied = Objects.equals(file, atual);
            boolean hov = inside(mx, my, cx, cy, TILE_W, TILE_H);
            if (k < tileHov.length) tileHov[k] += ((hov ? 1f : 0f) - tileHov[k]) * Math.min(1f, frameDt * 14f);
            float th2 = k < tileHov.length ? tileHov[k] : (hov ? 1f : 0f);
            cy -= (int) (th2 * 2);
            if (th2 > 0.02f) {
                for (int i = 1; i <= 3; i++) ring(g, cx - i, cy - i, cx + TILE_W + i, cy + TILE_H + i, withAlpha(green(), (int) (th2 * (0x44 - i * 0x10))));
            }
            if (picked) {
                float pp = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 260.0));
                for (int i = 1; i <= 2; i++) ring(g, cx - i, cy - i, cx + TILE_W + i, cy + TILE_H + i, withAlpha(green(), (int) ((0xA0 - i * 0x30) * (0.6 + 0.4 * pp))));
                rfill(g, cx - 1, cy - 1, cx + TILE_W + 1, cy + TILE_H + 1, green());
            }
            int o = picked ? 1 : 0;
            g.fillGradient(cx + o, cy + o, cx + TILE_W - o, cy + TILE_H - o, mix(0x262626, 0x3C3C3C, th2), mix(0x181818, 0x242424, th2));
            g.fill(cx + o + 1, cy + o, cx + TILE_W - o - 1, cy + o + 1, 0x30FFFFFF);
            int ax = cx + (TILE_W - 52) / 2, ay = cy + 6;
            String name;
            checker(g, ax, ay, 52, 52);
            ring(g, ax - 1, ay - 1, ax + 53, ay + 53, picked ? withAlpha(green(), 0xC0) : 0x33FFFFFF);
            if (e == 0) {
                centered(g, "Original", cx + TILE_W / 2, ay + 22, DIM);
                name = "Padrão";
            } else {
                Variantes.Var v = it.vars.get(e - 1);
                if (it.isSound()) {
                    drawBars(g, ax + 6, ay + 46, 40, picked || hov ? greenHi() : green(), picked || hov);
                } else {
                    float f = Math.min(48f / v.fw, 48f / v.fh);
                    if (f >= 1f) f = (int) f;
                    int dw = Math.max(1, Math.round(v.fw * f)), dh = Math.max(1, Math.round(v.fh * f));
                    Compat.drawImage(g, v.texPath, ax + (52 - dw) / 2, ay + (52 - dh) / 2, dw, dh, v.fw, v.fh, v.w, v.h);
                }
                name = v.label;
            }
            if (picked) checkBadge(g, cx + TILE_W - 15, cy + 3);
            centered(g, fit(name, TILE_W - 6), cx + TILE_W / 2, cy + 62, picked ? WHITE : mix(GRAY, WHITE, th2));
            if (applied) {
                int pwid = font.width("em uso") + 8;
                rfill(g, cx + (TILE_W - pwid) / 2, cy + 69, cx + (TILE_W + pwid) / 2, cy + 79, withAlpha(green(), 0x55));
                centered(g, "em uso", cx + TILE_W / 2, cy + 70, green());
            } else if (picked) centered(g, "escolhida", cx + TILE_W / 2, cy + 70, YEL);
        }
        drawPager(g, mx, my, pages, varPage);
    }

    private void drawSettings(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.literal("Configurações").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);
        for (int i = 0; i < TABS.length; i++) {
            boolean on = tab == i;
            boolean hv = inside(mx, my, tabX(i), y0 + 28, 58, 14);
            button(g, tabX(i), y0 + 28, 58, 14, TABS[i], hv, on, true, false);
        }
        if (tab == 0) {
            g.drawString(font, "Tamanho do menu", mainX + 10, y0 + 50, GRAY);
            for (int i = 0; i < 3; i++) {
                int bx = mainX + 10 + i * 76;
                boolean on = V.size == i;
                boolean hv = inside(mx, my, bx, y0 + 62, 70, 20);
                button(g, bx, y0 + 62, 70, 20, SIZES[i], hv, on, true, false);
            }
            g.drawString(font, fit("Tecla para abrir: U (mude em Opções > Controles)", mainW - 20), mainX + 10, y0 + 96, DIM);
            g.drawString(font, fit("As escolhas ficam salvas e voltam sozinhas.", mainW - 20), mainX + 10, y0 + 110, DIM);
            g.drawString(font, fit("Pack gerado: resourcepacks/" + Variantes.PACK_DIR, mainW - 20), mainX + 10, y0 + 124, DIM);
        } else {
            g.drawString(font, "Cor do menu", mainX + 10, y0 + 50, GRAY);
            for (int i = 0; i < Variantes.ACCENTS.length; i++) {
                int sx = mainX + 10 + (i % 10) * (SW + SW_GAP);
                int sy = accY() + (i / 10) * (SW + SW_GAP);
                boolean on = V.accent == i;
                if (on) rfill(g, sx - 2, sy - 2, sx + SW + 2, sy + SW + 2, WHITE);
                rfill(g, sx, sy, sx + SW, sy + SW, Variantes.ACCENTS[i]);
            }
            g.drawString(font, "Fundo", mainX + 10, bgTop() - 12, GRAY);
            int tw = bgTileW(), th = bgTileH();
            for (int i = -1; i < Variantes.BG_COUNT; i++) {
                int k = i + 1;
                int bx = mainX + 10 + (k % BG_COLS) * (tw + BG_GAP);
                int byy = bgTop() + (k / BG_COLS) * (th + BG_GAP);
                boolean on = V.bg == i;
                if (on) g.fill(bx - 2, byy - 2, bx + tw + 2, byy + th + 2, green());
                if (i < 0) {
                    g.fill(bx, byy, bx + tw, byy + th, 0xFF1A1A1A);
                    g.fill(bx + 2, byy + th / 2, bx + tw - 2, byy + th / 2 + 1, DIM);
                } else {
                    Compat.drawBg(g, i, bx, byy, tw, th);
                }
            }
        }
    }

    private void drawBottom(GuiGraphics g, int mx, int my) {
        g.fillGradient(x0, by, x0 + pw, y0 + ph, 0xF0161616, 0xF0090909);
        g.fillGradient(x0, by, x0 + pw, by + 1, withAlpha(green(), 0x70), 0x22FFFFFF);
        int bb = by + 7;
        int n = pendingCount();
        int ax = x0 + pw - 66 - 4 - 92 - 4 - 70;
        String st = n == 0 ? "Nada pendente" : n + (n == 1 ? " pendente" : " pendentes");
        if (n > 0) {
            int da = 0x90 + (int) (0x6F * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 250.0)));
            g.fill(x0 + 10, bb + 7, x0 + 15, bb + 12, withAlpha(YEL, da));
        }
        g.drawString(font, fit(st, ax - (x0 + 24) - 6), x0 + (n > 0 ? 20 : 10), bb + 6, n == 0 ? DIM : YEL);
        button(g, ax, bb, 70, 20, "Aplicar", inside(mx, my, ax, bb, 70, 20), true, n != 0, n != 0);
        int rx = x0 + pw - 66 - 4 - 92;
        button(g, rx, bb, 92, 20, "Tudo original", inside(mx, my, rx, bb, 92, 20), false, true, false);
        int fx = x0 + pw - 66;
        button(g, fx, bb, 60, 20, "Fechar", inside(mx, my, fx, bb, 60, 20), false, true, false);
    }
}

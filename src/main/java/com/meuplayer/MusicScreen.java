package com.meuplayer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Menu estilo Spotify.
 * Truque: os botoes de verdade ficam "invisiveis" (so servem pra capturar clique)
 * e todo o visual e desenhado por cima no render().
 */
public class MusicScreen extends Screen {
    private static final int BG = 0xFF121212;
    private static final int SIDE = 0xFF000000;
    private static final int BAR = 0xFF181818;
    private static final int HOVER = 0xFF2A2A2A;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFE2E2E2;
    private static final int DIM = 0xFFA8A8A8;
    private static final int RED = 0xFFFF5555;

    private static final int SIDE_W = 130;
    private static final int SIDE_ROW = 20;
    private static final int ROW_H = 24;
    private static final int BOT_H = 60;

    // lembra a selecao entre aberturas do menu
    private static String selName = null;          // null = todas as musicas
    private static String targetPlaylist = "Favoritas";
    private static int filter = 0;                 // 0 = tudo, 1 = normais, 2 = speed up / grave
    private static boolean regMode = false;        // tela de login: false = entrar, true = criar conta
    private static final Map<String, Boolean> spedCache = new HashMap<>();

    private final MusicPlayer p = MusicPlayer.INSTANCE;
    private final Playlists pl = Playlists.INSTANCE;

    private int x0, y0, pw, ph, mainX, mainW, by, listTop, perPage;
    private int page = 0;
    private int maxPage = 0;
    private List<String> names = new ArrayList<>();
    private List<Path> songs = new ArrayList<>();
    private int ctrlX, ctrlW, seekX, seekW, volX, volW;
    private String status = "";
    private long statusUntil = 0;
    private boolean statusError = false;

    private String uTxt = "", pTxt = "", p2Txt = "", authErr = "";
    private EditBox uBox, pBox, p2Box;
    private boolean enterHeld = true;
    private int aX, aW, aBase;
    private int sCols = 5, sAccY;
    private Set<String> spedFiles = new HashSet<>();
    private final int[] chipX = new int[3], chipW = new int[3];
    private int sortX, sortW;
    private static final String[] SORTS = {"A-Z", "Z-A", "Original"};
    private static final String[] SIZES = {"Pequeno", "Médio", "Grande"};
    private static final String[] TABS = {"Geral", "Visual", "Letras"};
    private static int settingsTab = 0;
    private int tabX[] = new int[3], tabW[] = new int[3];
    private int sTop, szX, szW;
    private static final String[] CHIPS = {"Todas", "Normais", "Speed Up / Grave"};

    private boolean settings = false;
    private boolean listening = false;
    private int listenWhich = 1; // 1 = tecla de abrir, 2 = tecla de pausar
    private final boolean[] heldAtStart = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static final String LBL_OPEN = "Tecla para abrir o menu:";
    private static final String LBL_PAUSE = "Tecla para pausar a música:";
    private int sKeyX, sKeyY, sKeyW, sSwX, sSwY, sThX, sThY, sThW, sThH;
    private static final int SW = 14, SW_GAP = 5, TH_GAP = 4;

    private int tc() {
        return Config.TEXT_COLORS[Math.max(0, Math.min(Config.INSTANCE.textColor, Config.TEXT_COLORS.length - 1))];
    }

    /** Desenha texto respeitando a opcao de negrito. */
    private void text(GuiGraphics g, String s, int x, int y, int c) {
        if (Config.INSTANCE.bold) g.drawString(font, Component.literal(s).withStyle(ChatFormatting.BOLD), x, y, c);
        else g.drawString(font, s, x, y, c);
    }

    private String fit(String s, int w) {
        return font.plainSubstrByWidth(s, Config.INSTANCE.bold ? (int) (w * 0.88) : w);
    }

    private int green() {
        return Config.INSTANCE.accentColor();
    }

    private int greenHi() {
        int c = green();
        int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
        r += (int) ((255 - r) * 0.18);
        gg += (int) ((255 - gg) * 0.18);
        b += (int) ((255 - b) * 0.18);
        return 0xFF000000 | (r << 16) | (gg << 8) | b;
    }

    /** Preto ou branco, o que ler melhor em cima da cor escolhida. */
    private int onAccent() {
        int c = green();
        double lum = 0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255);
        return lum > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    public MusicScreen() {
        super(Component.literal("Spotify do Trk"));
        p.refresh();
    }

    /** Musica speed up / grave? (pelo nome, ou se esta na playlist "Speed Up e Grave"). */
    private boolean isSped(Path t) {
        String f = t.getFileName().toString();
        Boolean c = spedCache.get(f);
        if (c == null) {
            String n = f.toLowerCase(java.util.Locale.ROOT);
            c = n.contains("speed") || n.contains("grave") || n.contains("slowed") || spedFiles.contains(f);
            spedCache.put(f, c);
        }
        return c;
    }

    // ---------------------------------------------------------------- layout / widgets

    @Override
    protected void init() {
        int sz = Config.INSTANCE.size;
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
        listTop = y0 + 64;
        perPage = Math.max(1, (by - 16 - listTop) / ROW_H);

        names = pl.names();
        spedFiles = new HashSet<>(pl.songs("Speed Up e Grave"));
        spedCache.clear();
        if (selName != null && !names.contains(selName)) selName = null;
        if (!names.contains(targetPlaylist)) targetPlaylist = names.isEmpty() ? "" : names.get(0);
        songs = currentSongs();
        maxPage = Math.max(0, (songs.size() - 1) / perPage);
        page = Math.max(0, Math.min(page, maxPage));

        if (Accounts.INSTANCE.needsAuth()) {
            authWidgets();
            return;
        }

        // ---- barra lateral
        int entries = 1 + names.size();
        int maxSide = Math.max(1, (by - 70 - (y0 + 34)) / SIDE_ROW);
        for (int i = 0; i < Math.min(entries, maxSide); i++) {
            final String nm = i == 0 ? null : names.get(i - 1);
            ghost(x0, y0 + 34 + i * SIDE_ROW, SIDE_W, SIDE_ROW, () -> {
                settings = false;
                listening = false;
                selName = nm;
                page = 0;
                rebuildWidgets();
            });
        }
        ghost(x0, by - 22, SIDE_W, 20, () -> {
            settings = false;
            listening = false;
            selName = pl.create();
            page = 0;
            rebuildWidgets();
        });
        ghost(x0, by - 66, SIDE_W, 20, () -> {
            settings = true;
            listening = false;
            rebuildWidgets();
        });
        if (selName != null && !settings) {
            ghost(x0, by - 44, SIDE_W, 20, () -> {
                pl.delete(selName);
                selName = null;
                page = 0;
                rebuildWidgets();
            });
        }

        if (!settings) {
        // ---- cabecalho
        ghost(mainX + 90, y0 + 26, 60, 16, () -> playFrom(0));
        if (selName == null && !names.isEmpty()) {
            ghost(mainX + 156, y0 + 26, mainW - 166, 16, () -> {
                int i = names.indexOf(targetPlaylist);
                targetPlaylist = names.get((i + 1) % names.size());
            });
        }
        ghost(x0 + pw - 58, y0 + 8, 18, 16, () -> {
            page = Math.max(0, page - 1);
            rebuildWidgets();
        });
        ghost(x0 + pw - 28, y0 + 8, 18, 16, () -> {
            page = Math.min(maxPage, page + 1);
            rebuildWidgets();
        });

        // ---- filtro: todas / normais / speed up e grave
        int cxp = mainX + 10;
        for (int i = 0; i < 3; i++) {
            chipX[i] = cxp;
            chipW[i] = font.width(CHIPS[i]) + 14;
            final int fi = i;
            ghost(cxp, y0 + 46, chipW[i], 14, () -> {
                filter = fi;
                page = 0;
                rebuildWidgets();
            });
            cxp += chipW[i] + 4;
        }
        String sl = sortLabel(cxp);
        sortW = font.width(sl) + 14;
        sortX = mainX + mainW - 10 - sortW;
        ghost(sortX, y0 + 46, sortW, 14, () -> {
            Config.INSTANCE.sort = (Config.INSTANCE.sort + 1) % 3;
            Config.INSTANCE.save();
            page = 0;
            rebuildWidgets();
        });

        // ---- linhas de musicas
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= songs.size()) break;
            final int fi = idx;
            int ry = listTop + i * ROW_H;
            int rw = mainW - 16;
            ghost(mainX + 8, ry, rw - 24, ROW_H - 2, () -> playFrom(fi));
            ghost(mainX + 8 + rw - 22, ry, 22, ROW_H - 2, () -> rowAction(fi));
        }

        } else {
            settingsWidgets();
        }

        // ---- barra de baixo
        int rs = x0 + 140;
        int re = x0 + pw - 120;
        ctrlX = rs;
        ctrlW = re - rs;
        int gap = 3;
        int avail = ctrlW - 4 * gap;
        int[] w = {(int) (avail * 0.19), (int) (avail * 0.15), (int) (avail * 0.27), (int) (avail * 0.15), 0};
        w[4] = avail - w[0] - w[1] - w[2] - w[3];
        int cy = by + 10;
        int cx = ctrlX;
        ghost(cx, cy, w[0], 18, () -> p.setShuffle(!p.isShuffle()));
        cx += w[0] + gap;
        ghost(cx, cy, w[1], 18, p::previous);
        cx += w[1] + gap;
        ghost(cx, cy, w[2], 18, p::togglePause);
        cx += w[2] + gap;
        ghost(cx, cy, w[3], 18, p::next);
        cx += w[3] + gap;
        ghost(cx, cy, w[4], 18, () -> p.setRepeat(!p.isRepeat()));

        seekX = rs + 30;
        seekW = ctrlW - 60;
        addRenderableWidget(new SeekSlider(seekX, by + 34, seekW, 10));

        volX = re + 8;
        volW = x0 + pw - 10 - volX;
        addRenderableWidget(new VolumeSlider(volX, by + 28, volW, 10, p.getVolume()));
    }

    // ---------------------------------------------------------------- login / conta

    private void authLayout() {
        aW = Math.min(230, pw - 40);
        aX = x0 + (pw - aW) / 2;
        aBase = y0 + Math.max(8, (ph - (regMode ? 196 : 166)) / 2);
    }

    private int authUserY() { return aBase + 46; }
    private int authPassY() { return aBase + 80; }
    private int authPass2Y() { return aBase + 114; }
    private int authBtnY() { return aBase + (regMode ? 142 : 110); }
    private int authLinkY() { return authBtnY() + 28; }
    private int authGuestY() { return authLinkY() + 14; }

    private EditBox mkBox(int x, int y, int w, String val, Consumer<String> resp, int max, boolean userName) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.empty());
        b.setMaxLength(max);
        if (userName) b.setFilter(t -> t.matches("[A-Za-z0-9_.-]*"));
        b.setValue(val);
        b.setResponder(resp);
        addWidget(b);
        return b;
    }

    private void authWidgets() {
        authLayout();
        uBox = mkBox(aX, authUserY(), aW, uTxt, v -> uTxt = v, 16, true);
        pBox = mkBox(aX, authPassY(), aW, pTxt, v -> pTxt = v, 32, false);
        p2Box = regMode ? mkBox(aX, authPass2Y(), aW, p2Txt, v -> p2Txt = v, 32, false) : null;
        setFocused(uTxt.isEmpty() ? uBox : pBox);
        ghost(aX, authBtnY(), aW, 20, this::submitAuth);
        ghost(aX, authLinkY() - 2, aW, 13, () -> {
            regMode = !regMode;
            authErr = "";
            pTxt = "";
            p2Txt = "";
            rebuildWidgets();
        });
        ghost(aX, authGuestY() - 2, aW, 13, () -> {
            Accounts.INSTANCE.continueAsGuest();
            selName = null;
            page = 0;
            rebuildWidgets();
        });
    }

    private void submitAuth() {
        String err = regMode
                ? Accounts.INSTANCE.register(uTxt, pTxt, p2Txt)
                : Accounts.INSTANCE.login(uTxt, pTxt);
        if (err != null) {
            authErr = err;
            if (pBox != null) pBox.setValue("");
            if (p2Box != null) p2Box.setValue("");
            return;
        }
        authErr = "";
        pTxt = "";
        p2Txt = "";
        selName = null;
        page = 0;
        setStatus("Bem-vindo, " + Accounts.INSTANCE.currentName() + "!", false);
        rebuildWidgets();
    }

    private void pollEnter() {
        long win = GLFW.glfwGetCurrentContext();
        boolean en = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_KP_ENTER) == GLFW.GLFW_PRESS;
        if (en && !enterHeld) submitAuth();
        enterHeld = en;
    }

    private void drawField(GuiGraphics g, EditBox b, String label, String val, boolean mask, int y) {
        text(g, label, aX, y - 10, GRAY);
        boolean foc = b != null && b.isFocused();
        g.fill(aX - 1, y - 1, aX + aW + 1, y + 19, foc ? green() : 0xFF3A3A3A);
        g.fill(aX, y, aX + aW, y + 18, 0xFF161616);
        String t = mask ? "*".repeat(val.length()) : val;
        while (t.length() > 1 && font.width(t) > aW - 14) t = t.substring(1);
        text(g, t, aX + 5, y + 5, tc());
        if (foc && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = aX + 5 + font.width(t);
            g.fill(cx, y + 4, cx + 1, y + 14, WHITE);
        }
    }

    private void drawAuth(GuiGraphics g, int mx, int my) {
        authLayout();
        int top = aBase - 12;
        int bot = authGuestY() + 16;
        g.fill(aX - 17, top - 1, aX + aW + 17, bot + 1, (green() & 0x00FFFFFF) | 0x99000000);
        g.fill(aX - 16, top, aX + aW + 16, bot, 0xE6101010);
        g.fill(aX - 16, top, aX + aW + 16, top + 2, green());

        String title = "Spotify do Trk";
        g.drawString(font, Component.literal(title).withStyle(ChatFormatting.BOLD),
                x0 + (pw - font.width(title)) / 2 - 1, aBase, green());
        String sub = regMode ? "Crie sua conta" : "Entre na sua conta";
        text(g, sub, x0 + (pw - font.width(sub)) / 2, aBase + 14, GRAY);
        if (!authErr.isEmpty()) {
            String e = font.plainSubstrByWidth(authErr, aW + 20);
            text(g, e, x0 + (pw - font.width(e)) / 2, aBase + 27, RED);
        }
        drawField(g, uBox, "Usuário", uTxt, false, authUserY());
        drawField(g, pBox, "Senha", pTxt, true, authPassY());
        if (regMode) drawField(g, p2Box, "Repetir senha", p2Txt, true, authPass2Y());

        boolean hb = inside(mx, my, aX, authBtnY(), aW, 20);
        g.fill(aX, authBtnY(), aX + aW, authBtnY() + 20, hb ? greenHi() : green());
        String bl = regMode ? "Criar conta" : "Entrar";
        g.drawString(font, Component.literal(bl).withStyle(ChatFormatting.BOLD),
                aX + (aW - font.width(bl)) / 2, authBtnY() + 6, onAccent());

        String lk = regMode ? "Já tenho conta" : "Não tenho conta: criar";
        boolean hl = inside(mx, my, aX, authLinkY() - 2, aW, 13);
        text(g, lk, x0 + (pw - font.width(lk)) / 2, authLinkY(), hl ? tc() : green());
        String gs = "Continuar sem conta";
        boolean hg = inside(mx, my, aX, authGuestY() - 2, aW, 13);
        text(g, gs, x0 + (pw - font.width(gs)) / 2, authGuestY(), hg ? tc() : DIM);

        String note = "A conta fica salva só neste computador.";
        text(g, font.plainSubstrByWidth(note, pw - 20), x0 + (pw - font.width(note)) / 2, y0 + ph - 12, DIM);
    }

    private String sortLabel(int chipsEnd) {
        String name = SORTS[Math.max(0, Math.min(Config.INSTANCE.sort, 2))];
        String full = "Ordem: " + name;
        return chipsEnd + 6 + font.width(full) + 14 <= mainX + mainW - 10 ? full : name;
    }

    private String keyName(int which) {
        if (listening && listenWhich == which) return "Aperte uma tecla...";
        KeyMapping k = which == 1 ? MeuPlayerClient.OPEN_KEY : MeuPlayerClient.PAUSE_KEY;
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    private void settingsLayout() {
        int tx = mainX + 10;
        for (int i = 0; i < 3; i++) {
            tabX[i] = tx;
            tabW[i] = font.width(TABS[i]) + 16;
            tx += tabW[i] + 4;
        }
        sTop = y0 + 48;
        // aba Geral
        sKeyY = sTop;
        sKeyX = mainX + 10 + Math.max(font.width(LBL_OPEN), font.width(LBL_PAUSE)) + 8;
        sKeyW = font.width("Aperte uma tecla...") + 16;
        szW = Math.min(78, (mainW - 20 - 8) / 3);
        szX = mainX + 10;
        sAccY = by - 24;
        // aba Visual
        sSwX = mainX + 10;
        sSwY = sTop + 12;
        sCols = mainW >= 400 ? 7 : 5;
        sThW = (mainW - 16 - (sCols - 1) * TH_GAP) / sCols;
        sThY = sSwY + 32;
        int rows = (Config.BG_COUNT + sCols) / sCols;
        int availH = by - 8 - sThY;
        sThH = Math.max(14, Math.min(sThW * 5 / 8, (availH - (rows - 1) * TH_GAP) / rows));
        sThX = mainX + 8;
    }

    private void settingsWidgets() {
        settingsLayout();
        for (int i = 0; i < 3; i++) {
            final int fi = i;
            ghost(tabX[i], y0 + 28, tabW[i], 14, () -> {
                settingsTab = fi;
                listening = false;
                rebuildWidgets();
            });
        }
        if (settingsTab == 0) {
            for (int w = 1; w <= 2; w++) {
                final int fw = w;
                ghost(sKeyX, sKeyY + (w - 1) * 20, sKeyW, 16, () -> {
                    listening = !(listening && listenWhich == fw);
                    listenWhich = fw;
                    if (listening) captureHeld();
                });
            }
            for (int i = 0; i < 3; i++) {
                final int fi = i;
                ghost(szX + i * (szW + 4), sTop + 60, szW, 16, () -> {
                    Config.INSTANCE.size = fi;
                    Config.INSTANCE.save();
                    rebuildWidgets();
                });
            }
            ghost(mainX + mainW - 112, sAccY, 102, 16, () -> {
                Accounts.INSTANCE.logout();
                settings = false;
                selName = null;
                page = 0;
                uTxt = "";
                pTxt = "";
                authErr = "";
                rebuildWidgets();
            });
        } else if (settingsTab == 1) {
            for (int i = 0; i < Config.ACCENTS.length; i++) {
                final int fi = i;
                ghost(sSwX + i * (SW + SW_GAP), sSwY, SW, SW, () -> {
                    Config.INSTANCE.accent = fi;
                    Config.INSTANCE.save();
                });
            }
            for (int i = 0; i <= Config.BG_COUNT; i++) {
                final int bgv = i - 1;
                ghost(sThX + (i % sCols) * (sThW + TH_GAP), sThY + (i / sCols) * (sThH + TH_GAP), sThW, sThH, () -> {
                    Config.INSTANCE.bg = bgv;
                    Config.INSTANCE.save();
                });
            }
        } else {
            for (int i = 0; i < Config.TEXT_COLORS.length; i++) {
                final int fi = i;
                ghost(sSwX + i * (SW + SW_GAP), sSwY, SW, SW, () -> {
                    Config.INSTANCE.textColor = fi;
                    Config.INSTANCE.save();
                });
            }
            ghost(sSwX, sTop + 40, 120, 16, () -> {
                Config.INSTANCE.bold = !Config.INSTANCE.bold;
                Config.INSTANCE.save();
            });
        }
    }

    private void captureHeld() {
        long win = GLFW.glfwGetCurrentContext();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            heldAtStart[k] = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
        }
    }

    /** Espera o jogador apertar uma tecla e usa ela como atalho de abrir o menu. */
    private void pollKey() {
        long win = GLFW.glfwGetCurrentContext();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean down = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            if (!down) {
                heldAtStart[k] = false;
                continue;
            }
            if (heldAtStart[k]) continue;
            if (k == GLFW.GLFW_KEY_ESCAPE) {
                listening = false;
                return;
            }
            KeyMapping km = listenWhich == 2 ? MeuPlayerClient.PAUSE_KEY : MeuPlayerClient.OPEN_KEY;
            if (km != null) {
                km.setKey(InputConstants.Type.KEYSYM.getOrCreate(k));
                KeyMapping.resetMapping();
                Minecraft.getInstance().options.save();
            }
            listening = false;
            rebuildWidgets();
            return;
        }
    }

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addRenderableWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    private List<Path> currentSongs() {
        List<Path> base;
        if (selName == null) {
            base = p.getTracks();
        } else {
            Map<String, Path> byName = new HashMap<>();
            for (Path t : p.getTracks()) byName.put(t.getFileName().toString(), t);
            base = new ArrayList<>();
            for (String f : pl.songs(selName)) {
                Path t = byName.get(f);
                if (t != null) base.add(t);
            }
        }
        List<Path> out = new ArrayList<>();
        for (Path t : base) if (filter == 0 || isSped(t) == (filter == 2)) out.add(t);
        int so = Config.INSTANCE.sort;
        if (so == 0 || so == 1 || selName == null) {
            final java.text.Collator col = java.text.Collator.getInstance(new java.util.Locale("pt", "BR"));
            final boolean desc = so == 1;
            out.sort((a, b) -> {
                int r = col.compare(a.getFileName().toString(), b.getFileName().toString());
                return desc ? -r : r;
            });
        }
        return out;
    }

    private void playFrom(int idx) {
        if (songs.isEmpty()) return;
        p.playQueue(songs, idx);
    }

    private void rowAction(int idx) {
        if (idx < 0 || idx >= songs.size()) return;
        String file = songs.get(idx).getFileName().toString();
        if (selName == null) {
            if (targetPlaylist.isEmpty()) return;
            boolean added = pl.add(targetPlaylist, file);
            setStatus(added ? "Adicionada em " + targetPlaylist : "Já está em " + targetPlaylist, !added);
        } else {
            pl.remove(selName, file);
            setStatus("Removida de " + selName, false);
            rebuildWidgets();
        }
    }

    private void setStatus(String s, boolean err) {
        status = s;
        statusError = err;
        statusUntil = System.currentTimeMillis() + 2200;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta); // desenha o fundo; os botoes ficam cobertos abaixo
        if (listening) pollKey();
        boolean auth = Accounts.INSTANCE.needsAuth();
        if (auth) pollEnter();

        g.fill(x0 - 4, y0 - 4, x0 + pw + 4, y0 + ph + 4, 0x30000000);
        g.fill(x0 - 2, y0 - 2, x0 + pw + 2, y0 + ph + 2, 0x55000000);
        drawBackground(g);
        if (auth) {
            g.fill(x0, y0, x0 + pw, y0 + ph, 0xB0000000);
        } else {
            g.fill(mainX, y0, x0 + pw, by, Config.INSTANCE.bg >= 0 ? 0xB8000000 : 0x66000000);
            g.fill(x0, y0, x0 + SIDE_W, by, Config.INSTANCE.bg >= 0 ? 0xD0000000 : 0xA6000000);
        }
        g.fill(x0, y0, x0 + pw, y0 + 3, green());
        g.fillGradient(x0, y0 + 3, x0 + pw, y0 + 18, (green() & 0x00FFFFFF) | 0x50000000, green() & 0x00FFFFFF);

        if (auth) {
            drawAuth(g, mx, my);
        } else {
            drawSidebar(g, mx, my);
            if (settings) {
                drawSettings(g, mx, my);
            } else {
                drawHeader(g, mx, my);
                drawRows(g, mx, my);
            }
            drawBottom(g, mx, my);
        }
        int bc = (green() & 0x00FFFFFF) | 0x88000000;
        g.fill(x0, y0 + 3, x0 + 1, y0 + ph, bc);
        g.fill(x0 + pw - 1, y0 + 3, x0 + pw, y0 + ph, bc);
        g.fill(x0, y0 + ph - 1, x0 + pw, y0 + ph, bc);
    }

    // ---------------------------------------------------------------- imagem de fundo

    private static final int BG_COLS = 160;
    private static final int BG_ROWS = 80;
    private static List<int[]> bgRuns = null; // {linha, colunaInicio, colunaFim, nivel}

    private static void loadBackground() {
        bgRuns = new ArrayList<>();
        try (InputStream in = MusicScreen.class.getResourceAsStream("/assets/meuplayer/fundo.bin")) {
            if (in == null) return;
            byte[] d = in.readAllBytes();
            if (d.length < BG_COLS * BG_ROWS) return;
            for (int r = 0; r < BG_ROWS; r++) {
                int c = 0;
                while (c < BG_COLS) {
                    int lv = d[r * BG_COLS + c];
                    int e = c + 1;
                    while (e < BG_COLS && d[r * BG_COLS + e] == lv) e++;
                    if (lv > 0) bgRuns.add(new int[]{r, c, e, lv});
                    c = e;
                }
            }
        } catch (IOException ignored) {
        }
    }

    /** Desenha a imagem (guardada como grade 160x80 em tons de cinza) preenchendo o painel. */
    private void drawBackground(GuiGraphics g) {
        g.fill(x0, y0, x0 + pw, y0 + ph, 0xFF0A0A0A);
        if (Config.INSTANCE.bg >= 0) {
            Compat.drawImage(g, "textures/gui/bg" + Config.INSTANCE.bg + ".png", x0, y0, pw, ph);
            return;
        }
        if (bgRuns == null) loadBackground();
        float cs = Math.max(pw / (float) BG_COLS, ph / (float) BG_ROWS);
        float offX = (pw - BG_COLS * cs) / 2f;
        float offY = (ph - BG_ROWS * cs) / 2f;
        for (int[] run : bgRuns) {
            int xa = Math.max(x0, x0 + Math.round(offX + run[1] * cs));
            int xb = Math.min(x0 + pw, x0 + Math.round(offX + run[2] * cs));
            int ya = Math.max(y0, y0 + Math.round(offY + run[0] * cs));
            int yb = Math.min(y0 + ph, y0 + Math.round(offY + (run[0] + 1) * cs));
            if (xa >= xb || ya >= yb) continue;
            int v = 10 + run[3] * 11;
            g.fill(xa, ya, xb, yb, 0xFF000000 | (v << 16) | (v << 8) | v);
        }
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.literal("Spotify do Trk").withStyle(ChatFormatting.BOLD), x0 + 10, y0 + 12, green());

        String who = Accounts.INSTANCE.currentName();
        text(g, who == null ? "convidado" : "@" + font.plainSubstrByWidth(who, SIDE_W - 30), x0 + 10, y0 + 23, DIM);

        int entries = 1 + names.size();
        int maxSide = Math.max(1, (by - 70 - (y0 + 34)) / SIDE_ROW);
        for (int i = 0; i < Math.min(entries, maxSide); i++) {
            String nm = i == 0 ? null : names.get(i - 1);
            boolean sel = !settings && ((nm == null && selName == null) || (nm != null && nm.equals(selName)));
            int y = y0 + 34 + i * SIDE_ROW;
            boolean hov = inside(mx, my, x0, y, SIDE_W, SIDE_ROW);
            if (sel) g.fill(x0, y, x0 + SIDE_W, y + SIDE_ROW, BAR);
            else if (hov) g.fill(x0, y, x0 + SIDE_W, y + SIDE_ROW, 0xFF101010);
            if (sel) g.fill(x0, y, x0 + 3, y + SIDE_ROW, green());
            String label = i == 0 ? "Todas as músicas" : nm;
            label = fit(label, SIDE_W - 20);
            text(g, label, x0 + 10, y + 6, sel ? tc() : (hov ? tc() : GRAY));
        }

        // nova playlist
        boolean hovNew = inside(mx, my, x0, by - 22, SIDE_W, 20);
        if (hovNew) g.fill(x0, by - 22, x0 + SIDE_W, by - 2, 0xFF101010);
        text(g, "+ Nova playlist", x0 + 10, by - 16, hovNew ? greenHi() : green());

        boolean hovSet = inside(mx, my, x0, by - 66, SIDE_W, 20);
        if (settings) g.fill(x0, by - 66, x0 + 3, by - 46, green());
        else if (hovSet) g.fill(x0, by - 66, x0 + SIDE_W, by - 46, 0xFF101010);
        text(g, "Configurações", x0 + 10, by - 60, settings || hovSet ? tc() : GRAY);

        if (selName != null && !settings) {
            boolean hovDel = inside(mx, my, x0, by - 44, SIDE_W, 20);
            if (hovDel) g.fill(x0, by - 44, x0 + SIDE_W, by - 24, 0xFF101010);
            text(g, "x Excluir playlist", x0 + 10, by - 38, hovDel ? 0xFFFF8888 : RED);
        }
    }

    private void drawSettings(GuiGraphics g, int mx, int my) {
        settingsLayout();
        g.drawString(font, Component.literal("Configurações").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);

        // abas
        for (int i = 0; i < 3; i++) {
            boolean on = settingsTab == i;
            boolean hv = inside(mx, my, tabX[i], y0 + 28, tabW[i], 14);
            g.fill(tabX[i], y0 + 28, tabX[i] + tabW[i], y0 + 42, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
            g.drawString(font, TABS[i], tabX[i] + 8, y0 + 31, on ? onAccent() : WHITE);
        }

        if (settingsTab == 0) {
            for (int w = 1; w <= 2; w++) {
                int ky = sKeyY + (w - 1) * 20;
                text(g, w == 1 ? LBL_OPEN : LBL_PAUSE, mainX + 10, ky + 4, GRAY);
                boolean hk = inside(mx, my, sKeyX, ky, sKeyW, 16);
                boolean on = listening && listenWhich == w;
                g.fill(sKeyX, ky, sKeyX + sKeyW, ky + 16, on ? green() : (hk ? 0xFF3A3A3A : HOVER));
                String kn = keyName(w);
                text(g, kn, sKeyX + (sKeyW - font.width(kn)) / 2, ky + 4, on ? onAccent() : tc());
            }
            text(g, "Tamanho do menu", mainX + 10, sTop + 48, GRAY);
            for (int i = 0; i < 3; i++) {
                int x = szX + i * (szW + 4);
                boolean on = Config.INSTANCE.size == i;
                boolean hv = inside(mx, my, x, sTop + 60, szW, 16);
                g.fill(x, sTop + 60, x + szW, sTop + 76, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
                g.drawString(font, SIZES[i], x + (szW - font.width(SIZES[i])) / 2, sTop + 64, on ? onAccent() : WHITE);
            }
            String u = Accounts.INSTANCE.currentName();
            String acc = u == null ? "Conta: convidado" : "Conta: @" + u;
            text(g, font.plainSubstrByWidth(acc, mainW - 130), mainX + 10, sAccY + 4, GRAY);
            boolean ha = inside(mx, my, mainX + mainW - 112, sAccY, 102, 16);
            g.fill(mainX + mainW - 112, sAccY, mainX + mainW - 10, sAccY + 16, ha ? 0xFF3A3A3A : HOVER);
            String al = u == null ? "Entrar / criar" : "Sair da conta";
            g.drawString(font, al, mainX + mainW - 112 + (102 - font.width(al)) / 2, sAccY + 4, u == null ? green() : 0xFFFF8888);
        } else if (settingsTab == 1) {
            text(g, "Cor do menu", mainX + 10, sTop, GRAY);
            for (int i = 0; i < Config.ACCENTS.length; i++) {
                int x = sSwX + i * (SW + SW_GAP);
                if (i == Config.INSTANCE.accent) g.fill(x - 2, sSwY - 2, x + SW + 2, sSwY + SW + 2, WHITE);
                g.fill(x, sSwY, x + SW, sSwY + SW, Config.ACCENTS[i]);
            }
            text(g, "Imagem de fundo", mainX + 10, sThY - 12, GRAY);
            for (int i = 0; i <= Config.BG_COUNT; i++) {
                int bgv = i - 1;
                int x = sThX + (i % sCols) * (sThW + TH_GAP);
                int y = sThY + (i / sCols) * (sThH + TH_GAP);
                boolean selected = Config.INSTANCE.bg == bgv;
                boolean hov = inside(mx, my, x, y, sThW, sThH);
                if (selected) g.fill(x - 2, y - 2, x + sThW + 2, y + sThH + 2, green());
                else if (hov) g.fill(x - 1, y - 1, x + sThW + 1, y + sThH + 1, WHITE);
                if (bgv < 0) {
                    g.fill(x, y, x + sThW, y + sThH, 0xFF0A0A0A);
                    String t = "Padrão";
                    if (font.width(t) <= sThW) g.drawString(font, t, x + (sThW - font.width(t)) / 2, y + (sThH - 8) / 2, GRAY);
                } else {
                    Compat.drawImage(g, "textures/gui/bg" + bgv + ".png", x, y, sThW, sThH);
                }
            }
        } else {
            text(g, "Cor das letras", mainX + 10, sTop, GRAY);
            for (int i = 0; i < Config.TEXT_COLORS.length; i++) {
                int x = sSwX + i * (SW + SW_GAP);
                if (i == Config.INSTANCE.textColor) g.fill(x - 2, sSwY - 2, x + SW + 2, sSwY + SW + 2, green());
                g.fill(x, sSwY, x + SW, sSwY + SW, Config.TEXT_COLORS[i]);
            }
            boolean hb = inside(mx, my, sSwX, sTop + 40, 120, 16);
            g.fill(sSwX, sTop + 40, sSwX + 120, sTop + 56, hb ? 0xFF3A3A3A : HOVER);
            String bl = "Negrito: " + (Config.INSTANCE.bold ? "ligado" : "desligado");
            g.drawString(font, bl, sSwX + (120 - font.width(bl)) / 2, sTop + 44, Config.INSTANCE.bold ? green() : WHITE);
            text(g, "Exemplo:", mainX + 10, sTop + 68, GRAY);
            text(g, "Comedinha ficou bravo 2 Grave Speed Up", mainX + 10, sTop + 82, tc());
            text(g, "Tocando agora - Os Barões da Pisadinha", mainX + 10, sTop + 96, tc());
        }
    }

    private void drawHeader(GuiGraphics g, int mx, int my) {
        String title = selName == null ? "Todas as músicas" : selName;
        title = font.plainSubstrByWidth(title, mainW - 90);
        g.drawString(font, Component.literal(title).withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);

        String count = songs.size() + (songs.size() == 1 ? " música" : " músicas");
        text(g, count, mainX + 10, y0 + 30, GRAY);

        // botao "Tocar tudo"
        boolean hovPlay = inside(mx, my, mainX + 90, y0 + 26, 60, 16);
        g.fill(mainX + 90, y0 + 26, mainX + 150, y0 + 42, hovPlay ? greenHi() : green());
        String pt = "Tocar tudo";
        text(g, pt, mainX + 90 + (60 - font.width(pt)) / 2, y0 + 30, onAccent());

        // filtro
        for (int i = 0; i < 3; i++) {
            boolean on = filter == i;
            boolean hv = inside(mx, my, chipX[i], y0 + 46, chipW[i], 14);
            g.fill(chipX[i], y0 + 46, chipX[i] + chipW[i], y0 + 60, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
            text(g, CHIPS[i], chipX[i] + 7, y0 + 49, on ? onAccent() : tc());
        }

        // ordem
        String sl = sortLabel(chipX[2] + chipW[2] + 4);
        boolean hs = inside(mx, my, sortX, y0 + 46, sortW, 14);
        g.fill(sortX, y0 + 46, sortX + sortW, y0 + 60, hs ? 0xFF3A3A3A : HOVER);
        g.fill(sortX, y0 + 58, sortX + sortW, y0 + 60, green());
        text(g, sl, sortX + 7, y0 + 49, tc());

        // destino das musicas adicionadas
        if (selName == null && !names.isEmpty()) {
            int tw = mainW - 166;
            boolean hov = inside(mx, my, mainX + 156, y0 + 26, tw, 16);
            g.fill(mainX + 156, y0 + 26, mainX + 156 + tw, y0 + 42, hov ? 0xFF3A3A3A : HOVER);
            String t = font.plainSubstrByWidth("+ vai para: " + targetPlaylist, tw - 8);
            text(g, t, mainX + 160, y0 + 30, tc());
        }

        // paginacao
        boolean hp = inside(mx, my, x0 + pw - 58, y0 + 8, 18, 16);
        boolean hn = inside(mx, my, x0 + pw - 28, y0 + 8, 18, 16);
        g.fill(x0 + pw - 58, y0 + 8, x0 + pw - 40, y0 + 24, hp ? 0xFF3A3A3A : HOVER);
        g.fill(x0 + pw - 28, y0 + 8, x0 + pw - 10, y0 + 24, hn ? 0xFF3A3A3A : HOVER);
        text(g, "<", x0 + pw - 52, y0 + 12, page > 0 ? tc() : DIM);
        text(g, ">", x0 + pw - 22, y0 + 12, page < maxPage ? tc() : DIM);
        String pg = (page + 1) + "/" + (maxPage + 1);
        text(g, pg, x0 + pw - 62 - font.width(pg), y0 + 12, DIM);
    }

    private void drawRows(GuiGraphics g, int mx, int my) {
        if (songs.isEmpty()) {
            if (filter != 0 && !(selName == null && p.getTracks().isEmpty())) {
                text(g, "Nenhuma música nesse filtro.", mainX + 10, listTop + 6, GRAY);
                return;
            }
            String m1 = selName == null
                    ? "Nenhuma música .ogg encontrada."
                    : "Essa playlist está vazia.";
            String m2 = selName == null
                    ? "Coloque os arquivos na pasta musicas do jogo."
                    : "Vá em \"Todas as músicas\" e clique no + das faixas.";
            text(g, font.plainSubstrByWidth(m1, mainW - 20), mainX + 10, listTop + 6, GRAY);
            text(g, font.plainSubstrByWidth(m2, mainW - 20), mainX + 10, listTop + 20, DIM);
            return;
        }
        Path now = p.getCurrentPath();
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= songs.size()) break;
            Path song = songs.get(idx);
            boolean playing = now != null && now.equals(song) && (p.isActive() || p.isLoading());
            int rx = mainX + 8;
            int ry = listTop + i * ROW_H;
            int rw = mainW - 16;
            boolean hov = inside(mx, my, rx, ry, rw, ROW_H - 2);
            if (hov) g.fill(rx, ry, rx + rw, ry + ROW_H - 2, HOVER);
            else if (playing) g.fill(rx, ry, rx + rw, ry + ROW_H - 2, (green() & 0x00FFFFFF) | 0x38000000);
            else g.fill(rx, ry, rx + rw, ry + ROW_H - 2, 0x70000000);
            g.fill(rx, ry + ROW_H - 2, rx + rw, ry + ROW_H - 1, 0x22FFFFFF);
            if (playing) g.fill(rx, ry, rx + 3, ry + ROW_H - 2, green());

            int ty = ry + (ROW_H - 2 - 8) / 2;
            String num = playing ? ">" : String.valueOf(idx + 1);
            text(g, num, rx + 6, ty, playing ? green() : DIM);

            String n = song.getFileName().toString();
            n = n.substring(0, n.length() - 4);
            boolean sp = isSped(song);
            n = fit(n, rw - (sp ? 84 : 62));
            if (sp) {
                int bx = rx + rw - 46;
                g.fill(bx, ty - 2, bx + 20, ty + 10, (green() & 0x00FFFFFF) | 0x50000000);
                text(g, "SU", bx + 4, ty, tc());
            }
            text(g, n, rx + 24, ty, playing ? green() : tc());

            boolean hovAct = inside(mx, my, rx + rw - 22, ry, 22, ROW_H - 2);
            String act = selName == null ? "+" : "x";
            int col = selName == null ? (hovAct ? greenHi() : green()) : (hovAct ? 0xFFFF8888 : RED);
            text(g, act, rx + rw - 14, ty, col);
        }

        if (System.currentTimeMillis() < statusUntil) {
            String s = font.plainSubstrByWidth(status, mainW - 20);
            text(g, s, mainX + 10, by - 12, statusError ? RED : green());
        }
    }

    private void drawBottom(GuiGraphics g, int mx, int my) {
        g.fill(x0, by, x0 + pw, y0 + ph, BAR);
        g.fill(x0, by, x0 + pw, by + 1, HOVER);

        // musica atual (esquerda)
        Path now = p.getCurrentPath();
        String title;
        if (p.isLoading()) title = "Carregando...";
        else if (now != null && p.isActive()) {
            title = now.getFileName().toString();
            title = title.substring(0, title.length() - 4);
        } else title = "Nada tocando";
        text(g, "Tocando agora", x0 + 10, by + 10, DIM);
        if (now != null && p.isActive() && !p.isPaused()) {
            long tm = System.currentTimeMillis();
            int ex = x0 + 10 + font.width("Tocando agora") + 6;
            for (int b = 0; b < 3; b++) {
                int bh = 2 + (int) (Math.abs(Math.sin(tm / 170.0 + b * 1.9)) * 6);
                g.fill(ex + b * 3, by + 18 - bh, ex + b * 3 + 2, by + 18, green());
            }
        }
        text(g, font.plainSubstrByWidth(title, 118), x0 + 10, by + 22, tc());
        if (!p.getError().isEmpty()) {
            text(g, font.plainSubstrByWidth(p.getError(), 118), x0 + 10, by + 36, RED);
        }

        // controles
        int gap = 3;
        int avail = ctrlW - 4 * gap;
        int[] w = {(int) (avail * 0.19), (int) (avail * 0.15), (int) (avail * 0.27), (int) (avail * 0.15), 0};
        w[4] = avail - w[0] - w[1] - w[2] - w[3];
        int cy = by + 10;
        int cx = ctrlX;
        button(g, mx, my, cx, cy, w[0], 18, "Mix", false, p.isShuffle());
        cx += w[0] + gap;
        button(g, mx, my, cx, cy, w[1], 18, "|<", false, false);
        cx += w[1] + gap;
        String pp = (p.isActive() && !p.isPaused()) ? "Pause" : "Play";
        button(g, mx, my, cx, cy, w[2], 18, pp, true, false);
        cx += w[2] + gap;
        button(g, mx, my, cx, cy, w[3], 18, ">|", false, false);
        cx += w[3] + gap;
        button(g, mx, my, cx, cy, w[4], 18, "Loop", false, p.isRepeat());

        // progresso
        float pos = p.getPositionSeconds();
        float len = p.getLengthSeconds();
        text(g, fmt(pos), ctrlX, by + 34, GRAY);
        String total = fmt(len);
        text(g, total, ctrlX + ctrlW - font.width(total), by + 34, GRAY);
        g.fill(seekX, by + 34, seekX + seekW, by + 44, BAR); // cobre o slider invisivel
        g.fill(seekX, by + 37, seekX + seekW, by + 41, 0xFF4D4D4D);
        float ratio = len > 0f ? Math.min(1f, pos / len) : 0f;
        int filled = (int) (seekW * ratio);
        boolean hovSeek = inside(mx, my, seekX, by + 34, seekW, 10);
        g.fill(seekX, by + 37, seekX + filled, by + 41, hovSeek ? greenHi() : green());
        g.fill(seekX + filled - 2, by + 35, seekX + filled + 2, by + 43, WHITE);

        // volume
        String vol = "Volume " + Math.round(p.getVolume() * 100) + "%";
        text(g, font.plainSubstrByWidth(vol, volW + 4), volX, by + 14, GRAY);
        g.fill(volX, by + 28, volX + volW, by + 38, BAR);
        g.fill(volX, by + 31, volX + volW, by + 35, 0xFF4D4D4D);
        int vf = (int) (volW * p.getVolume());
        boolean hovVol = inside(mx, my, volX, by + 28, volW, 10);
        g.fill(volX, by + 31, volX + vf, by + 35, hovVol ? greenHi() : green());
        g.fill(volX + vf - 2, by + 29, volX + vf + 2, by + 37, WHITE);
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h,
                        String label, boolean primary, boolean on) {
        boolean hov = inside(mx, my, x, y, w, h);
        int bg;
        int fg;
        if (primary) {
            bg = hov ? greenHi() : green();
            fg = onAccent();
        } else {
            bg = hov ? 0xFF3A3A3A : HOVER;
            fg = on ? green() : WHITE;
        }
        g.fill(x, y, x + w, y + h, bg);
        if (on) g.fill(x, y + h - 2, x + w, y + h, green());
        String l = font.plainSubstrByWidth(label, w - 2);
        text(g, l, x + (w - font.width(l)) / 2, y + (h - 8) / 2, fg);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String fmt(float sec) {
        int s = (int) sec;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---------------------------------------------------------------- sliders invisiveis

    private static class VolumeSlider extends AbstractSliderButton {
        VolumeSlider(int x, int y, int w, int h, double value) {
            super(x, y, w, h, Component.empty(), value);
        }

        @Override
        protected void updateMessage() {
        }

        @Override
        protected void applyValue() {
            MusicPlayer.INSTANCE.setVolume((float) value);
        }
    }

    private static class SeekSlider extends AbstractSliderButton {
        SeekSlider(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty(), 0.0);
        }

        @Override
        protected void updateMessage() {
        }

        @Override
        protected void applyValue() {
            MusicPlayer.INSTANCE.seek((float) value * MusicPlayer.INSTANCE.getLengthSeconds());
        }
    }
}

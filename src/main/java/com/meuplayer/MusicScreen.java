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
    private static String query = "";             // texto da busca
    private static boolean refocusSearch = false;
    private boolean pendingRebuild = false;
    private final float[] rowHov = new float[64];
    private long lastFrame = System.currentTimeMillis();
    private float frameDt = 0.016f;
    private boolean mouseDown = false;
    private int flashIdx = -1;
    private long flashAt = 0;
    private static long listAt = 0;
    private static String lastSig = "";
    private final boolean[] kHeld = new boolean[13];
    private boolean spaceHeld = false;
    private String prevQuery = "";
    private EditBox searchBox;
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
    private static final int[] SLEEP_MINS = {0, 15, 30, 60};
    private static final String[] SIZES = {"Pequeno", "Médio", "Grande"};
    private static final String[] TABS = {"Geral", "Visual", "Letras", "Extras", "Teclas", "Karaokê"};
    private static final String[] KEY_LABELS = {"Pausar", "Próxima", "Anterior", "Mix", "Loop", "Favoritar",
            "Aleatória", "Volume +", "Volume -", "Pág. anterior", "Pág. seguinte"};
    private static int settingsTab = 0;
    private int tabX[] = new int[6], tabW[] = new int[6];
    private int sTop, szX, szW;
    private static final String[] CHIPS = {"Todas", "Normais", "Speed Up / Grave"};

    private boolean settings = false;
    private boolean listening = false;
    private int listenWhich = 1; // 1 = abrir, 2 = pausar, 3 = proxima musica
    private final boolean[] heldAtStart = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static final String LBL_OPEN = "Tecla para abrir o menu:";
    private static final String LBL_PAUSE = "Tecla para pausar a música:";
    private static final String LBL_NEXT = "Tecla para a próxima música:";
    private int sKeyX, sKeyY, sKeyW, sSwX, sSwY, sThX, sThY, sThW, sThH;
    private static final int SW = 14, SW_GAP = 5, TH_GAP = 4, SW_PER = 10;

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
        super(Component.literal("Mod Música"));
        p.refresh();
        if (!Config.INSTANCE.tutorialDone) tut = 0;
    }

    // ---------------------------------------------------------------- tutorial

    private int tut = -1; // passo atual do tutorial (-1 = fechado)
    private static final int TUT_STEPS = 6;
    private static final String[] TUT_TITLE = {"Bem-vindo ao Mod Música!", "Suas playlists", "Lista de músicas",
            "Controles", "Configurações", "Pronto!"};

    private String tutText() {
        switch (tut) {
            case 0:
                return "Um tutorial rápido, em 6 passos, para você conhecer o mod. Dá para pular quando quiser.";
            case 1:
                return "Aqui ficam Todas as músicas, as Favoritas e as playlists que você criar em + Nova playlist. Apagou sem querer? Use Restaurar apagadas.";
            case 2:
                return "Clique em uma música para tocar. Use a busca e os filtros no topo para achar mais rápido, e o + para guardar a música numa playlist.";
            case 3:
                return "Aqui ficam Mix, anterior, pausa, próxima, Loop e o volume. A barra de progresso também dá para clicar.";
            case 4:
                return "Mude a cor do menu e das letras, o fundo, as teclas de atalho, o temporizador para dormir e o tamanho do menu.";
            default: {
                String k = "M";
                try {
                    if (MeuPlayerClient.OPEN_KEY != null) k = MeuPlayerClient.OPEN_KEY.getTranslatedKeyMessage().getString();
                } catch (Throwable ignored) {
                }
                return "Aperte " + k + " para abrir o menu quando quiser. Para rever este tutorial, vá em Configurações > Extras.";
            }
        }
    }

    /** {alvoX, alvoY, alvoW, alvoH (0 = sem alvo), caixaX, caixaY, caixaW, caixaH} */
    private int[] tutGeom() {
        int bw = Math.min(236, pw - 24);
        int lines = font.split(Component.literal(tutText()), bw - 20).size();
        int bh = 24 + lines * 10 + 30;
        int tx = 0, ty = 0, tw = 0, th = 0;
        int bx, byy;
        switch (tut) {
            case 1 -> {
                tx = x0 + 2; ty = y0 + 30; tw = SIDE_W - 4; th = by - y0 - 32;
                bx = mainX + 14; byy = y0 + 44;
            }
            case 2 -> {
                tx = mainX + 4; ty = y0 + 44; tw = mainW - 8; th = by - y0 - 46;
                bx = mainX + (mainW - bw) / 2; byy = listTop + 10;
            }
            case 3 -> {
                tx = x0 + 2; ty = by; tw = pw - 4; th = BOT_H - 2;
                bx = mainX + (mainW - bw) / 2; byy = by - bh - 12;
            }
            case 4 -> {
                tx = x0 + 2; ty = by - 66; tw = SIDE_W - 4; th = 20;
                bx = mainX + 14; byy = by - bh - 14;
            }
            default -> {
                bx = x0 + (pw - bw) / 2; byy = y0 + (ph - bh) / 2;
            }
        }
        return new int[]{tx, ty, tw, th, bx, byy, bw, bh};
    }

    private void tutFinish() {
        tut = -1;
        Config.INSTANCE.tutorialDone = true;
        Config.INSTANCE.save();
        rebuildWidgets();
    }

    private void tutWidgets() {
        int[] gm = tutGeom();
        int bx = gm[4], byy = gm[5], bw = gm[6], bh = gm[7];
        int btnY = byy + bh - 22;
        int nextW = 64, backW = 52, skipW = 46;
        int nx = bx + bw - 10 - nextW;
        ghost(nx, btnY, nextW, 16, () -> {
            if (tut >= TUT_STEPS - 1) {
                tutFinish();
            } else {
                tut++;
                rebuildWidgets();
            }
        });
        if (tut > 0) {
            ghost(nx - 4 - backW, btnY, backW, 16, () -> {
                tut--;
                rebuildWidgets();
            });
        }
        if (tut < TUT_STEPS - 1) ghost(bx + 10, btnY, skipW, 16, this::tutFinish);
        // bloqueia cliques no resto do menu enquanto o tutorial esta aberto
        ghost(x0, y0, pw, ph, () -> { });
    }

    private void drawTutorial(GuiGraphics g, int mx, int my) {
        int[] gm = tutGeom();
        int tx = gm[0], ty = gm[1], tw = gm[2], th = gm[3], bx = gm[4], byy = gm[5], bw = gm[6], bh = gm[7];
        int dim = 0xB4000000;
        if (tw > 0) {
            g.fill(x0, y0, x0 + pw, ty, dim);
            g.fill(x0, ty + th, x0 + pw, y0 + ph, dim);
            g.fill(x0, ty, tx, ty + th, dim);
            g.fill(tx + tw, ty, x0 + pw, ty + th, dim);
            int c = green();
            g.fill(tx, ty, tx + tw, ty + 1, c);
            g.fill(tx, ty + th - 1, tx + tw, ty + th, c);
            g.fill(tx, ty, tx + 1, ty + th, c);
            g.fill(tx + tw - 1, ty, tx + tw, ty + th, c);
        } else {
            g.fill(x0, y0, x0 + pw, y0 + ph, dim);
        }
        rfill(g, bx - 1, byy - 1, bx + bw + 1, byy + bh + 1, green());
        rfill(g, bx, byy, bx + bw, byy + bh, 0xFF181818);
        g.fill(bx + 1, byy + 1, bx + bw - 1, byy + 3, green());
        g.drawString(font, Component.literal(TUT_TITLE[tut]).withStyle(ChatFormatting.BOLD), bx + 10, byy + 8, green());
        String stp = (tut + 1) + "/" + TUT_STEPS;
        g.drawString(font, stp, bx + bw - 10 - font.width(stp), byy + 8, DIM);
        int ly = byy + 22;
        for (net.minecraft.util.FormattedCharSequence line : font.split(Component.literal(tutText()), bw - 20)) {
            g.drawString(font, line, bx + 10, ly, 0xFFE8E8E8);
            ly += 10;
        }
        int btnY = byy + bh - 22;
        int nextW = 64, backW = 52, skipW = 46;
        int nx = bx + bw - 10 - nextW;
        boolean last = tut >= TUT_STEPS - 1;
        boolean hn = inside(mx, my, nx, btnY, nextW, 16);
        rfill(g, nx, btnY, nx + nextW, btnY + 16, hn ? greenHi() : green());
        String nl = last ? "Começar" : "Próximo";
        g.drawString(font, nl, nx + (nextW - font.width(nl)) / 2, btnY + 4, onAccent());
        if (tut > 0) {
            int bkx = nx - 4 - backW;
            boolean hb = inside(mx, my, bkx, btnY, backW, 16);
            rfill(g, bkx, btnY, bkx + backW, btnY + 16, hb ? 0xFF404040 : HOVER);
            g.drawString(font, "Voltar", bkx + (backW - font.width("Voltar")) / 2, btnY + 4, WHITE);
        }
        if (!last) {
            boolean hs = inside(mx, my, bx + 10, btnY, skipW, 16);
            rfill(g, bx + 10, btnY, bx + 10 + skipW, btnY + 16, hs ? 0xFF404040 : HOVER);
            g.drawString(font, "Pular", bx + 10 + (skipW - font.width("Pular")) / 2, btnY + 4, GRAY);
        }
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
        listTop = y0 + 82;
        perPage = Math.max(1, (by - 16 - listTop) / ROW_H);

        String sig = selName + "|" + filter + "|" + Config.INSTANCE.sort + "|" + page + "|" + settings;
        if (!sig.equals(lastSig)) {
            lastSig = sig;
            listAt = System.currentTimeMillis();
        }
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

        if (tut >= 0) tutWidgets();

        // ---- barra lateral
        int entries = 1 + names.size();
        int maxSide = Math.max(1, (by - 92 - (y0 + 34)) / SIDE_ROW);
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
        ghost(x0, by - 88, SIDE_W, 20, () -> {
            List<String> back = pl.restore();
            if (back.isEmpty()) {
                setStatus("Nenhuma playlist para restaurar", true);
            } else {
                settings = false;
                listening = false;
                selName = back.get(0);
                page = 0;
                setStatus("Restaurada: " + String.join(", ", back), false);
            }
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
                setStatus("Playlist apagada. Use \"Restaurar apagadas\" para trazer de volta", false);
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

        // ---- busca por nome
        if (!query.isEmpty()) {
            String cnt0 = songs.size() + (songs.size() == 1 ? " música" : " músicas");
            ghost(mainX + 10 + mainW - 20 - 8 - font.width(cnt0) - 16, y0 + 64, 14, 14, () -> {
                query = "";
                page = 0;
                rebuildWidgets();
            });
        }
        searchBox = new EditBox(font, mainX + 10, y0 + 64, mainW - 20, 14, Component.empty());
        searchBox.setMaxLength(40);
        searchBox.setValue(query);
        searchBox.setResponder(v -> {
            if (v.equals(query)) return;
            query = v;
            page = 0;
            refocusSearch = true;
            pendingRebuild = true;
        });
        addWidget(searchBox);
        if (refocusSearch) {
            setFocused(searchBox);
            searchBox.setFocused(true);
            refocusSearch = false;
        }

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
        if (volW > 70) ghost(volX + volW - 52, by + 9, 52, 14, p::cycleSleep);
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

        String title = "Mod Música";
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
        rfill(g, aX, authBtnY(), aX + aW, authBtnY() + 20, hb ? greenHi() : green());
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

    private String mkName(int i) {
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(Config.INSTANCE.key(i)).getDisplayName().getString();
        } catch (Throwable t) {
            return "?";
        }
    }

    private String keyName(int which) {
        if (listening && listenWhich == which) return "Aperte uma tecla...";
        KeyMapping k = which == 1 ? MeuPlayerClient.OPEN_KEY : which == 2 ? MeuPlayerClient.PAUSE_KEY : MeuPlayerClient.NEXT_KEY;
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    private void settingsLayout() {
        int tx = mainX + 10;
        for (int i = 0; i < 6; i++) {
            tabX[i] = tx;
            tabW[i] = font.width(TABS[i]) + 12;
            tx += tabW[i] + 4;
        }
        sTop = y0 + 48;
        // aba Geral
        sKeyY = sTop;
        sKeyX = mainX + 10 + Math.max(font.width(LBL_NEXT), Math.max(font.width(LBL_OPEN), font.width(LBL_PAUSE))) + 8;
        sKeyW = font.width("Aperte uma tecla...") + 16;
        szW = Math.min(78, (mainW - 20 - 8) / 3);
        szX = mainX + 10;
        sAccY = by - 24;
        // aba Visual
        sSwX = mainX + 10;
        sSwY = sTop + 12;
        sCols = mainW >= 400 ? 7 : 5;
        sThW = (mainW - 16 - (sCols - 1) * TH_GAP) / sCols;
        sThY = sSwY + 46;
        int rows = (Config.BG_COUNT + sCols) / sCols;
        int availH = by - 8 - sThY;
        sThH = Math.max(14, Math.min(sThW * 5 / 8, (availH - (rows - 1) * TH_GAP) / rows));
        sThX = mainX + 8;
    }

    private void settingsWidgets() {
        settingsLayout();
        for (int i = 0; i < 6; i++) {
            final int fi = i;
            ghost(tabX[i], y0 + 28, tabW[i], 14, () -> {
                settingsTab = fi;
                listening = false;
                rebuildWidgets();
            });
        }
        if (settingsTab == 0) {
            for (int w = 1; w <= 3; w++) {
                final int fw = w;
                ghost(sKeyX, sKeyY + (w - 1) * 20, sKeyW, 16, () -> {
                    listening = !(listening && listenWhich == fw);
                    listenWhich = fw;
                    if (listening) captureHeld();
                });
            }
            for (int i = 0; i < 3; i++) {
                final int fi = i;
                ghost(szX + i * (szW + 4), sTop + 80, szW, 16, () -> {
                    Config.INSTANCE.size = fi;
                    Config.INSTANCE.save();
                    rebuildWidgets();
                });
            }
            ghost(mainX + 10, sTop + 104, 160, 16, () -> {
                Config.INSTANCE.welcome = !Config.INSTANCE.welcome;
                Config.INSTANCE.save();
            });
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
                ghost(sSwX + (i % SW_PER) * (SW + SW_GAP), sSwY + (i / SW_PER) * (SW + SW_GAP), SW, SW, () -> {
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
        } else if (settingsTab == 5) {
            ghost(mainX + 10, sTop, 170, 16, () -> {
                Config.INSTANCE.lyrics = !Config.INSTANCE.lyrics;
                Config.INSTANCE.save();
                if (Config.INSTANCE.lyrics) Lyrics.INSTANCE.refetchIfNeeded();
            });
            ghost(mainX + 186, sTop, mainW - 196, 16, () -> {
                Config.INSTANCE.lyricsMenu = !Config.INSTANCE.lyricsMenu;
                Config.INSTANCE.save();
                if (Config.INSTANCE.lyricsMenu) Lyrics.INSTANCE.refetchIfNeeded();
            });
            ghost(mainX + 10, sTop + 20, 170, 16, () -> {
                Config.INSTANCE.lyricsPos = (Config.INSTANCE.lyricsPos + 1) % 3;
                Config.INSTANCE.save();
            });
            ghost(mainX + 186, sTop + 20, mainW - 196, 16, () -> {
                Lyrics.INSTANCE.refetch();
                setStatus("Buscando a letra de novo...", false);
            });
            ghost(mainX + 10, sTop + 56, 30, 16, () -> {
                Config.INSTANCE.lyricsOffsetMs = Math.max(-10000, Config.INSTANCE.lyricsOffsetMs - 250);
                Config.INSTANCE.save();
            });
            ghost(mainX + 120, sTop + 56, 30, 16, () -> {
                Config.INSTANCE.lyricsOffsetMs = Math.min(10000, Config.INSTANCE.lyricsOffsetMs + 250);
                Config.INSTANCE.save();
            });
            ghost(mainX + 156, sTop + 56, 50, 16, () -> {
                Config.INSTANCE.lyricsOffsetMs = 0;
                Config.INSTANCE.save();
            });
        } else if (settingsTab == 4) {
            int colW = (mainW - 20 - 8) / 2;
            for (int i = 0; i < 11; i++) {
                final int fi = i;
                int cx = mainX + 10 + (i % 2) * (colW + 8), cy = sTop + 14 + (i / 2) * 20;
                ghost(cx + colW - 52, cy, 52, 16, () -> {
                    listening = !(listening && listenWhich == 100 + fi);
                    listenWhich = 100 + fi;
                    if (listening) captureHeld();
                });
            }
            ghost(mainX + 10, sTop + 138, 150, 16, () -> {
                Config.INSTANCE.mkeys = Config.defaultKeys();
                Config.INSTANCE.save();
                rebuildWidgets();
            });
        } else if (settingsTab == 3) {
            int bw = (mainW - 20 - 3 * 4) / 4;
            for (int i = 0; i < 4; i++) {
                final int mins = SLEEP_MINS[i];
                ghost(mainX + 10 + i * (bw + 4), sTop + 12, bw, 16, () -> p.setSleepMinutes(mins));
            }
            ghost(mainX + 10, sTop + 88, 170, 16, () -> {
                Config.INSTANCE.toast = !Config.INSTANCE.toast;
                Config.INSTANCE.save();
            });
            ghost(mainX + 186, sTop + 88, mainW - 196, 16, () -> {
                Config.INSTANCE.autoplay = !Config.INSTANCE.autoplay;
                Config.INSTANCE.save();
            });
            ghost(mainX + 186, sTop + 108, mainW - 196, 16, () -> {
                tut = 0;
                settings = false;
                rebuildWidgets();
            });
            ghost(mainX + 10, sTop + 108, 170, 16, () -> {
                if (p.playLast()) setStatus("Continuando a última música", false);
                else setStatus("Ainda não há última música", true);
            });
            ghost(mainX + 186, sTop + 52, mainW - 196, 16, () -> {
                Config.INSTANCE.indep = !Config.INSTANCE.indep;
                Config.INSTANCE.save();
                setStatus("Vale a partir da próxima música", false);
            });
            ghost(mainX + 10, sTop + 52, 170, 16, () -> {
                p.setShuffle(true);
                if (!p.getTracks().isEmpty()) {
                    List<Path> all = new ArrayList<>(p.getTracks());
                    p.playQueue(all, new java.util.Random().nextInt(all.size()));
                }
                settings = false;
                rebuildWidgets();
            });
        } else {
            for (int i = 0; i < Config.TEXT_COLORS.length; i++) {
                final int fi = i;
                ghost(sSwX + (i % SW_PER) * (SW + SW_GAP), sSwY + (i / SW_PER) * (SW + SW_GAP), SW, SW, () -> {
                    Config.INSTANCE.textColor = fi;
                    Config.INSTANCE.save();
                });
            }
            ghost(sSwX, sTop + 56, 120, 16, () -> {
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
            if (listenWhich >= 100) {
                Config.INSTANCE.setKey(listenWhich - 100, k);
                listening = false;
                rebuildWidgets();
                return;
            }
            KeyMapping km = listenWhich == 2 ? MeuPlayerClient.PAUSE_KEY : listenWhich == 3 ? MeuPlayerClient.NEXT_KEY : MeuPlayerClient.OPEN_KEY;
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

    private static final java.text.Collator COLLATOR = java.text.Collator.getInstance(new java.util.Locale("pt", "BR"));

    private List<Path> currentSongs() {
        List<Path> base;
        if (selName == null) {
            base = p.getTracks();
        } else {
            Map<String, Path> byName = new HashMap<>();
            for (Path t : p.getTracks()) byName.put(t.getFileName().toString(), t);
            for (Path t : p.getExclusiveTracks()) byName.put(t.getFileName().toString(), t);
            base = new ArrayList<>();
            for (String f : pl.songs(selName)) {
                Path t = byName.get(f);
                if (t != null) base.add(t);
            }
        }
        List<Path> out = new ArrayList<>();
        String[] terms = norm(query).trim().split("\\s+");
        for (Path t : base) {
            if (!(filter == 0 || isSped(t) == (filter == 2))) continue;
            if (!query.isBlank()) {
                String n = norm(t.getFileName().toString());
                boolean ok = true;
                for (String w : terms) if (!w.isEmpty() && !n.contains(w)) { ok = false; break; }
                if (!ok) continue;
            }
            out.add(t);
        }
        int so = Config.INSTANCE.sort;
        if (so == 0 || so == 1 || selName == null) {
            final java.text.Collator col = COLLATOR;
            final boolean desc = so == 1;
            out.sort((a, b) -> {
                int r = col.compare(a.getFileName().toString(), b.getFileName().toString());
                return desc ? -r : r;
            });
        }
        return out;
    }

    private static String norm(String x) {
        String n = java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public void removed() {
        // lembra volume, Mix e Loop para a proxima vez
        Config.INSTANCE.volume = p.getVolume();
        Config.INSTANCE.shuffle = p.isShuffle();
        Config.INSTANCE.repeat = p.isRepeat();
        Config.INSTANCE.save();
        super.removed();
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >> sh) & 255, cb = (b >> sh) & 255;
            r |= ((int) (ca + (cb - ca) * t)) << sh;
        }
        return r;
    }

    /**
     * Reforco da busca: se a tecla de espaco foi apertada com a busca ativa e o jogo nao
     * entregou o caractere, o espaco e inserido aqui.
     */
    private void pollSpace() {
        boolean down = GLFW.glfwGetKey(GLFW.glfwGetCurrentContext(), GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS;
        boolean edge = down && !spaceHeld;
        spaceHeld = down;
        boolean arrived = query.length() > prevQuery.length() && query.endsWith(" ");
        if (edge && !arrived && searchBox != null && searchBox.isFocused()) {
            String nq = query + " ";
            searchBox.setValue(nq);
            if (!query.equals(nq)) {
                query = nq;
                page = 0;
                refocusSearch = true;
                pendingRebuild = true;
            }
        }
        prevQuery = query;
    }

    /** Atalhos do teclado dentro do menu (so quando a busca nao esta ativa). */
    private void pollShortcuts() {
        long win = GLFW.glfwGetCurrentContext();
        Config cf = Config.INSTANCE;
        int[] keys = {cf.key(0), cf.key(1), cf.key(2), cf.key(9), cf.key(10),
                cf.key(3), cf.key(4), cf.key(5), cf.key(6),
                cf.key(7), cf.key(8), GLFW.GLFW_KEY_KP_ADD, GLFW.GLFW_KEY_KP_SUBTRACT};
        boolean typing = searchBox != null && searchBox.isFocused();
        for (int i = 0; i < keys.length; i++) {
            boolean down = GLFW.glfwGetKey(win, keys[i]) == GLFW.GLFW_PRESS;
            boolean edge = down && !kHeld[i];
            kHeld[i] = down;
            if (!edge || typing) continue;
            switch (i) {
                case 0 -> { if (p.isActive()) p.togglePause(); else playFrom(0); }
                case 1 -> p.next();
                case 2 -> p.previous();
                case 3 -> { if (page > 0) { page--; rebuildWidgets(); } }
                case 4 -> { if (page < maxPage) { page++; rebuildWidgets(); } }
                case 5 -> {
                    p.setShuffle(!p.isShuffle());
                    setStatus("Mix " + (p.isShuffle() ? "ligado" : "desligado"), false);
                }
                case 6 -> {
                    p.setRepeat(!p.isRepeat());
                    setStatus("Loop " + (p.isRepeat() ? "ligado" : "desligado"), false);
                }
                case 7 -> {
                    Path cp = p.getCurrentPath();
                    if (cp == null) setStatus("Nada tocando para favoritar", true);
                    else if (Playlists.INSTANCE.add("Favoritas", cp.getFileName().toString()))
                        setStatus("Adicionada às Favoritas", false);
                    else setStatus("Já está nas Favoritas", false);
                }
                case 8 -> p.playRandom();
                case 9, 11 -> {
                    p.setVolume(p.getVolume() + 0.05f);
                    setStatus("Volume " + Math.round(p.getVolume() * 100) + "%", false);
                }
                default -> {
                    p.setVolume(p.getVolume() - 0.05f);
                    setStatus("Volume " + Math.round(p.getVolume() * 100) + "%", false);
                }
            }
        }
    }

    private void playFrom(int idx) {
        flashIdx = idx;
        flashAt = System.currentTimeMillis();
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

    // ---------------------------------------------------------------- visual (capas, cantos, brilho)

    private final long openAt = System.currentTimeMillis();
    private static final int INTRO_MS = 2400;

    private static int withAlpha(int rgb, float a) {
        int al = Math.max(0, Math.min(255, (int) (a * 255)));
        return (al << 24) | (rgb & 0x00FFFFFF);
    }

    /** Tela de boas-vindas que aparece quando a tecla de abrir o menu e apertada. */
    private void drawIntro(GuiGraphics g, long dt) {
        float out = dt < 1700 ? 1f : 1f - Math.min(1f, (dt - 1700) / 700f);
        int cx = x0 + pw / 2, cy = y0 + ph / 2;
        // fundo escuro cobrindo o painel
        g.fill(x0 - 4, y0 - 4, x0 + pw + 4, y0 + ph + 4, withAlpha(0x0A0A0A, 0.97f * out));
        g.fillGradient(x0, cy - 70, x0 + pw, cy + 10, withAlpha(green(), 0.0f), withAlpha(green(), 0.22f * out));
        g.fillGradient(x0, cy + 10, x0 + pw, cy + 70, withAlpha(green(), 0.22f * out), withAlpha(green(), 0.0f));

        float ta = Math.min(1f, Math.max(0f, (dt - 250) / 450f)) * out;
        float rise = (1f - Math.min(1f, Math.max(0f, (dt - 250) / 450f))) * 8f;

        // logo
        int ly = cy - 52 - (int) rise;
        if (ta > 0.03f) {
            rfill(g, cx - 14, ly, cx + 14, ly + 28, withAlpha(green(), ta));
            long tm = System.currentTimeMillis();
            for (int b = 0; b < 4; b++) {
                int bh = 5 + (int) (Math.abs(Math.sin(tm / 190.0 + b * 1.4)) * 13);
                g.fill(cx - 9 + b * 5, ly + 23 - bh, cx - 6 + b * 5, ly + 23, withAlpha(onAccent(), ta));
            }
        }
        // titulo
        String t = "Bem-vindo, meu nobre";
        int tw = (int) (font.width(t) * 1.08f);
        if (ta > 0.05f) {
            g.drawString(font, Component.literal(t).withStyle(ChatFormatting.BOLD),
                    cx - tw / 2, cy - 14 - (int) rise, withAlpha(tc(), ta));
        }
        // linha que cresce
        float la = Math.min(1f, Math.max(0f, (dt - 450) / 650f));
        int lw = (int) (tw * la);
        g.fill(cx - lw / 2, cy + 2, cx + lw / 2, cy + 4, withAlpha(green(), out));
        // subtitulos
        float sa = Math.min(1f, Math.max(0f, (dt - 800) / 450f)) * out;
        if (sa > 0.05f) {
            String s1 = "Mod Música";
            g.drawString(font, s1, cx - font.width(s1) / 2, cy + 12, withAlpha(0xA8A8A8, sa));
            String who = Accounts.INSTANCE.currentName();
            if (who != null) {
                String s2 = "@" + who;
                g.drawString(font, s2, cx - font.width(s2) / 2, cy + 24, withAlpha(green(), sa));
            }
        }
    }

    /** Retangulo com cantinhos cortados (visual arredondado). */
    private static void rfill(GuiGraphics g, int x, int y, int x2, int y2, int c) {
        if (x2 - x < 3 || y2 - y < 3) {
            g.fill(x, y, x2, y2, c);
            return;
        }
        g.fill(x + 1, y, x2 - 1, y2, c);
        g.fill(x, y + 1, x2, y2 - 1, c);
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

    /** "Capa" de cada musica: degrade colorido sempre igual para o mesmo nome, com a inicial. */
    private void cover(GuiGraphics g, String name, int x, int y, int sz) {
        float h = (name.hashCode() & 0x7fffffff) % 360;
        g.fillGradient(x, y, x + sz, y + sz, hsv(h, 0.62f, 0.95f), hsv((h + 55) % 360, 0.80f, 0.50f));
        g.fill(x, y, x + 1, y + 1, 0x66000000);
        g.fill(x + sz - 1, y, x + sz, y + 1, 0x66000000);
        g.fill(x, y + sz - 1, x + 1, y + sz, 0x66000000);
        g.fill(x + sz - 1, y + sz - 1, x + sz, y + sz, 0x66000000);
        String L = "";
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (Character.isLetter(ch)) {
                L = String.valueOf(Character.toUpperCase(ch));
                break;
            }
        }
        if (!L.isEmpty() && sz >= 14) g.drawString(font, L, x + (sz - font.width(L)) / 2, y + (sz - 8) / 2, 0xFFFFFFFF);
    }

    private void eqBars(GuiGraphics g, int x, int base, int maxH, int c) {
        long tm = System.currentTimeMillis();
        for (int b = 0; b < 3; b++) {
            int bh = 2 + (int) (Math.abs(Math.sin(tm / 170.0 + b * 1.9)) * (maxH - 2));
            g.fill(x + b * 3, base - bh, x + b * 3 + 2, base, c);
        }
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (pendingRebuild) {
            pendingRebuild = false;
            // Nao usa rebuildWidgets(): nas versoes novas ele tira o foco da busca (foco vai para o
            // primeiro botao quando a ultima entrada foi do teclado) e era preciso clicar a cada letra.
            clearWidgets();
            init();
        }
        super.render(g, mx, my, delta); // desenha o fundo; os botoes ficam cobertos abaixo
        long nowMs = System.currentTimeMillis();
        frameDt = Math.min(0.1f, (nowMs - lastFrame) / 1000f);
        lastFrame = nowMs;
        mouseDown = GLFW.glfwGetMouseButton(GLFW.glfwGetCurrentContext(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (listening) pollKey();
        else if (!Accounts.INSTANCE.needsAuth() && !settings && tut < 0) pollShortcuts();
        if (!Accounts.INSTANCE.needsAuth() && !settings) pollSpace();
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
        g.fillGradient(x0, y0 + 3, x0 + pw, y0 + 44, (green() & 0x00FFFFFF) | 0x48000000, green() & 0x00FFFFFF);
        // brilho que passeia pela barra de cima
        int shx = x0 + (int) ((System.currentTimeMillis() / 14) % (pw + 120)) - 60;
        for (int k = 0; k < 3; k++) {
            int a = Math.max(x0, shx - 20 + k * 14), b = Math.min(x0 + pw, shx + 20 - k * 14);
            if (a < b) g.fill(a, y0, b, y0 + 3, (0x30 + k * 0x20) << 24 | 0xFFFFFF);
        }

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
        long dt = System.currentTimeMillis() - openAt;
        if (Config.INSTANCE.welcome) {
            if (dt < INTRO_MS) drawIntro(g, dt);
        } else if (dt < 260) {
            g.fill(x0 - 4, y0 - 4, x0 + pw + 4, y0 + ph + 4, ((int) (255 * (1 - dt / 260.0)) & 255) << 24);
        }
        if (tut >= 0 && !Accounts.INSTANCE.needsAuth() && (!Config.INSTANCE.welcome || dt >= INTRO_MS)) {
            drawTutorial(g, mx, my);
        }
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
        // logo + nome
        rfill(g, x0 + 10, y0 + 8, x0 + 22, y0 + 20, green());
        g.fill(x0 + 13, y0 + 13, x0 + 14, y0 + 17, onAccent());
        g.fill(x0 + 15, y0 + 11, x0 + 16, y0 + 17, onAccent());
        g.fill(x0 + 17, y0 + 14, x0 + 18, y0 + 17, onAccent());
        g.fill(x0 + 19, y0 + 12, x0 + 20, y0 + 17, onAccent());
        g.drawString(font, Component.literal("Mod Música").withStyle(ChatFormatting.BOLD), x0 + 27, y0 + 10, green());

        String who = Accounts.INSTANCE.currentName();
        String ini = who == null ? "?" : who.substring(0, 1).toUpperCase();
        g.fillGradient(x0 + 10, y0 + 22, x0 + 19, y0 + 31, greenHi(), green());
        g.drawString(font, ini, x0 + 12, y0 + 22, onAccent());
        g.drawString(font, who == null ? "convidado" : "@" + font.plainSubstrByWidth(who, SIDE_W - 40), x0 + 23, y0 + 22, DIM);

        g.fill(x0 + 10, y0 + 33, x0 + SIDE_W - 10, y0 + 34, 0x22FFFFFF);

        int entries = 1 + names.size();
        int maxSide = Math.max(1, (by - 92 - (y0 + 34)) / SIDE_ROW);
        for (int i = 0; i < Math.min(entries, maxSide); i++) {
            String nm = i == 0 ? null : names.get(i - 1);
            boolean sel = !settings && ((nm == null && selName == null) || (nm != null && nm.equals(selName)));
            int y = y0 + 34 + i * SIDE_ROW;
            boolean hov = inside(mx, my, x0, y, SIDE_W, SIDE_ROW);
            if (sel) {
                g.fill(x0, y, x0 + SIDE_W, y + SIDE_ROW, (green() & 0x00FFFFFF) | 0x30000000);
                g.fill(x0, y, x0 + 3, y + SIDE_ROW, green());
            } else if (hov) {
                g.fill(x0, y, x0 + SIDE_W, y + SIDE_ROW, 0x30FFFFFF);
            }
            if (nm == null) {
                g.fillGradient(x0 + 10, y + 5, x0 + 20, y + 15, greenHi(), green());
                g.fill(x0 + 13, y + 8, x0 + 14, y + 12, onAccent());
                g.fill(x0 + 16, y + 8, x0 + 17, y + 12, onAccent());
            } else {
                cover(g, nm, x0 + 10, y + 5, 10);
            }
            String label = i == 0 ? "Todas as músicas" : nm;
            label = fit(label, SIDE_W - 38);
            text(g, label, x0 + 26, y + 6, sel || hov ? tc() : GRAY);
        }

        // nova playlist
        boolean hovNew = inside(mx, my, x0, by - 22, SIDE_W, 20);
        rfill(g, x0 + 8, by - 20, x0 + SIDE_W - 8, by - 4, hovNew ? (green() & 0x00FFFFFF) | 0x55000000 : (green() & 0x00FFFFFF) | 0x22000000);
        text(g, "+ Nova playlist", x0 + 14, by - 16, hovNew ? greenHi() : green());

        boolean hovRes = inside(mx, my, x0, by - 88, SIDE_W, 20);
        if (hovRes) g.fill(x0, by - 88, x0 + SIDE_W, by - 68, 0x30FFFFFF);
        rfill(g, x0 + 10, by - 83, x0 + 20, by - 73, 0xFF3A3A3A);
        g.fill(x0 + 13, by - 80, x0 + 17, by - 76, green());
        text(g, "Restaurar apagadas", x0 + 26, by - 82, hovRes ? tc() : GRAY);

        boolean hovSet = inside(mx, my, x0, by - 66, SIDE_W, 20);
        if (settings) {
            g.fill(x0, by - 66, x0 + SIDE_W, by - 46, (green() & 0x00FFFFFF) | 0x30000000);
            g.fill(x0, by - 66, x0 + 3, by - 46, green());
        } else if (hovSet) {
            g.fill(x0, by - 66, x0 + SIDE_W, by - 46, 0x30FFFFFF);
        }
        text(g, "Configurações", x0 + 26, by - 60, settings || hovSet ? tc() : GRAY);
        rfill(g, x0 + 10, by - 61, x0 + 20, by - 51, settings ? green() : 0xFF3A3A3A);
        g.fill(x0 + 13, by - 58, x0 + 17, by - 54, onAccent());

        if (selName != null && !settings) {
            boolean hovDel = inside(mx, my, x0, by - 44, SIDE_W, 20);
            if (hovDel) g.fill(x0, by - 44, x0 + SIDE_W, by - 24, 0x30FF5555);
            text(g, "x Excluir playlist", x0 + 10, by - 38, hovDel ? 0xFFFF8888 : RED);
        }
    }

    private void drawSettings(GuiGraphics g, int mx, int my) {
        settingsLayout();
        g.drawString(font, Component.literal("Configurações").withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, WHITE);

        // abas
        for (int i = 0; i < 6; i++) {
            boolean on = settingsTab == i;
            boolean hv = inside(mx, my, tabX[i], y0 + 28, tabW[i], 14);
            rfill(g, tabX[i], y0 + 28, tabX[i] + tabW[i], y0 + 42, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
            g.drawString(font, TABS[i], tabX[i] + 6, y0 + 31, on ? onAccent() : WHITE);
        }

        if (settingsTab == 0) {
            for (int w = 1; w <= 3; w++) {
                int ky = sKeyY + (w - 1) * 20;
                text(g, w == 1 ? LBL_OPEN : w == 2 ? LBL_PAUSE : LBL_NEXT, mainX + 10, ky + 4, GRAY);
                boolean hk = inside(mx, my, sKeyX, ky, sKeyW, 16);
                boolean on = listening && listenWhich == w;
                rfill(g, sKeyX, ky, sKeyX + sKeyW, ky + 16, on ? green() : (hk ? 0xFF3A3A3A : HOVER));
                String kn = keyName(w);
                text(g, kn, sKeyX + (sKeyW - font.width(kn)) / 2, ky + 4, on ? onAccent() : tc());
            }
            text(g, "Tamanho do menu", mainX + 10, sTop + 68, GRAY);
            for (int i = 0; i < 3; i++) {
                int x = szX + i * (szW + 4);
                boolean on = Config.INSTANCE.size == i;
                boolean hv = inside(mx, my, x, sTop + 80, szW, 16);
                rfill(g, x, sTop + 80, x + szW, sTop + 96, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
                g.drawString(font, SIZES[i], x + (szW - font.width(SIZES[i])) / 2, sTop + 84, on ? onAccent() : WHITE);
            }
            boolean hw = inside(mx, my, mainX + 10, sTop + 104, 160, 16);
            rfill(g, mainX + 10, sTop + 104, mainX + 170, sTop + 120, hw ? 0xFF404040 : HOVER);
            String wl = "Boas-vindas: " + (Config.INSTANCE.welcome ? "ligada" : "desligada");
            g.drawString(font, wl, mainX + 10 + (160 - font.width(wl)) / 2, sTop + 108, Config.INSTANCE.welcome ? green() : WHITE);
            String u = Accounts.INSTANCE.currentName();
            String acc = u == null ? "Conta: convidado" : "Conta: @" + u;
            text(g, font.plainSubstrByWidth(acc, mainW - 130), mainX + 10, sAccY + 4, GRAY);
            boolean ha = inside(mx, my, mainX + mainW - 112, sAccY, 102, 16);
            rfill(g, mainX + mainW - 112, sAccY, mainX + mainW - 10, sAccY + 16, ha ? 0xFF3A3A3A : HOVER);
            String al = u == null ? "Entrar / criar" : "Sair da conta";
            g.drawString(font, al, mainX + mainW - 112 + (102 - font.width(al)) / 2, sAccY + 4, u == null ? green() : 0xFFFF8888);
        } else if (settingsTab == 1) {
            text(g, "Cor do menu", mainX + 10, sTop, GRAY);
            for (int i = 0; i < Config.ACCENTS.length; i++) {
                int x = sSwX + (i % SW_PER) * (SW + SW_GAP), y = sSwY + (i / SW_PER) * (SW + SW_GAP);
                if (i == Config.INSTANCE.accent) g.fill(x - 2, y - 2, x + SW + 2, y + SW + 2, WHITE);
                g.fill(x, y, x + SW, y + SW, Config.ACCENTS[i]);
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
        } else if (settingsTab == 2) {
            text(g, "Cor das letras", mainX + 10, sTop, GRAY);
            for (int i = 0; i < Config.TEXT_COLORS.length; i++) {
                int x = sSwX + (i % SW_PER) * (SW + SW_GAP), y = sSwY + (i / SW_PER) * (SW + SW_GAP);
                if (i == Config.INSTANCE.textColor) g.fill(x - 2, y - 2, x + SW + 2, y + SW + 2, green());
                g.fill(x, y, x + SW, y + SW, Config.TEXT_COLORS[i]);
            }
            boolean hb = inside(mx, my, sSwX, sTop + 56, 120, 16);
            rfill(g, sSwX, sTop + 56, sSwX + 120, sTop + 72, hb ? 0xFF3A3A3A : HOVER);
            String bl = "Negrito: " + (Config.INSTANCE.bold ? "ligado" : "desligado");
            g.drawString(font, bl, sSwX + (120 - font.width(bl)) / 2, sTop + 60, Config.INSTANCE.bold ? green() : WHITE);
            text(g, "Exemplo:", mainX + 10, sTop + 82, GRAY);
            text(g, "Comedinha ficou bravo 2 Grave Speed Up", mainX + 10, sTop + 96, tc());
            text(g, "Tocando agora - Os Barões da Pisadinha", mainX + 10, sTop + 110, tc());
        } else if (settingsTab == 5) {
            Config cf = Config.INSTANCE;
            if (Lyrics.realMod()) {
                text(g, "By Trk Mod detectado!", mainX + 10, sTop, green());
                text(g, fit("A letra agora é a do By Trk Mod,", mainW - 20), mainX + 10, sTop + 18, tc());
                text(g, fit("com o menu dele (Mod Menu, ou o botão do By Trk Mod).", mainW - 20), mainX + 10, sTop + 32, tc());
                text(g, fit("O Mod Música manda a música tocando pra ele sozinho.", mainW - 20), mainX + 10, sTop + 52, GRAY);
                text(g, fit("Ele busca a letra no LRCLIB pelo nome do arquivo.", mainW - 20), mainX + 10, sTop + 66, GRAY);
                text(g, fit("Letra errada? Renomeie assim: Artista - Música.ogg", mainW - 20), mainX + 10, sTop + 86, DIM);
            } else {
            pill(g, mx, my, mainX + 10, sTop, 170, "Letra no jogo: " + (cf.lyrics ? "sim" : "não"), cf.lyrics);
            pill(g, mx, my, mainX + 186, sTop, mainW - 196, "Letra no menu: " + (cf.lyricsMenu ? "sim" : "não"), cf.lyricsMenu);
            String[] ps = {"embaixo", "em cima", "no meio"};
            pill(g, mx, my, mainX + 10, sTop + 20, 170, "Posição: " + ps[cf.lyricsPos % 3], true);
            pill(g, mx, my, mainX + 186, sTop + 20, mainW - 196, "Buscar de novo", true);
            text(g, "Atraso da letra (se estiver adiantada ou atrasada)", mainX + 10, sTop + 44, GRAY);
            pill(g, mx, my, mainX + 10, sTop + 56, 30, "-", true);
            String ov = String.format("%+.2f s", cf.lyricsOffsetMs / 1000f);
            text(g, ov, mainX + 46, sTop + 60, tc());
            pill(g, mx, my, mainX + 120, sTop + 56, 30, "+", true);
            pill(g, mx, my, mainX + 156, sTop + 56, 50, "zerar", true);
            Lyrics.Status st = Lyrics.INSTANCE.status();
            String sl = st == Lyrics.Status.FOUND ? "Letra encontrada (" + Lyrics.INSTANCE.lineCount() + " linhas)"
                    : st == Lyrics.Status.SEARCHING ? "Buscando a letra..."
                    : st == Lyrics.Status.MISSING ? "Não achei letra pra essa música" : "Toque uma música pra buscar a letra";
            text(g, fit(sl, mainW - 20), mainX + 10, sTop + 84, st == Lyrics.Status.FOUND ? green() : GRAY);
            String ml = Lyrics.INSTANCE.menuLine();
            if (ml != null) text(g, fit(ml, mainW - 20), mainX + 10, sTop + 98, tc());
            text(g, fit("As letras vêm do LRCLIB (lrclib.net): só o nome da música é enviado.", mainW - 20), mainX + 10, sTop + 116, DIM);
            text(g, fit("Quer uma letra sua? Ponha um .lrc com o mesmo nome na pasta musicas.", mainW - 20), mainX + 10, sTop + 128, DIM);
            text(g, fit("Quer o visual completo? Na 1.21.11 ele já vem junto.", mainW - 20), mainX + 10, sTop + 140, DIM);
            }
        } else if (settingsTab == 3) {
            text(g, "Temporizador para dormir", mainX + 10, sTop, GRAY);
            int bw = (mainW - 20 - 3 * 4) / 4;
            long left = p.getSleepLeftMs();
            for (int i = 0; i < 4; i++) {
                int bx = mainX + 10 + i * (bw + 4);
                boolean on = i == 0 ? left <= 0 : p.getSleepMinutes() == SLEEP_MINS[i];
                boolean hv = inside(mx, my, bx, sTop + 12, bw, 16);
                rfill(g, bx, sTop + 12, bx + bw, sTop + 28, on ? green() : (hv ? 0xFF3A3A3A : HOVER));
                String lb = i == 0 ? "Desligado" : SLEEP_MINS[i] + " min";
                g.drawString(font, fit(lb, bw - 4), bx + (bw - Math.min(font.width(lb), bw - 4)) / 2, sTop + 16, on ? onAccent() : WHITE);
            }
            if (left > 0) {
                long sec = left / 1000;
                text(g, "A música pausa em " + (sec / 60) + ":" + String.format("%02d", sec % 60), mainX + 10, sTop + 34, green());
            }
            boolean hr = inside(mx, my, mainX + 10, sTop + 52, 170, 16);
            rfill(g, mainX + 10, sTop + 52, mainX + 180, sTop + 68, hr ? 0xFF404040 : HOVER);
            String rl = "Tocar uma aleatória";
            g.drawString(font, rl, mainX + 10 + (170 - font.width(rl)) / 2, sTop + 56, green());
            {
                int ix = mainX + 186, iw = mainW - 196;
                boolean hi2 = inside(mx, my, ix, sTop + 52, iw, 16);
                rfill(g, ix, sTop + 52, ix + iw, sTop + 68, hi2 ? 0xFF404040 : HOVER);
                String il = "Som livre: " + (Config.INSTANCE.indep ? "sim" : "não");
                g.drawString(font, fit(il, iw - 4), ix + (iw - Math.min(font.width(il), iw - 4)) / 2, sTop + 56, Config.INSTANCE.indep ? green() : WHITE);
            }
            text(g, "Som livre: a música não muda com o volume-mestre do jogo", mainX + 10, sTop + 72, DIM);
            pill(g, mx, my, mainX + 10, sTop + 88, 170, "Aviso ao trocar: " + (Config.INSTANCE.toast ? "sim" : "não"), Config.INSTANCE.toast);
            pill(g, mx, my, mainX + 186, sTop + 88, mainW - 196, "Tocar ao abrir: " + (Config.INSTANCE.autoplay ? "sim" : "não"), Config.INSTANCE.autoplay);
            pill(g, mx, my, mainX + 10, sTop + 108, 170, "Continuar última música", true);
            pill(g, mx, my, mainX + 186, sTop + 108, mainW - 196, "Rever tutorial", true);
            long ls = Config.INSTANCE.listenSec;
            text(g, fit("Ouvido: " + (ls / 3600) + "h " + ((ls % 3600) / 60) + "min  •  Tocadas: " + Config.INSTANCE.plays, mainW - 20), mainX + 10, sTop + 130, tc());
            text(g, "Atalhos do teclado: veja a aba Teclas", mainX + 10, sTop + 148, DIM);
        } else {
            text(g, "Atalhos dentro do menu: clique e aperte a tecla", mainX + 10, sTop, GRAY);
            int colW = (mainW - 20 - 8) / 2;
            for (int i = 0; i < 11; i++) {
                int cx = mainX + 10 + (i % 2) * (colW + 8), cy = sTop + 14 + (i / 2) * 20;
                text(g, fit(KEY_LABELS[i], colW - 58), cx, cy + 4, GRAY);
                int bx = cx + colW - 52;
                boolean on = listening && listenWhich == 100 + i;
                boolean hk = inside(mx, my, bx, cy, 52, 16);
                rfill(g, bx, cy, bx + 52, cy + 16, on ? green() : (hk ? 0xFF3A3A3A : HOVER));
                String kn = fit(on ? "..." : mkName(i), 48);
                text(g, kn, bx + (52 - font.width(kn)) / 2, cy + 4, on ? onAccent() : tc());
            }
            pill(g, mx, my, mainX + 10, sTop + 138, 150, "Restaurar teclas padrão", true);
        }
    }

    private void drawHeader(GuiGraphics g, int mx, int my) {
        String title = selName == null ? "Todas as músicas" : selName;
        title = font.plainSubstrByWidth(title, mainW - 90);
        g.drawString(font, Component.literal(title).withStyle(ChatFormatting.BOLD), mainX + 10, y0 + 10, tc());

        String count = songs.size() + (songs.size() == 1 ? " música" : " músicas");
        text(g, count, mainX + 10, y0 + 30, GRAY);

        // botao "Tocar tudo"
        boolean hovPlay = inside(mx, my, mainX + 90, y0 + 26, 60, 16);
        rfill(g, mainX + 90, y0 + 26, mainX + 150, y0 + 42, hovPlay ? greenHi() : green());
        String pt = "Tocar tudo";
        text(g, pt, mainX + 90 + (60 - font.width(pt)) / 2, y0 + 30, onAccent());

        // filtro
        for (int i = 0; i < 3; i++) {
            boolean on = filter == i;
            boolean hv = inside(mx, my, chipX[i], y0 + 46, chipW[i], 14);
            rfill(g, chipX[i], y0 + 46, chipX[i] + chipW[i], y0 + 60, on ? green() : (hv ? 0xFF404040 : 0xCC2A2A2A));
            text(g, CHIPS[i], chipX[i] + 7, y0 + 49, on ? onAccent() : tc());
        }

        // ordem
        String sl = sortLabel(chipX[2] + chipW[2] + 4);
        boolean hs = inside(mx, my, sortX, y0 + 46, sortW, 14);
        rfill(g, sortX, y0 + 46, sortX + sortW, y0 + 60, hs ? 0xFF404040 : 0xCC2A2A2A);
        g.fill(sortX + 2, y0 + 59, sortX + sortW - 2, y0 + 60, green());
        text(g, sl, sortX + 7, y0 + 49, tc());
        drawSearch(g);

        // destino das musicas adicionadas
        if (selName == null && !names.isEmpty()) {
            int tw = mainW - 166;
            boolean hov = inside(mx, my, mainX + 156, y0 + 26, tw, 16);
            rfill(g, mainX + 156, y0 + 26, mainX + 156 + tw, y0 + 42, hov ? 0xFF404040 : 0xCC2A2A2A);
            String t = font.plainSubstrByWidth("+ vai para: " + targetPlaylist, tw - 8);
            text(g, t, mainX + 160, y0 + 30, tc());
        }

        // paginacao
        boolean hp = inside(mx, my, x0 + pw - 58, y0 + 8, 18, 16);
        boolean hn = inside(mx, my, x0 + pw - 28, y0 + 8, 18, 16);
        rfill(g, x0 + pw - 58, y0 + 8, x0 + pw - 40, y0 + 24, hp ? 0xFF404040 : 0xCC2A2A2A);
        rfill(g, x0 + pw - 28, y0 + 8, x0 + pw - 10, y0 + 24, hn ? 0xFF404040 : 0xCC2A2A2A);
        text(g, "<", x0 + pw - 52, y0 + 12, page > 0 ? tc() : DIM);
        text(g, ">", x0 + pw - 22, y0 + 12, page < maxPage ? tc() : DIM);
        String pg = (page + 1) + "/" + (maxPage + 1);
        text(g, pg, x0 + pw - 62 - font.width(pg), y0 + 12, DIM);
    }

    private void pill(GuiGraphics g, int mx, int my, int x, int y, int w, String label, boolean on) {
        boolean hv = inside(mx, my, x, y, w, 16);
        rfill(g, x, y, x + w, y + 16, hv ? 0xFF404040 : HOVER);
        String l = fit(label, w - 4);
        g.drawString(font, l, x + (w - font.width(l)) / 2, y + 4, on ? green() : WHITE);
    }

    private void drawSearch(GuiGraphics g) {
        int sx = mainX + 10, sy = y0 + 64, sw = mainW - 20;
        boolean foc = searchBox != null && searchBox.isFocused();
        rfill(g, sx, sy, sx + sw, sy + 14, foc ? 0xFF2E2E2E : 0xCC202020);
        g.fill(sx + 2, sy + 13, sx + sw - 2, sy + 14, foc ? green() : 0xFF4A4A4A);
        String cnt = songs.size() + (songs.size() == 1 ? " música" : " músicas");
        int cw = font.width(cnt);
        if (query.isEmpty()) {
            text(g, fit("Buscar música...", sw - cw - 24), sx + 6, sy + 3, DIM);
        } else {
            String t = query;
            while (t.length() > 1 && font.width(t) > sw - cw - 30) t = t.substring(1);
            text(g, t, sx + 6, sy + 3, tc());
            if (foc && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cx = sx + 6 + font.width(t);
                g.fill(cx, sy + 2, cx + 1, sy + 12, WHITE);
            }
        }
        if (foc && query.isEmpty() && (System.currentTimeMillis() / 500) % 2 == 0) g.fill(sx + 5, sy + 2, sx + 6, sy + 12, WHITE);
        text(g, cnt, sx + sw - 6 - cw, sy + 3, DIM);
        if (!query.isEmpty()) text(g, "x", sx + sw - 8 - cw - 12, sy + 3, WHITE);
    }

    private void drawRows(GuiGraphics g, int mx, int my) {
        if (songs.isEmpty()) {
            if (!query.isBlank()) {
                text(g, "Nenhuma música com esse nome.", mainX + 10, listTop + 6, GRAY);
                return;
            }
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
        boolean running = p.isActive() && !p.isPaused();
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int idx = start + i;
            if (idx >= songs.size()) break;
            Path song = songs.get(idx);
            boolean playing = now != null && now.equals(song) && (p.isActive() || p.isLoading());
            float prog = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - listAt - i * 26L) / 220f));
            if (prog <= 0f) continue;
            int off = (int) ((1f - (1f - (1f - prog) * (1f - prog) * (1f - prog))) * 14f);
            int rx = mainX + 8 + off;
            int ry = listTop + i * ROW_H;
            int rw = mainW - 16 - off;
            int rh = ROW_H - 2;
            boolean hov = inside(mx, my, mainX + 8, ry, mainW - 16, rh);
            if (i < rowHov.length) rowHov[i] += ((hov ? 1f : 0f) - rowHov[i]) * Math.min(1f, frameDt * 14f);
            float hv = i < rowHov.length ? rowHov[i] : (hov ? 1f : 0f);
            boolean pressed = hov && mouseDown;
            int baseBg = playing ? (green() & 0x00FFFFFF) | 0x40000000 : 0x78000000;
            int rowBg = pressed ? 0xF0202020 : mix(baseBg, 0xE03A3A3A, hv);
            rfill(g, rx, ry, rx + rw, ry + rh, rowBg);
            long fage = System.currentTimeMillis() - flashAt;
            if (idx == flashIdx && fage < 450) {
                int fa = (int) (0x70 * (1f - fage / 450f));
                rfill(g, rx, ry, rx + rw, ry + rh, (green() & 0x00FFFFFF) | (fa << 24));
            }
            if (playing) g.fill(rx, ry + 2, rx + 3, ry + rh - 2, green());
            else if (hv > 0.02f) g.fill(rx, ry + 2, rx + 2 + (int) (hv * 2), ry + rh - 2, ((int) (hv * 0xAA) << 24) | 0xFFFFFF);

            int ty = ry + (rh - 8) / 2;
            String n = song.getFileName().toString();
            n = n.substring(0, n.length() - 4);
            if (playing && running) eqBars(g, rx + 8, ry + rh - 7, 9, green());
            else text(g, playing ? ">" : String.valueOf(idx + 1), rx + 6, ty, playing ? green() : DIM);
            cover(g, n, rx + 26, ry + 2, 18);

            boolean sp = isSped(song);
            String shown = fit(n, rw - (sp ? 104 : 80));
            text(g, shown, rx + 50, ty, playing ? greenHi() : tc());
            if (sp) {
                int bx = rx + rw - 48;
                rfill(g, bx, ty - 2, bx + 22, ty + 10, (green() & 0x00FFFFFF) | 0x66000000);
                g.drawString(font, "SU", bx + 5, ty, 0xFFFFFFFF);
            }

            boolean hovAct = inside(mx, my, rx + rw - 22, ry, 22, rh);
            String act = selName == null ? "+" : "x";
            int col = selName == null ? (hovAct ? onAccent() : green()) : (hovAct ? 0xFFFFFFFF : RED);
            int bgc = selName == null ? (hovAct ? green() : 0x33FFFFFF) : (hovAct ? RED : 0x33FFFFFF);
            rfill(g, rx + rw - 20, ry + 4, rx + rw - 6, ry + rh - 4, bgc);
            g.drawString(font, act, rx + rw - 15, ty, col);
        }

        if (System.currentTimeMillis() < statusUntil) {
            String s = font.plainSubstrByWidth(status, mainW - 20);
            int w = font.width(s) + 14;
            rfill(g, mainX + 8, by - 20, mainX + 8 + w, by - 6, 0xE0101010);
            g.fill(mainX + 8, by - 20, mainX + 10, by - 6, statusError ? RED : green());
            text(g, s, mainX + 15, by - 17, statusError ? RED : green());
        }
    }

    private void drawBottom(GuiGraphics g, int mx, int my) {
        g.fill(x0, by, x0 + pw, y0 + ph, BAR);
        g.fillGradient(x0, by, x0 + pw, by + 10, 0x40000000, 0x00000000);
        g.fill(x0, by, x0 + pw, by + 1, 0x33FFFFFF);

        // capa + musica atual (esquerda)
        Path now = p.getCurrentPath();
        String title;
        boolean has = now != null && p.isActive();
        if (p.isLoading()) title = "Carregando...";
        else if (has) {
            title = now.getFileName().toString();
            title = title.substring(0, title.length() - 4);
        } else title = "Nada tocando";
        if (has) {
            cover(g, title, x0 + 8, by + 9, 34);
            g.fill(x0 + 7, by + 8, x0 + 43, by + 9, green());
        } else {
            rfill(g, x0 + 8, by + 9, x0 + 42, by + 43, 0xFF262626);
            for (int b = 0; b < 3; b++) g.fill(x0 + 17 + b * 5, by + 32 - (3 + b * 3), x0 + 19 + b * 5, by + 32, 0xFF4D4D4D);
        }
        int tx = x0 + 48, boxW = 84;
        text(g, "Tocando agora", tx, by + 10, DIM);
        if (has && !p.isPaused()) eqBars(g, tx + font.width("Tocando agora") + 5 > x0 + 128 ? x0 + 120 : tx + font.width("Tocando agora") + 5, by + 18, 7, green());
        int tw = font.width(title);
        if (tw <= boxW) {
            text(g, title, tx, by + 22, tc());
        } else {
            g.enableScissor(tx, by + 20, tx + boxW, by + 32);
            int off = (int) ((System.currentTimeMillis() / 30) % (tw + 30));
            text(g, title, tx - off, by + 22, tc());
            text(g, title, tx - off + tw + 30, by + 22, tc());
            g.disableScissor();
        }
        if (!p.getError().isEmpty()) {
            text(g, font.plainSubstrByWidth(p.getError(), 118), x0 + 10, by + 46, RED);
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
        rfill(g, seekX, by + 37, seekX + seekW, by + 41, 0xFF3A3A3A);
        float ratio = len > 0f ? Math.min(1f, pos / len) : 0f;
        int filled = (int) (seekW * ratio);
        boolean hovSeek = inside(mx, my, seekX, by + 34, seekW, 10);
        if (filled > 2) rfill(g, seekX, by + 37, seekX + filled, by + 41, hovSeek ? greenHi() : green());
        if (hovSeek) rfill(g, seekX + filled - 5, by + 34, seekX + filled + 5, by + 44, (green() & 0x00FFFFFF) | 0x55000000);
        rfill(g, seekX + filled - 3, by + 35, seekX + filled + 3, by + 43, 0xFFFFFFFF);

        // volume em barrinhas
        String vol = "Volume " + Math.round(p.getVolume() * 100) + "%";
        text(g, font.plainSubstrByWidth(vol, volW - 56), volX, by + 14, GRAY);
        if (volW > 70) {
            int sm = p.sleepMinutesLeft();
            button(g, mx, my, volX + volW - 52, by + 9, 52, 14, sm > 0 ? "Sono " + sm + "m" : "Sono", false, sm > 0);
        }
        g.fill(volX, by + 26, volX + volW, by + 40, BAR);
        int segs = 10;
        int segW = Math.max(2, (volW - (segs - 1) * 2) / segs);
        boolean hovVol = inside(mx, my, volX, by + 28, volW, 10);
        for (int i = 0; i < segs; i++) {
            int sx = volX + i * (segW + 2);
            int sh = 3 + i * 6 / (segs - 1);
            boolean lit = (i + 0.5f) / segs <= p.getVolume() + 0.001f;
            g.fill(sx, by + 38 - sh, sx + segW, by + 38, lit ? (hovVol ? greenHi() : green()) : 0xFF3A3A3A);
        }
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
            bg = hov ? 0xFF404040 : 0xFF2A2A2A;
            fg = on ? green() : tc();
        }
        rfill(g, x, y, x + w, y + h, bg);
        if (primary) g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x44FFFFFF);
        if (on) g.fill(x + 2, y + h - 2, x + w - 2, y + h, green());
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

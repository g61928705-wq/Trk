package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Editor de HUD: arraste cada item (CPS, FPS, coordenadas, armadura...) pra onde quiser,
 * mude o tamanho e a cor. Tudo fica salvo em config/modtexturas_util.json.
 */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Util U = Util.I;
    private String sel = null;
    private String dragId = null;
    private int grabX, grabY;
    private boolean wasDown = false;
    private int panelTop;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("Editor de HUD"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        U.save();
        Minecraft.getInstance().setScreen(parent);
    }

    private void ghost(int x, int y, int w, int h, Runnable r) {
        addRenderableWidget(Button.builder(Component.empty(), b -> r.run()).bounds(x, y, w, h).build());
    }

    private int bw() {
        return Math.min(52, Math.max(34, (width - 8) / 8));
    }

    @Override
    protected void init() {
        panelTop = height - 58;
        int x = 6, y = panelTop + 6;
        // tamanho - / +
        ghost(x, y, 16, 14, () -> size(-0.25f));
        ghost(x + 58, y, 16, 14, () -> size(0.25f));
        // ligar / resetar
        ghost(x + 80, y, 60, 14, () -> {
            if (sel != null) U.helToggle(sel);
        });
        ghost(x + 144, y, 56, 14, () -> {
            if (sel != null) U.helReset(sel);
        });
        // cores
        int sx = 6;
        for (int i = 0; i < Util.HCORES.length + 1; i++) {
            final int fi = i;
            ghost(sx + i * 17, panelTop + 28, 14, 14, () -> {
                if (sel == null) return;
                U.helOf(sel).col = fi == 0 ? 0 : Util.HCORES[fi - 1];
                U.save();
            });
        }
        int bx = width - 6 - 58;
        ghost(bx, panelTop + 6, 58, 14, this::onClose);
        ghost(bx - 62, panelTop + 6, 58, 14, () -> {
            U.helResetAll();
            sel = null;
        });
    }

    private void size(float d) {
        if (sel == null) return;
        Util.Hel h = U.helOf(sel);
        h.s = Math.max(0.5f, Math.min(2.5f, Math.round((h.s + d) * 4f) / 4f));
        U.save();
    }

    private static void btn(GuiGraphics g, int x, int y, int w, int h, String t, boolean hov, boolean on, net.minecraft.client.gui.Font f) {
        g.fill(x, y, x + w, y + h, on ? 0xFF3B82F6 : (hov ? 0xFF3A3A44 : 0xFF26262E));
        g.drawString(f, t, x + (w - f.width(t)) / 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        g.fill(0, 0, width, height, 0x80000000);
        // grade leve pra ajudar a alinhar
        g.fill(width / 2, 0, width / 2 + 1, height, 0x18FFFFFF);
        g.fill(0, height / 2, width, height / 2 + 1, 0x18FFFFFF);
        super.render(g, mx, my, delta); // botoes invisiveis ficam cobertos pelo que vem abaixo
        // o fundo escuro cobre os botoes: refaz so a area do painel depois

        if (p != null) {
            List<Util.El> els = U.buildEls(mc, p, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), true);
            U.placeAll(els, width, height);
            handleMouse(mc, mx, my, els);
            for (Util.El e : els) {
                U.drawEl(g, mc, p, e);
                boolean s = e.id().equals(sel);
                int c = s ? 0xFF3B82F6 : e.off ? 0x80FF5555 : 0x30FFFFFF;
                int x2 = e.x + e.sw(), y2 = e.y + e.sh();
                g.fill(e.x - 1, e.y - 1, x2 + 1, e.y, c);
                g.fill(e.x - 1, y2, x2 + 1, y2 + 1, c);
                g.fill(e.x - 1, e.y, e.x, y2, c);
                g.fill(x2, e.y, x2 + 1, y2, c);
                if (e.off) g.drawString(font, "off", e.x + 2, e.y + 1, 0xFFFF8888);
            }
        }
        drawPanel(g, mx, my);
    }

    private void handleMouse(Minecraft mc, int mx, int my, List<Util.El> els) {
        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown && my < panelTop) {
            dragId = null;
            for (int i = els.size() - 1; i >= 0; i--) {
                Util.El e = els.get(i);
                if (in(mx, my, e.x, e.y, e.sw(), e.sh())) {
                    sel = e.id();
                    dragId = e.id();
                    grabX = mx - e.x;
                    grabY = my - e.y;
                    break;
                }
            }
            if (dragId == null) sel = null;
        }
        if (down && dragId != null) {
            for (Util.El e : els) {
                if (!e.id().equals(dragId)) continue;
                int nx = Math.max(0, Math.min(width - e.sw(), mx - grabX));
                int ny = Math.max(0, Math.min(panelTop - e.sh(), my - grabY));
                // gruda no centro e nas bordas
                int cx = nx + e.sw() / 2, cy = ny + e.sh() / 2;
                if (Math.abs(cx - width / 2) < 4) nx = width / 2 - e.sw() / 2;
                if (Math.abs(cy - height / 2) < 4) ny = height / 2 - e.sh() / 2;
                if (nx < 4) nx = 0;
                if (nx + e.sw() > width - 4) nx = width - e.sw();
                if (ny < 4) ny = 0;
                Util.Hel h = U.helOf(dragId);
                h.x = nx / (float) width;
                h.y = ny / (float) height;
                e.x = nx;
                e.y = ny;
            }
        }
        if (!down && wasDown && dragId != null) {
            U.save();
            dragId = null;
        }
        wasDown = down;
    }

    private void drawPanel(GuiGraphics g, int mx, int my) {
        g.fill(0, panelTop, width, height, 0xEE101018);
        g.fill(0, panelTop, width, panelTop + 1, 0xFF3B82F6);
        int x = 6, y = panelTop + 6;
        if (sel == null) {
            g.drawString(font, "Arraste um item pra mover. Toque num pra escolher tamanho e cor.", x, y + 3, 0xFFE2E2E2);
            g.drawString(font, "Itens com \"off\" estão desligados (toque e use Ligar).", x, y + 17, 0xFFA8A8A8);
        } else {
            Util.Hel h = U.helOf(sel);
            btn(g, x, y, 16, 14, "-", in(mx, my, x, y, 16, 14), false, font);
            String sz = String.format("%.2fx", h.s);
            g.drawString(font, sz, x + 18 + (40 - font.width(sz)) / 2, y + 4, 0xFFFFFFFF);
            btn(g, x + 58, y, 16, 14, "+", in(mx, my, x + 58, y, 16, 14), false, font);
            boolean on = U.helOn(sel);
            btn(g, x + 80, y, 60, 14, on ? "Desligar" : "Ligar", in(mx, my, x + 80, y, 60, 14), on, font);
            btn(g, x + 144, y, 56, 14, "Resetar", in(mx, my, x + 144, y, 56, 14), false, font);
            String nm = Util.helName(sel);
            g.drawString(font, "Cor:", x, panelTop + 46, 0xFFA8A8A8);
            g.drawString(font, nm, x + 26, panelTop + 46, 0xFFFFD34D);
        }
        // cores
        for (int i = 0; i < Util.HCORES.length + 1; i++) {
            int cx = 6 + i * 17, cy = panelTop + 28;
            int col = i == 0 ? 0 : Util.HCORES[i - 1];
            boolean cur = sel != null && U.helOf(sel).col == col;
            g.fill(cx - 1, cy - 1, cx + 15, cy + 15, cur ? 0xFFFFFFFF : 0xFF000000);
            if (i == 0) {
                g.fill(cx, cy, cx + 14, cy + 14, 0xFF3A3A44);
                g.drawString(font, "A", cx + 4, cy + 3, 0xFFFFFFFF);
            } else {
                g.fill(cx, cy, cx + 14, cy + 14, col);
            }
        }
        int bx = width - 6 - 58;
        btn(g, bx, panelTop + 6, 58, 14, "Concluir", in(mx, my, bx, panelTop + 6, 58, 14), true, font);
        btn(g, bx - 62, panelTop + 6, 58, 14, "Tudo igual", in(mx, my, bx - 62, panelTop + 6, 58, 14), false, font);
    }
}

package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Mira personalizada, numeros de dano, aviso de armadura, vida baixa e brilho da hotbar. */
public final class Extras {
    private Extras() {
    }

    public static final String[] COL_N = {"Branco", "Vermelho", "Verde", "Ciano", "Amarelo", "Rosa", "Roxo", "Laranja", "Arco-íris"};
    private static final int[] COL_V = {0xFFFFFFFF, 0xFFFF4444, 0xFF55FF55, 0xFF4DE0E0, 0xFFFFE14D, 0xFFFF7ACB, 0xFFB06BFF, 0xFFFFAA33, 1};

    private static int col(int idx) {
        int c = COL_V[Math.max(0, Math.min(idx, COL_V.length - 1))];
        return c == 1 ? Util.rainbow() : c;
    }

    public static boolean hideVanillaCross() {
        Util u = Util.I;
        return u.bo("crossOn") && u.b("crossHide") == 1 && Minecraft.getInstance().screen == null;
    }

    // ------------------------------------------------------------------ mira
    private static void px(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + h, c);
    }

    private static void shape(GuiGraphics g, int type, int cx, int cy, int size, int gap, int th, int c, int o) {
        int a = th / 2, b = th - a;
        switch (type) {
            case 0 -> { // cruz com abertura
                px(g, cx - gap - size - o, cy - a - o, size + 2 * o, th + 2 * o, c);
                px(g, cx + gap - o, cy - a - o, size + 2 * o, th + 2 * o, c);
                px(g, cx - a - o, cy - gap - size - o, th + 2 * o, size + 2 * o, c);
                px(g, cx - a - o, cy + gap - o, th + 2 * o, size + 2 * o, c);
            }
            case 1 -> px(g, cx - size / 2 - o, cy - size / 2 - o, size + 2 * o, size + 2 * o, c); // ponto
            case 2 -> { // circulo
                int r = size + gap;
                for (int i = 0; i < 72; i++) {
                    double t = i * Math.PI * 2 / 72;
                    px(g, cx + (int) Math.round(Math.cos(t) * r) - a - o, cy + (int) Math.round(Math.sin(t) * r) - a - o, th + 2 * o, th + 2 * o, c);
                }
            }
            case 3 -> { // quadrado
                int r = size + gap;
                px(g, cx - r - o, cy - r - o, 2 * r + 1 + 2 * o, th + 2 * o, c);
                px(g, cx - r - o, cy + r - b + 1 - o, 2 * r + 1 + 2 * o, th + 2 * o, c);
                px(g, cx - r - o, cy - r - o, th + 2 * o, 2 * r + 1 + 2 * o, c);
                px(g, cx + r - b + 1 - o, cy - r - o, th + 2 * o, 2 * r + 1 + 2 * o, c);
            }
            case 4 -> { // cruz com ponto
                shape(g, 0, cx, cy, size, gap, th, c, o);
                px(g, cx - a - o, cy - a - o, th + 2 * o, th + 2 * o, c);
            }
            default -> { // X
                for (int i = gap; i < gap + size; i++) {
                    px(g, cx + i - a - o, cy + i - a - o, th + 2 * o, th + 2 * o, c);
                    px(g, cx - i - a - o, cy + i - a - o, th + 2 * o, th + 2 * o, c);
                    px(g, cx + i - a - o, cy - i - a - o, th + 2 * o, th + 2 * o, c);
                    px(g, cx - i - a - o, cy - i - a - o, th + 2 * o, th + 2 * o, c);
                }
            }
        }
    }

    private static void crosshair(GuiGraphics g, Minecraft mc, LocalPlayer p, Util u) {
        if (!u.bo("crossOn") || mc.screen != null || !mc.options.getCameraType().isFirstPerson()) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int size = 2 + u.b("crossSize") * 2, gap = u.b("crossGap"), th = 1 + u.b("crossTh");
        if (u.bo("crossDyn")) gap += p.isSprinting() ? 4 : (p.getDeltaMovement().horizontalDistanceSqr() > 0.0004 ? 2 : 0);
        int c = col(u.b("crossCol"));
        if (mc.crosshairPickEntity instanceof LivingEntity && u.b("crossTgt") == 1) c = 0xFFFF4444;
        int type = u.b("crossType");
        if (u.bo("crossOut")) shape(g, type, cx, cy, size, gap, th, 0xFF000000, 1);
        shape(g, type, cx, cy, size, gap, th, c, 0);
    }

    // ------------------------------------------------------------------ numeros de dano
    private static final class Dmg {
        String s;
        long born;
        int dx;
        int c;
    }

    private static final List<Dmg> DMG = new ArrayList<>();
    private static int tgtId = -1;
    private static float tgtHp;

    private static void damage(GuiGraphics g, Minecraft mc, Util u) {
        if (!u.bo("dmgOn")) return;
        long now = System.currentTimeMillis();
        if (mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            float hp = le.getHealth();
            if (le.getId() == tgtId) {
                float d = tgtHp - hp;
                if (Math.abs(d) >= 0.1f && (d > 0 || u.b("dmgHeal") == 1)) {
                    Dmg m = new Dmg();
                    m.s = (d > 0 ? "-" : "+") + (Math.round(Math.abs(d) * 10) / 10f);
                    m.born = now;
                    m.dx = (int) (Math.random() * 40) - 20;
                    m.c = d < 0 ? 0xFF55FF55 : hp <= 0 ? 0xFFFF3030 : col(u.b("dmgCol"));
                    DMG.add(m);
                }
            }
            tgtId = le.getId();
            tgtHp = hp;
        } else {
            tgtId = -1;
        }
        float sc = new float[]{.75f, 1f, 1.5f, 2f}[Math.min(u.b("dmgSz"), 3)];
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        for (Iterator<Dmg> it = DMG.iterator(); it.hasNext(); ) {
            Dmg m = it.next();
            float t = (now - m.born) / 900f;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            int alpha = (int) (255 * (1f - t * t));
            int c = (alpha << 24) | (m.c & 0xFFFFFF);
            Compat.pushScale(g, cx + m.dx, cy - 14 - Math.round(t * 28), sc);
            g.drawString(mc.font, m.s, 0, 0, c);
            Compat.popScale(g);
        }
    }

    // ------------------------------------------------------------------ armadura quebrando e vida baixa
    private static final EquipmentSlot[] ARM = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ARM_N = {"capacete", "peitoral", "calça", "botas"};

    private static void armor(GuiGraphics g, Minecraft mc, LocalPlayer p, Util u) {
        if (!u.bo("armWarn")) return;
        float lim = new float[]{.10f, .20f, .30f}[Math.min(u.b("armLim"), 2)];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getItemBySlot(ARM[i]);
            if (s.isEmpty() || !s.isDamageableItem()) continue;
            if ((s.getMaxDamage() - s.getDamageValue()) < s.getMaxDamage() * lim) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(ARM_N[i]);
            }
        }
        if (sb.length() == 0) return;
        String t = "Armadura quebrando: " + sb;
        int w = mc.font.width(t);
        boolean blink = (System.currentTimeMillis() / 400) % 2 == 0;
        int x = (g.guiWidth() - w) / 2, y = g.guiHeight() / 2 + 40;
        g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xA0000000);
        g.drawString(mc.font, t, x, y, blink ? 0xFFFF5555 : 0xFFFFAA33);
    }

    private static void lowHp(GuiGraphics g, LocalPlayer p, Util u) {
        if (!u.bo("hpLow")) return;
        float lim = new float[]{4f, 6f, 8f}[Math.min(u.b("hpLim"), 2)];
        if (p.getHealth() > lim || p.isDeadOrDying()) return;
        float pulse = u.b("hpPulse") == 1 ? 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 180.0) : 1f;
        int a = (int) (110 * pulse * (1f - p.getHealth() / (lim + 1f) * .5f));
        int base = col(u.b("hpCol")) & 0xFFFFFF;
        int w = g.guiWidth(), h = g.guiHeight(), e = Math.max(18, h / 6);
        g.fillGradient(0, 0, w, e, (a << 24) | base, base);
        g.fillGradient(0, h - e, w, h, base, (a << 24) | base);
        g.fillGradient(0, 0, e, h, (a << 24) | base, base);
        g.fillGradient(w - e, 0, w, h, base, (a << 24) | base);
    }

    private static java.lang.reflect.Field fSel;
    private static java.lang.reflect.Method mSel;

    private static int slot(LocalPlayer p) {
        try {
            Object inv = p.getInventory();
            if (fSel == null && mSel == null) {
                try {
                    fSel = inv.getClass().getField("selected");
                } catch (Throwable t) {
                    mSel = inv.getClass().getMethod("getSelectedSlot");
                }
            }
            return fSel != null ? fSel.getInt(inv) : ((Number) mSel.invoke(inv)).intValue();
        } catch (Throwable t) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ brilho da hotbar
    private static void hotbar(GuiGraphics g, LocalPlayer p, Util u) {
        if (!u.bo("hbGlow")) return;
        int slot = slot(p);
        int x = g.guiWidth() / 2 - 91 + slot * 20, y = g.guiHeight() - 22;
        int c = col(u.b("hbCol")) & 0xFFFFFF;
        int a = new int[]{0x40, 0x70, 0xA0}[Math.min(u.b("hbOp"), 2)];
        float pulse = u.b("hbMode") == 1 ? 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 250.0) : 1f;
        a = (int) (a * pulse);
        g.fillGradient(x - 3, y - 3, x + 23, y + 25, (a << 24) | c, (a << 24) | c);
        g.fill(x, y, x + 22, y + 22, 0x00000000);
    }

    // ------------------------------------------------------------------ entrada
    public static void hud(GuiGraphics g, Minecraft mc, LocalPlayer p) {
        Util u = Util.I;
        hotbar(g, p, u);
        lowHp(g, p, u);
        crosshair(g, mc, p, u);
        damage(g, mc, u);
        armor(g, mc, p, u);
    }
}

package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/**
 * Paisagem: filtro de cor por cima do jogo (quente, frio, por do sol, noite...) e efeitos de ambiente
 * (neve, petalas, vagalumes, cinzas...) em volta de voce. Tudo so no seu jogo.
 * Obs.: o filtro eh uma camada de cor translucida; nao muda a saturacao de verdade.
 */
public final class Scene {
    public static final Scene I = new Scene();

    public static final String[] FILTERS = {"Nenhum", "Quente", "Frio", "Pôr do sol", "Noite azul", "Sépia", "Neon roxo",
            "Floresta", "Apocalipse", "Desbotado", "Sonho", "Gelo"};
    public static final String[] FX = {"Nenhum", "Neve", "Pétalas", "Vagalumes", "Cinzas", "Folhas", "Bolhas", "Brasas", "Estrelas"};
    public static final String[] INT = {"Fraca", "Média", "Forte", "Máxima"};
    public static final String[] DEN = {"Pouca", "Média", "Muita"};

    // cor de cima, cor de baixo (RGB) e opacidade base (0-255)
    private static final int[][] COL = {
            {0, 0, 0, 0},
            {0xFF9A3C, 0xFF9A3C, 56, 0},
            {0x3C8CFF, 0x3C8CFF, 56, 0},
            {0xFF6A1F, 0x8A2BE2, 62, 70},
            {0x0A1A5A, 0x050A30, 110, 90},
            {0x704214, 0x704214, 96, 0},
            {0xFF00C8, 0x00C8FF, 62, 62},
            {0x1E8C3C, 0x1E8C3C, 56, 0},
            {0xC81E0A, 0x000000, 80, 90},
            {0x808080, 0x808080, 110, 0},
            {0xFF9ADC, 0x9AC8FF, 56, 56},
            {0xBEE6FF, 0x5AA0FF, 76, 52},
    };

    private int tick = 0;

    private static int argb(int rgb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    public void draw(GuiGraphics g, Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        Util U = Util.I;
        int f = U.b("scene");
        boolean vig = U.bo("sceneVig");
        if (f <= 0 && !vig) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        float k = 0.5f + 0.5f * U.b("sceneInt");
        if (f > 0 && f < COL.length) {
            int[] c = COL[f];
            int a1 = (int) (c[2] * k), a2 = (int) ((c[3] > 0 ? c[3] : c[2]) * k);
            g.fillGradient(0, 0, w, h, argb(c[0], Math.min(a1, 0xB0)), argb(c[1], Math.min(a2, 0xB0)));
        }
        if (vig) {
            int e = Math.max(24, Math.min(w, h) / 3);
            g.fillGradient(0, 0, w, e, 0xA0000000, 0x00000000);
            g.fillGradient(0, h - e, w, h, 0x00000000, 0xA0000000);
            for (int i = 0; i < 8; i++) {
                int ew = e * (8 - i) / 8;
                int al = 0x14;
                g.fill(0, 0, ew, h, argb(0, al));
                g.fill(w - ew, 0, w, h, argb(0, al));
            }
        }
    }

    public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        int fx = Util.I.b("sceneFx");
        if (fx <= 0) return;
        tick++;
        int per = 1 + Util.I.b("sceneDen") * 2; // quantas particulas por tick
        per *= 3;
        RandomSource r = mc.level.random;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        for (int i = 0; i < per; i++) {
            double x = px + (r.nextDouble() - .5) * 28, z = pz + (r.nextDouble() - .5) * 28;
            double y = py + r.nextDouble() * 9 - 1.5;
            double sx = (r.nextDouble() - .5) * .02, sz = (r.nextDouble() - .5) * .02;
            ParticleOptions p;
            double vy;
            switch (fx) {
                case 1 -> { // neve
                    p = ParticleTypes.SNOWFLAKE;
                    y = py + 3 + r.nextDouble() * 6;
                    vy = -.05;
                    sx = .01;
                }
                case 2 -> { // petalas
                    p = ParticleTypes.CHERRY_LEAVES;
                    y = py + 2 + r.nextDouble() * 6;
                    vy = -.02;
                }
                case 3 -> { // vagalumes
                    p = ParticleTypes.GLOW;
                    y = py + r.nextDouble() * 4;
                    vy = (r.nextDouble() - .5) * .02;
                    if (i % 3 != 0) continue;
                }
                case 4 -> { // cinzas
                    p = ParticleTypes.ASH;
                    y = py + 1 + r.nextDouble() * 6;
                    vy = -.01;
                }
                case 5 -> { // folhas
                    p = ParticleTypes.FALLING_SPORE_BLOSSOM;
                    y = py + 3 + r.nextDouble() * 6;
                    vy = -.02;
                }
                case 6 -> { // bolhas
                    p = ParticleTypes.BUBBLE_POP;
                    y = py + r.nextDouble() * 3;
                    vy = .03;
                }
                case 7 -> { // brasas
                    p = ParticleTypes.SMALL_FLAME;
                    y = py + r.nextDouble() * 2;
                    vy = .04;
                    if (i % 2 != 0) continue;
                }
                default -> { // estrelas
                    p = ParticleTypes.END_ROD;
                    y = py + 2 + r.nextDouble() * 8;
                    vy = (r.nextDouble() - .5) * .01;
                    sx = sz = 0;
                    if (i % 3 != 0) continue;
                }
            }
            mc.level.addParticle(p, x, y, z, sx, vy, sz);
        }
    }
}

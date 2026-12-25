package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * Cosmeticos feitos de particulas: auras, coroas/halo/chifres, asas/capa e rastro nos passos.
 * So aparecem no SEU jogo (os outros jogadores nao veem).
 */
public final class Cosmetics {
    public static final Cosmetics I = new Cosmetics();

    public static final String[] AURA = {"Nenhuma", "Fogo", "Raio", "Sakura", "Ki dourado", "Sombria", "Gelo", "Alma", "Arco-íris", "Natureza", "Cósmica"};
    public static final String[] HEAD = {"Nenhum", "Coroa de ouro", "Halo de anjo", "Chifres de demônio", "Coroa de gelo", "Coroa sombria"};
    public static final String[] BACK = {"Nenhum", "Asas de anjo", "Asas de demônio", "Asas de borboleta", "Asas de dragão", "Capa de chamas"};
    public static final String[] TRAIL = {"Nenhum", "Fogo", "Corações", "Raios", "Estrelas", "Notas", "Fumaça sombria"};

    private int t = 0;
    private double lastX, lastZ;

    private static final ParticleOptions[] RAINBOW = {ParticleTypes.FLAME, ParticleTypes.WAX_ON, ParticleTypes.HAPPY_VILLAGER,
            ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.WITCH, ParticleTypes.HEART};

    private ParticleOptions[] rainbow() {
        return RAINBOW;
    }

    public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        Util U = Util.I;
        int aura = U.b("cAura"), head = U.b("cHead"), back = U.b("cBack"), trail = U.b("cTrail");
        if (aura == 0 && head == 0 && back == 0 && trail == 0) return;
        Player p = mc.player;
        if (p.isInvisible() || p.isSpectator()) return;
        t++;
        RandomSource r = mc.level.random;
        double px = p.getX(), py = p.getY(), pz = p.getZ(), h = p.getBbHeight();
        double th = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(th), fz = Math.cos(th); // frente
        double rx = -Math.cos(th), rz = -Math.sin(th); // direita
        double mvx = px - lastX, mvz = pz - lastZ;
        lastX = px;
        lastZ = pz;
        boolean moving = mvx * mvx + mvz * mvz > 0.0004;

        // ---- aura
        if (aura > 0) {
            int n = aura == 2 || aura == 3 ? 2 : 3;
            for (int i = 0; i < n; i++) {
                double ang = t * .35 + i * Math.PI * 2 / n;
                double hh = (((t * .04 + i / (double) n) % 1.0)) * h;
                double rad = .55;
                double x = px + Math.cos(ang) * rad, z = pz + Math.sin(ang) * rad, y = py + hh;
                switch (aura) {
                    case 1 -> mc.level.addParticle(ParticleTypes.FLAME, x, y, z, 0, .03, 0);
                    case 2 -> {
                        double a2 = r.nextDouble() * Math.PI * 2, rr = .5 + r.nextDouble() * .5;
                        mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, px + Math.cos(a2) * rr, py + r.nextDouble() * h, pz + Math.sin(a2) * rr, 0, 0, 0);
                    }
                    case 3 -> {
                        double a2 = r.nextDouble() * Math.PI * 2, rr = .4 + r.nextDouble() * .8;
                        mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, px + Math.cos(a2) * rr, py + h * (.5 + r.nextDouble() * .7), pz + Math.sin(a2) * rr, 0, -.01, 0);
                    }
                    case 4 -> {
                        mc.level.addParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON, x, y, z, 0, .06, 0);
                    }
                    case 5 -> mc.level.addParticle(i == 0 ? ParticleTypes.SCULK_SOUL : ParticleTypes.SQUID_INK, x, y, z, 0, .03, 0);
                    case 6 -> mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0, .01, 0);
                    case 7 -> mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 0, .04, 0);
                    case 8 -> mc.level.addParticle(rainbow()[(t / 4 + i) % 6], x, y, z, 0, .03, 0);
                    case 9 -> mc.level.addParticle(i == 0 ? ParticleTypes.FALLING_SPORE_BLOSSOM : ParticleTypes.HAPPY_VILLAGER, x, y, z, 0, .01, 0);
                    default -> {
                        mc.level.addParticle(i == 0 ? ParticleTypes.END_ROD : (i == 1 ? ParticleTypes.WITCH : ParticleTypes.PORTAL), x, y, z, 0, .02, 0);
                    }
                }
            }
        }

        // ---- cabeca
        if (head > 0) {
            double hy = py + h + (head == 2 ? .3 : .02);
            ParticleOptions pt = head == 1 ? ParticleTypes.WAX_ON : head == 2 ? ParticleTypes.END_ROD : head == 3 ? ParticleTypes.FLAME
                    : head == 4 ? ParticleTypes.SNOWFLAKE : ParticleTypes.SQUID_INK;
            if (head == 3) { // chifres
                for (int s = -1; s <= 1; s += 2) {
                    double u = r.nextDouble();
                    double side = s * (.18 + .2 * Math.sin(u * Math.PI * .8));
                    double hh = u * .5;
                    mc.level.addParticle(pt, px + rx * side, hy + hh - .1, pz + rz * side, 0, 0, 0);
                }
            } else {
                double rad = head == 2 ? .4 : .3;
                for (int i = 0; i < 3; i++) {
                    double ang = r.nextDouble() * Math.PI * 2;
                    mc.level.addParticle(pt, px + Math.cos(ang) * rad, hy, pz + Math.sin(ang) * rad, 0, 0, 0);
                }
                if (head != 2) { // pontas da coroa
                    int k = r.nextInt(5);
                    double ang = k * Math.PI * 2 / 5;
                    mc.level.addParticle(pt, px + Math.cos(ang) * rad, hy + r.nextDouble() * .25, pz + Math.sin(ang) * rad, 0, 0, 0);
                }
            }
        }

        // ---- costas
        if (back > 0) {
            double sy = py + h * .78;
            if (back == 5) { // capa de chamas
                for (int i = 0; i < 4; i++) {
                    double w = (r.nextDouble() - .5) * .6, d = r.nextDouble() * .9;
                    mc.level.addParticle(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                            px - fx * (.25 + d * .3) + rx * w, sy - d * .9 + .2, pz - fz * (.25 + d * .3) + rz * w, 0, 0, 0);
                }
            } else {
                double flap = Math.sin(t * .18) * .25;
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i < 3; i++) {
                        double fe = r.nextInt(5), d = .15 + r.nextDouble() * (back == 3 ? .8 : 1.2);
                        double a = Math.toRadians(15 + fe * 16) + flap;
                        double out = Math.cos(a) * d, up = Math.sin(a) * d;
                        if (back == 2) up -= d * .35 * (fe % 2); // asa de morcego, pontas
                        if (back == 3) { // borboleta: dois lobos
                            double lob = r.nextBoolean() ? 1 : -1;
                            double ang = r.nextDouble() * Math.PI * 2, rr = lob > 0 ? .5 : .35;
                            out = .35 + Math.cos(ang) * rr * .8;
                            up = (lob > 0 ? .35 : -.25) + Math.sin(ang) * rr;
                        }
                        double x = px - fx * (.22 + out * .08) + rx * s * (.12 + out);
                        double z = pz - fz * (.22 + out * .08) + rz * s * (.12 + out);
                        ParticleOptions pt;
                        switch (back) {
                            case 1 -> pt = ParticleTypes.END_ROD;
                            case 2 -> pt = i == 0 ? ParticleTypes.FLAME : ParticleTypes.SQUID_INK;
                            case 3 -> pt = i == 0 ? ParticleTypes.HEART : ParticleTypes.WITCH;
                            default -> pt = i == 0 ? ParticleTypes.WITCH : ParticleTypes.SOUL_FIRE_FLAME;
                        }
                        mc.level.addParticle(pt, x, sy + up - .2, z, 0, 0, 0);
                    }
                }
            }
        }

        // ---- rastro
        if (trail > 0 && moving && p.fallDistance < 0.1f) {
            ParticleOptions pt = switch (trail) {
                case 1 -> ParticleTypes.FLAME;
                case 2 -> ParticleTypes.HEART;
                case 3 -> ParticleTypes.ELECTRIC_SPARK;
                case 4 -> ParticleTypes.END_ROD;
                case 5 -> ParticleTypes.NOTE;
                default -> ParticleTypes.SQUID_INK;
            };
            for (int i = 0; i < 2; i++) {
                mc.level.addParticle(pt, px + (r.nextDouble() - .5) * .4, py + .1, pz + (r.nextDouble() - .5) * .4, 0, .02, 0);
            }
        }
    }
}

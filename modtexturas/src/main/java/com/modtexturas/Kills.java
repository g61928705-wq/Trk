package com.modtexturas;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Animacoes de abate: quando voce mata alguem, o corpo some no ar, e engolido por um tubarao,
 * atropelado por um carro (vagoneta), cai um raio ou a alma sobe. So aparece no SEU jogo.
 */
public final class Kills {
    public static final Kills I = new Kills();

    private static final class Anim {
        int type, t;
        double x, y, z, dx, dz, bx, bz;
        float yaw;
        Entity victim, prop, prop2;
        int win;
        boolean sound;
        boolean fakeVictim;
    }

    private final List<Anim> anims = new ArrayList<>();
    private LivingEntity lastTarget;
    private int lastHit = -9999, now = 0, lastKill = -9999, streak = 0;
    private boolean prevAtk = false;

    public void clear() {
        anims.clear();
        lastTarget = null;
    }

    public void tick(Minecraft mc) {
        now++;
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        Util U = Util.I;
        if (U.bo("kill")) {
            boolean atk = mc.options.keyAttack.isDown();
            if (atk && !prevAtk && mc.screen == null && mc.hitResult instanceof EntityHitResult er && er.getEntity() instanceof LivingEntity le) {
                lastTarget = le;
                lastHit = now;
            }
            prevAtk = atk;
            if (lastTarget != null) {
                if (now - lastHit > 80 || lastTarget.isRemoved()) {
                    lastTarget = null;
                } else if (lastTarget.isDeadOrDying() || lastTarget.getHealth() <= 0f) {
                    LivingEntity v = lastTarget;
                    lastTarget = null;
                    boolean ok = v instanceof Player || U.b("killWho") == 1;
                    if (ok && v != mc.player && v.distanceTo(mc.player) < 40f) trigger(mc, v, -1, false);
                }
            }
        }
        for (int i = anims.size() - 1; i >= 0; i--) {
            Anim a = anims.get(i);
            try {
                if (step(mc, a)) anims.remove(i);
            } catch (Throwable t) {
                cleanup(mc, a);
                anims.remove(i);
            }
        }
    }

    /** Testa com um aldeao falso na sua frente. */
    public void test() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var p = mc.player;
        double yaw = Math.toRadians(p.getYRot());
        double x = p.getX() - Math.sin(yaw) * 5, z = p.getZ() + Math.cos(yaw) * 5;
        Entity v = Compat.spawn(mc.level, EntityType.VILLAGER, x, p.getY(), z, e -> {
        });
        if (v instanceof LivingEntity le) {
            le.setHealth(0f);
            trigger(mc, le, -1, true);
        }
    }

    private void trigger(Minecraft mc, LivingEntity v, int forced, boolean fake) {
        Util U = Util.I;
        int type = forced >= 0 ? forced : U.b("killAnim");
        if (type > 6) type = mc.level.random.nextInt(7);
        streak = now - lastKill < 200 ? streak + 1 : 1;
        lastKill = now;
        if (U.bo("killTxt")) {
            mc.gui.setOverlayMessage(Component.literal(streak > 1 ? "ABATE x" + streak : "ABATE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        }
        Anim a = new Anim();
        a.type = type;
        a.victim = v;
        a.fakeVictim = fake;
        a.x = v.getX();
        a.y = v.getY();
        a.z = v.getZ();
        double dx = a.x - mc.player.getX(), dz = a.z - mc.player.getZ();
        double len = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
        a.dx = dx / len;
        a.dz = dz / len;
        a.yaw = (float) Math.toDegrees(Math.atan2(-a.dx, a.dz));
        a.sound = U.bo("killSom");
        if (type == 1) {
            a.prop = Compat.spawn(mc.level, EntityType.DOLPHIN, a.x + a.dx * 7, a.y - 3, a.z + a.dz * 7, e -> e.setNoGravity(true));
        } else if (type == 2) {
            a.prop = Compat.spawn(mc.level, EntityType.MINECART, a.x - a.dx * 14, a.y, a.z - a.dz * 14, e -> e.setNoGravity(true));
        } else if (type == 3) {
            Compat.spawn(mc.level, EntityType.LIGHTNING_BOLT, a.x, a.y, a.z, e -> {
                if (e instanceof net.minecraft.world.entity.LightningBolt lb) lb.setVisualOnly(true);
            });
        } else if (type == 6) {
            double ry = Math.toRadians(v.getYRot());
            a.bx = Math.sin(ry);
            a.bz = -Math.cos(ry);
            a.prop = Compat.spawn(mc.level, EntityType.VINDICATOR, a.x + a.bx * 8, a.y, a.z + a.bz * 8, e -> {
                if (e instanceof LivingEntity le) {
                    le.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
                    if (le instanceof net.minecraft.world.entity.Mob m) m.setAggressive(true);
                }
                e.setNoGravity(true);
            });
        } else if (type == 5) {
            a.win = mc.level.random.nextInt(2);
            a.prop = Compat.spawn(mc.level, EntityType.ALLAY, a.x + 2.6, a.y + 2.4, a.z, e -> e.setNoGravity(true));
            a.prop2 = Compat.spawn(mc.level, EntityType.VEX, a.x - 2.6, a.y + 2.4, a.z, e -> e.setNoGravity(true));
            v.setNoGravity(true);
        } else if (type == 0 && a.victim != null) {
            a.victim.setNoGravity(true);
        }
        anims.add(a);
    }

    private void cleanup(Minecraft mc, Anim a) {
        if (mc.level == null) return;
        if (a.prop != null && !a.prop.isRemoved()) Compat.remove(mc.level, a.prop);
        if (a.prop2 != null && !a.prop2.isRemoved()) Compat.remove(mc.level, a.prop2);
        if (a.victim != null && !a.victim.isRemoved() && (a.fakeVictim || a.type != 99)) Compat.remove(mc.level, a.victim);
    }

    private void part(Minecraft mc, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        mc.level.addParticle(p, x, y, z, vx, vy, vz);
    }

    private void burst(Minecraft mc, ParticleOptions p, double x, double y, double z, int n, double sp) {
        for (int i = 0; i < n; i++) {
            part(mc, p, x, y, z, (mc.level.random.nextDouble() - .5) * sp, (mc.level.random.nextDouble() - .2) * sp, (mc.level.random.nextDouble() - .5) * sp);
        }
    }

    private static SoundEvent ev(Object o) {
        if (o instanceof SoundEvent s) return s;
        return (SoundEvent) ((net.minecraft.core.Holder<?>) o).value();
    }

    private void snd(Minecraft mc, Anim a, Object s, double x, double y, double z, float vol, float pitch) {
        if (a.sound) mc.level.playLocalSound(x, y, z, ev(s), SoundSource.PLAYERS, vol, pitch, false);
    }

    private void face(Entity e, float yaw, float pitch) {
        e.setYRot(yaw);
        e.setXRot(pitch);
        e.yRotO = yaw;
        e.xRotO = pitch;
        if (e instanceof LivingEntity le) {
            le.setYBodyRot(yaw);
            le.setYHeadRot(yaw);
            le.yBodyRotO = yaw;
            le.yHeadRotO = yaw;
        }
    }

    /** Anda um passo da animacao; true = acabou. */
    private boolean step(Minecraft mc, Anim a) {
        int t = a.t++;
        Entity v = a.victim;
        double vx = v != null && !v.isRemoved() ? v.getX() : a.x, vy = v != null && !v.isRemoved() ? v.getY() : a.y, vz = v != null && !v.isRemoved() ? v.getZ() : a.z;
        switch (a.type) {
            case 0 -> { // sumir no ar
                if (t == 0) snd(mc, a, SoundEvents.ENDERMAN_TELEPORT, vx, vy, vz, 1f, 1.3f);
                if (v != null && !v.isRemoved() && t < 16) {
                    v.setDeltaMovement(0, 0.16, 0);
                    for (int i = 0; i < 3; i++) part(mc, ParticleTypes.END_ROD, vx + Math.cos(t * .7 + i * 2.1) * .6, vy + .3 + (t * .15), vz + Math.sin(t * .7 + i * 2.1) * .6, 0, .04, 0);
                }
                if (t == 16) {
                    burst(mc, ParticleTypes.POOF, vx, vy + 1, vz, 30, .4);
                    burst(mc, ParticleTypes.END_ROD, vx, vy + 1, vz, 25, .5);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                    return true;
                }
            }
            case 1 -> { // tubarao (golfinho)
                Entity d = a.prop;
                if (d == null) return true;
                double sx = a.x + a.dx * 7, sy = a.y - 3, sz = a.z + a.dz * 7;
                if (t <= 9) {
                    double u = t / 9.0, ex = a.x, ey = a.y + .6, ez = a.z;
                    double px = sx + (ex - sx) * u, py = sy + (ey - sy) * u, pz = sz + (ez - sz) * u;
                    d.setPos(px, py, pz);
                    float yaw = (float) Math.toDegrees(Math.atan2(-(ex - sx), ez - sz));
                    face(d, yaw, -25f);
                    d.setDeltaMovement(0, 0, 0);
                    if (t % 2 == 0) part(mc, ParticleTypes.BUBBLE, px, py, pz, 0, .05, 0);
                    if (t == 0) snd(mc, a, SoundEvents.DOLPHIN_JUMP, sx, sy, sz, 1f, .7f);
                }
                if (t == 9) {
                    snd(mc, a, SoundEvents.DOLPHIN_ATTACK, vx, vy, vz, 1.4f, .6f);
                    snd(mc, a, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, vx, vy, vz, 1f, 1f);
                    burst(mc, ParticleTypes.SPLASH, vx, vy + .5, vz, 40, .6);
                    burst(mc, ParticleTypes.DAMAGE_INDICATOR, vx, vy + 1, vz, 12, .4);
                    burst(mc, ParticleTypes.CRIT, vx, vy + 1, vz, 20, .6);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                }
                if (t > 9) {
                    double u = (t - 9) / 14.0;
                    double px = a.x - a.dx * 6 * u, pz = a.z - a.dz * 6 * u;
                    double py = a.y + .6 + Math.sin(u * Math.PI) * 2.2 - u * 3;
                    d.setPos(px, py, pz);
                    float yaw = (float) Math.toDegrees(Math.atan2(a.dx, -a.dz));
                    face(d, yaw, (float) (-40 + u * 80));
                    d.setDeltaMovement(0, 0, 0);
                    if (t % 2 == 0) part(mc, ParticleTypes.SPLASH, px, py, pz, 0, .1, 0);
                    if (t >= 23) {
                        burst(mc, ParticleTypes.SPLASH, px, a.y, pz, 25, .5);
                        Compat.remove(mc.level, d);
                        return true;
                    }
                }
            }
            case 2 -> { // atropelado (vagoneta)
                Entity c = a.prop;
                if (c == null) return true;
                if (t < 12) {
                    double u = t / 11.0;
                    double px = a.x - a.dx * 14 * (1 - u), pz = a.z - a.dz * 14 * (1 - u);
                    c.setPos(px, a.y, pz);
                    face(c, a.yaw + 90f, 0f);
                    c.setDeltaMovement(0, 0, 0);
                    if (t % 3 == 0) snd(mc, a, SoundEvents.NOTE_BLOCK_BIT, px, a.y, pz, 1.4f, .5f);
                    part(mc, ParticleTypes.CLOUD, px, a.y + .2, pz, 0, .02, 0);
                } else {
                    double k = t - 11;
                    double px = a.x + a.dx * 1.2 * k, pz = a.z + a.dz * 1.2 * k;
                    c.setPos(px, a.y, pz);
                    c.setDeltaMovement(0, 0, 0);
                    part(mc, ParticleTypes.CLOUD, px, a.y + .2, pz, 0, .02, 0);
                }
                if (t == 11) {
                    snd(mc, a, SoundEvents.PLAYER_ATTACK_KNOCKBACK, vx, vy, vz, 1.5f, .7f);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, vx, vy, vz, .7f, 1.5f);
                    burst(mc, ParticleTypes.EXPLOSION, vx, vy + 1, vz, 3, .3);
                    burst(mc, ParticleTypes.CRIT, vx, vy + 1, vz, 25, .8);
                }
                if (t >= 11 && v != null && !v.isRemoved()) {
                    v.setNoGravity(false);
                    if (t == 11) v.setDeltaMovement(a.dx * 1.4, .9, a.dz * 1.4);
                    part(mc, ParticleTypes.CRIT, v.getX(), v.getY() + 1, v.getZ(), 0, 0, 0);
                }
                if (t == 24) {
                    burst(mc, ParticleTypes.POOF, vx, vy + .5, vz, 30, .4);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                }
                if (t >= 26) {
                    Compat.remove(mc.level, c);
                    return true;
                }
            }
            case 3 -> { // raio
                if (t == 0) snd(mc, a, SoundEvents.LIGHTNING_BOLT_THUNDER, vx, vy, vz, 2f, 1f);
                if (t < 6) burst(mc, ParticleTypes.ELECTRIC_SPARK, vx, vy + 1, vz, 6, .8);
                if (t == 6) {
                    burst(mc, ParticleTypes.FLAME, vx, vy + 1, vz, 25, .5);
                    burst(mc, ParticleTypes.SMOKE, vx, vy + 1, vz, 25, .4);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                    return true;
                }
            }
            case 5 -> { // anjo e demonio brigando pelo corpo
                Entity an = a.prop, de = a.prop2;
                if (an == null || de == null) return true;
                double cx = a.x, cy = a.y + 2.2, cz = a.z;
                if (t == 0) {
                    snd(mc, a, SoundEvents.AMETHYST_BLOCK_CHIME, cx, cy, cz, 1.5f, 1.2f);
                    snd(mc, a, SoundEvents.BLAZE_SHOOT, cx, cy, cz, 1.2f, .6f);
                }
                if (t < 40) {
                    double th = t * .32, r = 2.4 - .9 * (.5 + .5 * Math.sin(t * .5));
                    double ax = cx + Math.cos(th) * r, az = cz + Math.sin(th) * r, dx2 = cx - Math.cos(th) * r, dz2 = cz - Math.sin(th) * r;
                    double ay = cy + Math.sin(t * .4) * .5, dy = cy - Math.sin(t * .4) * .5;
                    an.setPos(ax, ay, az);
                    de.setPos(dx2, dy, dz2);
                    face(an, (float) Math.toDegrees(Math.atan2(-(cx - ax), cz - az)), 0f);
                    face(de, (float) Math.toDegrees(Math.atan2(-(cx - dx2), cz - dz2)), 0f);
                    an.setDeltaMovement(0, 0, 0);
                    de.setDeltaMovement(0, 0, 0);
                    part(mc, ParticleTypes.END_ROD, ax, ay + .3, az, 0, .02, 0);
                    part(mc, ParticleTypes.FLAME, dx2, dy + .3, dz2, 0, .02, 0);
                    part(mc, ParticleTypes.SMOKE, dx2, dy + .4, dz2, 0, .03, 0);
                    if (v != null && !v.isRemoved()) {
                        v.setPos(a.x, a.y + .6 + Math.min(1.2, t * .04), a.z);
                        v.setDeltaMovement(0, 0, 0);
                    }
                    if (r < 1.7 && t % 3 == 0) {
                        burst(mc, ParticleTypes.ENCHANTED_HIT, cx, cy, cz, 10, .8);
                        burst(mc, ParticleTypes.CRIT, cx, cy, cz, 6, .8);
                        if (t % 6 == 0) snd(mc, a, SoundEvents.SHIELD_BLOCK, cx, cy, cz, 1.2f, .8f + mc.level.random.nextFloat() * .5f);
                    }
                } else {
                    double u = Math.min(1.0, (t - 40) / 18.0);
                    if (t == 40) {
                        mc.gui.setOverlayMessage(Component.literal(a.win == 0 ? "O ANJO venceu!" : "O DEMÔNIO venceu!").withStyle(a.win == 0 ? ChatFormatting.AQUA : ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
                    }
                    Entity winE = a.win == 0 ? an : de, loseE = a.win == 0 ? de : an;
                    double vyy = a.win == 0 ? a.y + 1.8 + u * 5 : a.y + 1.8 - u * 3.6;
                    if (v != null && !v.isRemoved()) {
                        v.setPos(a.x, vyy, a.z);
                        v.setDeltaMovement(0, 0, 0);
                    }
                    winE.setPos(a.x, vyy + 1.4, a.z);
                    loseE.setPos(a.x + a.dx * (2 + u * 6), cy + u * 4, a.z + a.dz * (2 + u * 6));
                    winE.setDeltaMovement(0, 0, 0);
                    loseE.setDeltaMovement(0, 0, 0);
                    if (a.win == 0) {
                        burst(mc, ParticleTypes.END_ROD, a.x, vyy + .8, a.z, 3, .2);
                        part(mc, ParticleTypes.HAPPY_VILLAGER, a.x, vyy + 1, a.z, 0, .05, 0);
                        part(mc, ParticleTypes.SMOKE, loseE.getX(), loseE.getY() + .4, loseE.getZ(), 0, .05, 0);
                    } else {
                        burst(mc, ParticleTypes.FLAME, a.x, vyy + .8, a.z, 3, .3);
                        part(mc, ParticleTypes.SOUL_FIRE_FLAME, a.x, vyy + 1, a.z, 0, .05, 0);
                        part(mc, ParticleTypes.END_ROD, loseE.getX(), loseE.getY() + .4, loseE.getZ(), 0, .05, 0);
                    }
                    if (t >= 58) {
                        if (a.win == 0) {
                            burst(mc, ParticleTypes.END_ROD, a.x, vyy + 1, a.z, 40, .6);
                            snd(mc, a, SoundEvents.PLAYER_LEVELUP, a.x, vyy, a.z, 1.2f, 1f);
                        } else {
                            burst(mc, ParticleTypes.FLAME, a.x, vyy + 1, a.z, 40, .6);
                            burst(mc, ParticleTypes.LARGE_SMOKE, a.x, vyy + 1, a.z, 20, .4);
                            snd(mc, a, SoundEvents.GHAST_SHOOT, a.x, vyy, a.z, 1.2f, .5f);
                        }
                        cleanup(mc, a);
                        return true;
                    }
                }
            }
            case 6 -> { // samurai: golpe pelas costas, o corpo sangra e morre ajoelhado
                Entity sm = a.prop;
                if (sm == null) return true;
                double bx = a.bx, bz = a.bz;
                ParticleOptions blood = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
                float toV = (float) Math.toDegrees(Math.atan2(bx, -bz));
                if (v != null && !v.isRemoved() && t < 44) {
                    if (v instanceof LivingEntity le) le.deathTime = 0;
                    v.setPose(net.minecraft.world.entity.Pose.CROUCHING);
                    v.setDeltaMovement(0, 0, 0);
                    v.setPos(a.x, a.y - (t > 6 ? Math.min(.25, (t - 6) * .02) : 0), a.z);
                }
                if (t <= 6) {
                    double u = t / 6.0, d = 8 - 6.7 * u;
                    sm.setPos(a.x + bx * d, a.y, a.z + bz * d);
                    face(sm, toV, 0f);
                    part(mc, ParticleTypes.CLOUD, sm.getX(), sm.getY() + .1, sm.getZ(), 0, .02, 0);
                } else if (t >= 16) {
                    double d = 1.3 + (t - 16) * .05;
                    sm.setPos(a.x + bx * d, a.y, a.z + bz * d);
                    face(sm, toV + 180f, 0f);
                } else {
                    sm.setPos(a.x + bx * 1.3, a.y, a.z + bz * 1.3);
                }
                sm.setDeltaMovement(0, 0, 0);
                if (t == 6 || t == 14) {
                    if (sm instanceof LivingEntity le) le.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                if (t == 6) {
                    snd(mc, a, SoundEvents.PLAYER_ATTACK_SWEEP, a.x, a.y + 1, a.z, 1.6f, .8f);
                    snd(mc, a, SoundEvents.PLAYER_ATTACK_CRIT, a.x, a.y + 1, a.z, 1.4f, .7f);
                    part(mc, ParticleTypes.SWEEP_ATTACK, a.x + bx * .6, a.y + 1.2, a.z + bz * .6, 0, 0, 0);
                    burst(mc, blood, a.x + bx * .3, a.y + 1.1, a.z + bz * .3, 60, 1.0);
                    burst(mc, ParticleTypes.DAMAGE_INDICATOR, a.x, a.y + 1.2, a.z, 12, .5);
                    burst(mc, ParticleTypes.CRIT, a.x, a.y + 1.2, a.z, 20, .8);
                }
                if (t == 14) part(mc, ParticleTypes.SWEEP_ATTACK, a.x + bx * 1.6, a.y + 1.2, a.z + bz * 1.6, 0, 0, 0);
                if (t > 6 && t < 44) {
                    int n = Math.max(1, 7 - (t - 6) / 6);
                    for (int i = 0; i < n; i++) {
                        part(mc, blood, a.x + bx * .3 + (mc.level.random.nextDouble() - .5) * .3, a.y + .7 + mc.level.random.nextDouble() * .6,
                                a.z + bz * .3 + (mc.level.random.nextDouble() - .5) * .3, bx * .1 + (mc.level.random.nextDouble() - .5) * .08, .08 + mc.level.random.nextDouble() * .1, bz * .1 + (mc.level.random.nextDouble() - .5) * .08);
                    }
                    if (t % 2 == 0) {
                        part(mc, blood, a.x + (mc.level.random.nextDouble() - .5) * (.6 + (t - 6) * .03), a.y + .1, a.z + (mc.level.random.nextDouble() - .5) * (.6 + (t - 6) * .03), 0, .02, 0);
                    }
                }
                if (t == 44) {
                    snd(mc, a, SoundEvents.PLAYER_DEATH, a.x, a.y, a.z, 1f, .8f);
                    burst(mc, ParticleTypes.SMOKE, a.x, a.y + .6, a.z, 25, .3);
                    burst(mc, blood, a.x, a.y + .6, a.z, 30, .6);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                }
                if (t >= 52) {
                    burst(mc, ParticleTypes.POOF, sm.getX(), sm.getY() + 1, sm.getZ(), 15, .3);
                    Compat.remove(mc.level, sm);
                    return true;
                }
            }
            default -> { // alma subindo
                if (t == 0) {
                    snd(mc, a, SoundEvents.SOUL_ESCAPE, vx, vy, vz, 1.4f, 1f);
                    if (v != null && !v.isRemoved()) Compat.remove(mc.level, v);
                }
                if (t < 45) {
                    double h = t * .09, r = .5 + Math.sin(t * .1) * .2;
                    for (int i = 0; i < 2; i++) {
                        double ang = t * .5 + i * Math.PI;
                        part(mc, ParticleTypes.SOUL_FIRE_FLAME, a.x + Math.cos(ang) * r, a.y + h, a.z + Math.sin(ang) * r, 0, .02, 0);
                        part(mc, ParticleTypes.SOUL, a.x + Math.cos(ang) * r * .5, a.y + h, a.z + Math.sin(ang) * r * .5, 0, .03, 0);
                    }
                } else {
                    burst(mc, ParticleTypes.END_ROD, a.x, a.y + 4, a.z, 20, .4);
                    return true;
                }
            }
        }
        return false;
    }
}

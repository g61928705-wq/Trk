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
        if (type > 33) type = mc.level.random.nextInt(34);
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
        } else if (type == 11) {
            a.prop = Compat.spawn(mc.level, EntityType.IRON_GOLEM, a.x - a.dx * 2.2, a.y, a.z - a.dz * 2.2, e -> e.setNoGravity(true));
        } else if (type == 15) {
            a.prop = Compat.spawn(mc.level, EntityType.TNT, a.x, a.y, a.z, e -> e.setNoGravity(true));
        } else if (type == 18) {
            a.prop = Compat.spawn(mc.level, EntityType.CREEPER, a.x + 1.3, a.y, a.z, e -> e.setNoGravity(true));
        } else if (type == 19) {
            a.prop = Compat.spawn(mc.level, EntityType.WARDEN, a.x + a.dx * 3, a.y - 2.8, a.z + a.dz * 3, e -> e.setNoGravity(true));
        } else if (type == 20) {
            a.prop = Compat.spawn(mc.level, EntityType.ENDERMAN, a.x - a.dz * 1.2, a.y, a.z + a.dx * 1.2, e -> e.setNoGravity(true));
        } else if (type == 21) {
            Compat.spawn(mc.level, EntityType.LIGHTNING_BOLT, a.x + a.dx * 4, a.y, a.z + a.dz * 4, e -> {
                if (e instanceof net.minecraft.world.entity.LightningBolt lb) lb.setVisualOnly(true);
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

    private ParticleOptions blk(net.minecraft.world.level.block.Block b) {
        return new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState());
    }

    private double rnd(Minecraft mc) {
        return mc.level.random.nextDouble() - .5;
    }

    private void ring(Minecraft mc, ParticleOptions p, double cx, double cy, double cz, double r, int n, double rot, double vy) {
        for (int i = 0; i < n; i++) {
            double ang = rot + i * Math.PI * 2 / n;
            part(mc, p, cx + Math.cos(ang) * r, cy, cz + Math.sin(ang) * r, 0, vy, 0);
        }
    }

    private void msg(Minecraft mc, String s, ChatFormatting... f) {
        if (Util.I.bo("killTxt")) mc.gui.setOverlayMessage(Component.literal(s).withStyle(f), false);
    }

    private void gone(Minecraft mc, Entity e) {
        if (e != null && !e.isRemoved()) Compat.remove(mc.level, e);
    }

    private void keep(Entity v, double x, double y, double z) {
        if (v != null && !v.isRemoved()) {
            v.setPos(x, y, z);
            v.setDeltaMovement(0, 0, 0);
        }
    }

    /** Animacoes novas (tipos 7 a 33). */
    private boolean extra(Minecraft mc, Anim a, int t, Entity v) {
        double h = v != null ? v.getBbHeight() : 1.8;
        double mid = a.y + h / 2;
        switch (a.type) {
            case 7 -> { // Kamehameha
                double px = mc.player.getX(), py = mc.player.getEyeY() - .3, pz = mc.player.getZ();
                if (t == 0) {
                    snd(mc, a, SoundEvents.BEACON_ACTIVATE, px, py, pz, 1.5f, 1.6f);
                    msg(mc, "KAME... HAME... HAAA!", ChatFormatting.AQUA, ChatFormatting.BOLD);
                }
                if (t < 12) {
                    double cx = px + a.dx * 1.2, cz = pz + a.dz * 1.2;
                    for (int i = 0; i < 6; i++) part(mc, ParticleTypes.END_ROD, cx + rnd(mc) * (2 - t * .15), py + rnd(mc) * (2 - t * .15), cz + rnd(mc) * (2 - t * .15), 0, 0, 0);
                } else if (t < 30) {
                    double u = Math.min(1, (t - 12) / 5.0);
                    for (int i = 0; i <= 24; i++) {
                        double f = i / 24.0 * u;
                        double x = px + (a.x - px) * f, y = py + (mid - py) * f, z = pz + (a.z - pz) * f;
                        part(mc, ParticleTypes.END_ROD, x, y, z, rnd(mc) * .04, rnd(mc) * .04, rnd(mc) * .04);
                        if (i % 3 == 0) part(mc, ParticleTypes.ELECTRIC_SPARK, x + rnd(mc) * .5, y + rnd(mc) * .5, z + rnd(mc) * .5, 0, 0, 0);
                    }
                }
                if (t == 17) snd(mc, a, SoundEvents.LIGHTNING_BOLT_THUNDER, a.x, mid, a.z, 1.5f, 1.4f);
                if (t == 18) {
                    part(mc, ParticleTypes.EXPLOSION_EMITTER, a.x, mid, a.z, 0, 0, 0);
                    burst(mc, ParticleTypes.END_ROD, a.x, mid, a.z, 60, 1.4);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, a.x, mid, a.z, 1.5f, .8f);
                    gone(mc, v);
                }
                return t >= 30;
            }
            case 8 -> { // Naruto: substituicao por tronco
                if (t == 0) {
                    gone(mc, v);
                    burst(mc, ParticleTypes.POOF, a.x, a.y + 1, a.z, 40, .5);
                    burst(mc, ParticleTypes.CLOUD, a.x, a.y + .8, a.z, 30, .4);
                    snd(mc, a, SoundEvents.ENDERMAN_TELEPORT, a.x, a.y, a.z, 1f, 1.8f);
                    msg(mc, "Kawarimi no Jutsu!", ChatFormatting.GOLD, ChatFormatting.BOLD);
                }
                if (t < 12) for (int i = 0; i < 4; i++) part(mc, blk(net.minecraft.world.level.block.Blocks.OAK_LOG), a.x + rnd(mc) * .6, a.y + .3 + t * .05, a.z + rnd(mc) * .6, 0, .02, 0);
                if (t == 12) {
                    burst(mc, ParticleTypes.POOF, a.x, a.y + .4, a.z, 20, .3);
                    return true;
                }
            }
            case 9 -> { // Super Saiyajin
                if (t == 0) {
                    snd(mc, a, SoundEvents.BEACON_AMBIENT, a.x, a.y, a.z, 1.5f, 1.2f);
                    msg(mc, "SUPER SAIYAJIN!", ChatFormatting.YELLOW, ChatFormatting.BOLD);
                }
                if (t < 40) {
                    keep(v, a.x, a.y + t * .02, a.z);
                    for (int i = 0; i < 5; i++) part(mc, ParticleTypes.FLAME, a.x + rnd(mc) * .9, a.y + rnd(mc) * .3, a.z + rnd(mc) * .9, 0, .12 + mc.level.random.nextDouble() * .1, 0);
                    part(mc, ParticleTypes.ELECTRIC_SPARK, a.x + rnd(mc) * 1.4, a.y + mc.level.random.nextDouble() * h, a.z + rnd(mc) * 1.4, 0, 0, 0);
                    if (t % 12 == 0) snd(mc, a, SoundEvents.LIGHTNING_BOLT_IMPACT, a.x, a.y, a.z, .5f, 2f);
                } else {
                    snd(mc, a, SoundEvents.TOTEM_USE, a.x, a.y, a.z, 1f, 1.2f);
                    burst(mc, ParticleTypes.END_ROD, a.x, a.y + 1, a.z, 50, 1.2);
                    burst(mc, ParticleTypes.FLAME, a.x, a.y + 1, a.z, 30, .8);
                    gone(mc, v);
                    return true;
                }
            }
            case 10 -> { // Chidori
                if (t == 0) msg(mc, "CHIDORI!", ChatFormatting.AQUA, ChatFormatting.BOLD);
                if (t < 20) {
                    burst(mc, ParticleTypes.ELECTRIC_SPARK, a.x, mid, a.z, 8, 1.2);
                    ring(mc, ParticleTypes.ELECTRIC_SPARK, a.x, mid, a.z, .9 - t * .03, 6, t * .8, 0);
                    if (t % 4 == 0) snd(mc, a, SoundEvents.LIGHTNING_BOLT_IMPACT, a.x, mid, a.z, .6f, 2f);
                } else {
                    burst(mc, ParticleTypes.ELECTRIC_SPARK, a.x, mid, a.z, 70, 1.4);
                    snd(mc, a, SoundEvents.LIGHTNING_BOLT_THUNDER, a.x, mid, a.z, 1f, 1.6f);
                    gone(mc, v);
                    return true;
                }
            }
            case 11 -> { // One Punch Man
                Entity gl = a.prop;
                if (t == 0) msg(mc, "ONE PUNCH!", ChatFormatting.YELLOW, ChatFormatting.BOLD);
                if (gl != null) {
                    gl.setPos(a.x - a.dx * 2.2, a.y, a.z - a.dz * 2.2);
                    face(gl, a.yaw, 0f);
                    if (t == 8 && gl instanceof LivingEntity le) le.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    if (t >= 16) {
                        gone(mc, gl);
                        a.prop = null;
                    }
                }
                if (t == 8) {
                    snd(mc, a, SoundEvents.PLAYER_ATTACK_KNOCKBACK, a.x, mid, a.z, 1.6f, .6f);
                    part(mc, ParticleTypes.EXPLOSION_EMITTER, a.x, mid, a.z, 0, 0, 0);
                    gone(mc, v);
                }
                if (t >= 8 && t < 30) {
                    double s = t - 8, x = a.x + a.dx * s * 1.4, y = a.y + 1 + s * 1.6, z = a.z + a.dz * s * 1.4;
                    burst(mc, ParticleTypes.CLOUD, x, y, z, 4, .2);
                    part(mc, ParticleTypes.FLAME, x, y, z, 0, 0, 0);
                    part(mc, ParticleTypes.CRIT, x, y, z, rnd(mc) * .2, rnd(mc) * .2, rnd(mc) * .2);
                }
                if (t == 30) {
                    double s = 22, x = a.x + a.dx * s * 1.4, y = a.y + 1 + s * 1.6, z = a.z + a.dz * s * 1.4;
                    burst(mc, ParticleTypes.FIREWORK, x, y, z, 50, 1.2);
                    burst(mc, ParticleTypes.END_ROD, x, y, z, 30, 1);
                    snd(mc, a, SoundEvents.FIREWORK_ROCKET_TWINKLE, a.x, a.y + 2, a.z, 2f, 1f);
                    return true;
                }
            }
            case 12 -> { // Death Note
                if (t == 0) {
                    msg(mc, "O nome foi escrito no caderno...", ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.BELL_BLOCK, a.x, a.y, a.z, 1.5f, .5f);
                }
                if (t < 34) {
                    keep(v, a.x, a.y, a.z);
                    ring(mc, ParticleTypes.SQUID_INK, a.x, a.y + .1 + t * .05, a.z, .9, 6, t * .4, .02);
                    part(mc, ParticleTypes.SMOKE, a.x + rnd(mc) * .5, a.y + h, a.z + rnd(mc) * .5, 0, .04, 0);
                    if (t % 12 == 6) snd(mc, a, SoundEvents.BELL_BLOCK, a.x, a.y, a.z, .8f, .5f);
                } else {
                    burst(mc, ParticleTypes.SOUL, a.x, a.y + 1, a.z, 20, .5);
                    gone(mc, v);
                    return true;
                }
            }
            case 13 -> { // Bigorna (cartoon)
                if (t < 10) {
                    for (int i = 0; i < 6; i++) part(mc, blk(net.minecraft.world.level.block.Blocks.ANVIL), a.x + rnd(mc) * .8, a.y + 11 - t * 1.1, a.z + rnd(mc) * .8, 0, -.4, 0);
                }
                if (t == 10) {
                    snd(mc, a, SoundEvents.ANVIL_LAND, a.x, a.y, a.z, 1.6f, .8f);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.ANVIL), a.x, a.y + .3, a.z, 40, 1);
                    burst(mc, ParticleTypes.CLOUD, a.x, a.y + .2, a.z, 25, .8);
                    msg(mc, "SPLAT!", ChatFormatting.GRAY, ChatFormatting.BOLD);
                    gone(mc, v);
                }
                if (t > 12 && t < 44) {
                    ring(mc, ParticleTypes.CRIT, a.x, a.y + .6, a.z, .5, 3, t * .5, 0);
                    if (t % 5 == 0) part(mc, ParticleTypes.NOTE, a.x + rnd(mc) * .5, a.y + 1, a.z + rnd(mc) * .5, mc.level.random.nextDouble(), 0, 0);
                }
                return t >= 44;
            }
            case 14 -> { // Estrelinhas girando (Tom e Jerry)
                if (t == 0) {
                    snd(mc, a, SoundEvents.NOTE_BLOCK_BELL, a.x, a.y, a.z, 1.5f, 1.6f);
                    msg(mc, "Tonto!", ChatFormatting.YELLOW, ChatFormatting.BOLD);
                }
                if (t < 44) {
                    ring(mc, ParticleTypes.CRIT, a.x, a.y + h + .4, a.z, .55, 5, t * .35, 0);
                    ring(mc, ParticleTypes.END_ROD, a.x, a.y + h + .4, a.z, .55, 2, -t * .35, 0);
                    if (t % 6 == 0) part(mc, ParticleTypes.NOTE, a.x, a.y + h + .8, a.z, mc.level.random.nextDouble(), 0, 0);
                } else {
                    burst(mc, ParticleTypes.POOF, a.x, a.y + 1, a.z, 20, .4);
                    gone(mc, v);
                    return true;
                }
            }
            case 15 -> { // TNT de desenho
                Entity tnt = a.prop;
                if (tnt != null) tnt.setPos(a.x, a.y, a.z);
                if (t == 0) {
                    snd(mc, a, SoundEvents.TNT_PRIMED, a.x, a.y, a.z, 1.5f, 1f);
                    msg(mc, "BOOM!", ChatFormatting.RED, ChatFormatting.BOLD);
                }
                if (t < 22) part(mc, ParticleTypes.SMOKE, a.x, a.y + 1.2, a.z, rnd(mc) * .05, .08, rnd(mc) * .05);
                if (t == 22) {
                    gone(mc, tnt);
                    gone(mc, v);
                    part(mc, ParticleTypes.EXPLOSION_EMITTER, a.x, a.y + .5, a.z, 0, 0, 0);
                    burst(mc, ParticleTypes.FLAME, a.x, a.y + .5, a.z, 50, 1.2);
                    burst(mc, ParticleTypes.LARGE_SMOKE, a.x, a.y + .5, a.z, 40, 1);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, a.x, a.y, a.z, 1.6f, .9f);
                }
                if (t > 22 && t < 44) {
                    part(mc, ParticleTypes.ASH, a.x + rnd(mc) * .8, a.y + .5, a.z + rnd(mc) * .8, 0, .05, 0);
                    part(mc, ParticleTypes.SMOKE, a.x + rnd(mc) * .5, a.y + 1, a.z + rnd(mc) * .5, 0, .05, 0);
                }
                return t >= 44;
            }
            case 16 -> { // Buraco no chao
                if (t == 0) {
                    snd(mc, a, SoundEvents.GRAVEL_BREAK, a.x, a.y, a.z, 1.5f, .6f);
                    msg(mc, "Ploft!", ChatFormatting.GOLD, ChatFormatting.BOLD);
                }
                if (t < 14) {
                    keep(v, a.x, a.y - t * .16, a.z);
                    ring(mc, blk(net.minecraft.world.level.block.Blocks.DIRT), a.x, a.y + .1, a.z, .9, 6, t, .12);
                } else {
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.DIRT), a.x, a.y + .3, a.z, 30, .8);
                    burst(mc, ParticleTypes.CLOUD, a.x, a.y + .2, a.z, 15, .4);
                    gone(mc, v);
                    return true;
                }
            }
            case 17 -> { // Balao que estoura
                if (t == 0) {
                    snd(mc, a, SoundEvents.PUFFER_FISH_BLOW_UP, a.x, a.y, a.z, 1.5f, .8f);
                    msg(mc, "POP!", ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
                }
                if (t < 30) {
                    keep(v, a.x, a.y + t * .13, a.z);
                    ring(mc, ParticleTypes.CLOUD, a.x, a.y + t * .13 + h / 2, a.z, .4 + t * .03, 8, t * .3, 0);
                    part(mc, ParticleTypes.BUBBLE_POP, a.x + rnd(mc), a.y + t * .13 + 1, a.z + rnd(mc), 0, 0, 0);
                } else {
                    double y = a.y + 30 * .13 + h / 2;
                    snd(mc, a, SoundEvents.FIREWORK_ROCKET_BLAST, a.x, y, a.z, 2f, 1.3f);
                    burst(mc, ParticleTypes.FIREWORK, a.x, y, a.z, 60, .9);
                    burst(mc, ParticleTypes.BUBBLE_POP, a.x, y, a.z, 30, .8);
                    gone(mc, v);
                    return true;
                }
            }
            case 18 -> { // Creeper
                Entity c = a.prop;
                if (c != null) {
                    double j = t * .004;
                    c.setPos(a.x + 1.3 + rnd(mc) * j, a.y, a.z + rnd(mc) * j);
                    face(c, a.yaw + 90f, 0f);
                }
                if (t == 0) {
                    snd(mc, a, SoundEvents.CREEPER_PRIMED, a.x, a.y, a.z, 1.5f, 1f);
                    msg(mc, "Ssssss...", ChatFormatting.GREEN, ChatFormatting.BOLD);
                }
                if (t < 22 && t % 3 == 0) part(mc, ParticleTypes.SMOKE, a.x + 1.3, a.y + 1.2, a.z, 0, .05, 0);
                if (t == 22) {
                    gone(mc, c);
                    gone(mc, v);
                    part(mc, ParticleTypes.EXPLOSION_EMITTER, a.x + .6, a.y + .8, a.z, 0, 0, 0);
                    burst(mc, ParticleTypes.LARGE_SMOKE, a.x + .6, a.y + .8, a.z, 30, 1);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, a.x, a.y, a.z, 1.6f, 1f);
                }
                return t >= 28;
            }
            case 19 -> { // Warden
                Entity w = a.prop;
                if (w == null) return true;
                double wx = a.x + a.dx * 3, wz = a.z + a.dz * 3;
                double wy = t < 10 ? a.y - 2.8 + t * .28 : (t < 32 ? a.y : a.y - (t - 32) * .35);
                w.setPos(wx, wy, wz);
                w.setDeltaMovement(0, 0, 0);
                face(w, a.yaw + 180f, 0f);
                if (t == 0) snd(mc, a, SoundEvents.WARDEN_EMERGE, wx, a.y, wz, 1.6f, 1f);
                if (t < 10) ring(mc, blk(net.minecraft.world.level.block.Blocks.SCULK), wx, a.y + .1, wz, .8, 6, t, .1);
                if (t == 16) {
                    snd(mc, a, SoundEvents.WARDEN_SONIC_BOOM, wx, a.y + 1.5, wz, 1.6f, 1f);
                    for (int i = 0; i <= 6; i++) {
                        double f = i / 6.0;
                        part(mc, ParticleTypes.SONIC_BOOM, wx + (a.x - wx) * f, a.y + 1.8 + (mid - a.y - 1.8) * f, wz + (a.z - wz) * f, 0, 0, 0);
                    }
                }
                if (t == 18) {
                    burst(mc, ParticleTypes.SCULK_SOUL, a.x, mid, a.z, 30, .8);
                    burst(mc, ParticleTypes.SCULK_CHARGE_POP, a.x, mid, a.z, 20, .6);
                    gone(mc, v);
                }
                if (t >= 44) {
                    gone(mc, w);
                    return true;
                }
            }
            case 20 -> { // Enderman leva o corpo
                Entity e = a.prop;
                if (e != null) {
                    e.setPos(a.x - a.dz * 1.2, a.y, a.z + a.dx * 1.2);
                    face(e, a.yaw + 90f, 0f);
                }
                if (t == 0) {
                    snd(mc, a, SoundEvents.ENDERMAN_SCREAM, a.x, a.y, a.z, 1.6f, .8f);
                    msg(mc, "Ele te levou...", ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
                }
                if (t < 12) burst(mc, ParticleTypes.PORTAL, a.x, a.y + 1, a.z, 6, 1.5);
                if (t == 12) {
                    burst(mc, ParticleTypes.PORTAL, a.x, a.y + 1, a.z, 80, 2);
                    burst(mc, ParticleTypes.REVERSE_PORTAL, a.x, a.y + 1, a.z, 30, 1);
                    snd(mc, a, SoundEvents.ENDERMAN_TELEPORT, a.x, a.y, a.z, 1.5f, .7f);
                    gone(mc, e);
                    gone(mc, v);
                    return true;
                }
            }
            case 21 -> { // Herobrine: olhos brancos
                double ex = a.x + a.dx * 4, ez = a.z + a.dz * 4;
                if (t == 0) {
                    snd(mc, a, SoundEvents.AMBIENT_CAVE, a.x, a.y, a.z, 1.5f, .6f);
                    msg(mc, "Alguem observa...", ChatFormatting.WHITE, ChatFormatting.ITALIC);
                }
                if (t >= 5 && t < 44 && (t % 9 < 7)) {
                    part(mc, ParticleTypes.END_ROD, ex - a.dz * .15, a.y + 1.8, ez + a.dx * .15, 0, 0, 0);
                    part(mc, ParticleTypes.END_ROD, ex + a.dz * .15, a.y + 1.8, ez - a.dx * .15, 0, 0, 0);
                }
                if (t < 30) part(mc, ParticleTypes.SMOKE, ex + rnd(mc), a.y + rnd(mc) + .6, ez + rnd(mc), 0, .01, 0);
                if (t == 30) {
                    burst(mc, ParticleTypes.SMOKE, a.x, a.y + 1, a.z, 30, .4);
                    gone(mc, v);
                }
                return t >= 46;
            }
            case 22 -> { // Jumpscare
                if (t == 0) {
                    part(mc, ParticleTypes.ELDER_GUARDIAN, mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(), 0, 0, 0);
                    snd(mc, a, SoundEvents.ELDER_GUARDIAN_CURSE, mc.player.getX(), mc.player.getY(), mc.player.getZ(), 2f, .7f);
                    msg(mc, "BUU!", ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                    burst(mc, ParticleTypes.SMOKE, a.x, a.y + 1, a.z, 25, .4);
                    gone(mc, v);
                }
                return t >= 30;
            }
            case 23 -> { // Dark Souls: VOCE MORREU
                if (t == 0) {
                    msg(mc, "VOCÊ MORREU", ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.WITHER_DEATH, a.x, a.y, a.z, .8f, .5f);
                    snd(mc, a, SoundEvents.BELL_BLOCK, a.x, a.y, a.z, 1.2f, .4f);
                }
                if (t < 40) {
                    ring(mc, ParticleTypes.SQUID_INK, a.x, a.y + .1, a.z, .6 + t * .04, 6, t * .2, .01);
                    part(mc, ParticleTypes.LARGE_SMOKE, a.x + rnd(mc), a.y + .5, a.z + rnd(mc), 0, .03, 0);
                } else {
                    burst(mc, ParticleTypes.SOUL, a.x, a.y + 1, a.z, 30, .6);
                    gone(mc, v);
                }
                return t >= 60;
            }
            case 24 -> { // Mario: morte
                if (t == 0) msg(mc, "GAME OVER", ChatFormatting.RED, ChatFormatting.BOLD);
                if (t < 10) {
                    keep(v, a.x, a.y, a.z);
                    ring(mc, ParticleTypes.CRIT, a.x, a.y + h + .2, a.z, .4, 3, t, 0);
                } else {
                    double s = (t - 10) / 20.0;
                    keep(v, a.x, a.y + 5 * s - 11 * s * s, a.z);
                    if (t == 10) snd(mc, a, SoundEvents.NOTE_BLOCK_PLING, a.x, a.y, a.z, 1.6f, 1.2f);
                    if (t == 14) snd(mc, a, SoundEvents.NOTE_BLOCK_PLING, a.x, a.y, a.z, 1.6f, .8f);
                    if (t == 18) snd(mc, a, SoundEvents.NOTE_BLOCK_PLING, a.x, a.y, a.z, 1.6f, .5f);
                    part(mc, ParticleTypes.NOTE, a.x, a.y + 5 * s - 11 * s * s + h, a.z, mc.level.random.nextDouble(), 0, 0);
                    if (s >= 1.2) {
                        gone(mc, v);
                        return true;
                    }
                }
            }
            case 25 -> { // Fortnite: ELIMINADO
                if (t == 0) {
                    msg(mc, "ELIMINADO", ChatFormatting.YELLOW, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.EXPERIENCE_ORB_PICKUP, a.x, a.y, a.z, 1.6f, .6f);
                }
                if (t == 8) gone(mc, v);
                if (t < 34) {
                    for (int i = 0; i < 4; i++) part(mc, ParticleTypes.END_ROD, a.x + rnd(mc) * .3, a.y + i * 2 + (t * .6) % 2, a.z + rnd(mc) * .3, 0, .2, 0);
                    ring(mc, ParticleTypes.ENCHANT, a.x, a.y + .3, a.z, .8, 4, t * .3, .1);
                } else {
                    burst(mc, ParticleTypes.FIREWORK, a.x, a.y + 2, a.z, 60, 1);
                    snd(mc, a, SoundEvents.PLAYER_LEVELUP, a.x, a.y, a.z, 1.2f, 1.4f);
                    return true;
                }
            }
            case 26 -> { // Fatality
                if (t == 0) {
                    msg(mc, "FATALITY", ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.BELL_BLOCK, a.x, a.y, a.z, 2f, .3f);
                }
                if (t < 10) {
                    keep(v, a.x + rnd(mc) * .15, a.y, a.z + rnd(mc) * .15);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK), a.x, mid, a.z, 8, .5);
                }
                if (t == 10) {
                    gone(mc, v);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK), a.x, mid, a.z, 150, 1.6);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.BONE_BLOCK), a.x, mid, a.z, 40, 1.2);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, a.x, a.y, a.z, 1.4f, .6f);
                }
                if (t > 10 && t < 30) part(mc, blk(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK), a.x + rnd(mc) * 2, a.y + 3, a.z + rnd(mc) * 2, 0, -.2, 0);
                return t >= 32;
            }
            case 27 -> { // Among Us: ejetado
                if (t == 0) {
                    msg(mc, "Foi ejetado.", ChatFormatting.RED, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.PORTAL_TRIGGER, a.x, a.y, a.z, .4f, 1.8f);
                }
                if (t < 46) {
                    double x = a.x + a.dx * t * .35, y = a.y + 1 + t * .05, z = a.z + a.dz * t * .35;
                    keep(v, x, y, z);
                    if (v != null && !v.isRemoved()) face(v, t * 30f, 0f);
                    part(mc, ParticleTypes.END_ROD, x, y + h / 2, z, 0, 0, 0);
                    part(mc, ParticleTypes.CRIT, x + rnd(mc), y + rnd(mc), z + rnd(mc), 0, 0, 0);
                    if (t % 3 == 0) part(mc, ParticleTypes.END_ROD, a.x + a.dx * rnd(mc) * 30 + rnd(mc) * 4, a.y + 2 + rnd(mc) * 4, a.z + a.dz * rnd(mc) * 30 + rnd(mc) * 4, 0, 0, 0);
                } else {
                    gone(mc, v);
                    burst(mc, ParticleTypes.FIREWORK, a.x + a.dx * 16, a.y + 3, a.z + a.dz * 16, 25, .6);
                    return true;
                }
            }
            case 28 -> { // Headshot
                if (t == 0) {
                    double hy = a.y + h * .9;
                    msg(mc, "HEADSHOT!", ChatFormatting.RED, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.ARROW_HIT_PLAYER, mc.player.getX(), mc.player.getY(), mc.player.getZ(), 1.6f, 1.4f);
                    snd(mc, a, SoundEvents.GLASS_BREAK, a.x, hy, a.z, 1f, 1.6f);
                    for (int i = 0; i < 50; i++) part(mc, blk(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK), a.x, hy, a.z, a.dx * .4 + rnd(mc) * .3, rnd(mc) * .3 + .1, a.dz * .4 + rnd(mc) * .3);
                    burst(mc, ParticleTypes.CRIT, a.x, hy, a.z, 20, .8);
                }
                return t >= 10;
            }
            case 29 -> { // Pokebola
                double by = a.y + .3;
                if (t == 0) msg(mc, "Vai, Pokébola!", ChatFormatting.RED, ChatFormatting.BOLD);
                if (t < 20) {
                    double r = Math.max(.1, 1.3 - t * .06);
                    for (int i = 0; i < 8; i++) {
                        double ang = t * .6 + i * Math.PI / 4;
                        part(mc, blk(i % 2 == 0 ? net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK : net.minecraft.world.level.block.Blocks.WHITE_CONCRETE), a.x + Math.cos(ang) * r, mid + (a.y + .3 - mid) * (t / 20.0), a.z + Math.sin(ang) * r, 0, 0, 0);
                    }
                    keep(v, a.x, a.y, a.z);
                }
                if (t == 20) gone(mc, v);
                if (t >= 20 && t < 56) {
                    double sh = (t == 26 || t == 36 || t == 46 || (t > 26 && t < 30) || (t > 36 && t < 40) || (t > 46 && t < 50)) ? Math.sin(t * 2) * .2 : 0;
                    part(mc, blk(net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK), a.x + sh, by + .2, a.z, 0, 0, 0);
                    part(mc, blk(net.minecraft.world.level.block.Blocks.WHITE_CONCRETE), a.x + sh, by - .1, a.z, 0, 0, 0);
                    if (t == 28 || t == 38 || t == 48) snd(mc, a, SoundEvents.LEVER_CLICK, a.x, a.y, a.z, 1.4f, .8f);
                }
                if (t == 56) {
                    burst(mc, ParticleTypes.FIREWORK, a.x, by + .5, a.z, 50, .8);
                    snd(mc, a, SoundEvents.PLAYER_LEVELUP, a.x, a.y, a.z, 1.2f, 1.3f);
                    msg(mc, "Capturado!", ChatFormatting.GREEN, ChatFormatting.BOLD);
                    return true;
                }
            }
            case 30 -> { // Thanos: cinzas
                if (t == 0) {
                    msg(mc, "Eu não me sinto bem...", ChatFormatting.GRAY, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.FIRE_EXTINGUISH, a.x, a.y, a.z, 1.4f, .6f);
                }
                if (t < 28) {
                    for (int i = 0; i < 7; i++) {
                        part(mc, blk(net.minecraft.world.level.block.Blocks.GRAY_CONCRETE_POWDER), a.x + rnd(mc) * .6, a.y + mc.level.random.nextDouble() * h, a.z + rnd(mc) * .6, a.dx * .05 + .03, .03, a.dz * .05 + .03);
                    }
                    part(mc, ParticleTypes.ASH, a.x + rnd(mc) * .6, a.y + mc.level.random.nextDouble() * h, a.z + rnd(mc) * .6, .05, .03, .05);
                    if (t == 14) gone(mc, v);
                }
                return t >= 40;
            }
            case 31 -> { // Sub-Zero: congela e quebra
                if (t == 0) {
                    msg(mc, "CONGELADO!", ChatFormatting.AQUA, ChatFormatting.BOLD);
                    snd(mc, a, SoundEvents.GLASS_PLACE, a.x, a.y, a.z, 1.6f, .6f);
                }
                if (t < 14) {
                    keep(v, a.x, a.y, a.z);
                    burst(mc, ParticleTypes.SNOWFLAKE, a.x, mid, a.z, 8, .8);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.PACKED_ICE), a.x, a.y + .5 + t * .07, a.z, 4, .3);
                } else {
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.ICE), a.x, mid, a.z, 120, 1.2);
                    burst(mc, ParticleTypes.SNOWFLAKE, a.x, mid, a.z, 40, 1);
                    snd(mc, a, SoundEvents.GLASS_BREAK, a.x, a.y, a.z, 2f, .7f);
                    gone(mc, v);
                    return true;
                }
            }
            case 32 -> { // Meteoro
                double sx = a.x + a.dx * 12, sy = a.y + 22, sz = a.z + a.dz * 12;
                if (t == 0) {
                    snd(mc, a, SoundEvents.FIRECHARGE_USE, a.x, a.y, a.z, 2f, .5f);
                    msg(mc, "METEORO!", ChatFormatting.GOLD, ChatFormatting.BOLD);
                }
                if (t < 20) {
                    double u = t / 20.0, x = sx + (a.x - sx) * u, y = sy + (a.y - sy) * u, z = sz + (a.z - sz) * u;
                    burst(mc, ParticleTypes.FLAME, x, y, z, 6, .3);
                    burst(mc, ParticleTypes.LARGE_SMOKE, x, y, z, 3, .2);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK), x, y, z, 5, .3);
                } else if (t == 20) {
                    part(mc, ParticleTypes.EXPLOSION_EMITTER, a.x, a.y + .5, a.z, 0, 0, 0);
                    burst(mc, ParticleTypes.FLAME, a.x, a.y + .5, a.z, 80, 1.4);
                    burst(mc, ParticleTypes.LAVA, a.x, a.y + .5, a.z, 30, 1);
                    burst(mc, blk(net.minecraft.world.level.block.Blocks.NETHERRACK), a.x, a.y + .5, a.z, 40, 1.2);
                    snd(mc, a, SoundEvents.GENERIC_EXPLODE, a.x, a.y, a.z, 2f, .6f);
                    gone(mc, v);
                } else if (t < 40) {
                    ring(mc, ParticleTypes.FLAME, a.x, a.y + .1, a.z, 1 + (t - 20) * .05, 4, t, .02);
                }
                return t >= 44;
            }
            default -> { // buraco negro
                double cy = a.y + 3;
                if (t == 0) {
                    snd(mc, a, SoundEvents.PORTAL_AMBIENT, a.x, a.y, a.z, 1.6f, .5f);
                    msg(mc, "Buraco negro!", ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
                }
                if (t < 30) {
                    double r = 1.8 - t * .05;
                    ring(mc, ParticleTypes.SQUID_INK, a.x, cy, a.z, r, 8, t * .5, 0);
                    ring(mc, ParticleTypes.PORTAL, a.x, cy + .1, a.z, r * 1.4, 6, -t * .4, 0);
                    part(mc, ParticleTypes.SMOKE, a.x, cy, a.z, 0, 0, 0);
                    keep(v, a.x, a.y + (cy - a.y - h) * (t / 30.0), a.z);
                } else {
                    burst(mc, ParticleTypes.PORTAL, a.x, cy, a.z, 60, 1.5);
                    snd(mc, a, SoundEvents.ENDERMAN_TELEPORT, a.x, cy, a.z, 1.4f, .5f);
                    gone(mc, v);
                    return true;
                }
            }
        }
        return false;
    }

    /** Anda um passo da animacao; true = acabou. */
    private boolean step(Minecraft mc, Anim a) {
        int t = a.t++;
        Entity v = a.victim;
        if (a.type >= 7) return extra(mc, a, t, v);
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

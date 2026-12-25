package com.modtexturas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Cosmeticos 3D de verdade: bonecos (armor stand) invisiveis so no seu cliente, usando um item com modelo 3D
 * proprio na cabeca. So voce ve.
 */
public final class Cosmetics3D {
    public static final Cosmetics3D I = new Cosmetics3D();

    static final String[] MODELS = Cosmetics3DData.MODELS;
    public static final String[] HEAD_N = Cosmetics3DData.HEAD_N;
    static final String[] HEAD_K = Cosmetics3DData.HEAD_K;
    public static final String[] BACK_N = Cosmetics3DData.BACK_N;
    static final String[] BACK_K = Cosmetics3DData.BACK_K;
    public static final String[] AURA_N = Cosmetics3DData.AURA_N;
    static final String[] AURA_K = Cosmetics3DData.AURA_K;
    public static final String[] HAND_N = Cosmetics3DData.HAND_N;
    static final String[] HAND_K = Cosmetics3DData.HAND_K;
    public static final String[] SIDE = {"Esquerda", "Direita"};
    public static final String[] ARM = {"Baixo", "Frente", "Levantado"};
    public static final String[] ADJ = {"-0.20", "-0.10", "0", "+0.10", "+0.20", "+0.30"};

    private ClientLevel lvl;
    private final ArmorStand[] st = new ArmorStand[4];
    private final String[] cur = new String[4];
    private int t = 0;
    private float spin = 0;

    private static int id(String key) {
        for (int i = 0; i < MODELS.length; i++) if (MODELS[i].equals(key)) return i + 1;
        return 1;
    }

    private void clear(int i) {
        if (st[i] != null && lvl != null) {
            try {
                Compat.remove(lvl, st[i]);
            } catch (Throwable ignored) {
            }
        }
        st[i] = null;
        cur[i] = null;
    }

    private void clearAll() {
        for (int i = 0; i < 4; i++) clear(i);
    }

    public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clearAll();
            lvl = null;
            return;
        }
        if (mc.level != lvl) {
            for (int i = 0; i < 4; i++) {
                st[i] = null;
                cur[i] = null;
            }
            lvl = mc.level;
        }
        Util U = Util.I;
        String[] want = {HEAD_K[Math.min(U.b("c3Head"), HEAD_K.length - 1)], BACK_K[Math.min(U.b("c3Back"), BACK_K.length - 1)],
                AURA_K[Math.min(U.b("c3Aura"), AURA_K.length - 1)], HAND_K[Math.min(U.b("c3Hand"), HAND_K.length - 1)]};
        Player p = mc.player;
        boolean hidden = p.isInvisible() || p.isSpectator();
        if (hidden || (want[0] == null && want[1] == null && want[2] == null && want[3] == null)) {
            clearAll();
            return;
        }
        t++;
        spin += 6f;
        boolean first = mc.options.getCameraType().isFirstPerson();
        float flip = U.b("c3Flip") == 1 ? 180f : 0f;
        double adj = Double.parseDouble(ADJ[Math.min(U.b("c3Adj"), ADJ.length - 1)].replace("+", ""));
        double y = p.getY() - (p.isCrouching() ? 0.2 : 0.094) + adj;
        for (int i = 0; i < 4; i++) {
            String w = want[i];
            if (w == null) {
                clear(i);
                continue;
            }
            if (i == 1 && Cosmetics3DData.BACK_W[Math.min(U.b("c3Back"), Cosmetics3DData.BACK_W.length - 1)] && ((t / 8) & 1) == 1) w = w + "_b";
            if (st[i] != null && st[i].isRemoved()) st[i] = null;
            String tag = i == 3 ? w + U.b("c3Side") : w;
            if (st[i] == null || !tag.equals(cur[i])) {
                clear(i);
                final String key = w;
                final int idx = i;
                final boolean left = U.b("c3Side") == 0;
                final int idm = id(w);
                Entity e = Compat.spawn(lvl, EntityType.ARMOR_STAND, p.getX(), y, p.getZ(), en -> {
                    ArmorStand a = (ArmorStand) en;
                    a.setInvisible(true);
                    a.setNoGravity(true);
                    if (idx == 3) {
                        a.setShowArms(true);
                        a.setItemSlot(left ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND, Compat.cosmStack(idm, key));
                    } else {
                        a.setItemSlot(EquipmentSlot.HEAD, Compat.cosmStack(idm, key));
                    }
                });
                if (!(e instanceof ArmorStand)) continue;
                st[i] = (ArmorStand) e;
                cur[i] = tag;
            }
            ArmorStand a = st[i];
            float yaw = i == 0 ? p.yHeadRot : (i == 1 || i == 3) ? p.yBodyRot : spin;
            yaw += flip;
            a.xOld = a.xo = p.xo;
            a.yOld = a.yo = a.getY();
            a.zOld = a.zo = p.zo;
            a.yRotO = a.getYRot();
            a.yBodyRotO = a.yBodyRot;
            a.yHeadRotO = a.yHeadRot;
            double ay = first && i != 1 ? y - 1000 : y;
            a.setPos(p.getX(), ay, p.getZ());
            a.xOld = p.xo;
            a.zOld = p.zo;
            a.yOld = ay;
            a.setYRot(yaw);
            a.yBodyRot = yaw;
            a.yHeadRot = yaw;
            if (i == 0) a.setHeadPose(new Rotations(p.getXRot(), 0f, 0f));
            if (i == 3) {
                float base = new float[]{0f, -50f, -110f}[Math.min(2, U.b("c3Arm"))];
                float sw = p.getAttackAnim(0f);
                float x = base - (float) Math.sin(sw * Math.PI) * 90f;
                if (U.b("c3Side") == 0) a.setLeftArmPose(new Rotations(x, 0f, 0f));
                else a.setRightArmPose(new Rotations(x, 0f, 0f));
            }
        }
    }
}

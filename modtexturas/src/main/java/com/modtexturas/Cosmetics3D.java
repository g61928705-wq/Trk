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

    /** Ordem = id do modelo (indice + 1). Tem de bater com o gerador. */
    static final String[] MODELS = {"head_crown", "head_ice", "head_halo", "head_horns", "head_balaclava", "head_menpo", "head_kabuto",
            "head_oni", "head_skull", "back_angel", "back_angel_b", "back_demon", "back_demon_b", "back_dragon", "back_dragon_b",
            "back_butterfly", "back_butterfly_b", "back_katana", "back_katanas", "back_buster", "back_cape_red", "back_cape_black",
            "aura_blue", "aura_gold", "aura_fire", "aura_dark", "aura_orbs", "aura_pillar"};

    public static final String[] HEAD_N = {"Nenhum", "Coroa de ouro", "Coroa de gelo", "Halo de anjo", "Chifres", "Balaclava", "Máscara menpo (samurai)", "Elmo kabuto", "Máscara oni", "Caveira"};
    static final String[] HEAD_K = {null, "head_crown", "head_ice", "head_halo", "head_horns", "head_balaclava", "head_menpo", "head_kabuto", "head_oni", "head_skull"};
    public static final String[] BACK_N = {"Nenhum", "Asas de anjo", "Asas de demônio", "Asas de dragão", "Asas de borboleta", "Katana nas costas", "Duas katanas", "Espadão gigante", "Capa vermelha", "Capa preta"};
    static final String[] BACK_K = {null, "back_angel", "back_demon", "back_dragon", "back_butterfly", "back_katana", "back_katanas", "back_buster", "back_cape_red", "back_cape_black"};
    public static final String[] AURA_N = {"Nenhuma", "Anéis azuis", "Anéis dourados", "Anéis de fogo", "Anéis sombrios", "Orbes girando", "Pilar de energia"};
    static final String[] AURA_K = {null, "aura_blue", "aura_gold", "aura_fire", "aura_dark", "aura_orbs", "aura_pillar"};
    public static final String[] ADJ = {"-0.20", "-0.10", "0", "+0.10", "+0.20", "+0.30"};

    private ClientLevel lvl;
    private final ArmorStand[] st = new ArmorStand[3];
    private final String[] cur = new String[3];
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
        for (int i = 0; i < 3; i++) clear(i);
    }

    public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clearAll();
            lvl = null;
            return;
        }
        if (mc.level != lvl) {
            for (int i = 0; i < 3; i++) {
                st[i] = null;
                cur[i] = null;
            }
            lvl = mc.level;
        }
        Util U = Util.I;
        String[] want = {HEAD_K[Math.min(U.b("c3Head"), HEAD_K.length - 1)], BACK_K[Math.min(U.b("c3Back"), BACK_K.length - 1)],
                AURA_K[Math.min(U.b("c3Aura"), AURA_K.length - 1)]};
        Player p = mc.player;
        boolean hidden = p.isInvisible() || p.isSpectator();
        if (hidden || (want[0] == null && want[1] == null && want[2] == null)) {
            clearAll();
            return;
        }
        t++;
        spin += 6f;
        boolean first = mc.options.getCameraType().isFirstPerson();
        float flip = U.b("c3Flip") == 1 ? 180f : 0f;
        double adj = Double.parseDouble(ADJ[Math.min(U.b("c3Adj"), ADJ.length - 1)].replace("+", ""));
        double y = p.getY() - (p.isCrouching() ? 0.2 : 0.094) + adj;
        for (int i = 0; i < 3; i++) {
            String w = want[i];
            if (w == null) {
                clear(i);
                continue;
            }
            if (i == 1 && w.equals("back_angel") || i == 1 && w.equals("back_demon") || i == 1 && w.equals("back_dragon") || i == 1 && w.equals("back_butterfly")) {
                if (((t / 8) & 1) == 1) w = w + "_b";
            }
            if (st[i] != null && st[i].isRemoved()) st[i] = null;
            if (st[i] == null || !w.equals(cur[i])) {
                clear(i);
                final String key = w;
                final int idm = id(w);
                Entity e = Compat.spawn(lvl, EntityType.ARMOR_STAND, p.getX(), y, p.getZ(), en -> {
                    ArmorStand a = (ArmorStand) en;
                    a.setInvisible(true);
                    a.setNoGravity(true);
                    a.setItemSlot(EquipmentSlot.HEAD, Compat.cosmStack(idm, key));
                });
                if (!(e instanceof ArmorStand)) continue;
                st[i] = (ArmorStand) e;
                cur[i] = w;
            }
            ArmorStand a = st[i];
            float yaw = i == 0 ? p.yHeadRot : i == 1 ? p.yBodyRot : spin;
            yaw += flip;
            a.xOld = a.xo = p.xo;
            a.yOld = a.yo = a.getY();
            a.zOld = a.zo = p.zo;
            a.yRotO = a.getYRot();
            a.yBodyRotO = a.yBodyRot;
            a.yHeadRotO = a.yHeadRot;
            double ay = (i == 0 && first) || (i == 2 && first) ? y - 1000 : y;
            a.setPos(p.getX(), ay, p.getZ());
            a.xOld = p.xo;
            a.zOld = p.zo;
            a.yOld = ay;
            a.setYRot(yaw);
            a.yBodyRot = yaw;
            a.yHeadRot = yaw;
            if (i == 0) a.setHeadPose(new Rotations(p.getXRot(), 0f, 0f));
        }
    }
}

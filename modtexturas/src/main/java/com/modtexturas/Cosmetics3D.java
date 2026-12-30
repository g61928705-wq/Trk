package com.modtexturas;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Cosmeticos 3D de verdade, desenhados DIRETO no corpo do jogador (camada de renderizacao):
 * seguem a cabeca, o corpo (inclusive agachar/emotes) e os bracos. So voce ve.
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
    public static final String[] ADJ = {"-0.20", "-0.10", "0", "+0.10", "+0.20", "+0.30"};
    private static final float[] ADJ_V = {-0.2f, -0.1f, 0f, 0.1f, 0.2f, 0.3f};

    public interface Drawer {
        void draw(String key, int slot, boolean left, PoseStack ps);
    }

    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    public static ItemStack stack(String key) {
        ItemStack st = STACKS.get(key);
        if (st != null) return st;
        int id = 1;
        for (int i = 0; i < MODELS.length; i++) if (MODELS[i].equals(key)) {
            id = i + 1;
            break;
        }
        st = Compat.cosmStack(id, key);
        STACKS.put(key, st);
        return st;
    }

    private static final Map<String, String> FLAP = new HashMap<>();

    private static String flapKey(String k) {
        String r = FLAP.get(k);
        if (r == null) {
            r = k + "_b";
            FLAP.put(k, r);
        }
        return r;
    }

    private static String pick(String[] keys, String id) {
        return keys[Math.max(0, Math.min(Util.I.b(id), keys.length - 1))];
    }

    /** Desenha tudo que estiver ligado. Ponto de origem das partes = pivo do corpo, como a camada de cabeca do jogo. */
    @SuppressWarnings({"rawtypes"})
    public void render(HumanoidModel hm, PoseStack ps, Drawer d) {
        Util U = Util.I;
        String head = pick(HEAD_K, "c3Head"), back = pick(BACK_K, "c3Back"), aura = pick(AURA_K, "c3Aura"), hand = pick(HAND_K, "c3Hand");
        boolean devil = Emotes.I.devilFace();
        if (devil) head = "head_devil";
        if (head == null && back == null && aura == null && hand == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isInvisible() || mc.player.isSpectator()) return;
        float flip = U.b("c3Flip") == 1 ? 180f : 0f;
        float adj = ADJ_V[Math.max(0, Math.min(U.b("c3Adj"), ADJ_V.length - 1))];
        boolean flap = ((System.currentTimeMillis() / 330L) & 1L) == 1L;
        if (head != null) {
            ps.pushPose();
            hm.head.translateAndRotate(ps);
            base(ps, flip, adj, 0f);
            d.draw(head, 0, false, ps);
            ps.popPose();
        }
        if (back != null) {
            if (flap && Cosmetics3DData.BACK_W[Math.max(0, Math.min(U.b("c3Back"), Cosmetics3DData.BACK_W.length - 1))]) back = flapKey(back);
            ps.pushPose();
            hm.body.translateAndRotate(ps);
            base(ps, flip, adj, 0f);
            d.draw(back, 1, false, ps);
            ps.popPose();
        }
        if (aura != null) {
            ps.pushPose();
            base(ps, flip, adj, (float) ((System.currentTimeMillis() % 3000L) / 3000.0 * 360.0));
            d.draw(aura, 2, false, ps);
            ps.popPose();
        }
        if (hand != null) {
            boolean left = U.b("c3Side") == 0;
            ps.pushPose();
            (left ? hm.leftArm : hm.rightArm).translateAndRotate(ps);
            ps.mulPose(Axis.XP.rotationDegrees(-90f));
            ps.mulPose(Axis.YP.rotationDegrees(180f));
            ps.translate(left ? -1f / 16f : 1f / 16f, 0.125f, -0.625f);
            d.draw(hand, 3, left, ps);
            ps.popPose();
        }
    }

    private static void base(PoseStack ps, float flip, float adj, float spin) {
        ps.translate(0f, -0.25f - adj, 0f);
        ps.mulPose(Axis.YP.rotationDegrees(180f + flip + spin));
        ps.scale(0.625f, -0.625f, -0.625f);
    }
}

package com.modtexturas;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.HashMap;
import java.util.Map;

/** Desenha os cosmeticos 3D no corpo do jogador local. */
public class CosmLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Map<String, ItemStackRenderState> CACHE = new HashMap<>();

    public CosmLayer(RenderLayerParent<AvatarRenderState, PlayerModel> p) {
        super(p);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof AvatarRenderer) helper.register((RenderLayer) new CosmLayer((AvatarRenderer) renderer));
        });
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector col, int light, AvatarRenderState st, float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (!Emotes.I.isMe(st.x, st.y, st.z)) return;
        Cosmetics3D.I.render(getParentModel(), ps, (key, slot, left, pose) -> {
            ItemDisplayContext ctx = slot == 3 ? (left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) : ItemDisplayContext.HEAD;
            String ck = key + "/" + ctx;
            ItemStackRenderState rs = CACHE.get(ck);
            if (rs == null) {
                rs = new ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(rs, Cosmetics3D.stack(key), ctx, mc.level, null, 0);
                CACHE.put(ck, rs);
            }
            rs.submit(pose, col, light, OverlayTexture.NO_OVERLAY, 0);
        });
    }
}

package com.modtexturas;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.HashMap;
import java.util.Map;

/** Desenha os cosmeticos 3D no corpo do jogador local. */
public class CosmLayer extends RenderLayer<PlayerRenderState, PlayerModel> {
    private static final Map<ItemDisplayContext, Map<String, ItemStackRenderState>> CACHE = new java.util.EnumMap<>(ItemDisplayContext.class);

    public CosmLayer(RenderLayerParent<PlayerRenderState, PlayerModel> p) {
        super(p);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerRenderer) helper.register((RenderLayer) new CosmLayer((PlayerRenderer) renderer));
        });
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, PlayerRenderState st, float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (!Emotes.I.isMe(st.x, st.y, st.z)) return;
        Cosmetics3D.I.render(getParentModel(), ps, (key, slot, left, pose) -> {
            ItemDisplayContext ctx = slot == 3 ? (left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) : ItemDisplayContext.HEAD;
            Map<String, ItemStackRenderState> byKey = CACHE.computeIfAbsent(ctx, x -> new HashMap<>());
            ItemStackRenderState rs = byKey.get(key);
            if (rs == null) {
                rs = new ItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(rs, Cosmetics3D.stack(key), ctx, left, mc.level, null, 0);
                byKey.put(key, rs);
            }
            rs.render(pose, buf, light, OverlayTexture.NO_OVERLAY);
        });
    }
}

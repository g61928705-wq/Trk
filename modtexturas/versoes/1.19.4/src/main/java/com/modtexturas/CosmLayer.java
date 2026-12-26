package com.modtexturas;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.block.model.ItemTransforms;

/** Desenha os cosmeticos 3D no corpo do jogador local. */
public class CosmLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public CosmLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> p) {
        super(p);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerRenderer) helper.register((RenderLayer) new CosmLayer((PlayerRenderer) renderer));
        });
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer pl, float a, float b, float c, float d, float e, float f) {
        Minecraft mc = Minecraft.getInstance();
        if (pl != mc.player) return;
        Cosmetics3D.I.render(getParentModel(), ps, (key, slot, left, pose) ->
                mc.getItemRenderer().renderStatic(pl, Cosmetics3D.stack(key),
                        slot == 3 ? (left ? ItemTransforms.TransformType.THIRD_PERSON_LEFT_HAND : ItemTransforms.TransformType.THIRD_PERSON_RIGHT_HAND) : ItemTransforms.TransformType.HEAD,
                        left, pose, buf, pl.level, light, OverlayTexture.NO_OVERLAY, pl.getId()));
    }
}

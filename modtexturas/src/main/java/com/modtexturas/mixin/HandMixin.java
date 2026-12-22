package com.modtexturas.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.modtexturas.ViewModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Troca a animacao de golpe da mao (primeira pessoa) pelo "view model" do Mod Texturas. */
@Mixin(ItemInHandRenderer.class)
public abstract class HandMixin {
    @Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
    private void modtexturas$viewModel(PoseStack poseStack, HumanoidArm arm, float swing, CallbackInfo ci) {
        if (!ViewModel.I.on) return;
        ViewModel.I.apply(poseStack, arm, swing);
        ci.cancel();
    }
}

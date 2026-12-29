package com.modtexturas.mixin;

import com.modtexturas.Extras;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Esconde a mira do jogo quando a "Mira personalizada" do Mod Texturas esta ligada. */
@Mixin(Gui.class)
public abstract class CrosshairMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void modtexturas$cross(CallbackInfo ci) {
        if (Extras.hideVanillaCross()) ci.cancel();
    }
}

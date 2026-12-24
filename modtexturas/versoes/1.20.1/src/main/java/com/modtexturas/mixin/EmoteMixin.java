package com.modtexturas.mixin;

import com.modtexturas.Emotes;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aplica a pose do emote no modelo do jogador local. */
@Mixin(PlayerModel.class)
public abstract class EmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void modtexturas$emote(LivingEntity e, float a, float b, float c, float d, float f, CallbackInfo ci) {
        if (Emotes.I.active() && Emotes.I.isMe((Object) e)) Emotes.I.apply((Object) this);
    }
}

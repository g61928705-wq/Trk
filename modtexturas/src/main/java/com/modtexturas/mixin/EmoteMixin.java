package com.modtexturas.mixin;

import com.modtexturas.Emotes;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aplica a pose do emote no modelo do jogador local. */
@Mixin(PlayerModel.class)
public abstract class EmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void modtexturas$emote(AvatarRenderState st, CallbackInfo ci) {
        if (Emotes.I.active() && Emotes.I.isMe(st.x, st.y, st.z)) Emotes.I.apply((Object) this);
    }
}

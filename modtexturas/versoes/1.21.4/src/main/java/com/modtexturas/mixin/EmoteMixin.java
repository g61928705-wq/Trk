package com.modtexturas.mixin;

import com.modtexturas.Emotes;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aplica a pose do emote no modelo do jogador local. */
@Mixin(PlayerModel.class)
public abstract class EmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;)V", at = @At("TAIL"))
    private void modtexturas$emote(PlayerRenderState st, CallbackInfo ci) {
        if (Emotes.I.active() && Emotes.I.isMe(st.x, st.y, st.z)) Emotes.I.apply((Object) this);
    }
}

package dev.darkcare.mixin;

import dev.darkcare.module.impl.EmoteAnims;
import dev.darkcare.module.impl.Emotes;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class EmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"), require = 0)
    private void darkcare$emote(AvatarRenderState state, CallbackInfo ci) {
        if (Emotes.playingFor(state.id)) {
            EmoteAnims.apply((PlayerModel) (Object) this, Emotes.index(), Emotes.time());
        }
    }
}

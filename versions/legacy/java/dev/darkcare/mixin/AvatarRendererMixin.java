package dev.darkcare.mixin;

import dev.darkcare.cosmetic.CosmeticLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Добавляет слой косметики к рендеру игроков (версии до 1.21.9). */
@Mixin(PlayerRenderer.class)
public abstract class AvatarRendererMixin {
    @SuppressWarnings("rawtypes")
    @Shadow
    @Final
    protected List layers;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void darkcare$layer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        this.layers.add(new CosmeticLayer((RenderLayerParent<PlayerRenderState, PlayerModel>) (Object) this));
    }
}

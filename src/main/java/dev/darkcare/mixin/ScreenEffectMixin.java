package dev.darkcare.mixin;

import dev.darkcare.module.impl.FpsBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Убирает огонь на экране (когда игрок горит). */
@Mixin(targets = "net.minecraft.client.renderer.ScreenEffectRenderer")
public abstract class ScreenEffectMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
    private static void darkcare$noFire(CallbackInfo ci) {
        if (FpsBoost.noFireOverlay()) {
            ci.cancel();
        }
    }
}

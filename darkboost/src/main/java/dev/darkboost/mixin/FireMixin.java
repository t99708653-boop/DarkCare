package dev.darkboost.mixin;

import dev.darkboost.DarkBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.ScreenEffectRenderer")
public abstract class FireMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
    private static void darkboost$noFire(CallbackInfo ci) {
        if (DarkBoost.preset() > 0) {
            ci.cancel();
        }
    }
}

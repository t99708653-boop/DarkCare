package dev.darkcare.mixin;

import dev.darkcare.module.impl.NoHurtCam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Убирает тряску камеры при уроне (модуль "Без тряски камеры"). */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer")
public abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$noHurtCam(CallbackInfo ci) {
        if (NoHurtCam.active()) {
            ci.cancel();
        }
    }
}

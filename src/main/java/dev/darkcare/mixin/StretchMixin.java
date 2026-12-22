package dev.darkcare.mixin;

import dev.darkcare.module.impl.StretchScreen;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Растянутый экран: масштабируем проекцию мира по горизонтали. */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer")
public abstract class StretchMixin {
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"), require = 0)
    private void darkcare$stretch(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        float s = StretchScreen.scale();
        if (s != 1.0f && cir.getReturnValue() != null) {
            cir.getReturnValue().scaleLocal(s, 1.0f, 1.0f);
        }
    }

    @Inject(method = "getProjectionMatrixForCulling", at = @At("RETURN"), require = 0)
    private void darkcare$stretchCull(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        float s = StretchScreen.scale();
        if (s != 1.0f && cir.getReturnValue() != null) {
            cir.getReturnValue().scaleLocal(s, 1.0f, 1.0f);
        }
    }
}

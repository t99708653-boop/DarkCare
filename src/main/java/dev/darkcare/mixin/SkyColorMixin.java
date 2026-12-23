package dev.darkcare.mixin;

import dev.darkcare.module.impl.WorldMod;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Свой цвет неба и горизонта (туман на поверхности берёт базовый цвет отсюда). */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class SkyColorMixin {
    @Inject(method = "getBaseColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$sky(ClientLevel level, Camera camera, int i, float f, CallbackInfoReturnable<Integer> cir) {
        int c = WorldMod.skyColor();
        if (c >= 0) {
            cir.setReturnValue(0xFF000000 | c);
        }
    }
}

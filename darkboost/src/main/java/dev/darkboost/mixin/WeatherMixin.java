package dev.darkboost.mixin;

import dev.darkboost.DarkBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.WeatherEffectRenderer")
public abstract class WeatherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkboost$noWeather(CallbackInfo ci) {
        if (DarkBoost.preset() >= 2) {
            ci.cancel();
        }
    }
}

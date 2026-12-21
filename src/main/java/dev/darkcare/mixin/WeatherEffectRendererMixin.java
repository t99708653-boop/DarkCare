package dev.darkcare.mixin;

import dev.darkcare.module.impl.FpsBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Не рисует дождь и снег (опция FPS Boost). Если в версии нет такого класса/метода, миксин молча пропускается. */
@Mixin(targets = "net.minecraft.client.renderer.WeatherEffectRenderer")
public abstract class WeatherEffectRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$noWeather(CallbackInfo ci) {
        if (FpsBoost.weatherDisabled()) {
            ci.cancel();
        }
    }
}

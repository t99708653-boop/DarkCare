package dev.darkcare.mixin;

import dev.darkcare.module.impl.WorldMod;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой туман на поверхности (под водой и в лаве остаётся ванильный). */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class FogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"), require = 0)
    private void darkcare$fog(FogData data, Camera camera, ClientLevel level, float f, DeltaTracker dt, CallbackInfo ci) {
        int mode = WorldMod.fogMode();
        if (mode == 0) {
            return;
        }
        float start;
        float end;
        if (mode == 1) {
            start = 100000f;
            end = 100500f;
        } else {
            end = WorldMod.fogDistance();
            start = end * 0.45f;
        }
        data.environmentalStart = start;
        data.environmentalEnd = end;
        data.renderDistanceStart = start;
        data.renderDistanceEnd = end;
        data.skyEnd = Math.max(end, 200f);
        data.cloudEnd = Math.max(end, 200f);
    }
}

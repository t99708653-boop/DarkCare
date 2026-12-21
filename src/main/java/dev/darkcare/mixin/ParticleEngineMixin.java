package dev.darkcare.mixin;

import dev.darkcare.module.impl.FpsBoost;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Фильтр частиц для FPS Boost: каждая создаваемая клиентом частица проходит через {@link FpsBoost#shouldDrop}. */
@Mixin(targets = "net.minecraft.client.particle.ParticleEngine")
public abstract class ParticleEngineMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$filter(ParticleOptions options, double x, double y, double z,
                                 double vx, double vy, double vz,
                                 CallbackInfoReturnable<Particle> cir) {
        if (FpsBoost.shouldDrop(options, x, y, z)) {
            cir.setReturnValue(null);
        }
    }
}

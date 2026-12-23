package dev.darkboost.mixin;

import dev.darkboost.DarkBoost;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.particle.ParticleEngine")
public abstract class ParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkboost$filter(ParticleOptions options, double x, double y, double z,
                                  double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (DarkBoost.dropParticle(options, x, y, z)) {
            cir.setReturnValue(null);
        }
    }
}

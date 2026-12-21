package dev.darkcare.mixin;

import dev.darkcare.module.impl.WorldMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Своё время суток и погода: только для клиентского мира, сервер не затрагивается. */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$time(CallbackInfoReturnable<Long> cir) {
        if ((Object) this instanceof ClientLevel) {
            long t = WorldMod.fixedTime();
            if (t >= 0) {
                cir.setReturnValue(t);
            }
        }
    }

    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$rain(float partial, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ClientLevel) {
            float r = WorldMod.rain();
            if (r >= 0) {
                cir.setReturnValue(r);
            }
        }
    }

    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$thunder(float partial, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ClientLevel) {
            float r = WorldMod.thunder();
            if (r >= 0) {
                cir.setReturnValue(r);
            }
        }
    }
}

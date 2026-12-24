package dev.darkcare.mixin;

import dev.darkcare.module.impl.KillEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Сервер шлёт всем клиентам событие 3 в момент смерти существа: по нему запускается эффект убийства. */
@Mixin(LivingEntity.class)
public abstract class LivingDeathMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
    private void darkcare$death(byte status, CallbackInfo ci) {
        if (status == 3) {
            LivingEntity self = (LivingEntity) (Object) this;
            if (self.level().isClientSide()) {
                KillEffects.onDeathEvent(self);
            }
        }
    }
}

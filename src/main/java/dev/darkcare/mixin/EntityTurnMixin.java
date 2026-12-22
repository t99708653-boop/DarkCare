package dev.darkcare.mixin;

import dev.darkcare.module.impl.FreeCam;
import dev.darkcare.module.impl.FreeLook;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FreeCam: поворот мышью крутит камеру, а не игрока. */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$turn(double yaw, double pitch, CallbackInfo ci) {
        if ((Object) this == Minecraft.getInstance().player && (FreeCam.turn(yaw, pitch) || FreeLook.turn(yaw, pitch))) {
            ci.cancel();
        }
    }
}

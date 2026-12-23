package dev.darkcare.mixin;

import dev.darkcare.module.impl.HitBoxes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class HitBoxMixin {
    @Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$pick(CallbackInfoReturnable<Float> cir) {
        float add = HitBoxes.extra((Entity) (Object) this);
        if (add > 0f) {
            cir.setReturnValue(cir.getReturnValueF() + add);
        }
    }
}

package dev.darkcare.mixin;

import dev.darkcare.module.impl.NameTag;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Прячет ванильное поле ника игроков, когда включено скруглённое поле DarkCare (1.21.8). */
@Mixin(targets = "net.minecraft.client.renderer.entity.LivingEntityRenderer")
public abstract class NameShowMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$hideVanilla(LivingEntity entity, double dist, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof AbstractClientPlayer && NameTag.customPlate()) {
            cir.setReturnValue(false);
        }
    }
}

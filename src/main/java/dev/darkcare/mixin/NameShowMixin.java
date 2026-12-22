package dev.darkcare.mixin;

import dev.darkcare.module.impl.NameTag;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Прячет ванильное поле ника, когда включено скруглённое поле DarkCare. */
@Mixin(targets = "net.minecraft.client.renderer.entity.player.AvatarRenderer")
public abstract class NameShowMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$hideVanilla(Avatar entity, double dist, CallbackInfoReturnable<Boolean> cir) {
        if (NameTag.customPlate()) {
            cir.setReturnValue(false);
        }
    }
}

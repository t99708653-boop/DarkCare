package dev.darkcare.mixin;

import dev.darkcare.module.impl.FpsBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Оптимизация: далёкие сущности (не игроки) и предметы на земле не рисуются. */
@Mixin(targets = "net.minecraft.client.renderer.entity.EntityRenderer")
public abstract class EntityCullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$cull(Entity entity, Frustum frustum, double camX, double camY, double camZ,
                               CallbackInfoReturnable<Boolean> cir) {
        double dx = entity.getX() - camX;
        double dy = entity.getY() - camY;
        double dz = entity.getZ() - camZ;
        if (FpsBoost.cullEntity(entity, dx * dx + dy * dy + dz * dz)) {
            cir.setReturnValue(false);
        }
    }
}

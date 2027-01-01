package dev.darkcare.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.darkcare.module.impl.ItemPhysics;
import dev.darkcare.util.DcItemState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Физика предметов (версия для 1.21.8): убираем покачивание и вращение, плоские предметы кладём на землю. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Redirect(method = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"), require = 0)
    private float darkcare$noBob(float value) {
        return ItemPhysics.active() ? -1.0f : Mth.sin(value);
    }

    @Redirect(method = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"), require = 0)
    private float darkcare$noSpin(float age, float bob) {
        return ItemPhysics.active() ? bob : ItemEntity.getSpin(age, bob);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void darkcare$extract(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
        if (state instanceof DcItemState s) {
            s.darkcare$setAirborne(!entity.onGround() && !entity.isInWater());
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;renderMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"),
            require = 0)
    private void darkcare$flat(ItemEntityRenderState state, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!ItemPhysics.active()) {
            return;
        }
        var m = dev.darkcare.module.Modules.ITEM_PHYSICS;
        boolean air = state instanceof DcItemState d && d.darkcare$airborne();
        AABB box = state.item.getModelBoundingBox();
        boolean flatItem = box.getZsize() <= 0.0625;
        if (air) {
            pose.mulPose(Axis.XP.rotationDegrees(state.ageInTicks * 22.0f));
            pose.mulPose(Axis.ZP.rotationDegrees(state.ageInTicks * 9.0f));
            return;
        }
        float r1 = Mth.frac(state.bobOffset * 12.9898f) * 2.0f - 1.0f;
        float r2 = Mth.frac(state.bobOffset * 78.233f) * 2.0f - 1.0f;
        float tilt = (float) m.tilt.get();
        float lift = (float) (m.lift.get() / 100.0);
        if (flatItem && m.flat.get()) {
            pose.translate(0.0f, (float) box.minY - 0.0625f + 0.02f + lift, 0.0f);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0f + r1 * tilt));
            pose.mulPose(Axis.ZP.rotationDegrees(r2 * tilt));
        } else if (!flatItem && m.blocksLie.get()) {
            pose.translate(0.0f, lift - 0.0625f + 0.01f, 0.0f);
            pose.mulPose(Axis.XP.rotationDegrees(r1 * tilt));
            pose.mulPose(Axis.ZP.rotationDegrees(r2 * tilt));
        }
    }
}

package dev.darkcare.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.darkcare.module.impl.ItemPhysics;
import dev.darkcare.util.DcItemState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Физика предметов: убираем покачивание и вращение, плоские предметы кладём на землю. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"), require = 0)
    private float darkcare$noBob(double value) {
        return ItemPhysics.active() ? -1.0f : Mth.sin(value);
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"), require = 0)
    private float darkcare$noSpin(float age, float bob) {
        return ItemPhysics.active() ? bob * 6.2831855f : ItemEntity.getSpin(age, bob);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void darkcare$extract(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
        if (state instanceof DcItemState s) {
            s.darkcare$setAirborne(!entity.onGround() && !entity.isInWater());
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;)V"),
            require = 0)
    private void darkcare$flat(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                               CameraRenderState camera, CallbackInfo ci) {
        if (!ItemPhysics.active()) {
            return;
        }
        boolean air = state instanceof DcItemState d && d.darkcare$airborne();
        AABB box = state.item.getModelBoundingBox();
        boolean flatItem = box.getZsize() < 0.1;
        if (air) {
            // в полёте предмет кувыркается
            pose.mulPose(Axis.XP.rotationDegrees(state.ageInTicks * 22.0f));
            return;
        }
        var m = dev.darkcare.module.Modules.ITEM_PHYSICS;
        float rnd = Mth.frac(state.bobOffset * 12.9898f) * 2.0f - 1.0f;
        float rnd2 = Mth.frac(state.bobOffset * 78.233f) * 2.0f - 1.0f;
        float tilt = (float) m.tilt.get();
        if (flatItem && ItemPhysics.lieFlat()) {
            pose.translate(0.0f, (float) (box.minY - 0.03 + m.lift.get() / 100.0 - 0.03), 0.0f);
            pose.mulPose(Axis.XP.rotationDegrees(90.0f + rnd * tilt));
            pose.mulPose(Axis.ZP.rotationDegrees(rnd2 * tilt));
        } else if (!flatItem && m.blocksLie.get()) {
            // объёмный предмет: слегка накренён, как будто лежит на боку
            pose.mulPose(Axis.XP.rotationDegrees(rnd * tilt));
            pose.mulPose(Axis.ZP.rotationDegrees(rnd2 * tilt));
        }
    }
}

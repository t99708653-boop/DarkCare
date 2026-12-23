package dev.darkcare.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.darkcare.module.impl.HandAnim;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Доп. анимация доставания предмета в руку от первого лица. */
@Mixin(ItemInHandRenderer.class)
public abstract class HandRenderMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void darkcare$before(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                 float swing, ItemStack stack, float equip, PoseStack pose,
                                 SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND) {
            HandAnim.before(pose, stack, equip);
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void darkcare$after(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                float swing, ItemStack stack, float equip, PoseStack pose,
                                SubmitNodeCollector collector, int light, CallbackInfo ci) {
        HandAnim.after(pose);
    }
}

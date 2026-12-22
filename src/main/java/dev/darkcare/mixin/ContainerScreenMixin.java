package dev.darkcare.mixin;

import dev.darkcare.module.impl.ShulkerPeek;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Просмотр шалкера: перехват клика и отрисовка окна содержимого. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void darkcare$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == 0 && this.hoveredSlot != null && !this.hoveredSlot.getItem().isEmpty()) {
            var rh = dev.darkcare.module.Modules.RECIPE_HELPER;
            if (rh != null && rh.isEnabled() && rh.comboDown()) {
                net.minecraft.client.Minecraft.getInstance().setScreen(new dev.darkcare.recipe.RecipeScreen(
                        (net.minecraft.client.gui.screens.Screen) (Object) this, this.hoveredSlot.getItem()));
                cir.setReturnValue(true);
                return;
            }
        }
        if (ShulkerPeek.click((AbstractContainerScreen<?>) (Object) this, this.hoveredSlot, event.button())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void darkcare$render(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        ShulkerPeek.render((AbstractContainerScreen<?>) (Object) this, g, mx, my);
    }
}

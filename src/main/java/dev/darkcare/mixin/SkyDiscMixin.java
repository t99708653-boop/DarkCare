package dev.darkcare.mixin;

import dev.darkcare.module.impl.WorldMod;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Цвет купола неба. */
@Mixin(SkyRenderer.class)
public abstract class SkyDiscMixin {
    @ModifyVariable(method = "renderSkyDisc", at = @At("HEAD"), argsOnly = true, require = 0)
    private int darkcare$disc(int color) {
        int c = WorldMod.skyColor();
        return c >= 0 ? 0xFF000000 | c : color;
    }
}

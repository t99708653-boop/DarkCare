package dev.darkcare.mixin;

import dev.darkcare.module.impl.WorldMod;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Подменяет время суток, которое сервер присылает клиенту. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @ModifyVariable(method = "setTimeFromServer", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private long darkcare$dayTime(long dayTime) {
        long t = WorldMod.fixedTime();
        return t >= 0 ? t : dayTime;
    }
}

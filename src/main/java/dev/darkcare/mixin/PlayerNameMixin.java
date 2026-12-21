package dev.darkcare.mixin;

import dev.darkcare.DarkCare;
import dev.darkcare.module.impl.NameTag;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Поле имени над игроком: значок DC, донат-статус, здоровье. */
@Mixin(Player.class)
public abstract class PlayerNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$name(CallbackInfoReturnable<Component> cir) {
        if ((Object) this instanceof AbstractClientPlayer p) {
            try {
                Component c = NameTag.decorate(p, cir.getReturnValue());
                if (c != null) {
                    cir.setReturnValue(c);
                }
            } catch (Throwable t) {
                DarkCare.LOGGER.debug("NameTag: {}", t.toString());
            }
        }
    }
}

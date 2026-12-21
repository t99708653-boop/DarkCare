package dev.darkcare.mixin;

import dev.darkcare.badge.DcUsers;
import dev.darkcare.module.Modules;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Значок DC слева от ника в списке игроков (Tab). */
@Mixin(PlayerTabOverlay.class)
public abstract class TabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$tab(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        if (Modules.TAB == null || !Modules.TAB.isEnabled() || !Modules.TAB.badge.get()) {
            return;
        }
        if (DcUsers.isDcUser(dev.darkcare.Compat.profileName(info))) {
            cir.setReturnValue(Component.empty().append(DcUsers.badge()).append(" ").append(cir.getReturnValue()));
        }
    }
}

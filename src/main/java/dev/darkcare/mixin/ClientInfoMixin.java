package dev.darkcare.mixin;

import dev.darkcare.module.Modules;
import net.minecraft.client.Options;
import net.minecraft.server.level.ClientInformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Добавляет в настройки скина (их сервер рассылает всем игрокам) один неиспользуемый бит: метку "у игрока DarkCare". */
@Mixin(Options.class)
public abstract class ClientInfoMixin {
    @Inject(method = "buildPlayerInformation", at = @At("RETURN"), cancellable = true, require = 0)
    private void darkcare$mark(CallbackInfoReturnable<ClientInformation> cir) {
        var nt = Modules.NAME_TAG;
        if (nt == null || !nt.announce.get()) {
            return;
        }
        ClientInformation i = cir.getReturnValue();
        cir.setReturnValue(new ClientInformation(i.language(), i.viewDistance(), i.chatVisibility(), i.chatColors(),
                i.modelCustomisation() | 0x80, i.mainHand(), i.textFilteringEnabled(), i.allowsListing(),
                i.particleStatus()));
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Ночное зрение: клиентский эффект без частиц и значка. Если эффект дал сервер, мы его не трогаем. */
public final class NightVision extends DcModule {
    private boolean ours;

    public NightVision() {
        super("night_vision", "Ночное зрение", "Видно в темноте: пещеры, ночь, Незер", Category.EFFECTS, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        MobEffectInstance cur = mc.player.getEffect(MobEffects.NIGHT_VISION);
        if (cur == null || (ours && cur.getDuration() < 600)) {
            mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2000, 0, false, false, false));
            ours = true;
        }
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (ours && mc.player != null) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
        ours = false;
    }
}

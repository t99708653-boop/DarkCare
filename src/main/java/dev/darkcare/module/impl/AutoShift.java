package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** При каждом критическом ударе (удар в падении) на пару тиков зажимает приседание. */
public final class AutoShift extends DcModule {
    public final NumberSetting ticks = add(new NumberSetting("ticks", "Длительность приседа (тики)", 3, 1, 10, 1));

    private int hold;

    public AutoShift() {
        super("auto_shift", "AutoShift", "Присед при каждом крите", Category.UTILITY, false);
    }

    public static void onAttack(Player p) {
        AutoShift m = Modules.AUTO_SHIFT;
        if (m == null || !m.isEnabled()) {
            return;
        }
        boolean crit = p.fallDistance > 0.0F && !p.onGround() && !p.onClimbable() && !p.isInWater()
                && !p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) && !p.isPassenger();
        if (crit) {
            m.hold = m.ticks.getInt();
            Minecraft.getInstance().options.keyShift.setDown(true);
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        if (hold > 0 && --hold == 0) {
            mc.options.keyShift.setDown(false);
        }
    }

    @Override
    public void onDisable() {
        if (hold > 0) {
            hold = 0;
            Minecraft.getInstance().options.keyShift.setDown(false);
        }
    }
}

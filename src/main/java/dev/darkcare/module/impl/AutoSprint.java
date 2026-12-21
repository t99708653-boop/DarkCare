package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import net.minecraft.client.Minecraft;

/** Автоспринт: бег включается сам, пока вы идёте вперёд. */
public final class AutoSprint extends DcModule {
    public AutoSprint() {
        super("auto_sprint", "Автоспринт", "Бежите без зажатия клавиши спринта при ходьбе вперёд", Category.UTILITY, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.screen != null) {
            return;
        }
        if (mc.options.keyUp.isDown() && !mc.player.isUsingItem() && !mc.player.horizontalCollision
                && mc.player.getFoodData().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }
    }
}

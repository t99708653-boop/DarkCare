package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

/** Список активных эффектов зелий с оставшимся временем (справа, под кнопками). */
public final class PotionsHud extends DcModule {
    public PotionsHud() {
        super("potions_hud", "Эффекты", "Отображение активных эффектов и времени до конца", Category.HUD, false);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null || mc.player.getActiveEffects().isEmpty()) {
            return;
        }
        int y = 60;
        int right = mc.getWindow().getGuiScaledWidth() - 4;
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            String name = e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1);
            String time = e.isInfiniteDuration() ? "∞" : (e.getDuration() / 20 / 60) + ":" + String.format("%02d", e.getDuration() / 20 % 60);
            String line = name + "  " + time;
            int w = mc.font.width(line);
            g.fill(right - w - 8, y, right, y + 12, 0x90101018);
            g.fill(right - 2, y, right, y + 12, GuiTheme.accent());
            g.drawString(mc.font, line, right - w - 5, y + 2, 0xFFD8D8EC);
            y += 14;
        }
    }
}

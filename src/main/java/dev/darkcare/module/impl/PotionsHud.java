package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Мини-окно с активными эффектами и временем до их окончания. */
public final class PotionsHud extends DcModule {
    public final BoolSetting warn = add(new BoolSetting("warn", "Красить, когда осталось меньше 10 с", true));

    public PotionsHud() {
        super("potions_hud", "Эффекты", "Мини-окно с активными эффектами и временем до конца", Category.HUD, true);
        movable = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        boolean editing = dev.darkcare.gui.HudEditorScreen.editing;
        if (mc.player.getActiveEffects().isEmpty() && !editing) {
            return;
        }
        List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
        effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));
        int w = 110;
        List<String> names = new ArrayList<>();
        for (MobEffectInstance e : effects) {
            String n = e.getEffect().value().getDisplayName().getString();
            if (e.getAmplifier() > 0) {
                n += " " + (e.getAmplifier() + 1);
            }
            names.add(n);
            w = Math.max(w, mc.font.width(dev.darkcare.util.UiFont.c(n)) + 50);
        }
        if (effects.isEmpty()) {
            names.add("Скорость II");
        }
        int h = 14 + Math.max(1, effects.size()) * 11;
        int sw = mc.getWindow().getGuiScaledWidth();
        int[] pos = place(sw, mc.getWindow().getGuiScaledHeight(), w, h, sw - w - 4, 40);
        int right = pos[0] + w;
        int y = pos[1];
        g.fill(right - w, y, right, y + h, 0xB0101018);
        g.fill(right - 2, y, right, y + h, GuiTheme.accent());
        g.drawString(mc.font, dev.darkcare.util.UiFont.c("Эффекты"), right - w + 5, y + 3, GuiTheme.accent());
        int ty = y + 14;
        if (effects.isEmpty()) {
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(names.get(0)), right - w + 5, ty, 0xFFE6E6F0);
            g.drawString(mc.font, dev.darkcare.util.UiFont.c("1:30"), right - 6 - mc.font.width(dev.darkcare.util.UiFont.c("1:30")), ty, 0xFFD8D8EC);
        }
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance e = effects.get(i);
            int sec = e.getDuration() / 20;
            String time = e.isInfiniteDuration() ? "∞" : (sec / 60) + ":" + String.format("%02d", sec % 60);
            int col = warn.get() && !e.isInfiniteDuration() && sec < 10 ? 0xFFE07C7C : 0xFFD8D8EC;
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(names.get(i)), right - w + 5, ty, 0xFFE6E6F0);
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(time), right - 6 - mc.font.width(dev.darkcare.util.UiFont.c(time)), ty, col);
            ty += 11;
        }
    }
}

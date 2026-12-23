package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.FxOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/** Как показывать частицы эффектов (удар, крит, убийство, следы, частицы рядом): на экране, в игре или оба способа. */
public final class FxSettings extends DcModule {
    public final ModeSetting mode = add(new ModeSetting("mode", "Режим частиц",
            List.of("Оба способа", "Только экранные", "Только игровые"), 0));
    public final NumberSetting size = add(new NumberSetting("size", "Размер экранных частиц", 1.0, 0.5, 2.5, 0.1));

    public FxSettings() {
        super("fx_settings", "Режим частиц", "Экранные частицы DarkCare рисуются сами и не зависят от настроек частиц игры",
                Category.EFFECTS, true);
    }

    public static boolean screen() {
        FxSettings m = Modules.FX_SETTINGS;
        return m == null || !m.isEnabled() || m.mode.index() != 2;
    }

    public static boolean game() {
        FxSettings m = Modules.FX_SETTINGS;
        return m == null || !m.isEnabled() || m.mode.index() != 1;
    }

    public static float scale() {
        FxSettings m = Modules.FX_SETTINGS;
        return m == null ? 1f : (float) m.size.get();
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        FxOverlay.render(g, dt.getGameTimeDeltaPartialTick(false));
    }

    @Override
    public void onDisable() {
        FxOverlay.clear();
    }
}

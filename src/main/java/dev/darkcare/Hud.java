package dev.darkcare;

import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.util.FpsMeter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Единая точка отрисовки HUD-модулей. */
public final class Hud {
    private Hud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        FpsMeter.frame();
        dev.darkcare.util.Perf.frame();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        for (DcModule m : ModuleManager.all()) {
            if (!m.isEnabled()) {
                continue;
            }
            if (m.category == dev.darkcare.module.Category.HIDDEN && !dev.darkcare.module.Secret.unlocked) {
                continue;
            }
            long t0 = System.nanoTime();
            try {
                m.onHud(graphics, deltaTracker, mc);
                dev.darkcare.util.Perf.hud(m.id, System.nanoTime() - t0);
            } catch (Throwable t) {
                ModuleManager.fail(m, t);
            }
        }
    }
}

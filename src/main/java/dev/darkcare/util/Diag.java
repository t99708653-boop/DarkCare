package dev.darkcare.util;

import dev.darkcare.cosmetic.CosmeticLayer;
import dev.darkcare.module.Modules;
import dev.darkcare.module.impl.Trails;
import net.minecraft.client.Minecraft;

/** Сводка для /dc debug и одноразовый автоотчёт, если косметика или следы включены, но ничего не происходит. */
public final class Diag {
    private static int ticks;
    private static boolean done;

    private Diag() {
    }

    public static String report() {
        Minecraft mc = Minecraft.getInstance();
        return "Следы: " + (Modules.TRAILS != null && Modules.TRAILS.isEnabled() ? "вкл" : "выкл")
                + ", тиков " + Trails.ticksRun + ", частиц создано " + ParticleFx.spawned + ", принято " + ParticleFx.accepted
                + " | Косметика: " + (Modules.COSMETICS != null && Modules.COSMETICS.isEnabled() ? "вкл" : "выкл")
                + ", слоёв " + CosmeticLayer.created + ", вызовов " + CosmeticLayer.submitted
                + ", наборов нарисовано " + CosmeticLayer.drawn + ", ошибка: " + CosmeticLayer.lastError
                + " | мир: " + (mc.level != null);
    }

    public static void tick() {
        if (done || ++ticks < 600) {
            return;
        }
        done = true;
        boolean trails = Modules.TRAILS != null && Modules.TRAILS.isEnabled();
        boolean cos = Modules.COSMETICS != null && Modules.COSMETICS.isEnabled();
        if ((trails && ParticleFx.accepted == 0) || (cos && CosmeticLayer.drawn == 0)) {
            dev.darkcare.module.impl.Friends.say("DarkCare диагностика (пришли это разработчику): " + report());
        }
    }
}

package dev.darkcare.module;

import dev.darkcare.DarkCare;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.module.impl.CritEffects;
import dev.darkcare.module.impl.FovChanger;
import dev.darkcare.module.impl.FpsBoost;
import dev.darkcare.module.impl.GroundItems;
import dev.darkcare.module.impl.InfoHud;
import dev.darkcare.module.impl.KillEffects;
import dev.darkcare.module.impl.ModuleList;
import dev.darkcare.module.impl.NoHurtCam;
import dev.darkcare.module.impl.Watermark;
import dev.darkcare.module.impl.Zoom;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<DcModule> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void init() {
        Modules.FPS_BOOST = reg(new FpsBoost());
        Modules.KILL_EFFECTS = reg(new KillEffects());
        Modules.CRIT_EFFECTS = reg(new CritEffects());
        Modules.GROUND_ITEMS = reg(new GroundItems());
        Modules.FOV = reg(new FovChanger());
        Modules.ZOOM = reg(new Zoom());
        Modules.NO_HURT_CAM = reg(new NoHurtCam());
        Modules.WATERMARK = reg(new Watermark());
        Modules.MODULE_LIST = reg(new ModuleList());
        Modules.INFO_HUD = reg(new InfoHud());
    }

    private static <T extends DcModule> T reg(T module) {
        MODULES.add(module);
        return module;
    }

    public static List<DcModule> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<DcModule> byCategory(Category category) {
        List<DcModule> out = new ArrayList<>();
        for (DcModule m : MODULES) {
            if (m.category == category) {
                out.add(m);
            }
        }
        return out;
    }

    public static void tick(Minecraft mc) {
        ConfigManager.tick();
        if (mc.player == null || mc.level == null) {
            return;
        }
        try {
            FovController.tick(mc);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Ошибка FovController", t);
        }
        for (DcModule m : MODULES) {
            if (!m.isEnabled()) {
                continue;
            }
            try {
                m.onTick(mc);
            } catch (Throwable t) {
                fail(m, t);
            }
        }
    }

    public static void fail(DcModule m, Throwable t) {
        DarkCare.LOGGER.error("Модуль {} выключен из-за ошибки", m.id, t);
        m.loadEnabled(false);
        ConfigManager.markDirty();
    }
}

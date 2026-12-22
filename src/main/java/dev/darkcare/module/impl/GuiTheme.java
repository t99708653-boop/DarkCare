package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;

import java.util.List;

/** Оформление меню и HUD: цвет акцента и анимация окна. */
public final class GuiTheme extends DcModule {
    private static final int[] COLORS = {0xFF8B5CF6, 0xFFFF8A1F, 0xFF38BDF8, 0xFF34D399, 0xFFF472B6};

    public final ModeSetting accent = add(new ModeSetting("accent", "Цвет акцента",
            List.of("Фиолетовый", "Оранжевый", "Голубой", "Зелёный", "Розовый"), 0));
    public final ModeSetting font = add(new ModeSetting("font", "Шрифт клиента",
            List.of("Minecraft", "iOS (Inter)", "Material (Roboto)"), 0));
    public final BoolSetting animation = add(new BoolSetting("animation", "Анимация окна", true));

    public final ModeSetting size = add(new ModeSetting("size", "Размер окна меню", List.of("Малое", "Обычное", "Большое"), 1));
    public final dev.darkcare.setting.NumberSetting dim = add(new dev.darkcare.setting.NumberSetting("dim", "Затемнение фона (%)", 47, 0, 90, 5));
    public final BoolSetting reconnect = add(new BoolSetting("reconnect", "Переподключаться к серверу после смены ника", true));

    public GuiTheme() {
        super("gui_theme", "Тема окна", "Цвет акцента и анимация открытия меню DarkCare", Category.INTERFACE, true);
    }

    public static int accent() {
        GuiTheme t = Modules.THEME;
        return t == null || !t.isEnabled() ? COLORS[0] : COLORS[t.accent.index()];
    }

    public static float sizeScale() {
        GuiTheme t = Modules.THEME;
        return t == null ? 1f : new float[]{0.85f, 1f, 1.2f}[t.size.index()];
    }

    public static int dimAlpha() {
        GuiTheme t = Modules.THEME;
        return t == null ? 0x78 : (int) (t.dim.get() * 2.55);
    }

    public static boolean animated() {
        GuiTheme t = Modules.THEME;
        return t == null || !t.isEnabled() || t.animation.get();
    }
}

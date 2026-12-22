package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;

import java.util.List;

/** Табло справа: скрыть, уменьшить, сдвинуть. */
public final class ScoreboardMod extends DcModule {
    public final BoolSetting hide = add(new BoolSetting("hide", "Скрыть табло", false));
    public final NumberSetting scale = add(new NumberSetting("scale", "Размер", 0.8, 0.4, 1.5, 0.1));
    public final NumberSetting offsetY = add(new NumberSetting("offset_y", "Сдвиг по вертикали", 0, -120, 120, 4));

    public final ModeSetting style = add(new ModeSetting("style", "Оформление", List.of("Ванильное", "Скруглённое тёмное", "Скруглённое стекло"), 0));
    public final NumberSetting radius = add(new NumberSetting("radius", "Скругление", 8, 2, 14, 1));
    public final dev.darkcare.setting.BoolSetting numbers = add(new dev.darkcare.setting.BoolSetting("numbers", "Показывать числа справа", false));

    public ScoreboardMod() {
        super("scoreboard", "Скорборд", "Размер, положение и скрытие боковой таблицы сервера", Category.HUD, true);
    }
}

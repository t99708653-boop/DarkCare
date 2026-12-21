package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;

/** Табло справа: скрыть, уменьшить, сдвинуть. */
public final class ScoreboardMod extends DcModule {
    public final BoolSetting hide = add(new BoolSetting("hide", "Скрыть табло", false));
    public final NumberSetting scale = add(new NumberSetting("scale", "Размер", 0.8, 0.4, 1.5, 0.1));
    public final NumberSetting offsetY = add(new NumberSetting("offset_y", "Сдвиг по вертикали", 0, -120, 120, 4));

    public ScoreboardMod() {
        super("scoreboard", "Скорборд", "Размер, положение и скрытие боковой таблицы сервера", Category.HUD, true);
    }
}

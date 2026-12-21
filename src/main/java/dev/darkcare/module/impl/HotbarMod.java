package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;

import java.util.List;

/** Свой хотбар. Отрисовка в HudWrappers. */
public final class HotbarMod extends DcModule {
    public final ModeSetting style = add(new ModeSetting("style", "Стиль", List.of("Тёмный", "Прозрачный", "Ванильный"), 0));
    public final BoolSetting smooth = add(new BoolSetting("smooth", "Плавное выделение слота", true));
    public final BoolSetting offhand = add(new BoolSetting("offhand", "Показывать вторую руку", true));

    public HotbarMod() {
        super("hotbar", "Хотбар", "Изменение внешнего вида панели быстрого доступа", Category.HUD, true);
    }
}

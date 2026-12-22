package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;

import java.util.List;

/** Свой хотбар. Отрисовка в HudWrappers. */
public final class HotbarMod extends DcModule {
    public final ModeSetting style = add(new ModeSetting("style", "Стиль", List.of("Тёмный", "Прозрачный", "Скруглённый", "Скруглённый стекло", "Ванильный"), 0));
    public final dev.darkcare.setting.NumberSetting radius = add(new dev.darkcare.setting.NumberSetting("radius", "Скругление (для скруглённых)", 8, 2, 11, 1));
    public final BoolSetting smooth = add(new BoolSetting("smooth", "Плавное выделение слота", true));
    public final BoolSetting sideBars = add(new BoolSetting("side_bars", "Сердца и еда по бокам хотбара", true));
    public final BoolSetting offhand = add(new BoolSetting("offhand", "Показывать вторую руку", true));

    public HotbarMod() {
        super("hotbar", "Хотбар", "Изменение внешнего вида панели быстрого доступа", Category.HUD, true);
    }
}

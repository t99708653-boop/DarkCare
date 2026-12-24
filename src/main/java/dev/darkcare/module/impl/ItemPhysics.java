package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;

/** Физика предметов: выпавшие предметы лежат на земле, а не парят и не вращаются. Отрисовка в ItemEntityRendererMixin. */
public final class ItemPhysics extends DcModule {
    public final BoolSetting flat = add(new BoolSetting("flat", "Плоские предметы лежат плашмя", true));

    public final dev.darkcare.setting.NumberSetting lift = add(new dev.darkcare.setting.NumberSetting("lift", "Высота над землёй (в сотых блока)", 3, -5, 20, 1));
    public final dev.darkcare.setting.NumberSetting tilt = add(new dev.darkcare.setting.NumberSetting("tilt", "Случайный наклон (градусы)", 6, 0, 25, 1));
    public final BoolSetting blocksLie = add(new BoolSetting("blocks_lie", "Блоки и 3D-предметы тоже лежат на боку", true));

    public ItemPhysics() {
        super("item_physics", "Физика предметов", "Предметы на полу лежат на земле, а не летают и не крутятся", Category.EFFECTS, true);
    }

    public static boolean active() {
        return Modules.ITEM_PHYSICS != null && Modules.ITEM_PHYSICS.isEnabled();
    }

    public static boolean lieFlat() {
        return active() && Modules.ITEM_PHYSICS.flat.get();
    }
}

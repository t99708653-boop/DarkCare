package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;

import java.util.List;

/**
 * Растянутый экран: мир рисуется с другим соотношением сторон (как "растяжка" в шутерах):
 * предметы и игроки становятся шире или уже. Интерфейс не меняется. Выбор из готовых вариантов или ползунок.
 */
public final class StretchScreen extends DcModule {
    private static final double[] PRESET = {1.0, 1.333, 1.5, 1.78, 0.75};

    public final ModeSetting preset = add(new ModeSetting("preset", "Готовый выбор",
            List.of("Ползунок", "4:3 растянуто", "Шире x1.5", "Широкий 16:9 из 1:1", "Уже x0.75"), 0));
    public final NumberSetting factor = add(new NumberSetting("factor", "Растяжение по ширине (x)", 1.3, 0.5, 2.0, 0.05));

    public StretchScreen() {
        super("stretch", "Растянутый экран", "Растягивает или сужает картинку мира: ползунок или готовые варианты",
                Category.CAMERA, false);
    }

    /** Множитель ширины картинки мира (1.0 - без изменений). */
    public static float scale() {
        StretchScreen m = Modules.STRETCH;
        if (m == null || !m.isEnabled()) {
            return 1.0f;
        }
        return (float) (m.preset.index() == 0 ? m.factor.get() : PRESET[m.preset.index()]);
    }
}

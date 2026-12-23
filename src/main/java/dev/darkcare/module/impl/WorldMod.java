package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;

import java.util.List;

/** Кастомный мир (только на вашей стороне): туман, погода и время суток. */
public final class WorldMod extends DcModule {
    // Рассвет, Утро, Полдень, Закат, Ночь, Полночь
    private static final long[] TIMES = {23000, 1000, 6000, 12500, 14000, 18000};

    public final ModeSetting fog = add(new ModeSetting("fog", "Туман", List.of("Ванильный", "Убрать", "Свой"), 0));
    public final NumberSetting fogDist = add(new NumberSetting("fog_dist", "Дальность тумана (блоки)", 96, 16, 400, 8));
    public final ModeSetting time = add(new ModeSetting("time", "Время суток",
            List.of("Ванильное", "Рассвет", "Утро", "Полдень", "Закат", "Ночь", "Полночь", "Своё"), 0));
    public final NumberSetting customTime = add(new NumberSetting("custom_time", "Своё время (тики, 0-24000)", 6000, 0, 24000, 250));
    public final ModeSetting weather = add(new ModeSetting("weather", "Погода", List.of("Ванильная", "Ясно", "Дождь", "Гроза"), 0));

    public final ModeSetting sky = add(new ModeSetting("sky", "Цвет неба",
            List.of("Ванильный", "Фиолетовый", "Розовый", "Голубой", "Закат", "Ночной синий", "Мятный", "Свой"), 0));
    public final NumberSetting skyHue = add(new NumberSetting("sky_hue", "Свой цвет неба: оттенок", 270, 0, 360, 5));
    public final NumberSetting skySat = add(new NumberSetting("sky_sat", "Свой цвет неба: насыщенность %", 60, 0, 100, 5));
    public final NumberSetting skyBri = add(new NumberSetting("sky_bri", "Свой цвет неба: яркость %", 70, 10, 100, 5));
    public final dev.darkcare.setting.BoolSetting skyRainbow = add(new dev.darkcare.setting.BoolSetting("sky_rainbow", "Радужное небо (плавная смена)", false));

    public WorldMod() {
        super("world", "Мир", "Свой туман, погода и время суток (видно только вам)", Category.EFFECTS, true);
    }

    private static WorldMod on() {
        WorldMod m = Modules.WORLD;
        return m != null && m.isEnabled() ? m : null;
    }

    /** Фиксированное время суток в тиках или -1, если время ванильное. */
    public static long fixedTime() {
        WorldMod m = on();
        if (m == null || m.time.index() == 0) {
            return -1;
        }
        if (m.time.index() == 7) {
            return m.customTime.getInt();
        }
        return TIMES[m.time.index() - 1];
    }

    /** Уровень дождя 0..1 или -1 для ванильного. */
    public static float rain() {
        WorldMod m = on();
        if (m == null || m.weather.index() == 0) {
            return -1;
        }
        return m.weather.index() >= 2 ? 1f : 0f;
    }

    public static float thunder() {
        WorldMod m = on();
        if (m == null || m.weather.index() == 0) {
            return -1;
        }
        return m.weather.index() == 3 ? 1f : 0f;
    }

    /** 0 - ванильный туман, 1 - убрать, 2 - свой. */
    public static int fogMode() {
        WorldMod m = on();
        return m == null ? 0 : m.fog.index();
    }

    public static float fogDistance() {
        WorldMod m = on();
        return m == null ? 96f : (float) m.fogDist.get();
    }

    private static final int[] SKY = {0, 0x7A3CFF, 0xFF7FB8, 0x4FB8FF, 0xFF8A3D, 0x14225A, 0x4FFFC0};

    /** Цвет неба 0xRRGGBB или -1, если небо ванильное. */
    public static int skyColor() {
        WorldMod m = on();
        if (m == null || m.sky.index() == 0) {
            return -1;
        }
        if (m.skyRainbow.get()) {
            return Trails.hsb((System.currentTimeMillis() % 30000L) / 30000f, 0.6f, 0.85f);
        }
        if (m.sky.index() == 7) {
            return Trails.hsb((float) m.skyHue.get() / 360f, (float) m.skySat.get() / 100f, (float) m.skyBri.get() / 100f);
        }
        return SKY[m.sky.index()];
    }
}

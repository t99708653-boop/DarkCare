package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** Оформление чата: размер, ширина, высота, прозрачность. Применяется к настройкам игры, при выключении возвращается. */
public final class ChatMod extends DcModule {
    public final NumberSetting scale = add(new NumberSetting("scale", "Размер текста", 1.0, 0.4, 1.5, 0.05));
    public final NumberSetting width = add(new NumberSetting("width", "Ширина", 1.0, 0.3, 1.0, 0.05));
    public final NumberSetting height = add(new NumberSetting("height", "Высота (открытый)", 1.0, 0.2, 1.0, 0.05));
    public final NumberSetting heightIdle = add(new NumberSetting("height_idle", "Высота (закрытый)", 0.44, 0.1, 1.0, 0.05));
    public final NumberSetting opacity = add(new NumberSetting("opacity", "Непрозрачность текста", 1.0, 0.1, 1.0, 0.05));
    public final NumberSetting background = add(new NumberSetting("background", "Фон сообщений", 0.5, 0.0, 1.0, 0.05));
    public final NumberSetting spacing = add(new NumberSetting("spacing", "Межстрочный интервал", 0.0, 0.0, 1.0, 0.05));

    private boolean saved;
    private double oScale, oWidth, oHeight, oIdle, oOpacity, oBg, oSpacing;

    public ChatMod() {
        super("chat_design", "Дизайн чата", "Размер, ширина, высота, прозрачность и фон чата", Category.HUD, true);
    }

    private static void put(net.minecraft.client.OptionInstance<Double> o, double v) {
        if (Math.abs(o.get() - v) > 1e-4) {
            o.set(v);
        }
    }

    @Override
    public void onEnable() {
        saved = false;
    }

    @Override
    public void onTick(Minecraft mc) {
        Options o = mc.options;
        if (o == null) {
            return;
        }
        if (!saved) {
            oScale = o.chatScale().get();
            oWidth = o.chatWidth().get();
            oHeight = o.chatHeightFocused().get();
            oIdle = o.chatHeightUnfocused().get();
            oOpacity = o.chatOpacity().get();
            oBg = o.textBackgroundOpacity().get();
            oSpacing = o.chatLineSpacing().get();
            saved = true;
        }
        put(o.chatScale(), scale.get());
        put(o.chatWidth(), width.get());
        put(o.chatHeightFocused(), height.get());
        put(o.chatHeightUnfocused(), heightIdle.get());
        put(o.chatOpacity(), opacity.get());
        put(o.textBackgroundOpacity(), background.get());
        put(o.chatLineSpacing(), spacing.get());
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (saved && mc != null && mc.options != null) {
            Options o = mc.options;
            put(o.chatScale(), oScale);
            put(o.chatWidth(), oWidth);
            put(o.chatHeightFocused(), oHeight);
            put(o.chatHeightUnfocused(), oIdle);
            put(o.chatOpacity(), oOpacity);
            put(o.textBackgroundOpacity(), oBg);
            put(o.chatLineSpacing(), oSpacing);
        }
        saved = false;
    }
}

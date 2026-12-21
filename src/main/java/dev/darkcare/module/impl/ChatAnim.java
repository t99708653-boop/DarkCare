package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;

import java.util.List;

/** Анимация появления новых сообщений в чате. Отрисовка в HudWrappers. */
public final class ChatAnim extends DcModule {
    public static volatile long lastMessage;

    public final ModeSetting style = add(new ModeSetting("style", "Анимация", List.of("Снизу вверх", "Слева", "Справа"), 0));
    public final NumberSetting duration = add(new NumberSetting("duration", "Длительность (мс)", 250, 100, 800, 50));

    public ChatAnim() {
        super("chat_anim", "Анимация чата", "Плавное появление новых сообщений в чате", Category.HUD, true);
    }
}

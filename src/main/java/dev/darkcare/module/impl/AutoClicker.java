package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.List;

/** AutoClicker: автоматические клики любой кнопкой мыши с выбранной частотой. */
public final class AutoClicker extends DcModule {
    public final ModeSetting button = add(new ModeSetting("button", "Кнопка", List.of("Левая (ЛКМ)", "Правая (ПКМ)", "Средняя (СКМ)"), 0));
    public final ModeSetting activation = add(new ModeSetting("activation", "Когда кликать",
            List.of("Пока зажата кнопка", "Всегда, пока модуль включён"), 0));
    public final NumberSetting cps = add(new NumberSetting("cps", "Кликов в секунду", 8, 1, 20, 1));
    public final BoolSetting jitter = add(new BoolSetting("jitter", "Случайный разброс скорости", true));

    private double acc;

    public AutoClicker() {
        super("auto_clicker", "AutoClicker", "Автоклик любой кнопкой мыши (ЛКМ, ПКМ, СКМ). Осторожно: на серверах может считаться читом",
                Category.UTILITY, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.screen != null || mc.gameMode == null) {
            acc = 0;
            return;
        }
        int b = button.index();
        boolean hold = activation.index() == 0;
        if (hold && !Compat.keyDown(1000 + b)) {
            acc = 0;
            return;
        }
        double rate = cps.get() / 20.0;
        if (jitter.get()) {
            rate *= 0.8 + Math.random() * 0.4;
        }
        acc += rate;
        if (acc >= 1.0) {
            acc -= 1.0;
            KeyMapping km = b == 0 ? mc.options.keyAttack : b == 1 ? mc.options.keyUse : mc.options.keyPickItem;
            KeyMapping.click(km.getDefaultKey());
            Keystrokes.addClick(b == 1 ? 1 : 0);
        }
    }
}

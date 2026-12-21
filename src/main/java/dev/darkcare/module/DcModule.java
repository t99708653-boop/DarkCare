package dev.darkcare.module;

import dev.darkcare.DarkCare;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.setting.Setting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Базовый класс модуля DarkCare. */
public abstract class DcModule {
    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    private boolean enabled;
    private int key = -1;
    private final List<Setting> settings = new ArrayList<>();

    // перетаскиваемое окно HUD
    public boolean movable;
    public int hudX = -1;
    public int hudY = -1;
    public int lastW = 100;
    public int lastH = 30;
    public int lastX = -1;
    public int lastY = -1;

    protected DcModule(String id, String name, String description, Category category, boolean defaultEnabled) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = defaultEnabled;
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> settings() {
        return settings;
    }

    /** Положение окна HUD: своё, если игрок его перетащил, иначе по умолчанию. Запоминает размеры для редактора. */
    protected int[] place(int sw, int sh, int w, int h, int defX, int defY) {
        int x = hudX >= 0 ? hudX : defX;
        int y = hudY >= 0 ? hudY : defY;
        x = Math.max(0, Math.min(Math.max(0, sw - w), x));
        y = Math.max(0, Math.min(Math.max(0, sh - h), y));
        lastX = x;
        lastY = y;
        lastW = w;
        lastH = h;
        return new int[]{x, y};
    }

    /** Нажатие назначенной клавиши включает/выключает модуль (false у модулей с собственной логикой клавиши). */
    public boolean togglesOnKey() {
        return true;
    }

    /** Дополнительная кнопка на странице настроек (null - нет). */
    public String actionLabel() {
        return null;
    }

    public void action() {
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Клавиша включения/выключения (-1 = не назначена). */
    public int key() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
        ConfigManager.markDirty();
    }

    /** Установка состояния из конфига: без вызова onEnable/onDisable. */
    public void loadEnabled(boolean value) {
        this.enabled = value;
    }

    public void loadKey(int value) {
        this.key = value;
    }

    public void setEnabled(boolean value) {
        if (value == enabled) {
            return;
        }
        enabled = value;
        ConfigManager.markDirty();
        try {
            if (value) {
                onEnable();
            } else {
                onDisable();
            }
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Ошибка в модуле {}", id, t);
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick(Minecraft mc) {
    }

    public void onHud(GuiGraphics graphics, DeltaTracker deltaTracker, Minecraft mc) {
    }
}

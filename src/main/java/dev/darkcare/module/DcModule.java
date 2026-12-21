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
    private final List<Setting> settings = new ArrayList<>();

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

    public boolean isEnabled() {
        return enabled;
    }

    /** Установка состояния из конфига: без вызова onEnable/onDisable. */
    public void loadEnabled(boolean value) {
        this.enabled = value;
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

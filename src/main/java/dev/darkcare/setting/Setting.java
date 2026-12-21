package dev.darkcare.setting;

import com.google.gson.JsonElement;

/** Базовый класс настройки модуля. */
public abstract class Setting {
    public final String id;
    public final String name;

    protected Setting(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement element);
}

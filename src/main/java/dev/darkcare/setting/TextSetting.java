package dev.darkcare.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.darkcare.config.ConfigManager;

/** Текстовая настройка (ник, список слов). Редактируется в меню в поле ввода. */
public final class TextSetting extends Setting {
    public final int max;
    public final String hint;
    private String value;

    public TextSetting(String id, String name, String def, int max, String hint) {
        super(id, name);
        this.value = def;
        this.max = max;
        this.hint = hint;
    }

    public String get() {
        return value;
    }

    public void set(String v) {
        String c = v == null ? "" : v;
        if (c.length() > max) {
            c = c.substring(0, max);
        }
        if (!c.equals(value)) {
            value = c;
            ConfigManager.markDirty();
        }
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        set(element.getAsString());
    }
}

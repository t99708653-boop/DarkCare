package dev.darkcare.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.darkcare.config.ConfigManager;

public final class BoolSetting extends Setting {
    private boolean value;

    public BoolSetting(String id, String name, boolean def) {
        super(id, name);
        this.value = def;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean v) {
        if (v != value) {
            value = v;
            ConfigManager.markDirty();
        }
    }

    public void toggle() {
        set(!value);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        value = element.getAsBoolean();
    }
}

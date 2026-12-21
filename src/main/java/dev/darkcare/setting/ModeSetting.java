package dev.darkcare.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.darkcare.config.ConfigManager;

import java.util.List;

public final class ModeSetting extends Setting {
    private final List<String> modes;
    private int index;

    public ModeSetting(String id, String name, List<String> modes, int def) {
        super(id, name);
        this.modes = modes;
        this.index = Math.max(0, Math.min(modes.size() - 1, def));
    }

    public int index() {
        return index;
    }

    public String get() {
        return modes.get(index);
    }

    public void set(int i) {
        int n = modes.size();
        int w = ((i % n) + n) % n;
        if (w != index) {
            index = w;
            ConfigManager.markDirty();
        }
    }

    public void next() {
        set(index + 1);
    }

    public void prev() {
        set(index - 1);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(index);
    }

    @Override
    public void load(JsonElement element) {
        set(element.getAsInt());
    }
}

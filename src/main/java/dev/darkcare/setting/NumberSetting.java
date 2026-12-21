package dev.darkcare.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.darkcare.config.ConfigManager;

import java.util.Locale;

public final class NumberSetting extends Setting {
    public final double min;
    public final double max;
    public final double step;
    public final boolean integer;
    private double value;

    public NumberSetting(String id, String name, double def, double min, double max, double step) {
        super(id, name);
        this.min = min;
        this.max = max;
        this.step = step;
        this.integer = step >= 1 && step == Math.floor(step);
        this.value = clampSnap(def);
    }

    private double clampSnap(double v) {
        double c = Math.max(min, Math.min(max, v));
        c = Math.round((c - min) / step) * step + min;
        return Math.max(min, Math.min(max, c));
    }

    public double get() {
        return value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        double c = clampSnap(v);
        if (c != value) {
            value = c;
            ConfigManager.markDirty();
        }
    }

    public double fraction() {
        return (value - min) / (max - min);
    }

    public String display() {
        return integer ? String.valueOf(getInt()) : String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        set(element.getAsDouble());
    }
}

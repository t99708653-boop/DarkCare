package dev.darkcare.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Сохранение и загрузка состояния модулей в config/darkcare.json. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean dirty;
    private static int counter;

    private ConfigManager() {
    }

    public static void markDirty() {
        dirty = true;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare.json");
    }

    /** Вызывается каждый тик: сохраняет изменения раз в 5 секунд. */
    public static void tick() {
        if (dirty && ++counter >= 100) {
            counter = 0;
            save();
        }
    }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            if (!root.has("modules")) {
                return;
            }
            JsonObject mods = root.getAsJsonObject("modules");
            for (DcModule m : ModuleManager.all()) {
                if (!mods.has(m.id)) {
                    continue;
                }
                JsonObject o = mods.getAsJsonObject(m.id);
                if (o.has("enabled")) {
                    m.loadEnabled(o.get("enabled").getAsBoolean());
                }
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting st : m.settings()) {
                        if (s.has(st.id)) {
                            try {
                                st.load(s.get(st.id));
                            } catch (Exception ignored) {
                                // битое значение - оставляем по умолчанию
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать darkcare.json: {}", e.toString());
        }
        dirty = false;
    }

    public static void save() {
        dirty = false;
        JsonObject root = new JsonObject();
        JsonObject mods = new JsonObject();
        for (DcModule m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            JsonObject s = new JsonObject();
            for (Setting st : m.settings()) {
                s.add(st.id, st.save());
            }
            o.add("settings", s);
            mods.add(m.id, o);
        }
        root.add("modules", mods);
        try (Writer w = Files.newBufferedWriter(path())) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить darkcare.json: {}", e.toString());
        }
    }
}

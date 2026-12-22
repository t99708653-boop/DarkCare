package dev.darkcare.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import dev.darkcare.macro.MacroManager;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Сохранение и загрузка состояния модулей в config/darkcare.json (макросы лежат в darkcare_macros.json).
 * Именованные профили настроек хранятся в config/darkcare_configs/*.json.
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern NAME = Pattern.compile("^[\\p{L}\\p{N}_-]{1,24}$");
    private static boolean dirty;
    private static int counter;
    private static String active = "";

    private ConfigManager() {
    }

    public static void markDirty() {
        dirty = true;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare.json");
    }

    private static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare_configs");
    }

    /** Вызывается каждый тик: сохраняет изменения раз в 5 секунд. */
    public static void tick() {
        if (dirty && ++counter >= 100) {
            counter = 0;
            save();
        }
    }

    public static String activeProfile() {
        return active;
    }

    // ------------------------------------------------------------------ снимок настроек

    private static JsonObject snapshot() {
        JsonObject root = new JsonObject();
        JsonObject mods = new JsonObject();
        for (DcModule m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            o.addProperty("key", m.key());
            o.addProperty("hx", m.hudX);
            o.addProperty("hy", m.hudY);
            JsonObject s = new JsonObject();
            for (Setting st : m.settings()) {
                s.add(st.id, st.save());
            }
            o.add("settings", s);
            mods.add(m.id, o);
        }
        root.add("modules", mods);
        root.add("macros", MacroManager.toJson());
        root.addProperty("profile", active);
        return root;
    }

    /** @param live true - применять включение/выключение модулей с вызовом onEnable/onDisable. */
    private static void apply(JsonObject root, boolean live) {
        if (root.has("modules")) {
            JsonObject mods = root.getAsJsonObject("modules");
            for (DcModule m : ModuleManager.all()) {
                if (!mods.has(m.id)) {
                    continue;
                }
                JsonObject o = mods.getAsJsonObject(m.id);
                if (!live && o.has("key")) {
                    m.loadKey(o.get("key").getAsInt());
                }
                if (!live && o.has("hx")) {
                    m.hudX = o.get("hx").getAsInt();
                    m.hudY = o.get("hy").getAsInt();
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
                if (o.has("enabled")) {
                    boolean v = o.get("enabled").getAsBoolean();
                    if (live) {
                        m.setEnabled(v);
                    } else {
                        m.loadEnabled(v);
                    }
                }
            }
        }
        if (!live && root.has("macros") && root.get("macros").isJsonArray()) {
            MacroManager.fromJson(root.getAsJsonArray("macros"));
        }
        if (root.has("profile")) {
            active = root.get("profile").getAsString();
        }
    }

    // ------------------------------------------------------------------ основной файл

    private static JsonObject defaults;

    /** Сбрасывает все модули и настройки к значениям по умолчанию (сохранённые конфиги остаются). */
    public static void resetAll() {
        if (defaults == null) {
            return;
        }
        JsonObject d = defaults.deepCopy();
        d.addProperty("profile", "");
        apply(d, true);
        active = "";
        save();
    }

    public static void load() {
        if (defaults == null) {
            defaults = snapshot();
        }
        MacroManager.load();
        Path p = path();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            root.remove("macros");
            apply(root, false);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать darkcare.json: {}", e.toString());
        }
        dirty = false;
    }

    public static void save() {
        dirty = false;
        MacroManager.save();
        JsonObject root = snapshot();
        root.remove("macros");
        write(path(), root);
    }

    private static void write(Path p, JsonObject root) {
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                GSON.toJson(root, w);
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить {}: {}", p.getFileName(), e.toString());
        }
    }

    // ------------------------------------------------------------------ профили

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static List<String> profiles() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.exists(dir()) ? Files.list(dir()) : Stream.<Path>empty()) {
            s.forEach(f -> {
                String n = f.getFileName().toString();
                if (n.endsWith(".json")) {
                    out.add(n.substring(0, n.length() - 5));
                }
            });
        } catch (Exception ignored) {
            // нет папки - нет профилей
        }
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    /** @return null при успехе, иначе текст ошибки. */
    public static String saveProfile(String name) {
        if (!validName(name)) {
            return "Имя: до 24 символов, буквы, цифры, _ и -";
        }
        active = name;
        write(dir().resolve(name + ".json"), snapshot());
        save();
        return null;
    }

    public static String loadProfile(String name) {
        Path p = dir().resolve(name + ".json");
        if (!validName(name) || !Files.exists(p)) {
            return "Конфиг не найден";
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            root.addProperty("profile", name);
            apply(root, true);
            save();
            return null;
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось загрузить конфиг {}: {}", name, e.toString());
            return "Не удалось прочитать конфиг";
        }
    }

    public static void deleteProfile(String name) {
        try {
            if (validName(name)) {
                Files.deleteIfExists(dir().resolve(name + ".json"));
                if (name.equals(active)) {
                    active = "";
                }
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось удалить конфиг: {}", e.toString());
        }
    }
}

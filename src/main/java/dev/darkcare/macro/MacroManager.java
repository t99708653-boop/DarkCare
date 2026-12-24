package dev.darkcare.macro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.Compat;
import dev.darkcare.DarkCare;
import dev.darkcare.config.ConfigManager;
import dev.darkcare.util.KeyPoller;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Макросы: по нажатию клавиши (когда меню и чат закрыты) отправляют сообщение или команду. */
public final class MacroManager {
    public static final int MAX_MACROS = 20;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Macro> MACROS = new ArrayList<>();
    private static long lastRun;

    private MacroManager() {
    }

    public static List<Macro> all() {
        return MACROS;
    }

    public static Macro add() {
        if (MACROS.size() >= MAX_MACROS) {
            return null;
        }
        Macro m = new Macro();
        MACROS.add(m);
        markDirty();
        return m;
    }

    public static void remove(Macro m) {
        MACROS.remove(m);
        markDirty();
    }

    public static void markDirty() {
        ConfigManager.markDirty();
    }

    public static void tick(Minecraft mc) {
        for (Macro m : MACROS) {
            if (m.key < 0) {
                continue;
            }
            boolean pressed = KeyPoller.edge(m.key);
            if (pressed && mc.screen == null && !m.text.isBlank()) {
                run(mc, m.text.trim());
            }
        }
    }

    private static void run(Minecraft mc, String text) {
        long now = System.currentTimeMillis();
        if (now - lastRun < 300) {
            return;
        }
        lastRun = now;
        try {
            Compat.sendChat(mc, text);
            dev.darkcare.module.impl.DynamicIsland.notice("Макрос: " + (text.length() > 22 ? text.substring(0, 22) + "…" : text), 0xFFC084FC);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Не удалось выполнить макрос", t);
        }
    }

    public static JsonArray toJson() {
        JsonArray arr = new JsonArray();
        for (Macro m : MACROS) {
            JsonObject o = new JsonObject();
            o.addProperty("text", m.text);
            o.addProperty("key", m.key);
            arr.add(o);
        }
        return arr;
    }

    public static void fromJson(JsonArray arr) {
        MACROS.clear();
        for (JsonElement e : arr) {
            JsonObject o = e.getAsJsonObject();
            Macro m = new Macro();
            m.text = o.has("text") ? o.get("text").getAsString() : "";
            m.key = o.has("key") ? o.get("key").getAsInt() : -1;
            MACROS.add(m);
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare_macros.json");
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            if (root.has("macros")) {
                for (JsonElement e : root.getAsJsonArray("macros")) {
                    JsonObject o = e.getAsJsonObject();
                    Macro m = new Macro();
                    m.text = o.has("text") ? o.get("text").getAsString() : "";
                    m.key = o.has("key") ? o.get("key").getAsInt() : -1;
                    MACROS.add(m);
                }
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать макросы: {}", e.toString());
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Macro m : MACROS) {
            JsonObject o = new JsonObject();
            o.addProperty("text", m.text);
            o.addProperty("key", m.key);
            arr.add(o);
        }
        root.add("macros", arr);
        try (Writer w = Files.newBufferedWriter(file())) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить макросы: {}", e.toString());
        }
    }
}

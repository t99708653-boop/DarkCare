package dev.darkcare.waypoint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Список меток; хранится в config/darkcare_waypoints.json. */
public final class WaypointManager {
    public static final int MAX = 50;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Waypoint> LIST = new ArrayList<>();

    private WaypointManager() {
    }

    public static List<Waypoint> all() {
        return LIST;
    }

    public static String currentDim() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : String.valueOf(mc.level.dimension());
    }

    public static Waypoint add(String name, int x, int y, int z) {
        if (LIST.stream().filter(q -> !q.auto).count() >= MAX) {
            return null;
        }
        Waypoint w = new Waypoint();
        w.name = name.isBlank() ? "Метка" : name.trim();
        w.x = x;
        w.y = y;
        w.z = z;
        w.dim = currentDim();
        LIST.add(w);
        save();
        return w;
    }

    /** Автометка события: живёт ttlMs миллисекунд, в файл не пишется. */
    public static Waypoint addAuto(String name, int x, int y, int z, long ttlMs) {
        if (LIST.size() >= MAX + 20) {
            return null;
        }
        Waypoint w = new Waypoint();
        w.name = name;
        w.x = x;
        w.y = y;
        w.z = z;
        w.dim = currentDim();
        w.auto = true;
        w.expires = System.currentTimeMillis() + ttlMs;
        LIST.add(w);
        return w;
    }

    public static void purge() {
        long now = System.currentTimeMillis();
        LIST.removeIf(w -> w.auto && w.expires < now);
    }

    public static void remove(Waypoint w) {
        LIST.remove(w);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare_waypoints.json");
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("waypoints")) {
                JsonObject o = e.getAsJsonObject();
                Waypoint w = new Waypoint();
                w.name = o.get("name").getAsString();
                w.x = o.get("x").getAsInt();
                w.y = o.get("y").getAsInt();
                w.z = o.get("z").getAsInt();
                w.dim = o.has("dim") ? o.get("dim").getAsString() : "";
                w.visible = !o.has("visible") || o.get("visible").getAsBoolean();
                LIST.add(w);
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать метки: {}", e.toString());
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (Waypoint w : LIST) {
            if (w.auto) {
                continue;
            }
            JsonObject o = new JsonObject();
            o.addProperty("name", w.name);
            o.addProperty("x", w.x);
            o.addProperty("y", w.y);
            o.addProperty("z", w.z);
            o.addProperty("dim", w.dim);
            o.addProperty("visible", w.visible);
            arr.add(o);
        }
        root.add("waypoints", arr);
        try (Writer w = Files.newBufferedWriter(file())) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить метки: {}", e.toString());
        }
    }
}

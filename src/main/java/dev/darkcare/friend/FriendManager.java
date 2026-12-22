package dev.darkcare.friend;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/** Список друзей (по нику), хранится в config/darkcare_friends.json. */
public final class FriendManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** ключ - ник в нижнем регистре, значение - ник как введён. */
    private static final TreeMap<String, String> FRIENDS = new TreeMap<>();

    private FriendManager() {
    }

    public static boolean isFriend(String name) {
        return name != null && FRIENDS.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public static boolean add(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String n = name.trim();
        boolean added = FRIENDS.put(n.toLowerCase(Locale.ROOT), n) == null;
        save();
        return added;
    }

    public static boolean remove(String name) {
        boolean removed = name != null && FRIENDS.remove(name.trim().toLowerCase(Locale.ROOT)) != null;
        save();
        return removed;
    }

    /** true - теперь друг, false - удалён. */
    public static boolean toggle(String name) {
        if (isFriend(name)) {
            remove(name);
            return false;
        }
        add(name);
        return true;
    }

    public static List<String> all() {
        return new ArrayList<>(FRIENDS.values());
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare_friends.json");
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("friends")) {
                String n = e.getAsString();
                FRIENDS.put(n.toLowerCase(Locale.ROOT), n);
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать друзей: {}", e.toString());
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        FRIENDS.values().forEach(arr::add);
        root.add("friends", arr);
        try (Writer w = Files.newBufferedWriter(file())) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить друзей: {}", e.toString());
        }
    }
}

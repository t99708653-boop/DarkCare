package dev.darkcare.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Рецепты ванильных JSON-файлов из jar игры: крафт, плавка, камнерез, кузнечный стол. Строится один раз. */
public final class RecipeIndex {
    /** kind: craft, smelt, blast, smoke, campfire, stonecut, smith. slots: 9 клеток (крафт) или входы; каждая клетка - варианты предметов. */
    public record Recipe(String kind, List<List<Item>> slots, Item result, int count) {
    }

    private static Map<Item, List<Recipe>> byResult;
    public static String error;

    private RecipeIndex() {
    }

    public static synchronized List<Recipe> forItem(Item item) {
        if (byResult == null) {
            byResult = new HashMap<>();
            try {
                load();
            } catch (Throwable t) {
                error = t.toString();
                DarkCare.LOGGER.error("Рецепты не загружены", t);
            }
        }
        return byResult.getOrDefault(item, List.of());
    }

    private static void load() throws Exception {
        URL u = RecipeIndex.class.getClassLoader().getResource("data/minecraft/recipe/stick.json");
        if (u == null) {
            error = "в jar игры нет данных рецептов";
            return;
        }
        if ("jar".equals(u.getProtocol())) {
            JarFile jf = ((JarURLConnection) u.openConnection()).getJarFile();
            Enumeration<JarEntry> en = jf.entries();
            while (en.hasMoreElements()) {
                JarEntry e = en.nextElement();
                String n = e.getName();
                if (n.startsWith("data/minecraft/recipe/") && n.endsWith(".json")) {
                    try (InputStreamReader r = new InputStreamReader(jf.getInputStream(e), StandardCharsets.UTF_8)) {
                        parse(JsonParser.parseReader(r));
                    } catch (Exception ex) {
                        // пропускаем битый рецепт
                    }
                }
            }
        } else {
            java.nio.file.Path dir = java.nio.file.Path.of(u.toURI()).getParent();
            try (var st = java.nio.file.Files.list(dir)) {
                for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) st::iterator) {
                    try (var r = java.nio.file.Files.newBufferedReader(p)) {
                        parse(JsonParser.parseReader(r));
                    } catch (Exception ex) {
                        // пропускаем
                    }
                }
            }
        }
    }

    private static Item item(String id) {
        Identifier i = Identifier.tryParse(id);
        if (i == null) {
            return null;
        }
        Item it = BuiltInRegistries.ITEM.getValue(i);
        return it == Items.AIR ? null : it;
    }

    /** Строка "minecraft:x", "#minecraft:tag" или массив таких строк -> варианты предметов. */
    private static List<Item> options(JsonElement e) {
        List<Item> out = new ArrayList<>();
        if (e == null || e.isJsonNull()) {
            return out;
        }
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) {
                out.addAll(options(x));
            }
            return out;
        }
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("item")) {
                return options(o.get("item"));
            }
            if (o.has("tag")) {
                return options(new com.google.gson.JsonPrimitive("#" + o.get("tag").getAsString()));
            }
            return out;
        }
        String s = e.getAsString();
        if (s.startsWith("#")) {
            Identifier id = Identifier.tryParse(s.substring(1));
            if (id != null) {
                BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, id)).ifPresent(set -> set.forEach(h -> out.add(h.value())));
            }
        } else {
            Item it = item(s);
            if (it != null) {
                out.add(it);
            }
        }
        return out;
    }

    private static void parse(JsonElement root) {
        JsonObject o = root.getAsJsonObject();
        String type = o.get("type").getAsString().replace("minecraft:", "");
        JsonElement res = o.get("result");
        if (res == null) {
            return;
        }
        String rid = res.isJsonObject() ? (res.getAsJsonObject().has("id") ? res.getAsJsonObject().get("id").getAsString()
                : res.getAsJsonObject().get("item").getAsString()) : res.getAsString();
        int count = res.isJsonObject() && res.getAsJsonObject().has("count") ? res.getAsJsonObject().get("count").getAsInt() : 1;
        Item result = item(rid);
        if (result == null) {
            return;
        }
        List<List<Item>> slots = new ArrayList<>();
        String kind;
        switch (type) {
            case "crafting_shaped" -> {
                kind = "craft";
                JsonObject key = o.getAsJsonObject("key");
                JsonArray pat = o.getAsJsonArray("pattern");
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 3; c++) {
                        List<Item> cell = new ArrayList<>();
                        if (r < pat.size()) {
                            String row = pat.get(r).getAsString();
                            if (c < row.length() && row.charAt(c) != ' ') {
                                cell = options(key.get(String.valueOf(row.charAt(c))));
                            }
                        }
                        slots.add(cell);
                    }
                }
            }
            case "crafting_shapeless" -> {
                kind = "craft";
                for (JsonElement ing : o.getAsJsonArray("ingredients")) {
                    slots.add(options(ing));
                }
                while (slots.size() < 9) {
                    slots.add(new ArrayList<>());
                }
            }
            case "smelting", "blasting", "smoking", "campfire_cooking" -> {
                kind = switch (type) {
                    case "smelting" -> "smelt";
                    case "blasting" -> "blast";
                    case "smoking" -> "smoke";
                    default -> "campfire";
                };
                slots.add(options(o.get("ingredient")));
            }
            case "stonecutting" -> {
                kind = "stonecut";
                slots.add(options(o.get("ingredient")));
            }
            case "smithing_transform" -> {
                kind = "smith";
                slots.add(options(o.get("template")));
                slots.add(options(o.get("base")));
                slots.add(options(o.get("addition")));
            }
            default -> {
                return;
            }
        }
        boolean empty = true;
        for (List<Item> l : slots) {
            if (!l.isEmpty()) {
                empty = false;
            }
        }
        if (empty) {
            return;
        }
        byResult.computeIfAbsent(result, k -> new ArrayList<>()).add(new Recipe(kind, Collections.unmodifiableList(slots), result, count));
    }
}

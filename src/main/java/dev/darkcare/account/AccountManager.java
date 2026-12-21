package dev.darkcare.account;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import dev.darkcare.mixin.MinecraftAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Смена аккаунта прямо в игре.
 *
 * Поддерживаются офлайн-ники (серверы с online-mode=false и одиночная игра).
 * Вход в лицензионные аккаунты Microsoft здесь НЕ реализован: для него нужно собственное
 * зарегистрированное приложение Azure; токены лицензионных аккаунтов мод не хранит.
 * Новый аккаунт применяется при следующем подключении к серверу.
 */
public final class AccountManager {
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<String> NAMES = new ArrayList<>();

    private static User original;
    private static String current = "?";

    private AccountManager() {
    }

    public static void init() {
        Minecraft mc = Minecraft.getInstance();
        original = mc.getUser();
        current = original.getName();
        load();
    }

    public static List<String> accounts() {
        return NAMES;
    }

    public static String current() {
        return current;
    }

    public static String originalName() {
        return original == null ? "?" : original.getName();
    }

    public static boolean isValid(String name) {
        return name != null && VALID.matcher(name).matches();
    }

    /** @return null при успехе, иначе текст ошибки. */
    public static String addAndSwitch(String name) {
        if (!isValid(name)) {
            return "Ник: 3-16 символов, латиница, цифры и _";
        }
        if (!NAMES.contains(name)) {
            NAMES.add(name);
            save();
        }
        return switchTo(name);
    }

    public static void remove(String name) {
        if (NAMES.remove(name)) {
            save();
        }
    }

    /** @return null при успехе, иначе текст ошибки. */
    public static String switchTo(String name) {
        try {
            UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            User user = createUser(name, uuid);
            ((MinecraftAccessor) Minecraft.getInstance()).darkcare$setUser(user);
            current = name;
            return null;
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Не удалось сменить аккаунт", t);
            return "Ошибка: " + t.getClass().getSimpleName();
        }
    }

    /** Вернуться к аккаунту, с которым запущена игра. */
    public static String restoreOriginal() {
        if (original == null) {
            return "Нет исходного аккаунта";
        }
        try {
            ((MinecraftAccessor) Minecraft.getInstance()).darkcare$setUser(original);
            current = original.getName();
            return null;
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Не удалось вернуть аккаунт", t);
            return "Ошибка: " + t.getClass().getSimpleName();
        }
    }

    /**
     * Конструктор User менялся между версиями (добавлялись/убирались параметры),
     * поэтому подбираем подходящий через рефлексию.
     */
    private static User createUser(String name, UUID uuid) throws Exception {
        Exception last = null;
        for (Constructor<?> c : User.class.getDeclaredConstructors()) {
            Class<?>[] types = c.getParameterTypes();
            Object[] args = new Object[types.length];
            boolean ok = true;
            int strings = 0;
            for (int i = 0; i < types.length; i++) {
                Class<?> t = types[i];
                if (t == String.class) {
                    args[i] = strings++ == 0 ? name : "0";
                } else if (t == UUID.class) {
                    args[i] = uuid;
                } else if (t == Optional.class) {
                    args[i] = Optional.empty();
                } else if (t.isEnum()) {
                    Object[] constants = t.getEnumConstants();
                    Object pick = constants.length > 0 ? constants[0] : null;
                    for (Object k : constants) {
                        if ("LEGACY".equals(((Enum<?>) k).name())) {
                            pick = k;
                        }
                    }
                    args[i] = pick;
                } else {
                    ok = false;
                    break;
                }
            }
            if (!ok) {
                continue;
            }
            try {
                c.setAccessible(true);
                return (User) c.newInstance(args);
            } catch (Exception e) {
                last = e;
            }
        }
        throw last != null ? last : new IllegalStateException("Не найден подходящий конструктор User");
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("darkcare_accounts.json");
    }

    private static void load() {
        Path p = file();
        if (!Files.exists(p)) {
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            if (root.has("accounts")) {
                for (var e : root.getAsJsonArray("accounts")) {
                    String n = e.getAsString();
                    if (isValid(n) && !NAMES.contains(n)) {
                        NAMES.add(n);
                    }
                }
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось прочитать список аккаунтов: {}", e.toString());
        }
    }

    private static void save() {
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (String n : NAMES) {
            arr.add(n);
        }
        root.add("accounts", arr);
        try (Writer w = Files.newBufferedWriter(file())) {
            GSON.toJson(root, w);
        } catch (Exception e) {
            DarkCare.LOGGER.warn("Не удалось сохранить список аккаунтов: {}", e.toString());
        }
    }
}

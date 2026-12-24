package dev.darkcare.badge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Значок DarkCare и донат-статусы.
 * Список игроков с клиентом и донатеров берётся из файла users.json в репозитории проекта
 * (только чтение, раз в 10 минут). Ваш собственный ник отмечается всегда.
 */
public final class DcUsers {
    private static final String URL = "https://raw.githubusercontent.com/t99708653-boop/DarkCare/main/users.json";
    private static volatile Set<String> users = Set.of();
    private static volatile Map<String, String> donors = Map.of();
    private static volatile Map<String, Set<String>> cosmetics = Map.of();
    private static volatile Map<String, String> aliases = Map.of();
    /** Ники, у которых замечена невидимая метка клиента в сообщениях чата (до конца сессии). */
    private static final Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static final String MARK = "\u200B\u200C\u200D\u200B";
    private static boolean hooked;
    private static volatile long lastFetch;
    private static volatile boolean fetching;

    private DcUsers() {
    }

    /** Подключает невидимую метку: свои сообщения помечаются, чужие с меткой - запоминаются. */
    public static void hook() {
        if (hooked) {
            return;
        }
        hooked = true;
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            if (sender != null && message.getString().contains(MARK)) {
                SEEN.add(sender.name().toLowerCase(Locale.ROOT));
            }
        });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String t = message.getString();
            Minecraft mc = Minecraft.getInstance();
            if (overlay || !t.contains(MARK) || mc.getConnection() == null) {
                return;
            }
            for (var info : mc.getConnection().getOnlinePlayers()) {
                String n = info.getProfile().name();
                int i = t.indexOf(n);
                if (i >= 0 && i < t.indexOf(MARK)) {
                    SEEN.add(n.toLowerCase(Locale.ROOT));
                    return;
                }
            }
        });
    }

    private static int scanTicks;

    /** Ищет у игроков рядом метку клиента (бит 0x80 в настройках скина, его рассылает сервер всем). */
    private static void scan() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        var acc = dev.darkcare.mixin.AvatarAccessor.darkcare$customisation();
        for (var p : mc.level.players()) {
            try {
                if ((p.getEntityData().get(acc) & 0x80) != 0) {
                    SEEN.add(p.getGameProfile().name().toLowerCase(Locale.ROOT));
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static void tick() {
        if (++scanTicks % 20 == 0) {
            try {
                scan();
            } catch (Throwable ignored) {
            }
        }
        long now = System.currentTimeMillis();
        if (!fetching && now - lastFetch > 600_000L) {
            lastFetch = now;
            fetching = true;
            Thread t = new Thread(DcUsers::fetch, "DarkCare-users");
            t.setDaemon(true);
            t.start();
        }
    }

    private static void fetch() {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "DarkCare").GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
                Set<String> u = new HashSet<>();
                if (root.has("users")) {
                    for (JsonElement e : root.getAsJsonArray("users")) {
                        u.add(e.getAsString().toLowerCase(Locale.ROOT));
                    }
                }
                Map<String, String> d = new HashMap<>();
                if (root.has("donors")) {
                    for (var e : root.getAsJsonObject("donors").entrySet()) {
                        d.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue().getAsString());
                    }
                }
                Map<String, Set<String>> c = new HashMap<>();
                if (root.has("cosmetics")) {
                    for (var e : root.getAsJsonObject("cosmetics").entrySet()) {
                        Set<String> ids = new HashSet<>();
                        for (JsonElement x : e.getValue().getAsJsonArray()) {
                            ids.add(x.getAsString());
                        }
                        c.put(e.getKey().toLowerCase(Locale.ROOT), ids);
                        u.add(e.getKey().toLowerCase(Locale.ROOT));
                    }
                }
                Map<String, String> al = new HashMap<>();
                if (root.has("aliases")) {
                    for (var e : root.getAsJsonObject("aliases").entrySet()) {
                        String v = e.getValue().getAsString();
                        if (!v.isBlank() && v.length() <= 16) {
                            al.put(e.getKey().toLowerCase(Locale.ROOT), v);
                            u.add(e.getKey().toLowerCase(Locale.ROOT));
                        }
                    }
                }
                aliases = al;
                cosmetics = c;
                users = u;
                donors = d;
            }
        } catch (Exception e) {
            DarkCare.LOGGER.debug("Список пользователей DarkCare недоступен: {}", e.toString());
        } finally {
            fetching = false;
        }
    }

    public static boolean isDcUser(String name) {
        if (name == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getUser() != null && name.equalsIgnoreCase(mc.getUser().getName())) {
            return true;
        }
        return SEEN.contains(name.toLowerCase(Locale.ROOT)) || users.contains(name.toLowerCase(Locale.ROOT)) || donors.containsKey(name.toLowerCase(Locale.ROOT));
    }

    /**
     * Псевдоним вместо настоящего ника или null. Свой - из модуля "Скрытие", чужие - из users.json
     * (только если псевдоним не совпадает с ником другого игрока на сервере, чтобы нельзя было выдать себя за него).
     */
    public static String alias(String realName) {
        if (realName == null) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getUser() != null && realName.equalsIgnoreCase(mc.getUser().getName())) {
            var m = dev.darkcare.module.Modules.NICK_HIDE;
            return m != null && m.self.get() ? m.ownAlias() : null;
        }
        String a = aliases.get(realName.toLowerCase(Locale.ROOT));
        if (a == null || mc.getConnection() == null) {
            return a;
        }
        for (var info : mc.getConnection().getOnlinePlayers()) {
            String n = info.getProfile().name();
            if (n.equalsIgnoreCase(a) && !n.equalsIgnoreCase(realName)) {
                return null;
            }
        }
        return a;
    }

    public static Set<String> cosmeticsOf(String name) {
        Set<String> s = cosmetics.get(name.toLowerCase(Locale.ROOT));
        return s == null ? Set.of() : s;
    }

    public static String donor(String name) {
        return name == null ? null : donors.get(name.toLowerCase(Locale.ROOT));
    }

    /** Значок "DC": D белая, C фиолетовая. */
    public static MutableComponent badge() {
        return Component.literal("D").withColor(0xFFFFFF).append(Component.literal("C").withColor(0xA855F7));
    }

    public static MutableComponent donorTag(String text) {
        return Component.literal(text).withColor(0xFFC857);
    }
}

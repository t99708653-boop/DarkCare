package dev.darkcare.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.darkcare.DarkCare;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

/** Уникальный 8-значный ID установки. Не зависит от ника, хранится в config/darkcare_id.json. */
public final class ClientId {
    private static String id;

    private ClientId() {
    }

    public static synchronized String get() {
        if (id != null) {
            return id;
        }
        Path p = FabricLoader.getInstance().getConfigDir().resolve("darkcare_id.json");
        try {
            if (Files.exists(p)) {
                JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                String v = o.get("id").getAsString();
                if (v.matches("\\d{8}")) {
                    return id = v;
                }
            }
        } catch (Exception e) {
            DarkCare.LOGGER.warn("ID не прочитан: {}", e.toString());
        }
        id = String.valueOf(10_000_000 + new SecureRandom().nextInt(90_000_000));
        try {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            Files.writeString(p, o.toString());
        } catch (Exception e) {
            DarkCare.LOGGER.warn("ID не сохранён: {}", e.toString());
        }
        return id;
    }
}

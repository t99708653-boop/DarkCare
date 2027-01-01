package dev.darkcare;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

/** Проверка новой версии DarkCare в релизе «darkclient» на GitHub. */
public final class UpdateCheck {
    private static final String BASE = "https://github.com/t99708653-boop/DarkCare/releases/download/darkclient/";

    private static volatile boolean started;
    private static volatile String newVersion;
    private static volatile String newFile;
    private static volatile boolean announced;
    private static int ticks;

    private UpdateCheck() {
    }

    public static void tick(Minecraft mc) {
        ticks++;
        if (!started && ticks > 200) {
            started = true;
            Thread t = new Thread(UpdateCheck::check, "DarkCare-UpdateCheck");
            t.setDaemon(true);
            t.start();
        }
        if (newVersion != null && !announced && mc.player != null) {
            announced = true;
            DcCommands.notify("Доступна DarkCare " + newVersion + ". Введите /dc update", "Вышла новая версия DarkCare " + newVersion
                    + ". Напишите /dc update, чтобы скачать её (потом перезапустите игру). Или обновите в лаунчере DarkClient.");
        }
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).connectTimeout(Duration.ofSeconds(10)).build();
    }

    private static String version(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0");
    }

    private static int[] parse(String v) {
        String[] p = v.split("[^0-9]+");
        int[] out = new int[3];
        int n = 0;
        for (String s : p) {
            if (s.isEmpty() || n >= 3) continue;
            out[n++] = Integer.parseInt(s);
        }
        return out;
    }

    private static boolean newer(String a, String b) {
        int[] x = parse(a), y = parse(b);
        for (int i = 0; i < 3; i++) {
            if (x[i] != y[i]) return x[i] > y[i];
        }
        return false;
    }

    private static void check() {
        try {
            HttpResponse<String> r = client().send(HttpRequest.newBuilder(URI.create(BASE + "mod.json")).timeout(Duration.ofSeconds(15)).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) return;
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            String v = o.get("version").getAsString();
            JsonObject files = o.getAsJsonObject("files");
            String mcv = version("minecraft");
            String file = files.has(mcv) ? files.get(mcv).getAsString() : null;
            if (file != null && newer(v, version("darkcare"))) {
                newFile = file;
                newVersion = v;
            }
        } catch (Exception e) {
            DarkCare.LOGGER.debug("Update check failed", e);
        }
    }

    /** /dc update: скачивает новый jar поверх текущего. */
    public static void download() {
        String file = newFile;
        if (file == null) {
            DcCommands.notify("Обновлений нет", "Новой версии DarkCare нет (или проверка ещё не закончилась).");
            return;
        }
        Thread t = new Thread(() -> {
            try {
                Path self = FabricLoader.getInstance().getModContainer("darkcare").orElseThrow().getOrigin().getPaths().get(0);
                Path tmp = self.resolveSibling(self.getFileName() + ".new");
                HttpResponse<Path> r = client().send(HttpRequest.newBuilder(URI.create(BASE + file)).build(), HttpResponse.BodyHandlers.ofFile(tmp));
                if (r.statusCode() != 200) {
                    Files.deleteIfExists(tmp);
                    throw new IllegalStateException("HTTP " + r.statusCode());
                }
                Files.move(tmp, self, StandardCopyOption.REPLACE_EXISTING);
                Minecraft.getInstance().execute(() -> DcCommands.notify("DarkCare обновлена", "DarkCare " + newVersion + " скачана. Перезапустите игру."));
            } catch (Exception e) {
                DarkCare.LOGGER.warn("Update download failed", e);
                Minecraft.getInstance().execute(() -> DcCommands.notify("Ошибка обновления", "Не удалось скачать: " + e.getMessage()));
            }
        }, "DarkCare-Update");
        t.setDaemon(true);
        t.start();
    }
}

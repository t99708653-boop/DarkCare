package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.setting.TextSetting;
import dev.darkcare.util.Draw;
import dev.darkcare.waypoint.WaypointManager;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * События серверов (ReallyWorld, FunTime, HollyWorld и любые другие): ловит сообщения сервера с
 * ключевыми словами ("ивент", "метеорит", "аирдроп"...) и координатами, ставит временную метку
 * и показывает список событий в окне HUD. Слова можно менять в настройках.
 */
public final class EventTracker extends DcModule {
    private static final String BASE_WORDS = "ивент,эвент,событие,метеорит,аирдроп,airdrop,event,босс,мистическ,клад,дроп,сундук,осада";

    private static final Pattern XYZ = Pattern.compile(
            "(?i)\\bx\\s*[:=]?\\s*(-?\\d+)\\D{1,12}?y\\s*[:=]?\\s*(-?\\d+)\\D{1,12}?z\\s*[:=]?\\s*(-?\\d+)");
    private static final Pattern XZ = Pattern.compile(
            "(?i)\\bx\\s*[:=]?\\s*(-?\\d+)\\D{1,12}?z\\s*[:=]?\\s*(-?\\d+)");
    private static final Pattern TRIPLE = Pattern.compile(
            "[(\\[{<]\\s*(-?\\d+)\\s*[,;\\s]\\s*(-?\\d+)\\s*[,;\\s]\\s*(-?\\d+)\\s*[)\\]}>]");
    private static final Pattern PAIR = Pattern.compile(
            "[(\\[{<]\\s*(-?\\d+)\\s*[,;\\s]\\s*(-?\\d+)\\s*[)\\]}>]");

    public final ModeSetting server = add(new ModeSetting("server", "Сервер",
            List.of("Авто", "ReallyWorld", "FunTime", "HollyWorld", "Любой"), 0));
    public final BoolSetting autoMark = add(new BoolSetting("auto_mark", "Автоматически ставить метку", true));
    public final NumberSetting ttl = add(new NumberSetting("ttl", "Метка живёт (мин)", 15, 2, 60, 1));
    public final BoolSetting notify = add(new BoolSetting("notify", "Сообщение в чат при событии", true));
    public final TextSetting words = add(new TextSetting("words", "Свои ключевые слова (через запятую)", "", 120, "слова из сообщений сервера"));

    private record Event(String title, String tag, int x, int y, int z, boolean coords, long at) {
    }

    private static final List<Event> EVENTS = new ArrayList<>();
    private static boolean hooked;

    public EventTracker() {
        super("event_tracker", "События серверов", "Ловит ивенты (ReallyWorld, FunTime, HollyWorld), ставит метки и показывает список",
                Category.UTILITY, true);
        movable = true;
    }

    public static void hook() {
        if (hooked) {
            return;
        }
        hooked = true;
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                onMessage(message.getString());
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> onMessage(message.getString()));
    }

    private static String serverTag() {
        Minecraft mc = Minecraft.getInstance();
        EventTracker m = Modules.EVENTS;
        int mode = m == null ? 0 : m.server.index();
        if (mode == 1) {
            return "RW";
        }
        if (mode == 2) {
            return "FT";
        }
        if (mode == 3) {
            return "HW";
        }
        String ip = mc.getCurrentServer() == null ? "" : mc.getCurrentServer().ip.toLowerCase(Locale.ROOT);
        if (ip.contains("reallyworld")) {
            return "RW";
        }
        if (ip.contains("funtime")) {
            return "FT";
        }
        if (ip.contains("hollyworld")) {
            return "HW";
        }
        return "";
    }

    static void onMessage(String text) {
        EventTracker m = Modules.EVENTS;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || !m.isEnabled() || mc.player == null || text == null || text.length() > 400) {
            return;
        }
        if (m.server.index() == 0 && serverTag().isEmpty() && mc.getCurrentServer() != null) {
            // "Авто": на других серверах тоже работает, только без метки сервера
        }
        String low = text.toLowerCase(Locale.ROOT);
        String found = null;
        for (String w : (BASE_WORDS + "," + m.words.get()).split(",")) {
            String k = w.trim().toLowerCase(Locale.ROOT);
            if (k.length() >= 3 && low.contains(k)) {
                found = k;
                break;
            }
        }
        if (found == null) {
            return;
        }
        int x = 0;
        int y = mc.player.getBlockY();
        int z = 0;
        boolean coords = true;
        Matcher a = XYZ.matcher(text);
        Matcher b = XZ.matcher(text);
        Matcher c = TRIPLE.matcher(text);
        Matcher d = PAIR.matcher(text);
        try {
            if (a.find()) {
                x = Integer.parseInt(a.group(1));
                y = Integer.parseInt(a.group(2));
                z = Integer.parseInt(a.group(3));
            } else if (b.find()) {
                x = Integer.parseInt(b.group(1));
                z = Integer.parseInt(b.group(2));
            } else if (c.find()) {
                x = Integer.parseInt(c.group(1));
                y = Integer.parseInt(c.group(2));
                z = Integer.parseInt(c.group(3));
            } else if (d.find()) {
                x = Integer.parseInt(d.group(1));
                z = Integer.parseInt(d.group(2));
            } else {
                coords = false;
            }
        } catch (NumberFormatException e) {
            coords = false;
        }
        String title = Character.toUpperCase(found.charAt(0)) + found.substring(1);
        String tag = serverTag();
        long now = System.currentTimeMillis();
        long ttlMs = (long) m.ttl.getInt() * 60_000L;
        EVENTS.removeIf(e -> now - e.at > ttlMs);
        for (Event e : EVENTS) {
            if (e.title.equals(title) && (!coords || (e.coords && Math.abs(e.x - x) < 8 && Math.abs(e.z - z) < 8))
                    && now - e.at < 60_000L) {
                return;
            }
        }
        EVENTS.add(new Event(title, tag, x, y, z, coords, now));
        while (EVENTS.size() > 6) {
            EVENTS.remove(0);
        }
        String name = (tag.isEmpty() ? "" : "[" + tag + "] ") + title;
        if (coords && m.autoMark.get()) {
            WaypointManager.addAuto(name, x, y, z, ttlMs);
        }
        if (m.notify.get()) {
            Friends.say("Событие: " + name + (coords ? " (" + x + " " + y + " " + z + ")" + (m.autoMark.get() ? ", метка создана" : "") : ""));
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        WaypointManager.purge();
        long ttlMs = (long) ttl.getInt() * 60_000L;
        long now = System.currentTimeMillis();
        EVENTS.removeIf(e -> now - e.at > ttlMs);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (EVENTS.isEmpty() || mc.player == null || mc.options.hideGui) {
            return;
        }
        var font = mc.font;
        int w = 150;
        int h = 14 + EVENTS.size() * 11;
        int[] pos = place(g.guiWidth(), g.guiHeight(), w, h, 6, 70);
        Draw.rrect(g, pos[0], pos[1], w, h, 5, 0xB0101018);
        g.drawString(font, dev.darkcare.util.UiFont.c("События"), pos[0] + 5, pos[1] + 4, 0xFFC084FC, true);
        long now = System.currentTimeMillis();
        int y = pos[1] + 15;
        for (Event e : EVENTS) {
            String dist = "";
            if (e.coords) {
                double dx = e.x + 0.5 - mc.player.getX();
                double dz = e.z + 0.5 - mc.player.getZ();
                dist = " " + (int) Math.sqrt(dx * dx + dz * dz) + "м";
            }
            String line = (e.tag.isEmpty() ? "" : e.tag + " ") + e.title + dist + " " + (now - e.at) / 60_000L + "м";
            g.drawString(font, dev.darkcare.util.UiFont.c(font.plainSubstrByWidth(line, w - 8)), pos[0] + 5, y, 0xFFFFFFFF, true);
            y += 11;
        }
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.Draw;
import dev.darkcare.waypoint.Waypoint;
import dev.darkcare.waypoint.WaypointManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Координаты друзей: пока друг в зоне загрузки, видны его XYZ и расстояние; когда он пропал из зоны,
 * запоминается и показывается последняя позиция (и ставится временная метка). Точные координаты вне зоны
 * загрузки клиент получить не может: сервер их не присылает.
 */
public final class FriendTracker extends DcModule {
    public final BoolSetting mark = add(new BoolSetting("mark", "Метка на последней позиции друга", true));
    public final BoolSetting chat = add(new BoolSetting("chat", "Писать координаты в чат, когда друг пропал из зоны", false));

    private record Seen(String name, int x, int y, int z, long at) {
    }

    private final Map<String, Seen> last = new HashMap<>();
    private final Map<String, Waypoint> marks = new HashMap<>();
    private final Set<String> inRange = new HashSet<>();
    private final Set<String> prevRange = new HashSet<>();

    public FriendTracker() {
        super("friend_tracker", "Координаты друзей", "XYZ и расстояние до друзей рядом и их последняя позиция", Category.UTILITY, true);
        movable = true;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
        }
        prevRange.clear();
        prevRange.addAll(inRange);
        inRange.clear();
        for (AbstractClientPlayer p : mc.level.players()) {
            String n = p.getGameProfile().name();
            if (p == mc.player || !FriendManager.isFriend(n)) {
                continue;
            }
            String key = n.toLowerCase(Locale.ROOT);
            inRange.add(key);
            last.put(key, new Seen(n, p.getBlockX(), p.getBlockY(), p.getBlockZ(), System.currentTimeMillis()));
            Waypoint w = marks.remove(key);
            if (w != null) {
                WaypointManager.remove(w);
            }
        }
        for (String key : prevRange) {
            if (inRange.contains(key)) {
                continue;
            }
            Seen s = last.get(key);
            if (s == null) {
                continue;
            }
            if (mark.get()) {
                Waypoint w = WaypointManager.addAuto("Друг " + s.name, s.x, s.y, s.z, 10 * 60_000L);
                if (w != null) {
                    marks.put(key, w);
                }
            }
            if (chat.get()) {
                Friends.say(s.name + " пропал из зоны: " + s.x + " " + s.y + " " + s.z);
            }
        }
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null || FriendManager.all().isEmpty()) {
            return;
        }
        var font = mc.font;
        java.util.List<String> lines = new java.util.ArrayList<>();
        java.util.List<Integer> colors = new java.util.ArrayList<>();
        long now = System.currentTimeMillis();
        for (String n : FriendManager.all()) {
            String key = n.toLowerCase(Locale.ROOT);
            Seen s = last.get(key);
            if (inRange.contains(key) && s != null) {
                double dx = s.x + 0.5 - mc.player.getX();
                double dz = s.z + 0.5 - mc.player.getZ();
                lines.add(n + "  " + s.x + " " + s.y + " " + s.z + "  " + (int) Math.sqrt(dx * dx + dz * dz) + "м");
                colors.add(0xFF69DB7C);
            } else if (s != null) {
                lines.add(n + "  было: " + s.x + " " + s.y + " " + s.z + "  " + (now - s.at) / 60_000L + " мин");
                colors.add(Friends.online(n) ? 0xFFFFD43B : 0xFF8888A0);
            } else if (Friends.online(n)) {
                lines.add(n + "  в сети, вне зоны");
                colors.add(0xFFFFD43B);
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        int w = 90;
        for (String l : lines) {
            w = Math.max(w, font.width(dev.darkcare.util.UiFont.c(l)) + 12);
        }
        w = Math.min(w, 260);
        int h = 16 + lines.size() * 11;
        int[] pos = place(g.guiWidth(), g.guiHeight(), w, h, 6, 110);
        Draw.rrect(g, pos[0], pos[1], w, h, 6, 0xB0101018);
        g.drawString(font, dev.darkcare.util.UiFont.c("Друзья"), pos[0] + 6, pos[1] + 4, 0xFFC084FC, true);
        int y = pos[1] + 16;
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, dev.darkcare.util.UiFont.c(font.plainSubstrByWidth(lines.get(i), w - 10)), pos[0] + 6, y, colors.get(i), true);
            y += 11;
        }
    }
}

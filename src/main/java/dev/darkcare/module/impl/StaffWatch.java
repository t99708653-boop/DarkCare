package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.TextSetting;
import dev.darkcare.util.Draw;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Список игроков в режиме наблюдателя и модерации сервера. Модератор определяется по префиксу команды
 * или тексту в списке игроков (слова настраиваются).
 */
public final class StaffWatch extends DcModule {
    public final BoolSetting spectators = add(new BoolSetting("spectators", "Показывать наблюдателей", true));
    public final BoolSetting staff = add(new BoolSetting("staff", "Показывать модерацию", true));
    public final BoolSetting notify = add(new BoolSetting("notify", "Уведомление в Dynamic Island", true));
    public final TextSetting words = add(new TextSetting("words", "Слова модерации (через запятую)",
            "admin,адм,mod,мод,helper,хелп,стаж,curator,кур,owner,влад,staff,support,саппорт,гл.", 160, "слова"));

    private final List<String> lines = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private final Set<String> known = new HashSet<>();
    private boolean first = true;

    public StaffWatch() {
        super("staff_watch", "StaffWatch", "Наблюдатели и модерация на сервере", Category.UTILITY, false);
        movable = true;
    }

    private boolean isStaff(PlayerInfo pi) {
        String text = "";
        var team = pi.getTeam();
        if (team instanceof PlayerTeam pt) {
            text = pt.getPlayerPrefix().getString();
        }
        if (pi.getTabListDisplayName() != null) {
            text += " " + pi.getTabListDisplayName().getString().replace(pi.getProfile().name(), "");
        }
        text = text.toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            return false;
        }
        for (String w : words.get().toLowerCase(Locale.ROOT).split(",")) {
            String t = w.trim();
            if (!t.isEmpty() && text.contains(t)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onTick(Minecraft mc) {
        var conn = mc.getConnection();
        if (conn == null || mc.player == null) {
            return;
        }
        lines.clear();
        colors.clear();
        Set<String> now = new HashSet<>();
        for (PlayerInfo pi : conn.getOnlinePlayers()) {
            String n = pi.getProfile().name();
            if (n.equals(mc.player.getGameProfile().name())) {
                continue;
            }
            boolean spec = spectators.get() && pi.getGameMode() == GameType.SPECTATOR;
            boolean st = staff.get() && isStaff(pi);
            if (!spec && !st) {
                continue;
            }
            String tag = (st ? "[Модер] " : "") + (spec ? "[Наблюдатель] " : "");
            lines.add(tag + n);
            colors.add(st ? 0xFFFF6B6B : 0xFF74C0FC);
            now.add(n);
            if (notify.get() && !first && known.add(n)) {
                DynamicIsland.push((st ? "Модератор " : "Наблюдатель ") + n, st ? 0xFFFF6B6B : 0xFF74C0FC);
            }
        }
        known.retainAll(now);
        first = false;
    }

    @Override
    public void onDisable() {
        known.clear();
        first = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (lines.isEmpty()) {
            return;
        }
        var font = mc.font;
        int w = 100;
        for (String l : lines) {
            w = Math.max(w, font.width(dev.darkcare.util.UiFont.c(l)) + 12);
        }
        w = Math.min(w, 260);
        int h = 16 + lines.size() * 11;
        int[] pos = place(g.guiWidth(), g.guiHeight(), w, h, 6, 60);
        Draw.rrect(g, pos[0], pos[1], w, h, 6, 0xB0101018);
        g.drawString(font, dev.darkcare.util.UiFont.c("Модерация / наблюдатели"), pos[0] + 6, pos[1] + 4, 0xFFC084FC, true);
        int y = pos[1] + 16;
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, dev.darkcare.util.UiFont.c(font.plainSubstrByWidth(lines.get(i), w - 10)), pos[0] + 6, y, colors.get(i), true);
            y += 11;
        }
    }
}

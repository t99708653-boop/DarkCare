package dev.darkcare.hud;

import dev.darkcare.mixin.GuiAccess;
import dev.darkcare.mixin.TabAccess;
import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.module.impl.ScoreboardMod;
import dev.darkcare.module.impl.TabMod;
import dev.darkcare.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Собственная отрисовка Tab и Scoreboard в скруглённом стиле DarkCare. */
public final class CustomHud {
    private CustomHud() {
    }

    private static int bg(int style) {
        return style == 2 ? 0x90161620 : 0xE00E0E12;
    }

    /** Рисует Tab. true - нарисовано (ванильный не нужен). */
    public static boolean tab(GuiGraphics g, Minecraft mc, TabMod m) {
        if (mc.player == null || mc.getConnection() == null) {
            return true;
        }
        if (!mc.options.keyPlayerList.isDown()) {
            return true;
        }
        PlayerTabOverlay overlay = ((GuiAccess) mc.gui).darkcare$tabList();
        TabAccess acc = (TabAccess) overlay;
        List<PlayerInfo> infos = acc.darkcare$infos();
        if (infos == null || infos.isEmpty()) {
            return true;
        }
        Font font = mc.font;
        int n = infos.size();
        int cols = Math.max(1, (n + 19) / 20);
        int rows = (n + cols - 1) / cols;
        boolean faces = m.faces.get();
        boolean ping = m.ping.get();
        int nameW = 40;
        List<Component> names = new ArrayList<>();
        for (PlayerInfo pi : infos) {
            Component c = overlay.getNameForDisplay(pi);
            names.add(c);
            nameW = Math.max(nameW, font.width(dev.darkcare.util.UiFont.c(c)));
        }
        nameW = Math.min(nameW, 150);
        int cell = (faces ? 11 : 2) + nameW + (ping ? 24 : 4) + 4;
        int sw = g.guiWidth();
        int total = cols * cell + (cols - 1) * 3;
        int pad = 6;
        int w = Math.min(sw - 8, total + pad * 2);

        List<FormattedCharSequence> head = acc.darkcare$header() == null ? List.of() : font.split(acc.darkcare$header(), w - 12);
        List<FormattedCharSequence> foot = acc.darkcare$footer() == null ? List.of() : font.split(acc.darkcare$footer(), w - 12);
        int h = pad * 2 + rows * 10 + (head.isEmpty() ? 0 : head.size() * 9 + 4) + (foot.isEmpty() ? 0 : foot.size() * 9 + 4);
        int x = (sw - w) / 2;
        int y = 10;
        int r = (int) m.radius.get();
        int accent = GuiTheme.accent();
        Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, r + 1, (accent & 0xFFFFFF) | 0x66000000);
        Draw.rrect(g, x, y, w, h, r, bg(m.style.index()));
        int cy = y + pad;
        for (FormattedCharSequence l : head) {
            g.drawString(font, dev.darkcare.util.UiFont.c(l), x + (w - font.width(dev.darkcare.util.UiFont.c(l))) / 2, cy, 0xFFFFFFFF, true);
            cy += 9;
        }
        if (!head.isEmpty()) {
            cy += 4;
        }
        int gx = x + (w - total) / 2;
        for (int i = 0; i < n; i++) {
            int col = i / rows;
            int row = i % rows;
            int px = gx + col * (cell + 3);
            int py = cy + row * 10;
            Draw.rrect(g, px, py - 1, cell, 10, 3, 0x30FFFFFF);
            int tx = px + 2;
            PlayerInfo pi = infos.get(i);
            if (faces) {
                PlayerFaceRenderer.draw(g, pi.getSkin(), tx, py, 8);
                tx += 11;
            }
            g.drawString(font, dev.darkcare.util.UiFont.c(font.plainSubstrByWidth(names.get(i).getString(), nameW).isEmpty() ? names.get(i)
                    : names.get(i)), tx, py, 0xFFFFFFFF, true);
            if (ping) {
                int lat = pi.getLatency();
                int col2 = lat <= 0 ? 0xFF888888 : lat < 100 ? 0xFF55FF55 : lat < 200 ? 0xFFFFFF55 : 0xFFFF5555;
                String s = lat <= 0 ? "-" : String.valueOf(lat);
                g.drawString(font, dev.darkcare.util.UiFont.c(s), px + cell - 3 - font.width(dev.darkcare.util.UiFont.c(s)), py, col2, true);
            }
        }
        cy += rows * 10;
        if (!foot.isEmpty()) {
            cy += 4;
            for (FormattedCharSequence l : foot) {
                g.drawString(font, dev.darkcare.util.UiFont.c(l), x + (w - font.width(dev.darkcare.util.UiFont.c(l))) / 2, cy, 0xFFFFFFFF, true);
                cy += 9;
            }
        }
        return true;
    }

    /** Рисует боковую таблицу (Scoreboard). */
    public static void scoreboard(GuiGraphics g, Minecraft mc, ScoreboardMod m) {
        if (mc.level == null) {
            return;
        }
        Scoreboard sb = mc.level.getScoreboard();
        Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj == null) {
            return;
        }
        Font font = mc.font;
        List<PlayerScoreEntry> entries = new ArrayList<>();
        for (PlayerScoreEntry e : sb.listPlayerScores(obj)) {
            if (!e.isHidden()) {
                entries.add(e);
            }
        }
        entries.sort(Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner));
        if (entries.size() > 15) {
            entries = entries.subList(0, 15);
        }
        Component title = obj.getFormattedDisplayName();
        List<Component> names = new ArrayList<>();
        List<Component> vals = new ArrayList<>();
        int w = font.width(dev.darkcare.util.UiFont.c(title));
        int valW = 0;
        for (PlayerScoreEntry e : entries) {
            Component nm = PlayerTeam.formatNameForTeam(sb.getPlayersTeam(e.owner()), e.ownerName());
            Component vl = m.numbers.get() ? e.formatValue(obj.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT)) : Component.empty();
            names.add(nm);
            vals.add(vl);
            valW = Math.max(valW, font.width(dev.darkcare.util.UiFont.c(vl)));
            w = Math.max(w, font.width(dev.darkcare.util.UiFont.c(nm)) + (valW > 0 ? 8 : 0) + valW);
        }
        w = Math.max(w, font.width(dev.darkcare.util.UiFont.c(title)));
        int pad = 5;
        int bw = w + pad * 2 + (valW > 0 ? 6 : 0);
        int bh = pad * 2 + 11 + entries.size() * 9;
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int x = sw - bw - 4;
        int y = sh / 2 - bh / 2;
        int r = (int) m.radius.get();
        int accent = GuiTheme.accent();
        Draw.rrect(g, x - 1, y - 1, bw + 2, bh + 2, r + 1, (accent & 0xFFFFFF) | 0x55000000);
        Draw.rrect(g, x, y, bw, bh, r, bg(m.style.index()));
        g.drawString(font, dev.darkcare.util.UiFont.c(title), x + (bw - font.width(dev.darkcare.util.UiFont.c(title))) / 2, y + pad, 0xFFFFFFFF, true);
        g.fill(x + pad, y + pad + 10, x + bw - pad, y + pad + 11, (accent & 0xFFFFFF) | 0x80000000);
        int ry = y + pad + 13;
        for (int i = 0; i < names.size(); i++) {
            g.drawString(font, dev.darkcare.util.UiFont.c(names.get(i)), x + pad, ry, 0xFFFFFFFF, true);
            Component vl = vals.get(i);
            if (valW > 0) {
                g.drawString(font, dev.darkcare.util.UiFont.c(vl), x + bw - pad - font.width(dev.darkcare.util.UiFont.c(vl)), ry, 0xFFFF5555, true);
            }
            ry += 9;
        }
    }
}

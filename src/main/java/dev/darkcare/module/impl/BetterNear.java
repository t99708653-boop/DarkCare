package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Better Near: мини-окно со списком ближайших игроков, расстоянием и стрелкой направления. */
public final class BetterNear extends DcModule {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public final NumberSetting radius = add(new NumberSetting("radius", "Радиус (блоки)", 50, 10, 100, 5));
    public final NumberSetting maxPlayers = add(new NumberSetting("max_players", "Макс. игроков", 5, 1, 10, 1));
    public final BoolSetting arrows = add(new BoolSetting("arrows", "Стрелки направления", true));

    public BetterNear() {
        super("better_near", "Better Near", "Список игроков рядом (до 50 блоков, до 5 человек) и направление к ним",
                Category.HUD, true);
        movable = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        double r2 = radius.get() * radius.get();
        List<AbstractClientPlayer> near = new ArrayList<>();
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p != mc.player && !p.isSpectator() && p.distanceToSqr(mc.player) <= r2) {
                near.add(p);
            }
        }
        near.sort(Comparator.comparingDouble(p -> p.distanceToSqr(mc.player)));
        if (near.size() > maxPlayers.getInt()) {
            near = near.subList(0, maxPlayers.getInt());
        }
        int rows = Math.max(1, near.size());
        int w = 96;
        for (AbstractClientPlayer p : near) {
            w = Math.max(w, mc.font.width(dev.darkcare.util.UiFont.c(p.getGameProfile().name())) + 62);
        }
        int[] pos = place(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), w, 14 + rows * 10, 4, InfoHud.bottom());
        int x = pos[0];
        int y = pos[1];
        g.fill(x, y, x + w, y + 14 + rows * 10, 0xB0101018);
        g.fill(x, y, x + 2, y + 14 + rows * 10, GuiTheme.accent());
        g.drawString(mc.font, dev.darkcare.util.UiFont.c("Рядом"), x + 6, y + 3, GuiTheme.accent());
        int ty = y + 14;
        if (near.isEmpty()) {
            g.drawString(mc.font, dev.darkcare.util.UiFont.c("никого нет"), x + 6, ty, 0xFF8A8A96);
            return;
        }
        float yaw = mc.player.getYRot();
        for (AbstractClientPlayer p : near) {
            double dx = p.getX() - mc.player.getX();
            double dz = p.getZ() - mc.player.getZ();
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            double rel = ((bearing - yaw) % 360 + 540) % 360 - 180;
            int idx = (int) Math.floorMod(Math.round(rel / 45.0), 8L);
            String dist = (int) Math.round(Math.sqrt(p.distanceToSqr(mc.player))) + "м";
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(p.getGameProfile().name()), x + 6, ty, 0xFFE6E6F0);
            String right = (arrows.get() ? ARROWS[idx] + " " : "") + dist;
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(right), x + w - 4 - mc.font.width(dev.darkcare.util.UiFont.c(right)), ty, 0xFFB8B8C4);
            ty += 10;
        }
    }
}

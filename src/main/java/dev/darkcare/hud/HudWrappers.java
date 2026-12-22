package dev.darkcare.hud;

import dev.darkcare.Compat;
import dev.darkcare.DarkCare;
import dev.darkcare.module.Modules;
import dev.darkcare.util.Draw;
import dev.darkcare.module.impl.ChatAnim;
import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.module.impl.HotbarMod;
import dev.darkcare.module.impl.ScoreboardMod;
import dev.darkcare.module.impl.TabMod;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Своё оформление стандартных элементов HUD: хотбар, скорборд, список игроков, чат. */
public final class HudWrappers {
    private static float selX = -1;
    private static long tabLast;
    private static long tabStart;

    private HudWrappers() {
    }

    public static void register() {
        Compat.wrapHud(VanillaHudElements.HOTBAR, HudWrappers::hotbar);
        Compat.wrapHud(VanillaHudElements.HEALTH_BAR, HudWrappers::health);
        Compat.wrapHud(VanillaHudElements.FOOD_BAR, HudWrappers::food);
        Compat.wrapHud(VanillaHudElements.SCOREBOARD, HudWrappers::scoreboard);
        Compat.wrapHud(VanillaHudElements.PLAYER_LIST, HudWrappers::tab);
        Compat.wrapHud(VanillaHudElements.CHAT, HudWrappers::chat);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                ChatAnim.lastMessage = System.currentTimeMillis();
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                ChatAnim.lastMessage = System.currentTimeMillis());
    }

    private static void safe(HudElement prev, GuiGraphics g, DeltaTracker dt) {
        prev.render(g, dt);
    }

    // ------------------------------------------------------------------ хотбар

    private static void hotbar(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        HotbarMod m = Modules.HOTBAR;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || !m.isEnabled() || m.style.index() == 4 || mc.player == null || mc.options.hideGui) {
            safe(prev, g, dt);
            return;
        }
        try {
            drawHotbar(g, mc, m);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Хотбар", t);
            m.loadEnabled(false);
            safe(prev, g, dt);
        }
    }

    private static void drawHotbar(GuiGraphics g, Minecraft mc, HotbarMod m) {
        Player p = mc.player;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int x0 = w / 2 - 91;
        int y0 = h - 22;
        int style = m.style.index();
        boolean round = style == 2 || style == 3;
        int r = (int) m.radius.get();
        int bg = style == 0 ? 0xC00E0E12 : style == 1 ? 0x70101018 : style == 2 ? 0xD00E0E12 : 0x6A14141C;
        int accent = GuiTheme.accent();
        if (round) {
            Draw.rrect(g, x0 - 3, y0 - 2, 188, 26, r + 1, (accent & 0xFFFFFF) | 0x50000000);
            Draw.rrect(g, x0 - 2, y0 - 1, 186, 24, r, bg);
        } else {
            g.fill(x0, y0, x0 + 182, y0 + 22, bg);
            g.fill(x0, y0 + 21, x0 + 182, y0 + 22, accent);
        }

        int sel = p.getInventory().getSelectedSlot();
        float target = x0 + sel * 20;
        if (selX < 0 || !m.smooth.get()) {
            selX = target;
        }
        selX += (target - selX) * 0.4f;
        if (Math.abs(target - selX) < 0.5f) {
            selX = target;
        }
        int sx = Math.round(selX);
        if (round) {
            Draw.rrect(g, sx, y0, 22, 22, Math.max(3, r - 2), (accent & 0xFFFFFF) | 0x66000000);
        } else {
            g.fill(sx, y0, sx + 22, y0 + 22, (accent & 0xFFFFFF) | 0x55000000);
            g.fill(sx, y0, sx + 22, y0 + 1, accent);
        }

        for (int i = 0; i < 9; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (!st.isEmpty()) {
                int ix = x0 + 3 + i * 20;
                g.renderItem(st, ix, y0 + 3);
                g.renderItemDecorations(mc.font, st, ix, y0 + 3);
            }
        }
        if (m.offhand.get()) {
            ItemStack off = p.getOffhandItem();
            if (!off.isEmpty()) {
                boolean left = p.getMainArm() == HumanoidArm.RIGHT;
                int ox = left ? x0 - 28 : x0 + 182 + 6;
                if (round) {
                    Draw.rrect(g, ox - 3, y0 - 1, 28, 24, r, bg);
                } else {
                    g.fill(ox - 3, y0, ox + 19 + 3, y0 + 22, bg);
                    g.fill(ox - 3, y0 + 21, ox + 22, y0 + 22, accent);
                }
                g.renderItem(off, ox, y0 + 3);
                g.renderItemDecorations(mc.font, off, ox, y0 + 3);
            }
        }
    }

    // ------------------------------------------------------------------ сердца и еда по бокам хотбара

    private static boolean sideActive(Minecraft mc) {
        HotbarMod m = Modules.HOTBAR;
        return m != null && m.isEnabled() && m.sideBars.get() && mc.player != null && !mc.options.hideGui
                && mc.gameMode != null && mc.gameMode.canHurtPlayer();
    }

    private static boolean sideBroken;

    private static void food(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        Minecraft mc = Minecraft.getInstance();
        if (!sideBroken && sideActive(mc) && !(mc.player.getVehicle() instanceof net.minecraft.world.entity.LivingEntity)) {
            return;
        }
        safe(prev, g, dt);
    }

    private static void health(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        Minecraft mc = Minecraft.getInstance();
        if (sideBroken || !sideActive(mc)) {
            safe(prev, g, dt);
            return;
        }
        try {
            drawSides(g, mc);
        } catch (Throwable t) {
            DarkCare.LOGGER.error("Сердца и еда", t);
            sideBroken = true;
            safe(prev, g, dt);
        }
    }

    private static void drawSides(GuiGraphics g, Minecraft mc) {
        Player p = mc.player;
        int w = g.guiWidth();
        int h = g.guiHeight();
        HotbarMod m = Modules.HOTBAR;
        int x0 = w / 2 - 91;
        int y = h - 21;
        boolean offLeft = m.offhand.get() && !p.getOffhandItem().isEmpty() && p.getMainArm() == HumanoidArm.RIGHT;
        boolean offRight = m.offhand.get() && !p.getOffhandItem().isEmpty() && p.getMainArm() != HumanoidArm.RIGHT;
        int barH = 14;
        int lw = Math.min(78, x0 - 6 - (offLeft ? 30 : 0));
        int rw = Math.min(78, x0 - 6 - (offRight ? 30 : 0));
        var font = mc.font;
        int r = Math.max(3, (int) m.radius.get() - 3);

        // здоровье слева
        float hp = p.getHealth();
        float max = Math.max(1f, p.getMaxHealth());
        float abs = p.getAbsorptionAmount();
        int lx = x0 - 6 - lw - (offLeft ? 30 : 0);
        if (lw >= 36) {
            Draw.rrect(g, lx, y, lw, barH, r, 0xC00E0E12);
            float frac = Math.max(0f, Math.min(1f, hp / max));
            int col = frac > 0.6f ? 0xFFE03A3A : frac > 0.3f ? 0xFFE07A2A : 0xFFFF2A2A;
            int fw = Math.max(0, Math.round((lw - 4) * frac));
            if (fw > 0) {
                Draw.rrect(g, lx + 2, y + 2, fw, barH - 4, Math.max(2, r - 2), col);
            }
            if (abs > 0) {
                int aw = Math.min(lw - 4, Math.round((lw - 4) * Math.min(1f, abs / max)));
                Draw.rrect(g, lx + 2, y + barH - 4, aw, 2, 1, 0xFFFFD43B);
            }
            String t = "\u2764 " + Math.round(hp + abs);
            g.drawString(font, dev.darkcare.util.UiFont.c(t), lx + (lw - font.width(dev.darkcare.util.UiFont.c(t))) / 2, y + 3, 0xFFFFFFFF, true);
        }
        // еда справа
        int food = p.getFoodData().getFoodLevel();
        int rx = x0 + 182 + 6 + (offRight ? 30 : 0);
        if (rw >= 36) {
            Draw.rrect(g, rx, y, rw, barH, r, 0xC00E0E12);
            int fw = Math.max(0, Math.round((rw - 4) * Math.min(1f, food / 20f)));
            if (fw > 0) {
                Draw.rrect(g, rx + 2, y + 2, fw, barH - 4, Math.max(2, r - 2), food <= 6 ? 0xFFB5651D : 0xFFD08A3A);
            }
            String t = "\u25CF " + food;
            g.drawString(font, dev.darkcare.util.UiFont.c(t), rx + (rw - font.width(dev.darkcare.util.UiFont.c(t))) / 2, y + 3, 0xFFFFFFFF, true);
        }
    }

    // ------------------------------------------------------------------ скорборд и таб

    private static void scoreboard(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        ScoreboardMod m = Modules.SCOREBOARD;
        if (m == null || !m.isEnabled()) {
            safe(prev, g, dt);
            return;
        }
        if (m.hide.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float s = (float) m.scale.get();
        float w = mc.getWindow().getGuiScaledWidth();
        float h = mc.getWindow().getGuiScaledHeight();
        g.pose().pushMatrix();
        g.pose().translate(w, h / 2f + (float) m.offsetY.get());
        g.pose().scale(s, s);
        g.pose().translate(-w, -h / 2f);
        try {
            if (m.style.index() != 0) {
                try {
                    CustomHud.scoreboard(g, mc, m);
                } catch (Throwable t) {
                    DarkCare.LOGGER.error("Свой скорборд", t);
                    m.style.set(0);
                    safe(prev, g, dt);
                }
            } else {
                safe(prev, g, dt);
            }
        } finally {
            g.pose().popMatrix();
        }
    }

    private static void tab(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        TabMod m = Modules.TAB;
        if (m == null || !m.isEnabled()) {
            safe(prev, g, dt);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (now - tabLast > 150) {
            tabStart = now;
        }
        tabLast = now;
        float e = 1f;
        if (m.animation.get()) {
            float t = Math.min(1f, (now - tabStart) / 220f);
            e = 1f - (1f - t) * (1f - t) * (1f - t);
        }
        int style = m.animStyle.index();
        float slide = (style == 0 || style == 2) ? -30f * (1f - e) : 0f;
        float zoom = (style == 1 || style == 2) ? 0.85f + 0.15f * e : 1f;
        float s = (float) m.scale.get() * zoom;
        float w = mc.getWindow().getGuiScaledWidth();
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, (float) m.offsetY.get() + slide);
        g.pose().scale(s, s);
        g.pose().translate(-w / 2f, 0);
        try {
            if (m.style.index() != 0) {
                try {
                    CustomHud.tab(g, mc, m);
                } catch (Throwable t) {
                    DarkCare.LOGGER.error("Свой Tab", t);
                    m.style.set(0);
                    safe(prev, g, dt);
                }
            } else {
                safe(prev, g, dt);
            }
        } finally {
            g.pose().popMatrix();
        }
    }

    // ------------------------------------------------------------------ чат

    private static void chat(GuiGraphics g, DeltaTracker dt, HudElement prev) {
        ChatAnim m = Modules.CHAT_ANIM;
        if (m == null || !m.isEnabled()) {
            safe(prev, g, dt);
            return;
        }
        long age = System.currentTimeMillis() - ChatAnim.lastMessage;
        double dur = m.duration.get();
        if (age >= dur) {
            safe(prev, g, dt);
            return;
        }
        double t = age / dur;
        float e = (float) (1 - Math.pow(1 - t, 3));
        float dx = 0;
        float dy = 0;
        switch (m.style.index()) {
            case 1 -> dx = -70 * (1 - e);
            case 2 -> dx = 70 * (1 - e);
            default -> dy = 10 * (1 - e);
        }
        g.pose().pushMatrix();
        g.pose().translate(dx, dy);
        try {
            safe(prev, g, dt);
        } finally {
            g.pose().popMatrix();
        }
    }
}

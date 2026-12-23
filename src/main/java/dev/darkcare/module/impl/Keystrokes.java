package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.Draw;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayDeque;

/** Мини-окно с клавишами W A S D, пробел, ЛКМ, ПКМ и счётчиком кликов в секунду (CPS). */
public final class Keystrokes extends DcModule {
    public final BoolSetting showCps = add(new BoolSetting("cps", "Показывать CPS", true));
    public final BoolSetting showSpace = add(new BoolSetting("space", "Показывать пробел", true));
    public final BoolSetting showMouse = add(new BoolSetting("mouse", "Показывать ЛКМ/ПКМ", true));

    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private boolean prevL;
    private boolean prevR;

    public Keystrokes() {
        super("keystrokes", "Keystrokes", "Окно с нажатыми клавишами (W A S D, пробел, ЛКМ, ПКМ) и CPS", Category.HUD, false);
        movable = true;
    }

    /** Учёт клика, сделанного модулем (например, AutoClicker). */
    public static void addClick(int button) {
        (button == 1 ? RIGHT : LEFT).addLast(System.currentTimeMillis());
    }

    private static int cps(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) {
            q.pollFirst();
        }
        return q.size();
    }

    private void key(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, String label, boolean down) {
        int accent = GuiTheme.accent();
        Draw.rrect(g, x, y, w, h, 4, down ? ((accent & 0xFFFFFF) | 0xE0000000) : 0xA00E0E12);
        int tw = mc.font.width(dev.darkcare.util.UiFont.c(label));
        g.drawString(mc.font, dev.darkcare.util.UiFont.c(label), x + (w - tw) / 2, y + (h - 8) / 2,
                down ? 0xFF000000 : 0xFFF0F0F5);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        var o = mc.options;
        boolean l = o.keyAttack.isDown();
        boolean r = o.keyUse.isDown();
        if (l && !prevL) {
            addClick(0);
        }
        if (r && !prevR) {
            addClick(1);
        }
        prevL = l;
        prevR = r;
        int k = 22;
        int gap = 2;
        int w = k * 3 + gap * 2;
        int h = k * 2 + gap + (showMouse.get() ? k + gap : 0) + (showSpace.get() ? 14 + gap : 0)
                + (showCps.get() ? 12 : 0);
        int[] pos = place(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), w, h, 8, 90);
        int x = pos[0];
        int y = pos[1];
        key(g, mc, x + k + gap, y, k, k, "W", o.keyUp.isDown());
        key(g, mc, x, y + k + gap, k, k, "A", o.keyLeft.isDown());
        key(g, mc, x + k + gap, y + k + gap, k, k, "S", o.keyDown.isDown());
        key(g, mc, x + (k + gap) * 2, y + k + gap, k, k, "D", o.keyRight.isDown());
        int yy = y + (k + gap) * 2;
        if (showMouse.get()) {
            int bw = (w - gap) / 2;
            key(g, mc, x, yy, bw, k, "ЛКМ " + (showCps.get() ? cps(LEFT) : ""), l);
            key(g, mc, x + bw + gap, yy, bw, k, "ПКМ " + (showCps.get() ? cps(RIGHT) : ""), r);
            yy += k + gap;
        }
        if (showSpace.get()) {
            key(g, mc, x, yy, w, 14, "ПРОБЕЛ", o.keyJump.isDown());
            yy += 14 + gap;
        }
        if (showCps.get()) {
            String t = "CPS " + cps(LEFT) + " | " + cps(RIGHT);
            int tw = mc.font.width(dev.darkcare.util.UiFont.c(t));
            g.drawString(mc.font, dev.darkcare.util.UiFont.c(t), x + (w - tw) / 2, yy + 1, 0xFFB8B8D0);
        }
    }

    public static boolean isOn() {
        return Modules.KEYSTROKES != null && Modules.KEYSTROKES.isEnabled();
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * FreeCam: игрок стоит на месте, а камера свободно летает (как у наблюдателя) в пределах заданного радиуса.
 * Движение и мышь забираются у игрока миксинами (KeyboardInputMixin, EntityTurnMixin), положение камеры
 * подставляет CameraMixin.
 */
public final class FreeCam extends DcModule {
    public final NumberSetting radius = add(new NumberSetting("radius", "Радиус полёта (блоки)", 100, 10, 200, 5));
    public final NumberSetting speed = add(new NumberSetting("speed", "Скорость (блоков/сек)", 14, 3, 50, 1));

    private static boolean active;
    private static double x;
    private static double y;
    private static double z;
    private static double ox;
    private static double oy;
    private static double oz;
    private static float yaw;
    private static float pitch;
    private static float lastPlayerYaw;
    private static float lastPlayerPitch;
    private static long lastNs;

    public FreeCam() {
        super("freecam", "FreeCam", "Игрок стоит, камера летает свободно в заданном радиусе", Category.CAMERA, false);
        movable = true;
    }

    public static boolean active() {
        return active;
    }

    @Override
    public void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Camera cam = mc.gameRenderer.getMainCamera();
        x = cam.position().x;
        y = cam.position().y;
        z = cam.position().z;
        ox = mc.player.getX();
        oy = mc.player.getEyeY();
        oz = mc.player.getZ();
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        lastPlayerYaw = yaw;
        lastPlayerPitch = pitch;
        lastNs = System.nanoTime();
        active = true;
    }

    @Override
    public void onDisable() {
        active = false;
    }

    /** Мышь: вызывается из Entity.turn, true - движение мыши забрала камера. */
    public static boolean turn(double dYaw, double dPitch) {
        if (!active) {
            return false;
        }
        yaw += (float) dYaw * 0.15f;
        pitch = Mth.clamp(pitch + (float) dPitch * 0.15f, -90f, 90f);
        return true;
    }

    /** Вызывается каждый кадр из CameraMixin: двигает камеру и возвращает {x, y, z, yaw, pitch}. */
    public static double[] frame() {
        Minecraft mc = Minecraft.getInstance();
        FreeCam m = Modules.FREECAM;
        if (!active || m == null || mc.player == null) {
            return null;
        }
        // запасной вариант: если мышь не перехвачена, следуем за поворотом игрока
        float py = mc.player.getYRot();
        float pp = mc.player.getXRot();
        if (py != lastPlayerYaw || pp != lastPlayerPitch) {
            yaw += py - lastPlayerYaw;
            pitch = Mth.clamp(pitch + pp - lastPlayerPitch, -90f, 90f);
            lastPlayerYaw = py;
            lastPlayerPitch = pp;
        }
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1.0e9);
        lastNs = now;
        if (mc.screen == null) {
            double sp = m.speed.get() * dt * (mc.options.keySprint.isDown() ? 2.0 : 1.0);
            double fwd = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            double side = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            double up = (mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0);
            double yr = Math.toRadians(yaw);
            double pr = Math.toRadians(pitch);
            double fx = -Math.sin(yr) * Math.cos(pr);
            double fy = -Math.sin(pr);
            double fz = Math.cos(yr) * Math.cos(pr);
            double sx = Math.cos(yr);
            double sz = Math.sin(yr);
            x += (fx * fwd + sx * side) * sp;
            y += (fy * fwd + up) * sp;
            z += (fz * fwd + sz * side) * sp;
        }
        double dx = x - ox;
        double dy = y - oy;
        double dz = z - oz;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double r = m.radius.get();
        if (d > r) {
            double k = r / d;
            x = ox + dx * k;
            y = oy + dy * k;
            z = oz + dz * k;
        }
        return new double[]{x, y, z, yaw, pitch};
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (!active) {
            return;
        }
        double dx = x - ox;
        double dy = y - oy;
        double dz = z - oz;
        String t = "FreeCam: " + (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + " / " + radius.getInt() + " м";
        int w = mc.font.width(dev.darkcare.util.UiFont.c(t)) + 12;
        int[] pos = place(g.guiWidth(), g.guiHeight(), w, 14, (g.guiWidth() - w) / 2, 24);
        dev.darkcare.util.Draw.rrect(g, pos[0], pos[1], w, 14, 6, 0xC0101018);
        g.drawString(mc.font, dev.darkcare.util.UiFont.c(t), pos[0] + 6, pos[1] + 3, 0xFFC084FC, true);
    }
}

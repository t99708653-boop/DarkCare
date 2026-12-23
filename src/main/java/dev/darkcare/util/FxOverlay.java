package dev.darkcare.util;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Собственные частицы DarkCare, нарисованные поверх кадра: не зависят от ванильного движка частиц и его настроек.
 * Положение хранится в мире и проецируется на экран каждый кадр.
 */
public final class FxOverlay {
    private static final class P {
        double x, y, z, vx, vy, vz;
        float life, max, size;
        int color;
        boolean heart;
    }

    private static final List<P> LIST = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long last;
    public static final int LIMIT = 150;
    public static int added;

    private FxOverlay() {
    }

    /** vx, vy, vz - блоков за тик; life - секунд; size - в блоках. */
    public static void add(double x, double y, double z, double vx, double vy, double vz, int rgb, float size, float life, boolean heart) {
        if (LIST.size() >= LIMIT) {
            LIST.remove(0);
        }
        P p = new P();
        p.x = x;
        p.y = y;
        p.z = z;
        p.vx = vx * 20;
        p.vy = vy * 20;
        p.vz = vz * 20;
        p.life = life;
        p.max = life;
        p.size = size;
        p.color = rgb & 0xFFFFFF;
        p.heart = heart;
        LIST.add(p);
        added++;
    }

    public static void clear() {
        LIST.clear();
    }

    public static void render(GuiGraphics g, float partial) {
        if (LIST.isEmpty()) {
            last = 0;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            LIST.clear();
            return;
        }
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1.0e9f);
        last = now;
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 cp = cam.position();
        double fov = mc.options.fov().get();
        double tan = Math.tan(Math.toRadians(fov) / 2.0);
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        var it = LIST.iterator();
        while (it.hasNext()) {
            P p = it.next();
            p.life -= dt;
            if (p.life <= 0) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.z += p.vz * dt;
            p.vy -= 1.2 * dt;
            p.vx *= 0.985;
            p.vz *= 0.985;
            double[] s = Projection.project(cp.x, cp.y, cp.z, cam.yRot(), cam.xRot(), fov, sw, sh, p.x, p.y, p.z);
            if (s == null) {
                continue;
            }
            double dist = Math.max(0.5, Math.sqrt((p.x - cp.x) * (p.x - cp.x) + (p.y - cp.y) * (p.y - cp.y) + (p.z - cp.z) * (p.z - cp.z)));
            double pxPerBlock = sh / (2.0 * tan * dist);
            int size = (int) Math.max(2, Math.min(14, Math.round(p.size * pxPerBlock)));
            float f = p.life / p.max;
            int a = (int) (255 * Math.min(1f, f * 1.6f));
            int x = (int) s[0];
            int y = (int) s[1];
            if (p.heart) {
                g.drawString(mc.font, "\u2764", x - 3, y - 4, (a << 24) | p.color, false);
                continue;
            }
            int h = size / 2;
            if (size >= 7) {
                g.fill(x - h - 1, y - h - 1, x + size - h + 1, y + size - h + 1, ((a / 4) << 24) | p.color);
            }
            g.fill(x - h, y - h, x + size - h, y + size - h, (a << 24) | p.color);
            if (size >= 6) {
                g.fill(x - h + 1, y - h + 1, x + 1 + size / 3 - h, y + 1 + size / 3 - h, (a << 24) | 0xFFFFFF);
            }
        }
    }

    public static Random rng() {
        return RNG;
    }
}

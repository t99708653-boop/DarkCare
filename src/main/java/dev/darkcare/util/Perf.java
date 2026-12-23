package dev.darkcare.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Простой профайлер модулей: сколько времени тратит каждый модуль за кадр/тик. Команда /dc perf. */
public final class Perf {
    private static final Map<String, long[]> HUD = new HashMap<>();
    private static final Map<String, long[]> TICK = new HashMap<>();
    private static long since = System.nanoTime();
    private static int frames;
    private static int ticks;

    private Perf() {
    }

    public static void hud(String id, long ns) {
        HUD.computeIfAbsent(id, k -> new long[1])[0] += ns;
    }

    public static void tick(String id, long ns) {
        TICK.computeIfAbsent(id, k -> new long[1])[0] += ns;
    }

    public static void frame() {
        frames++;
    }

    public static void tickDone() {
        ticks++;
    }

    public static void reset() {
        HUD.clear();
        TICK.clear();
        frames = 0;
        ticks = 0;
        since = System.nanoTime();
    }

    public static String report() {
        double sec = (System.nanoTime() - since) / 1e9;
        List<Map.Entry<String, long[]>> hud = new ArrayList<>(HUD.entrySet());
        hud.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
        List<Map.Entry<String, long[]>> tk = new ArrayList<>(TICK.entrySet());
        tk.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
        StringBuilder sb = new StringBuilder("Замер " + String.format("%.0f", sec) + " c, кадров " + frames + ". HUD мс/кадр: ");
        for (int i = 0; i < Math.min(5, hud.size()); i++) {
            sb.append(hud.get(i).getKey()).append(' ')
                    .append(String.format("%.2f", hud.get(i).getValue()[0] / 1e6 / Math.max(1, frames))).append("; ");
        }
        sb.append("Тики мс/тик: ");
        for (int i = 0; i < Math.min(5, tk.size()); i++) {
            sb.append(tk.get(i).getKey()).append(' ')
                    .append(String.format("%.2f", tk.get(i).getValue()[0] / 1e6 / Math.max(1, ticks))).append("; ");
        }
        return sb.toString();
    }
}

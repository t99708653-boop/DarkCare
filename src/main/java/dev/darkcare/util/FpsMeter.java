package dev.darkcare.util;

/** Собственный счётчик FPS (сглаженный), чтобы не зависеть от внутренних методов Minecraft. */
public final class FpsMeter {
    private static long last;
    private static double smoothed;

    private FpsMeter() {
    }

    /** Вызывать один раз за кадр. */
    public static void frame() {
        long now = System.nanoTime();
        if (last != 0) {
            long dt = now - last;
            if (dt > 0) {
                double fps = 1_000_000_000.0 / dt;
                smoothed = smoothed == 0 ? fps : smoothed * 0.92 + fps * 0.08;
            }
        }
        last = now;
    }

    public static int get() {
        return (int) Math.round(smoothed);
    }
}

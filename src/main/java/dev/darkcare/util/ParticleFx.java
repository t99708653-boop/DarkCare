package dev.darkcare.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;

import java.util.Random;

/**
 * Лёгкие эффекты на ванильных частицах. Все частицы идут через {@link #spawn}, который
 * помечает их как "свои", чтобы оптимизатор FPS их не вырезал. Количество частиц
 * автоматически уменьшается при низком FPS.
 */
public final class ParticleFx {
    public static final int BURST = 0;
    public static final int RING = 1;
    public static final int SPIRAL = 2;
    public static final int PILLAR = 3;

    /** true, пока спавнится собственная частица DarkCare (читается миксином). */
    public static boolean bypass;
    public static int spawned;
    public static int accepted;

    private static final Random RNG = new Random();

    private ParticleFx() {
    }

    /** Цвет для экранных частиц (для пыли задаётся перед вызовом). */
    public static int dustColor = 0xFFFFFF;

    private static int colorOf(ParticleOptions p) {
        String path = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(p.getType()));
        path = path.substring(path.indexOf(':') + 1);
        return switch (path) {
            case "crit" -> 0xFFE08A;
            case "enchanted_hit" -> 0xB58CFF;
            case "electric_spark" -> 0x9AE6FF;
            case "end_rod" -> 0xFFFFFF;
            case "soul_fire_flame" -> 0x4FD6FF;
            case "firework" -> 0xFFB84D;
            case "totem_of_undying" -> 0x5CFF7A;
            case "heart" -> 0xFF5C8A;
            case "flame" -> 0xFFA040;
            case "dust" -> dustColor;
            default -> 0xFFFFFF;
        };
    }

    /** Эффект DarkCare: экранная частица и/или игровая, смотря на режим. */
    public static void spawn(ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        spawned++;
        if (dev.darkcare.module.impl.FxSettings.screen()) {
            boolean heart = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(p.getType())).endsWith("heart");
            double jx = vx == 0 && vz == 0 ? (RNG.nextDouble() - 0.5) * 0.03 : vx;
            double jz = vx == 0 && vz == 0 ? (RNG.nextDouble() - 0.5) * 0.03 : vz;
            FxOverlay.add(x, y, z, jx, vy == 0 ? 0.015 : vy, jz, colorOf(p),
                    0.10f * dev.darkcare.module.impl.FxSettings.scale(), 0.7f + RNG.nextFloat() * 0.5f, heart);
            accepted++;
        }
        if (dev.darkcare.module.impl.FxSettings.game()) {
            spawnGameOnly(p, x, y, z, vx, vy, vz);
        }
    }

    public static void spawnGameOnly(ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        bypass = true;
        try {
            // напрямую в движок частиц: ванильный фильтр "Частицы: уменьшенные/минимальные" не должен глушить эффекты DarkCare
            if (Minecraft.getInstance().particleEngine.createParticle(p, x, y, z, vx, vy, vz) != null) {
                accepted++;
            }
        } finally {
            bypass = false;
        }
    }

    /** Множитель количества частиц от текущего FPS. */
    public static double fpsScale() {
        int fps = FpsMeter.get();
        if (fps <= 0) {
            return 1.0;
        }
        if (fps < 25) {
            return 0.35;
        }
        if (fps < 45) {
            return 0.65;
        }
        return 1.0;
    }

    public static void play(int style, ParticleOptions p, double cx, double cy, double cz, int count) {
        int n = Math.max(4, (int) Math.round(count * fpsScale()));
        switch (style) {
            case RING -> ring(p, cx, cy, cz, n);
            case SPIRAL -> spiral(p, cx, cy, cz, n);
            case PILLAR -> pillar(p, cx, cy, cz, n);
            default -> burst(p, cx, cy, cz, n);
        }
    }

    private static void burst(ParticleOptions p, double cx, double cy, double cz, int n) {
        for (int i = 0; i < n; i++) {
            double dx = RNG.nextGaussian();
            double dy = RNG.nextGaussian();
            double dz = RNG.nextGaussian();
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1.0E-4) {
                continue;
            }
            double s = 0.3 * (0.6 + RNG.nextDouble() * 0.8) / len;
            spawn(p, cx, cy, cz, dx * s, dy * s, dz * s);
        }
    }

    private static void ring(ParticleOptions p, double cx, double cy, double cz, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            spawn(p, cx + cos * 0.4, cy, cz + sin * 0.4, cos * 0.18, 0.02, sin * 0.18);
        }
    }

    private static void spiral(ParticleOptions p, double cx, double cy, double cz, int n) {
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double a = t * Math.PI * 4.0;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            spawn(p, cx + cos * 0.6, cy - 0.6 + t * 1.8, cz + sin * 0.6, -sin * 0.05, 0.05, cos * 0.05);
        }
    }

    private static void pillar(ParticleOptions p, double cx, double cy, double cz, int n) {
        for (int i = 0; i < n; i++) {
            double ox = (RNG.nextDouble() - 0.5) * 0.6;
            double oz = (RNG.nextDouble() - 0.5) * 0.6;
            spawn(p, cx + ox, cy - 0.7, cz + oz, 0.0, 0.18 + RNG.nextDouble() * 0.2, 0.0);
        }
    }
}

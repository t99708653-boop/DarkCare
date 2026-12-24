package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.ParticleFx;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Эффект убийства игроков и мобов. Смерть определяется тремя способами: событие смерти от сервера,
 * наблюдение за целью (убрана, здоровье 0 или телепортирована, как после убийства на PvP-серверах)
 * и сообщение о смерти в чате.
 */
public final class KillEffects extends DcModule {
    private static final String[] PRESETS = {"PvP", "Огонь", "Молния", "Космос", "Спираль", "Души", "Салют", "Минимал"};
    private static final Random RNG = new Random();
    private static boolean hooked;

    public final ModeSetting preset = add(new ModeSetting("preset", "Пресет эффекта", List.of(PRESETS), 0));
    public final ModeSetting who = add(new ModeSetting("who", "Когда показывать",
            List.of("Только мои убийства", "Любые смерти рядом"), 0));
    public final ModeSetting targets = add(new ModeSetting("targets", "Цели", List.of("Игроки и мобы", "Только игроки", "Только мобы"), 0));
    public final NumberSetting count = add(new NumberSetting("count", "Сила эффекта", 36, 8, 80, 2));
    public final NumberSetting radius = add(new NumberSetting("radius", "Дальность (блоки)", 40, 8, 100, 4));
    public final BoolSetting sound = add(new BoolSetting("sound", "Звук", true));

    private static final class Hit {
        LivingEntity e;
        String name;
        long at;
        double x, y, z;
        double h;
        float hp;
    }

    private final Map<Integer, Hit> hits = new HashMap<>();
    private final Map<Integer, Long> fired = new HashMap<>();
    private final List<long[]> unusedTimers = new ArrayList<>();
    private final List<Runnable> later = new ArrayList<>();
    private final List<Integer> laterAt = new ArrayList<>();
    private int clock;

    public KillEffects() {
        super("kill_effects", "Эффект убийства", "Эффект на месте смерти игроков и мобов: пресеты PvP, огонь, молния, космос, души, салют",
                Category.EFFECTS, true);
    }

    public static void hook() {
        if (hooked) {
            return;
        }
        hooked = true;
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && Modules.KILL_EFFECTS != null) {
                Modules.KILL_EFFECTS.onMessage(message.getString());
            }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            if (Modules.KILL_EFFECTS != null) {
                Modules.KILL_EFFECTS.onMessage(message.getString());
            }
        });
    }

    // ---------------------------------------------------------------- триггеры

    /** Вызывается при каждой нашей атаке. */
    public void onAttack(Entity entity) {
        if (!isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity instanceof LivingEntity living && living != mc.player) {
            Hit h = hits.computeIfAbsent(living.getId(), k -> new Hit());
            h.e = living;
            h.name = living.getName().getString();
            h.at = System.currentTimeMillis();
            h.x = living.getX();
            h.y = living.getY();
            h.z = living.getZ();
            h.h = living.getBbHeight();
            h.hp = living.getHealth();
        }
    }

    /** Событие смерти от сервера (миксин LivingDeathMixin). */
    public static void onDeathEvent(LivingEntity e) {
        KillEffects m = Modules.KILL_EFFECTS;
        if (m == null || !m.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || e == mc.player || !m.accepts(e)) {
            return;
        }
        Hit h = m.hits.get(e.getId());
        boolean mine = h != null && System.currentTimeMillis() - h.at < 10_000;
        if (m.who.index() == 0 && !mine) {
            return;
        }
        m.fire(e.getId(), e.getX(), e.getY(), e.getZ(), e.getBbHeight());
    }

    private boolean accepts(LivingEntity e) {
        boolean player = e instanceof Player;
        int t = targets.index();
        return !((player && t == 2) || (!player && t == 1));
    }

    private void onMessage(String text) {
        if (!isEnabled() || hits.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getUser() == null || !text.contains(mc.getUser().getName())) {
            return;
        }
        long now = System.currentTimeMillis();
        for (var en : hits.entrySet()) {
            Hit h = en.getValue();
            if (now - h.at < 10_000 && h.name != null && text.contains(h.name)) {
                fire(en.getKey(), h.x, h.y, h.z, h.h);
            }
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        clock++;
        for (int i = later.size() - 1; i >= 0; i--) {
            if (clock >= laterAt.get(i)) {
                Runnable r = later.remove(i);
                laterAt.remove(i);
                r.run();
            }
        }
        if (mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        fired.values().removeIf(t -> now - t > 5000);
        Iterator<Map.Entry<Integer, Hit>> it = hits.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Hit h = en.getValue();
            if (now - h.at > 10_000) {
                it.remove();
                continue;
            }
            LivingEntity e = h.e;
            if (e != null && !e.isRemoved() && e.isAlive()) {
                double dx = e.getX() - h.x, dy = e.getY() - h.y, dz = e.getZ() - h.z;
                boolean jumped = dx * dx + dy * dy + dz * dz > 49.0 && h.hp <= 10f;
                if (jumped) {
                    // убитого игрока на PvP-сервере сразу телепортируют: эффект на месте, где он стоял
                    fire(en.getKey(), h.x, h.y, h.z, h.h);
                    it.remove();
                    continue;
                }
                h.x = e.getX();
                h.y = e.getY();
                h.z = e.getZ();
                h.hp = e.getHealth();
            } else if (e != null && (e.isRemoved() || e.isDeadOrDying())) {
                if (accepts(e)) {
                    fire(en.getKey(), h.x, h.y, h.z, h.h);
                }
                it.remove();
            }
        }
    }

    @Override
    public void onDisable() {
        hits.clear();
        later.clear();
        laterAt.clear();
    }

    // ---------------------------------------------------------------- эффекты

    private void fire(int id, double x, double y, double z, double height) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        Long last = fired.get(id);
        if (mc.player == null || (last != null && now - last < 3000)) {
            return;
        }
        double r = radius.get();
        if (mc.player.distanceToSqr(x, y, z) > r * r) {
            return;
        }
        fired.put(id, now);
        play(preset.index(), x, y, z, height);
    }

    private void later(int ticks, Runnable r) {
        later.add(r);
        laterAt.add(clock + ticks);
    }

    private int n(double mult) {
        return Math.max(4, (int) Math.round(count.get() * mult * ParticleFx.fpsScale()));
    }

    private void sfx(SoundEvent s, float vol, float pitch, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (sound.get() && mc.level != null) {
            mc.level.playLocalSound(x, y, z, s, SoundSource.PLAYERS, vol, pitch, false);
        }
    }

    private void play(int p, double x, double feet, double z, double height) {
        double cy = feet + height * 0.5;
        switch (p) {
            case 0 -> { // PvP
                burst(ParticleTypes.CRIT, x, cy, z, n(1.0), 0.45);
                burst(ParticleTypes.END_ROD, x, cy, z, n(0.5), 0.25);
                shockwave(ParticleTypes.ELECTRIC_SPARK, x, feet + 0.1, z);
                sfx(SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f, x, cy, z);
            }
            case 1 -> { // Огонь
                burst(ParticleTypes.FLAME, x, cy, z, n(1.0), 0.35);
                column(ParticleTypes.FLAME, x, feet, z, 2.5, n(0.8));
                ring(ParticleTypes.LAVA, x, feet + 0.2, z, 0.8, n(0.3), 0.05);
                shockwave(ParticleTypes.FLAME, x, feet + 0.1, z);
                sfx(SoundEvents.FIREWORK_ROCKET_BLAST, 0.8f, 0.8f, x, cy, z);
            }
            case 2 -> { // Молния
                column(ParticleTypes.ELECTRIC_SPARK, x, feet, z, 9.0, n(2.0));
                column(ParticleTypes.END_ROD, x, feet, z, 9.0, n(0.8));
                burst(ParticleTypes.ELECTRIC_SPARK, x, cy, z, n(1.0), 0.5);
                shockwave(ParticleTypes.ELECTRIC_SPARK, x, feet + 0.1, z);
                sfx(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.2f, x, cy, z);
            }
            case 3 -> { // Космос
                spiral(ParticleTypes.PORTAL, x, feet, z, n(1.4), 3.0, 0.9, 2.2);
                burst(ParticleTypes.END_ROD, x, cy, z, n(0.8), 0.3);
                ring(ParticleTypes.ENCHANTED_HIT, x, feet + 0.2, z, 0.6, n(0.7), 0.22);
                sfx(SoundEvents.TOTEM_USE, 0.35f, 1.6f, x, cy, z);
            }
            case 4 -> { // Спираль
                spiral(ParticleTypes.SOUL_FIRE_FLAME, x, feet, z, n(1.2), 3.0, 0.8, 2.4);
                later(2, () -> spiral(ParticleTypes.END_ROD, x, feet, z, n(1.0), 3.0, 0.8, 2.4));
            }
            case 5 -> { // Души
                column(ParticleTypes.SOUL, x, feet, z, 2.5, n(1.0));
                spiral(ParticleTypes.SOUL, x, feet, z, n(0.9), 2.0, 0.7, 2.2);
                ring(ParticleTypes.SOUL_FIRE_FLAME, x, feet + 0.2, z, 0.5, n(0.5), 0.15);
                sfx(SoundEvents.WITHER_DEATH, 0.25f, 1.7f, x, cy, z);
            }
            case 6 -> { // Салют
                for (int i = 0; i < 3; i++) {
                    final int k = i;
                    later(i * 3, () -> {
                        double ox = (RNG.nextDouble() - 0.5) * 1.5;
                        double oz = (RNG.nextDouble() - 0.5) * 1.5;
                        burst(k == 1 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.FIREWORK,
                                x + ox, cy + 1.2 + k * 0.6, z + oz, n(0.9), 0.4);
                        sfx(SoundEvents.FIREWORK_ROCKET_BLAST, 0.5f, 1.0f + k * 0.15f, x, cy, z);
                    });
                }
            }
            default -> burst(ParticleTypes.END_ROD, x, cy, z, n(0.7), 0.25);
        }
    }

    private static void burst(ParticleOptions p, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double dx = RNG.nextGaussian(), dy = RNG.nextGaussian(), dz = RNG.nextGaussian();
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1.0E-4) {
                continue;
            }
            double s = speed * (0.5 + RNG.nextDouble() * 0.7) / len;
            ParticleFx.spawn(p, x, y, z, dx * s, dy * s, dz * s);
        }
    }

    private static void ring(ParticleOptions p, double x, double y, double z, double r, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            double c = Math.cos(a), s = Math.sin(a);
            ParticleFx.spawn(p, x + c * r, y, z + s * r, c * speed, 0.01, s * speed);
        }
    }

    private void shockwave(ParticleOptions p, double x, double y, double z) {
        ring(p, x, y, z, 0.4, n(0.7), 0.12);
        later(2, () -> ring(p, x, y, z, 0.7, n(0.9), 0.22));
        later(4, () -> ring(p, x, y, z, 1.0, n(1.1), 0.34));
    }

    private static void column(ParticleOptions p, double x, double y, double z, double h, int n) {
        for (int i = 0; i < n; i++) {
            double ox = (RNG.nextDouble() - 0.5) * 0.5;
            double oz = (RNG.nextDouble() - 0.5) * 0.5;
            ParticleFx.spawn(p, x + ox, y + RNG.nextDouble() * h, z + oz, 0.0, 0.03, 0.0);
        }
    }

    private static void spiral(ParticleOptions p, double x, double y, double z, int n, double turns, double radius, double height) {
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double a = t * Math.PI * 2.0 * turns;
            double c = Math.cos(a), s = Math.sin(a);
            double r = radius * (1.0 - t * 0.5);
            ParticleFx.spawn(p, x + c * r, y + t * height, z + s * r, -s * 0.03, 0.04, c * 0.03);
        }
    }
}

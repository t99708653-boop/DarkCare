package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.FpsMeter;
import dev.darkcare.util.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ParticleStatus;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Оптимизация FPS: вырезает лишние частицы (по группам, по дальности и по лимиту за тик),
 * отключает рендер осадков, тени сущностей и снижает сглаживание биомов.
 * Собственные эффекты DarkCare (убийства/криты) этим фильтром не затрагиваются.
 */
public final class FpsBoost extends DcModule {
    private static final String[] SMOKE = {"smoke", "large_smoke", "campfire_cosy_smoke", "campfire_signal_smoke", "white_smoke"};
    private static final String[] WEATHER = {"rain"};
    private static final String[] AMBIENT = {"ash", "white_ash", "crimson_spore", "warped_spore", "mycelium", "underwater",
            "spore_blossom_air", "falling_spore_blossom", "cherry_leaves", "pale_oak_leaves", "tinted_leaves", "firefly"};
    private static final String[] EFFECTS = {"entity_effect", "ambient_entity_effect", "effect", "instant_effect", "witch"};
    private static final String[] WATER = {"bubble", "bubble_pop", "bubble_column_up", "current_down", "fishing", "splash"};
    private static final String[] DRIPS = {"dripping_water", "dripping_lava", "dripping_obsidian_tear", "falling_water",
            "falling_lava", "landing_lava", "dripping_honey", "falling_honey", "landing_honey", "falling_nectar"};
    private static final String[] TORCH = {"flame", "small_flame", "lava"};
    private static final String[] EXPLOSION = {"explosion", "explosion_emitter", "poof"};

    public final ModeSetting particleMode = add(new ModeSetting("particle_mode", "Частицы игры",
            List.of("Не менять", "Уменьшенные", "Минимальные"), 1));
    public final BoolSetting blockSmoke = add(new BoolSetting("block_smoke", "Дым", true));
    public final BoolSetting blockWeather = add(new BoolSetting("block_weather", "Частицы дождя", true));
    public final BoolSetting blockAmbient = add(new BoolSetting("block_ambient", "Фоновые (пепел, споры, листья)", true));
    public final BoolSetting blockEffects = add(new BoolSetting("block_effects", "Спирали зелий и эффектов", true));
    public final BoolSetting blockWater = add(new BoolSetting("block_water", "Пузыри и брызги", false));
    public final BoolSetting blockDrips = add(new BoolSetting("block_drips", "Капли воды/лавы/мёда", true));
    public final BoolSetting blockTorch = add(new BoolSetting("block_torch", "Огонь факелов", false));
    public final BoolSetting blockExplosion = add(new BoolSetting("block_explosion", "Взрывы (визуал)", false));
    public final NumberSetting maxDistance = add(new NumberSetting("max_distance", "Дальность частиц (блоки)", 24, 6, 64, 2));
    public final NumberSetting maxPerTick = add(new NumberSetting("max_per_tick", "Лимит частиц за тик", 120, 20, 400, 10));
    public final BoolSetting adaptive = add(new BoolSetting("adaptive", "Адаптивный режим по FPS", true));
    public final NumberSetting adaptiveFps = add(new NumberSetting("adaptive_fps", "Порог FPS адаптива", 45, 20, 120, 5));
    public final BoolSetting noWeather = add(new BoolSetting("no_weather", "Не рисовать дождь и снег", true));
    public final BoolSetting noShadows = add(new BoolSetting("no_shadows", "Без теней сущностей", true));
    public final BoolSetting lowBlend = add(new BoolSetting("low_blend", "Мин. сглаживание биомов", true));

    private static volatile Set<String> blocked = Set.of();
    private static int budget = 120;
    private static int used;
    private static double maxDist2 = 24 * 24;

    private int ticks;
    private boolean applied;
    private ParticleStatus origParticles;
    private boolean origShadows;
    private int origBlend;

    public FpsBoost() {
        super("fps_boost", "FPS Boost",
                "Вырезает лишние частицы и тяжёлые мелочи, не трогая важное для геймплея",
                Category.OPTIMIZATION, true);
        rebuild();
    }

    // ---------------------------------------------------------------- фильтр частиц

    /** Вызывается миксином для каждой создаваемой частицы. true = частицу не создавать. */
    public static boolean shouldDrop(ParticleOptions options, double x, double y, double z) {
        FpsBoost m = Modules.FPS_BOOST;
        if (m == null || !m.isEnabled() || ParticleFx.bypass) {
            return false;
        }
        if (++used > budget) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null) {
            double dx = x - p.getX();
            double dy = y - p.getY();
            double dz = z - p.getZ();
            if (dx * dx + dy * dy + dz * dz > maxDist2) {
                return true;
            }
        }
        String key = String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType()));
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;
        return blocked.contains(path);
    }

    private void rebuild() {
        Set<String> set = new HashSet<>();
        if (blockSmoke.get()) {
            set.addAll(List.of(SMOKE));
        }
        if (blockWeather.get()) {
            set.addAll(List.of(WEATHER));
        }
        if (blockAmbient.get()) {
            set.addAll(List.of(AMBIENT));
        }
        if (blockEffects.get()) {
            set.addAll(List.of(EFFECTS));
        }
        if (blockWater.get()) {
            set.addAll(List.of(WATER));
        }
        if (blockDrips.get()) {
            set.addAll(List.of(DRIPS));
        }
        if (blockTorch.get()) {
            set.addAll(List.of(TORCH));
        }
        if (blockExplosion.get()) {
            set.addAll(List.of(EXPLOSION));
        }
        blocked = set;
    }

    /** Нужно ли миксину отключить рендер осадков. */
    public static boolean weatherDisabled() {
        FpsBoost m = Modules.FPS_BOOST;
        return m != null && m.isEnabled() && m.noWeather.get();
    }

    // ---------------------------------------------------------------- жизненный цикл

    @Override
    public void onTick(Minecraft mc) {
        used = 0;
        ticks++;
        if (ticks % 10 == 1) {
            rebuild();
            applyOptions(mc);
        }
        int fps = FpsMeter.get();
        boolean low = adaptive.get() && fps > 0 && fps < adaptiveFps.getInt();
        budget = (int) (maxPerTick.getInt() * (low ? 0.4 : 1.0));
        double dist = maxDistance.get() * (low ? 0.5 : 1.0);
        maxDist2 = dist * dist;
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        if (applied && o != null) {
            o.particles().set(origParticles);
            o.entityShadows().set(origShadows);
            o.biomeBlendRadius().set(origBlend);
        }
        applied = false;
        blocked = Set.of();
    }

    private void applyOptions(Minecraft mc) {
        Options o = mc.options;
        if (o == null) {
            return;
        }
        if (!applied) {
            origParticles = o.particles().get();
            origShadows = o.entityShadows().get();
            origBlend = o.biomeBlendRadius().get();
            applied = true;
        }
        ParticleStatus wantParticles = switch (particleMode.index()) {
            case 1 -> ParticleStatus.DECREASED;
            case 2 -> ParticleStatus.MINIMAL;
            default -> origParticles;
        };
        if (o.particles().get() != wantParticles) {
            o.particles().set(wantParticles);
        }
        boolean wantShadows = noShadows.get() ? false : origShadows;
        if (o.entityShadows().get() != wantShadows) {
            o.entityShadows().set(wantShadows);
        }
        int wantBlend = lowBlend.get() ? Math.min(origBlend, 1) : origBlend;
        if (o.biomeBlendRadius().get() != wantBlend) {
            o.biomeBlendRadius().set(wantBlend);
        }
    }
}

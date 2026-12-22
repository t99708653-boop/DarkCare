package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.FpsMeter;
import dev.darkcare.util.ParticleFx;
import net.minecraft.client.CloudStatus;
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
    private static final String[] BLOCK_BREAK = {"block", "block_crumble", "falling_dust", "dust_pillar"};
    private static final String[] ITEM_BREAK = {"item", "item_cobweb"};
    private static final String[] PORTAL = {"portal", "reverse_portal", "enchant", "nautilus"};
    private static final String[] EXPLOSION = {"explosion", "explosion_emitter", "poof"};

    public final ModeSetting preset = add(new ModeSetting("preset", "Пресет",
            List.of("Свой", "Лёгкий", "Сильный", "Максимум (слабые телефоны)"), 1));
    public final NumberSetting renderDist = add(new NumberSetting("render_dist", "Дальность прорисовки (чанки)", 8, 2, 32, 1));
    public final NumberSetting simDist = add(new NumberSetting("sim_dist", "Дальность симуляции (чанки)", 6, 5, 32, 1));
    public final BoolSetting noClouds = add(new BoolSetting("no_clouds", "Без облаков", true));
    public final BoolSetting noAo = add(new BoolSetting("no_ao", "Без плавного освещения", true));
    public final BoolSetting noBob = add(new BoolSetting("no_bob", "Без покачивания камеры", false));
    public final NumberSetting entityScale = add(new NumberSetting("entity_scale", "Дальность сущностей (x)", 0.6, 0.5, 1.0, 0.1));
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
    public final BoolSetting noBlockBreak = add(new BoolSetting("no_block_break", "Без частиц ломания блоков", true));
    public final BoolSetting noItemBreak = add(new BoolSetting("no_item_break", "Без частиц поломки/еды предметов", true));
    public final BoolSetting blockPortal = add(new BoolSetting("block_portal", "Портал и зачарование", false));
    public final BoolSetting noFire = add(new BoolSetting("no_fire", "Убрать огонь на экране", true));
    public final BoolSetting noVsync = add(new BoolSetting("no_vsync", "Выключить вертикальную синхронизацию", false));
    public final BoolSetting unlimited = add(new BoolSetting("unlimited_fps", "Без лимита FPS (может греть телефон)", false));
    public final BoolSetting noMipmaps = add(new BoolSetting("no_mipmaps", "Без мипмапов (меньше памяти)", false));
    public final NumberSetting maxDistance = add(new NumberSetting("max_distance", "Дальность частиц (блоки)", 24, 6, 64, 2));
    public final NumberSetting maxPerTick = add(new NumberSetting("max_per_tick", "Лимит частиц за тик", 120, 20, 400, 10));
    public final BoolSetting cullBehind = add(new BoolSetting("cull_behind", "Не создавать частицы за спиной", true));
    public final BoolSetting cullEntities = add(new BoolSetting("cull_entities", "Не рисовать далёкие сущности (кроме игроков)", true));
    public final NumberSetting entityRange = add(new NumberSetting("entity_range", "Дальность сущностей (блоки)", 40, 16, 128, 4));
    public final BoolSetting cullItems = add(new BoolSetting("cull_items", "Предметы на земле: рисовать только рядом", true));
    public final NumberSetting itemRange = add(new NumberSetting("item_range", "Дальность предметов (блоки)", 16, 6, 48, 2));
    public final BoolSetting adaptive = add(new BoolSetting("adaptive", "Адаптивный режим по FPS", true));
    public final NumberSetting adaptiveFps = add(new NumberSetting("adaptive_fps", "Порог FPS адаптива", 45, 20, 120, 5));
    public final BoolSetting noWeather = add(new BoolSetting("no_weather", "Не рисовать дождь и снег", true));
    public final BoolSetting noShadows = add(new BoolSetting("no_shadows", "Без теней сущностей", true));
    public final BoolSetting lowBlend = add(new BoolSetting("low_blend", "Мин. сглаживание биомов", true));

    private static volatile Set<String> blocked = Set.of();
    private static final java.util.Map<Object, Boolean> DECISIONS = new java.util.concurrent.ConcurrentHashMap<>();
    private static int budget = 120;
    private static int used;
    private static double maxDist2 = 24 * 24;

    private int ticks;
    private boolean applied;
    private String appliedSig = "";
    private ParticleStatus origParticles;
    private boolean origShadows;
    private int origBlend;
    private int origRender;
    private int origSim;
    private CloudStatus origClouds;
    private boolean origAo;
    private boolean origBob;
    private double origEntity;
    private boolean origVsync;
    private int origFps;
    private int origMip;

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
        if (m.cullBehind.get() && p != null) {
            var look = p.getLookAngle();
            double dx = x - p.getX();
            double dy = y - p.getY();
            double dz = z - p.getZ();
            if (dx * dx + dz * dz > 36 && dx * look.x + dy * look.y + dz * look.z < 0) {
                return true;
            }
        }
        Boolean hit = DECISIONS.get(options.getType());
        if (hit == null) {
            String key = String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType()));
            int colon = key.indexOf(':');
            String path = colon >= 0 ? key.substring(colon + 1) : key;
            hit = blocked.contains(path);
            DECISIONS.put(options.getType(), hit);
        }
        return hit;
    }

    private void rebuild() {
        Set<String> set = new HashSet<>();
        boolean all = preset.index() != 0;
        if (all || blockSmoke.get()) {
            set.addAll(List.of(SMOKE));
        }
        if (all || blockWeather.get()) {
            set.addAll(List.of(WEATHER));
        }
        if (all || blockAmbient.get()) {
            set.addAll(List.of(AMBIENT));
        }
        if (all || blockEffects.get()) {
            set.addAll(List.of(EFFECTS));
        }
        if (preset.index() >= 2 || blockWater.get()) {
            set.addAll(List.of(WATER));
        }
        if (all || blockDrips.get()) {
            set.addAll(List.of(DRIPS));
        }
        if (preset.index() >= 2 || blockTorch.get()) {
            set.addAll(List.of(TORCH));
        }
        if (all || noBlockBreak.get()) {
            set.addAll(List.of(BLOCK_BREAK));
        }
        if (all || noItemBreak.get()) {
            set.addAll(List.of(ITEM_BREAK));
        }
        if (preset.index() >= 2 || blockPortal.get()) {
            set.addAll(List.of(PORTAL));
        }
        if (preset.index() >= 2 || blockExplosion.get()) {
            set.addAll(List.of(EXPLOSION));
        }
        if (!set.equals(blocked)) {
            DECISIONS.clear();
        }
        blocked = set;
    }

    /** true, если сущность слишком далеко и её не нужно рисовать (миксин EntityCullMixin). */
    public static boolean cullEntity(net.minecraft.world.entity.Entity e, double dist2) {
        FpsBoost m = Modules.FPS_BOOST;
        if (m == null || !m.isEnabled()) {
            return false;
        }
        if (e instanceof net.minecraft.world.entity.player.Player) {
            return false;
        }
        if (e instanceof net.minecraft.world.entity.item.ItemEntity) {
            double r = m.itemRange.get();
            return m.cullItems.get() && dist2 > r * r;
        }
        double r = m.entityRange.get();
        return m.cullEntities.get() && dist2 > r * r;
    }

    /** Убирать ли огонь на экране (миксин ScreenEffectMixin). */
    public static boolean noFireOverlay() {
        FpsBoost m = Modules.FPS_BOOST;
        return m != null && m.isEnabled() && m.noFire.get();
    }

    /** Нужно ли миксину отключить рендер осадков. */
    public static boolean weatherDisabled() {
        FpsBoost m = Modules.FPS_BOOST;
        return m != null && m.isEnabled() && (m.noWeather.get() || m.preset.index() != 0);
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
        int baseBudget = switch (preset.index()) {
            case 1 -> 80;
            case 2 -> 40;
            case 3 -> 15;
            default -> maxPerTick.getInt();
        };
        double baseDist = switch (preset.index()) {
            case 1 -> 20;
            case 2 -> 14;
            case 3 -> 8;
            default -> maxDistance.get();
        };
        budget = (int) (baseBudget * (low ? 0.4 : 1.0));
        double dist = baseDist * (low ? 0.5 : 1.0);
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
            o.renderDistance().set(origRender);
            o.simulationDistance().set(origSim);
            o.cloudStatus().set(origClouds);
            o.ambientOcclusion().set(origAo);
            o.bobView().set(origBob);
            o.entityDistanceScaling().set(origEntity);
            o.enableVsync().set(origVsync);
            o.framerateLimit().set(origFps);
            o.mipmapLevels().set(origMip);
        }
        applied = false;
        appliedSig = "";
        blocked = Set.of();
    }

    private String signature() {
        return preset.index() + "|" + renderDist.getInt() + "|" + simDist.getInt() 
                + "|" + noClouds.get() + "|" + noAo.get() + "|" + noBob.get() + "|" + entityScale.get()
                + "|" + noVsync.get() + "|" + unlimited.get() + "|" + noMipmaps.get()
                + "|" + particleMode.index() + "|" + noShadows.get() + "|" + lowBlend.get();
    }

    /** Применяем ванильные настройки только при изменении пресета/настроек, чтобы не бороться с игроком. */
    private void applyOptions(Minecraft mc) {
        Options o = mc.options;
        if (o == null) {
            return;
        }
        if (!applied) {
            origParticles = o.particles().get();
            origShadows = o.entityShadows().get();
            origBlend = o.biomeBlendRadius().get();
            origRender = o.renderDistance().get();
            origSim = o.simulationDistance().get();
            origClouds = o.cloudStatus().get();
            origAo = o.ambientOcclusion().get();
            origBob = o.bobView().get();
            origEntity = o.entityDistanceScaling().get();
            origVsync = o.enableVsync().get();
            origFps = o.framerateLimit().get();
            origMip = o.mipmapLevels().get();
            applied = true;
            appliedSig = "";
        }
        String sig = signature();
        if (sig.equals(appliedSig)) {
            return;
        }
        appliedSig = sig;

        int p = preset.index();
        int rd = switch (p) {
            case 1 -> 10;
            case 2 -> 6;
            case 3 -> 4;
            default -> renderDist.getInt();
        };
        int sd = switch (p) {
            case 1 -> 8;
            case 2 -> 5;
            case 3 -> 5;
            default -> simDist.getInt();
        };
        boolean clouds = p != 0 || noClouds.get();
        boolean ao = p != 0 || noAo.get();
        boolean bob = p >= 2 || noBob.get();
        double ent = switch (p) {
            case 1 -> 0.8;
            case 2 -> 0.6;
            case 3 -> 0.5;
            default -> entityScale.get();
        };
        ParticleStatus particles = switch (p) {
            case 1 -> ParticleStatus.DECREASED;
            case 2, 3 -> ParticleStatus.MINIMAL;
            default -> switch (particleMode.index()) {
                case 1 -> ParticleStatus.DECREASED;
                case 2 -> ParticleStatus.MINIMAL;
                default -> origParticles;
            };
        };
        // Игрок не должен получить дальность хуже, чем выбрал, только если он сам её уменьшил ещё сильнее.
        o.renderDistance().set(Math.min(origRender, rd));
        o.simulationDistance().set(Math.min(origSim, Math.max(5, sd)));
        o.cloudStatus().set(clouds ? CloudStatus.OFF : origClouds);
        o.ambientOcclusion().set(ao ? false : origAo);
        o.bobView().set(bob ? false : origBob);
        o.entityDistanceScaling().set(Math.min(origEntity, ent));
        o.particles().set(particles);
        o.enableVsync().set(p != 0 || noVsync.get() ? false : origVsync);
        o.framerateLimit().set(p != 0 || unlimited.get() ? 260 : origFps);
        o.mipmapLevels().set(p >= 2 || noMipmaps.get() ? 0 : origMip);
        o.entityShadows().set(p != 0 || noShadows.get() ? false : origShadows);
        o.biomeBlendRadius().set(p != 0 || lowBlend.get() ? Math.min(origBlend, p >= 2 ? 0 : 1) : origBlend);
    }
}

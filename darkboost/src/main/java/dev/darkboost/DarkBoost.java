package dev.darkboost;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DarkBoost: лёгкий FPS-мод. Пресеты: 0 выкл, 1 лёгкий, 2 сильный, 3 максимум.
 * Команда: /boost [off|light|strong|max]. Настройка сохраняется в config/darkboost.txt.
 */
public final class DarkBoost implements ClientModInitializer {
    private static final String[] NAMES = {"Выключен", "Лёгкий", "Сильный", "Максимум"};
    private static final Set<String> HEAVY = Set.of("smoke", "large_smoke", "campfire_cosy_smoke", "campfire_signal_smoke",
            "white_smoke", "rain", "ash", "white_ash", "crimson_spore", "warped_spore", "mycelium", "underwater",
            "spore_blossom_air", "falling_spore_blossom", "cherry_leaves", "pale_oak_leaves", "tinted_leaves", "firefly",
            "entity_effect", "ambient_entity_effect", "effect", "instant_effect", "witch", "dripping_water",
            "dripping_lava", "dripping_obsidian_tear", "falling_water", "falling_lava", "landing_lava", "dripping_honey",
            "falling_honey", "landing_honey", "falling_nectar", "block", "block_crumble", "falling_dust", "dust_pillar",
            "item", "item_cobweb");
    private static final Set<String> EXTRA = Set.of("bubble", "bubble_pop", "bubble_column_up", "current_down", "fishing",
            "splash", "flame", "small_flame", "lava", "portal", "reverse_portal", "enchant", "nautilus", "explosion",
            "explosion_emitter", "poof");
    private static final Map<Object, Boolean> DECISIONS = new ConcurrentHashMap<>();

    private static int preset = 2;
    private static int used;
    private static int appliedPreset = -1;
    private static int ticks;

    private static boolean saved;
    private static ParticleStatus oParticles;
    private static boolean oShadows;
    private static int oBlend, oRender, oSim, oMip, oFps;
    private static CloudStatus oClouds;
    private static boolean oAo, oBob, oVsync;
    private static double oEntity;

    public static int preset() {
        return preset;
    }

    @Override
    public void onInitializeClient() {
        Path cfg = FabricLoader.getInstance().getConfigDir().resolve("darkboost.txt");
        try {
            if (Files.exists(cfg)) {
                preset = Math.max(0, Math.min(3, Integer.parseInt(Files.readString(cfg).trim())));
            }
        } catch (Exception ignored) {
        }
        FabricLoader.getInstance().getModContainer("darkboost").ifPresent(c ->
                net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("darkboost", "darkboost_frozen"), c,
                        Component.literal("DarkBoost: замороженные анимации"),
                        net.fabricmc.fabric.api.resource.ResourcePackActivationType.DEFAULT_ENABLED));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientCommandRegistrationCallback.EVENT.register((d, r) -> d.register(ClientCommandManager.literal("boost")
                .executes(c -> {
                    say("Пресет: " + NAMES[preset] + ". Команда: /boost off | light | strong | max");
                    return 1;
                })
                .then(ClientCommandManager.argument("mode", StringArgumentType.word()).executes(c -> {
                    String m = StringArgumentType.getString(c, "mode").toLowerCase();
                    int p = switch (m) {
                        case "off", "0" -> 0;
                        case "light", "1" -> 1;
                        case "strong", "2" -> 2;
                        case "max", "3" -> 3;
                        default -> -1;
                    };
                    if (p < 0) {
                        say("Неизвестный режим. Доступно: off, light, strong, max");
                        return 0;
                    }
                    preset = p;
                    try {
                        Files.writeString(cfg, String.valueOf(p));
                    } catch (Exception ignored) {
                    }
                    say("Пресет: " + NAMES[p]);
                    return 1;
                }))));
    }

    private static void say(String s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("§5[DarkBoost]§r " + s), false);
        }
    }

    // ---------------------------------------------------------------- фильтры

    public static boolean dropParticle(ParticleOptions o, double x, double y, double z) {
        if (preset == 0) {
            return false;
        }
        int budget = preset == 1 ? 120 : preset == 2 ? 50 : 15;
        if (++used > budget) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            double r = preset == 1 ? 24 : preset == 2 ? 14 : 8;
            double dx = x - mc.player.getX(), dy = y - mc.player.getY(), dz = z - mc.player.getZ();
            if (dx * dx + dy * dy + dz * dz > r * r) {
                return true;
            }
        }
        Boolean hit = DECISIONS.get(o.getType());
        if (hit == null) {
            String key = String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(o.getType()));
            String path = key.substring(key.indexOf(':') + 1);
            hit = HEAVY.contains(path) || (preset >= 2 && EXTRA.contains(path));
            DECISIONS.put(o.getType(), hit);
        }
        return hit;
    }

    public static boolean cullEntity(Entity e, double dist2) {
        if (preset == 0 || e instanceof Player) {
            return false;
        }
        double r = e instanceof ItemEntity ? (preset == 1 ? 24 : preset == 2 ? 16 : 10)
                : (preset == 1 ? 64 : preset == 2 ? 40 : 28);
        return dist2 > r * r;
    }

    // ---------------------------------------------------------------- настройки игры

    private void tick(Minecraft mc) {
        used = 0;
        if (++ticks % 10 != 1 || mc.options == null) {
            return;
        }
        Options o = mc.options;
        if (!saved) {
            oParticles = o.particles().get();
            oShadows = o.entityShadows().get();
            oBlend = o.biomeBlendRadius().get();
            oRender = o.renderDistance().get();
            oSim = o.simulationDistance().get();
            oClouds = o.cloudStatus().get();
            oAo = o.ambientOcclusion().get();
            oBob = o.bobView().get();
            oEntity = o.entityDistanceScaling().get();
            oVsync = o.enableVsync().get();
            oFps = o.framerateLimit().get();
            oMip = o.mipmapLevels().get();
            saved = true;
        }
        if (appliedPreset == preset) {
            return;
        }
        appliedPreset = preset;
        DECISIONS.clear();
        int p = preset;
        if (p == 0) {
            o.particles().set(oParticles);
            o.entityShadows().set(oShadows);
            o.biomeBlendRadius().set(oBlend);
            o.renderDistance().set(oRender);
            o.simulationDistance().set(oSim);
            o.cloudStatus().set(oClouds);
            o.ambientOcclusion().set(oAo);
            o.bobView().set(oBob);
            o.entityDistanceScaling().set(oEntity);
            o.enableVsync().set(oVsync);
            o.framerateLimit().set(oFps);
            o.mipmapLevels().set(oMip);
            return;
        }
        o.renderDistance().set(Math.min(oRender, p == 1 ? 10 : p == 2 ? 6 : 4));
        o.simulationDistance().set(Math.min(oSim, p == 1 ? 8 : 5));
        o.cloudStatus().set(CloudStatus.OFF);
        o.ambientOcclusion().set(false);
        o.bobView().set(p >= 2 ? false : oBob);
        o.entityDistanceScaling().set(Math.min(oEntity, p == 1 ? 0.8 : p == 2 ? 0.6 : 0.5));
        o.particles().set(p == 1 ? ParticleStatus.DECREASED : ParticleStatus.MINIMAL);
        o.enableVsync().set(false);
        o.framerateLimit().set(260);
        o.mipmapLevels().set(p >= 2 ? 0 : oMip);
        o.entityShadows().set(false);
        o.biomeBlendRadius().set(Math.min(oBlend, p >= 2 ? 0 : 1));
    }
}

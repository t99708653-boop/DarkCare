package dev.darkcare.module.impl;

import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.FpsMeter;
import dev.darkcare.util.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Следы игроков: за идущим тянется цветная дорожка из частиц. Цвет выбирается тремя ползунками или радугой. */
public final class Trails extends DcModule {
    public final ModeSetting who = add(new ModeSetting("who", "Для кого", List.of("Только я", "Я и друзья", "Все игроки"), 0));
    public final ModeSetting style = add(new ModeSetting("style", "Вид", List.of("Цветная пыль", "Огоньки", "Сердечки"), 0));
    public final BoolSetting rainbow = add(new BoolSetting("rainbow", "Радуга", false));
    public final NumberSetting hue = add(new NumberSetting("hue", "Цвет: оттенок", 280, 0, 360, 5));
    public final NumberSetting sat = add(new NumberSetting("sat", "Цвет: насыщенность %", 90, 0, 100, 5));
    public final NumberSetting bri = add(new NumberSetting("bri", "Цвет: яркость %", 100, 10, 100, 5));
    public final NumberSetting size = add(new NumberSetting("size", "Размер частиц", 1.2, 0.5, 3.0, 0.1));
    public final NumberSetting density = add(new NumberSetting("density", "Плотность", 2, 1, 5, 1));

    private final Map<Integer, Vec3> last = new HashMap<>();
    public static int ticksRun;
    private int tick;

    public Trails() {
        super("trails", "Следы", "Цветные дорожки из частиц за игроками (цвет любой)", Category.EFFECTS, false);
    }

    /** HSB в RGB без java.awt (его может не быть на телефоне). */
    public static int hsb(float h, float s, float v) {
        h = (h - (float) Math.floor(h)) * 6f;
        int i = (int) h;
        float f = h - i;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));
        float r;
        float g;
        float b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    private ParticleOptions particle() {
        return switch (style.index()) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.HEART;
            default -> {
                float h = rainbow.get() ? (tick % 120) / 120f : (float) hue.get() / 360f;
                int c = hsb(h, (float) sat.get() / 100f, (float) bri.get() / 100f);
                ParticleFx.dustColor = c;
                yield new DustParticleOptions(c, (float) size.get());
            }
        };
    }

    @Override
    public void onTick(Minecraft mc) {
        tick++;
        ticksRun++;
        if (mc.level == null || mc.player == null) {
            return;
        }
        int fps = FpsMeter.get();
        int n = density.getInt();
        if (fps > 0 && fps < 30) {
            n = Math.max(1, n / 2);
        }
        ParticleOptions opt = particle();
        int budget = 40;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (budget <= 0) {
                break;
            }
            boolean self = p == mc.player;
            boolean ok = self || who.index() == 2
                    || (who.index() == 1 && FriendManager.isFriend(p.getGameProfile().name()));
            if (!ok || p.isInvisible() || p.isSpectator() || p.distanceToSqr(mc.player) > 48 * 48) {
                last.remove(p.getId());
                continue;
            }
            Vec3 now = p.position();
            Vec3 prev = last.put(p.getId(), now);
            if (prev == null || prev.distanceToSqr(now) < 0.0004 || prev.distanceToSqr(now) > 100) {
                continue;
            }
            for (int i = 0; i < n; i++) {
                double k = (i + 1.0) / n;
                double x = prev.x + (now.x - prev.x) * k;
                double y = prev.y + (now.y - prev.y) * k + 0.1;
                double z = prev.z + (now.z - prev.z) * k;
                ParticleFx.spawn(opt, x, y, z, 0, 0, 0);
                budget--;
            }
        }
        if (tick % 200 == 0) {
            last.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        }
    }

    @Override
    public void onDisable() {
        last.clear();
    }
}

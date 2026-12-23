package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.FpsMeter;
import dev.darkcare.util.FxOverlay;
import dev.darkcare.util.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.List;
import java.util.Random;

/** Частицы вокруг игрока: снег, светлячки, сердечки, искры, звёзды, лепестки. */
public final class AmbientFx extends DcModule {
    public final ModeSetting style = add(new ModeSetting("style", "Вид",
            List.of("Светлячки", "Снег", "Сердечки", "Искры", "Звёзды", "Лепестки"), 0));
    public final BoolSetting rainbow = add(new BoolSetting("rainbow", "Радуга", false));
    public final NumberSetting hue = add(new NumberSetting("hue", "Цвет: оттенок", 280, 0, 360, 5));
    public final NumberSetting density = add(new NumberSetting("density", "Плотность", 2, 1, 8, 1));
    public final NumberSetting radius = add(new NumberSetting("radius", "Радиус (блоки)", 4, 2, 10, 1));

    private final Random rng = new Random();
    private int tick;

    public AmbientFx() {
        super("ambient_fx", "Частицы рядом", "Красивые частицы вокруг вас: светлячки, снег, сердечки, звёзды", Category.EFFECTS, false);
    }

    private int color() {
        switch (style.index()) {
            case 1:
                return 0xFFFFFF;
            case 2:
                return 0xFF5C8A;
            case 5:
                return 0xFFB7D5;
            default:
                break;
        }
        float h = rainbow.get() ? (tick % 200) / 200f : (float) hue.get() / 360f;
        return Trails.hsb(h, style.index() == 4 ? 0.2f : 0.85f, 1f);
    }

    @Override
    public void onTick(Minecraft mc) {
        tick++;
        if (mc.level == null || mc.player == null) {
            return;
        }
        int n = density.getInt();
        int fps = FpsMeter.get();
        if (fps > 0 && fps < 30) {
            n = Math.max(1, n / 2);
        }
        double r = radius.get();
        for (int i = 0; i < n; i++) {
            double x = mc.player.getX() + (rng.nextDouble() * 2 - 1) * r;
            double z = mc.player.getZ() + (rng.nextDouble() * 2 - 1) * r;
            double y = mc.player.getY() + rng.nextDouble() * 3.2 - 0.3;
            double vx = (rng.nextDouble() - 0.5) * 0.02;
            double vz = (rng.nextDouble() - 0.5) * 0.02;
            double vy = 0.01;
            ParticleOptions opt = ParticleTypes.END_ROD;
            boolean heart = false;
            switch (style.index()) {
                case 1 -> {
                    y = mc.player.getY() + 3.5 + rng.nextDouble() * 2;
                    vy = -0.04;
                    opt = ParticleTypes.SNOWFLAKE;
                }
                case 2 -> {
                    heart = true;
                    opt = ParticleTypes.HEART;
                }
                case 3 -> {
                    opt = ParticleTypes.ELECTRIC_SPARK;
                    vy = 0.03;
                }
                case 5 -> {
                    y = mc.player.getY() + 3 + rng.nextDouble() * 2;
                    vy = -0.02;
                    vx = (rng.nextDouble() - 0.3) * 0.05;
                    opt = ParticleTypes.CHERRY_LEAVES;
                }
                default -> {
                }
            }
            if (FxSettings.screen()) {
                FxOverlay.add(x, y, z, vx, vy, vz, color(), 0.09f * FxSettings.scale(), 2.5f + rng.nextFloat() * 1.5f, heart);
            }
            if (FxSettings.game()) {
                ParticleFx.spawnGameOnly(opt, x, y, z, vx, vy, vz);
            }
        }
    }
}

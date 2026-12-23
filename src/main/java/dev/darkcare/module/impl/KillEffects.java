package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Эффект при убийстве: легковесные ванильные частицы, количество падает вместе с FPS. */
public final class KillEffects extends DcModule {
    private static final int TRACK_TICKS = 100;

    public final ModeSetting style = add(new ModeSetting("style", "Форма",
            List.of("Сфера", "Кольцо", "Спираль", "Столб"), 2));
    public final ModeSetting particle = add(new ModeSetting("particle", "Частицы",
            List.of("Искры", "Огонь душ", "Салют", "Электро", "Тотем"), 0));
    public final NumberSetting count = add(new NumberSetting("count", "Количество", 28, 8, 80, 2));

    private LivingEntity target;
    private double lx, ly, lz;
    private float lastHp = 20f;
    private int ticksLeft;

    public KillEffects() {
        super("kill_effects", "Эффект убийства", "Красивый эффект на месте убитой цели с минимальной нагрузкой на FPS",
                Category.EFFECTS, true);
    }

    private static ParticleOptions pick(int index) {
        return switch (index) {
            case 1 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 2 -> ParticleTypes.FIREWORK;
            case 3 -> ParticleTypes.ELECTRIC_SPARK;
            case 4 -> ParticleTypes.TOTEM_OF_UNDYING;
            default -> ParticleTypes.END_ROD;
        };
    }

    /** Вызывается при каждой нашей атаке: запоминаем цель и ждём, пока она умрёт. */
    public void onAttack(Entity entity) {
        if (!isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity instanceof LivingEntity living && living != mc.player) {
            target = living;
            ticksLeft = TRACK_TICKS;
            lastHp = living.getHealth();
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        if (target == null) {
            return;
        }
        if (!target.isRemoved()) {
            lx = target.getX();
            ly = target.getY() + target.getBbHeight() * 0.5;
            lz = target.getZ();
            lastHp = target.getHealth();
        } else if (ticksLeft > TRACK_TICKS - 40 && mc.player != null && mc.player.distanceToSqr(lx, ly, lz) < 12 * 12) {
            // сервер убрал убитую цель сразу, не дождавшись анимации смерти
            ParticleFx.play(style.index(), pick(particle.index()), lx, ly, lz, count.getInt());
            target = null;
            return;
        }
        if (target.isDeadOrDying()) {
            ParticleFx.play(style.index(), pick(particle.index()),
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), count.getInt());
            target = null;
            return;
        }
        if (--ticksLeft <= 0 || target.isRemoved()) {
            target = null;
        }
    }

    @Override
    public void onDisable() {
        target = null;
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.ParticleFx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** Эффект критического удара поверх ванильных искр. */
public final class CritEffects extends DcModule {
    public final ModeSetting style = add(new ModeSetting("style", "Форма",
            List.of("Звёзды", "Кольцо", "Спираль"), 0));
    public final ModeSetting particle = add(new ModeSetting("particle", "Частицы",
            List.of("Крит", "Зачарованный удар", "Электро", "Искры"), 1));
    public final NumberSetting count = add(new NumberSetting("count", "Количество", 16, 6, 50, 2));
    public final BoolSetting onlyCrits = add(new BoolSetting("only_crits", "Только настоящие криты", false));

    public CritEffects() {
        super("crit_effects", "Эффект крита", "Дополнительный эффект при критическом ударе",
                Category.EFFECTS, true);
    }

    private static ParticleOptions pick(int index) {
        return switch (index) {
            case 1 -> ParticleTypes.ENCHANTED_HIT;
            case 2 -> ParticleTypes.ELECTRIC_SPARK;
            case 3 -> ParticleTypes.END_ROD;
            default -> ParticleTypes.CRIT;
        };
    }

    public void onAttack(Player player, Entity target) {
        if (!isEnabled()) {
            return;
        }
        if (onlyCrits.get() && !Compat.isCrit(player, target)) {
            return;
        }
        int fxStyle = switch (style.index()) {
            case 1 -> ParticleFx.RING;
            case 2 -> ParticleFx.SPIRAL;
            default -> ParticleFx.BURST;
        };
        ParticleFx.play(fxStyle, pick(particle.index()),
                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), count.getInt());
    }
}

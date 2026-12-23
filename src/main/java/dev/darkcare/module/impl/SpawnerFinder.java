package dev.darkcare.module.impl;

import dev.darkcare.setting.BoolSetting;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Spawner: поиск спавнеров мобов сквозь стены (в загруженных чанках). */
public final class SpawnerFinder extends FinderBase {
    public final BoolSetting trial = add(new BoolSetting("trial", "Испытательные спавнеры", true));

    public SpawnerFinder() {
        super("spawner_finder", "Spawner", "Показывает спавнеры мобов сквозь стены (только в загруженных чанках: дальность прорисовки)");
    }

    @Override
    protected Hit classify(BlockEntity be) {
        BlockEntityType<?> t = be.getType();
        if (t == BlockEntityType.MOB_SPAWNER) {
            return new Hit(be.getBlockPos(), "Спавнер", 0xFF6CF0FF);
        }
        if (trial.get() && t == BlockEntityType.TRIAL_SPAWNER) {
            return new Hit(be.getBlockPos(), "Испытание", 0xFF8CFFB0);
        }
        return null;
    }
}

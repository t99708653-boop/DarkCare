package dev.darkcare.module.impl;

import dev.darkcare.setting.BoolSetting;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Chest: поиск сундуков и других контейнеров в загруженных чанках, метки видны сквозь стены. */
public final class ChestFinder extends FinderBase {
    public final BoolSetting chests = add(new BoolSetting("chests", "Сундуки", true));
    public final BoolSetting barrels = add(new BoolSetting("barrels", "Бочки", true));
    public final BoolSetting ender = add(new BoolSetting("ender", "Эндер-сундуки", false));
    public final BoolSetting shulkers = add(new BoolSetting("shulkers", "Шалкеры", true));

    public ChestFinder() {
        super("chest_finder", "Chest", "Показывает сундуки вокруг сквозь стены (только в загруженных чанках: дальность прорисовки)");
    }

    @Override
    protected Hit classify(BlockEntity be) {
        BlockEntityType<?> t = be.getType();
        if (chests.get() && (t == BlockEntityType.CHEST || t == BlockEntityType.TRAPPED_CHEST)) {
            return new Hit(be.getBlockPos(), t == BlockEntityType.CHEST ? "Сундук" : "Ловушка", 0xFFFFC857);
        }
        if (barrels.get() && t == BlockEntityType.BARREL) {
            return new Hit(be.getBlockPos(), "Бочка", 0xFFD9A066);
        }
        if (ender.get() && t == BlockEntityType.ENDER_CHEST) {
            return new Hit(be.getBlockPos(), "Эндер", 0xFFB06CFF);
        }
        if (shulkers.get() && t == BlockEntityType.SHULKER_BOX) {
            return new Hit(be.getBlockPos(), "Шалкер", 0xFFFF8AD8);
        }
        return null;
    }
}

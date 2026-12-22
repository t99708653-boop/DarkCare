package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** AutoFarm: собирает созревший урожай рядом и засаживает пустую грядку семенами из хотбара. */
public final class AutoFarm extends DcModule {
    public final ModeSetting mode = add(new ModeSetting("mode", "Режим", List.of("Собирать и сажать", "Только собирать", "Только сажать"), 0));
    public final NumberSetting range = add(new NumberSetting("range", "Радиус (блоки)", 3.5, 1.5, 4.5, 0.5));
    public final NumberSetting delay = add(new NumberSetting("delay", "Пауза между действиями (тики)", 3, 1, 20, 1));

    private int cooldown;

    public AutoFarm() {
        super("auto_farm", "AutoFarm", "Собирает урожай и засаживает грядки рядом (семена в хотбаре)", Category.UTILITY, false);
    }

    private static boolean isSeed(ItemStack st) {
        return st.is(Items.WHEAT_SEEDS) || st.is(Items.CARROT) || st.is(Items.POTATO) || st.is(Items.BEETROOT_SEEDS);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        int r = (int) Math.ceil(range.get());
        double r2 = range.get() * range.get();
        Vec3 eye = mc.player.getEyePosition();
        BlockPos base = mc.player.blockPosition();
        boolean harvest = mode.index() != 2;
        boolean plant = mode.index() != 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    pos.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
                    if (pos.getCenter().distanceToSqr(eye) > r2) {
                        continue;
                    }
                    BlockState st = mc.level.getBlockState(pos);
                    if (harvest && st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st)) {
                        mc.gameMode.startDestroyBlock(pos.immutable(), Direction.UP);
                        mc.player.swing(InteractionHand.MAIN_HAND);
                        cooldown = delay.getInt();
                        return;
                    }
                    if (plant && st.is(Blocks.FARMLAND) && mc.level.getBlockState(pos.above()).isAir() && tryPlant(mc, pos.immutable())) {
                        cooldown = delay.getInt();
                        return;
                    }
                }
            }
        }
    }

    private boolean tryPlant(Minecraft mc, BlockPos farmland) {
        Inventory inv = mc.player.getInventory();
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (isSeed(inv.getItem(i))) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return false;
        }
        if (inv.getSelectedSlot() != slot) {
            inv.setSelectedSlot(slot);
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
}

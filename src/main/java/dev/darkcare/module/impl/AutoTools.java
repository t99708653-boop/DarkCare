package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * AutoTools: пока вы ломаете блок, в руку берётся самый быстрый для него предмет из хотбара.
 * Если подходящего предмета нет - ничего не происходит.
 */
public final class AutoTools extends DcModule {
    public final BoolSetting restore = add(new BoolSetting("restore", "Вернуть прежний слот после", true));
    public final BoolSetting creative = add(new BoolSetting("creative", "Работать в творческом режиме", false));

    private int previous = -1;

    public AutoTools() {
        super("auto_tools", "AutoTools", "Сам берёт нужный инструмент из хотбара при добыче блока", Category.UTILITY, true);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }
        boolean breaking = mc.options.keyAttack.isDown() && mc.hitResult != null
                && mc.hitResult.getType() == HitResult.Type.BLOCK;
        Inventory inv = mc.player.getInventory();
        if (!breaking || (mc.player.isCreative() && !creative.get())) {
            if (previous >= 0 && restore.get()) {
                inv.setSelectedSlot(previous);
            }
            previous = -1;
            return;
        }
        BlockPos pos = ((BlockHitResult) mc.hitResult).getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        int current = inv.getSelectedSlot();
        float best = speed(inv.getItem(current), state);
        int bestSlot = current;
        for (int i = 0; i < 9; i++) {
            float s = speed(inv.getItem(i), state);
            if (s > best + 0.01f) {
                best = s;
                bestSlot = i;
            }
        }
        if (bestSlot != current) {
            if (previous < 0) {
                previous = current;
            }
            inv.setSelectedSlot(bestSlot);
        }
    }

    private static float speed(ItemStack stack, BlockState state) {
        return stack.isEmpty() ? 1.0f : stack.getDestroySpeed(state);
    }

    @Override
    public void onDisable() {
        previous = -1;
    }
}

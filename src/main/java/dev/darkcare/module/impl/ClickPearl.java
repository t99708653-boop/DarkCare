package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.KeyPoller;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;

/**
 * ClickPearl: по нажатию клавиши (по умолчанию колёсико мыши) бросает эндер-жемчуг из хотбара
 * и сразу возвращает прежний слот. Клавишу можно сменить в настройках функции.
 */
public final class ClickPearl extends DcModule {
    public final BoolSetting back = add(new BoolSetting("back", "Вернуть прежний слот", true));

    private int stage;
    private int previous;

    public ClickPearl() {
        super("click_pearl", "ClickPearl", "Бросок эндер-жемчуга по клавише (по умолчанию колёсико мыши)", Category.UTILITY, true);
        loadKey(1002);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) {
            return;
        }
        Inventory inv = mc.player.getInventory();
        if (stage == 1) {
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            stage = 2;
            return;
        }
        if (stage == 2) {
            if (back.get()) {
                inv.setSelectedSlot(previous);
            }
            stage = 0;
            return;
        }
        if (key() >= 0 && KeyPoller.edge(key()) && mc.screen == null) {
            int slot = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).is(Items.ENDER_PEARL)) {
                    slot = i;
                    break;
                }
            }
            if (slot >= 0) {
                previous = inv.getSelectedSlot();
                inv.setSelectedSlot(slot);
                stage = 1;
            }
        }
    }

    @Override
    public void onDisable() {
        stage = 0;
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/**
 * Быстрый лук: при зажатой ПКМ с луком в руке стрела вылетает, как только натяжение достигло
 * выбранного числа тиков, и тут же начинается следующее. Силу выстрела считает сервер по времени
 * натяжения, поэтому при малых значениях стрелы слабее; античиты многих серверов это отслеживают.
 */
public final class FastBow extends DcModule {
    public final NumberSetting ticks = add(new NumberSetting("ticks", "Тиков натяжения до выстрела", 3, 1, 20, 1));

    public FastBow() {
        super("fast_bow", "FastBow", "Зажали ПКМ с луком - стрелы вылетают почти мгновенно", Category.UTILITY, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (mc.player.isUsingItem() && mc.player.getUseItem().is(Items.BOW)
                && mc.player.getTicksUsingItem() >= ticks.getInt()) {
            mc.gameMode.releaseUsingItem(mc.player);
        }
    }
}

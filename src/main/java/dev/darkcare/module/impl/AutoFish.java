package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.mixin.FishingHookAccessor;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;

/** Автоматическая рыбалка: удочка в руке - сама подсекает при поклёвке и забрасывает снова. */
public final class AutoFish extends DcModule {
    public final NumberSetting recast = add(new NumberSetting("recast", "Пауза перед новым забросом (тики)", 15, 5, 60, 1));
    public final NumberSetting reaction = add(new NumberSetting("reaction", "Задержка подсечки (тики)", 2, 0, 10, 1));

    private int reelIn = -1;
    private int castIn = -1;

    public AutoFish() {
        super("auto_fish", "AutoFish", "Автоматическая рыбалка, если удочка в руке", Category.UTILITY, false);
    }

    @Override
    public void onDisable() {
        reelIn = -1;
        castIn = -1;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (!mc.player.getMainHandItem().is(Items.FISHING_ROD)) {
            reelIn = -1;
            castIn = -1;
            return;
        }
        FishingHook hook = mc.player.fishing;
        if (reelIn >= 0) {
            if (--reelIn < 0) {
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                mc.player.swing(InteractionHand.MAIN_HAND);
                castIn = recast.getInt();
            }
            return;
        }
        if (hook == null) {
            if (castIn > 0) {
                castIn--;
            } else if (castIn == 0) {
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                mc.player.swing(InteractionHand.MAIN_HAND);
                castIn = -1;
            }
            return;
        }
        castIn = -1;
        if (((FishingHookAccessor) hook).darkcare$biting()) {
            reelIn = reaction.getInt();
        }
    }
}

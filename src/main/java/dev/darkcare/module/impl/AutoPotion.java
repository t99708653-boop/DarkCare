package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * Бросает полезные взрывные зелья из хотбара под ноги, пока на вас нет их эффекта.
 * Когда эффект закончился, бросает снова; когда зелья кончились, ничего не делает.
 */
public final class AutoPotion extends DcModule {
    public final NumberSetting delay = add(new NumberSetting("delay", "Пауза между бросками (тики)", 12, 4, 60, 2));
    public final BoolSetting onlyAlive = add(new BoolSetting("no_screen", "Не бросать при открытом меню", true));

    private int cooldown;

    public AutoPotion() {
        super("auto_potion", "AutoPotion", "Автоматически бросает полезные взрывные зелья под игрока", Category.UTILITY, false);
    }

    private static boolean useful(Player p, ItemStack st) {
        if (!st.is(Items.SPLASH_POTION)) {
            return false;
        }
        PotionContents pc = st.get(DataComponents.POTION_CONTENTS);
        if (pc == null) {
            return false;
        }
        boolean any = false;
        boolean missing = false;
        for (MobEffectInstance e : pc.getAllEffects()) {
            any = true;
            if (!e.getEffect().value().isBeneficial()) {
                return false;
            }
            MobEffectInstance cur = p.getEffect(e.getEffect());
            if (cur == null || cur.getDuration() < 40) {
                missing = true;
            }
        }
        return any && missing;
    }

    @Override
    public void onTick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.gameMode == null || mc.getConnection() == null) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if ((onlyAlive.get() && mc.screen != null) || p.isUsingItem() || p.isDeadOrDying()) {
            return;
        }
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (useful(p, p.getInventory().getItem(i))) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        int prevSlot = p.getInventory().getSelectedSlot();
        float prevPitch = p.getXRot();
        p.getInventory().setSelectedSlot(slot);
        p.setXRot(90f);
        mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        p.setXRot(prevPitch);
        p.getInventory().setSelectedSlot(prevSlot);
        cooldown = delay.getInt();
    }
}

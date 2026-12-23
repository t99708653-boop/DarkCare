package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Сам ест: золотые яблоки при низком здоровье и обычную еду при голоде, пока сердца и голод не заполнятся.
 * Берёт еду из хотбара, возвращает прежний слот после еды.
 */
public final class AutoEat extends DcModule {
    public final ModeSetting mode = add(new ModeSetting("mode", "Что есть",
            List.of("Яблоки при низком HP и еда при голоде", "Только еда", "Только золотые яблоки"), 0));
    public final NumberSetting hunger = add(new NumberSetting("hunger", "Есть при голоде ниже (из 20)", 16, 2, 19, 1));
    public final NumberSetting health = add(new NumberSetting("health", "Яблоко при здоровье ниже (HP)", 14, 2, 19, 1));
    public final BoolSetting full = add(new BoolSetting("full", "Доедать до полного голода и сердец", true));
    public final BoolSetting enchanted = add(new BoolSetting("enchanted", "Можно зачарованные яблоки", false));
    public final BoolSetting avoidBad = add(new BoolSetting("avoid_bad", "Не есть плохую еду (гнилая, сырая, иглобрюх)", true));

    private boolean eating;
    private boolean started;
    private boolean goldenRun;
    private int prevSlot = -1;
    private int timeout;
    private int cooldown;

    public AutoEat() {
        super("auto_eat", "AutoEat", "Автоматически ест золотые яблоки и еду, пока не наполнятся сердца и голод", Category.UTILITY, false);
    }

    private static boolean golden(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    private boolean bad(ItemStack s) {
        return s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO) || s.is(Items.PUFFERFISH)
                || s.is(Items.CHICKEN) || s.is(Items.CHORUS_FRUIT) || s.is(Items.SUSPICIOUS_STEW) || s.is(Items.TROPICAL_FISH);
    }

    /** Слот хотбара с подходящей едой или -1. wantGolden - искать золотое яблоко. */
    private int pick(Player p, boolean wantGolden) {
        int missing = 20 - p.getFoodData().getFoodLevel();
        int best = -1;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getItem(i);
            FoodProperties f = s.get(DataComponents.FOOD);
            if (s.isEmpty() || f == null) {
                continue;
            }
            boolean g = golden(s);
            if (wantGolden != g) {
                continue;
            }
            if (g && s.is(Items.ENCHANTED_GOLDEN_APPLE) && !enchanted.get()) {
                continue;
            }
            if (!g && (f.canAlwaysEat() || (avoidBad.get() && bad(s)))) {
                continue;
            }
            // обычная еда: чем меньше перебор сверх голода, тем лучше; потом сытнее
            int waste = Math.max(0, f.nutrition() - missing);
            int score = g ? (s.is(Items.GOLDEN_APPLE) ? 10 : 0) : -waste * 10 + f.nutrition();
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private void finish(Minecraft mc) {
        mc.options.keyUse.setDown(false);
        if (mc.player != null && prevSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(prevSlot);
        }
        prevSlot = -1;
        eating = false;
        started = false;
        cooldown = 4;
    }

    @Override
    public void onTick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.gameMode == null) {
            return;
        }
        if (eating) {
            if (mc.screen != null || p.isDeadOrDying()) {
                finish(mc);
                return;
            }
            mc.options.keyUse.setDown(true);
            if (p.isUsingItem()) {
                started = true;
            } else if (started || ++timeout > 20) {
                finish(mc);
            }
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (mc.screen != null || p.isUsingItem() || p.isDeadOrDying() || p.isSpectator()) {
            return;
        }
        float hp = p.getHealth();
        float max = p.getMaxHealth();
        int food = p.getFoodData().getFoodLevel();
        int m = mode.index();
        boolean wantGolden = m != 1 && (hp <= health.get() || (full.get() && goldenRun && hp < max))
                && (!p.hasEffect(MobEffects.REGENERATION) || hp <= 6);
        if (!wantGolden) {
            goldenRun = false;
        }
        boolean wantFood = m != 2 && p.getFoodData().needsFood() && (food <= hunger.get() || (full.get() && food < 20 && eatenRecently()));
        int slot = -1;
        boolean golden = false;
        if (wantGolden) {
            slot = pick(p, true);
            golden = slot >= 0;
        }
        if (slot < 0 && wantFood) {
            slot = pick(p, false);
        }
        if (slot < 0) {
            return;
        }
        prevSlot = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        goldenRun = golden;
        eating = true;
        started = false;
        timeout = 0;
        lastEat = mc.level == null ? 0 : mc.level.getGameTime();
        mc.options.keyUse.setDown(true);
    }

    private long lastEat;

    /** Продолжаем доедать, если только что ели (чтобы довести голод до предела). */
    private boolean eatenRecently() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getGameTime() - lastEat < 60;
    }

    @Override
    public void onDisable() {
        if (eating) {
            finish(Minecraft.getInstance());
        }
    }
}

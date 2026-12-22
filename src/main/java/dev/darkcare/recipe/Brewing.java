package dev.darkcare.recipe;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Путь варки зелья от бутылки воды: поиск в ширину по ванильной таблице PotionBrewing. */
public final class Brewing {
    public record Step(ItemStack ingredient, ItemStack result) {
    }

    private Brewing() {
    }

    private static String key(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        String p = pc == null || pc.potion().isEmpty() ? "-" : String.valueOf(pc.potion().get().getRegisteredName());
        return BuiltInRegistries.ITEM.getKey(s.getItem()) + "|" + p;
    }

    public static boolean isPotion(ItemStack s) {
        return (s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION))
                && s.get(DataComponents.POTION_CONTENTS) != null && s.get(DataComponents.POTION_CONTENTS).potion().isPresent();
    }

    /** null - зелье нельзя сварить; пустой список - это уже вода. */
    public static List<Step> path(ItemStack target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !isPotion(target)) {
            return null;
        }
        PotionBrewing pb = mc.level.potionBrewing();
        List<Item> ingredients = new ArrayList<>();
        for (Item it : BuiltInRegistries.ITEM) {
            if (pb.isIngredient(new ItemStack(it))) {
                ingredients.add(it);
            }
        }
        ItemStack start = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        String goal = key(target);
        Map<String, ItemStack> stateOf = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Map<String, ItemStack> via = new HashMap<>();
        ArrayDeque<ItemStack> queue = new ArrayDeque<>();
        stateOf.put(key(start), start);
        queue.add(start);
        int guard = 0;
        while (!queue.isEmpty() && guard++ < 4000) {
            ItemStack cur = queue.poll();
            String ck = key(cur);
            if (ck.equals(goal)) {
                List<Step> steps = new ArrayList<>();
                String k = ck;
                while (prev.containsKey(k)) {
                    steps.add(new Step(via.get(k), stateOf.get(k)));
                    k = prev.get(k);
                }
                Collections.reverse(steps);
                return steps;
            }
            for (Item ing : ingredients) {
                ItemStack in = new ItemStack(ing);
                ItemStack out = pb.mix(in, cur);
                if (out.isEmpty() || out.getItem() == cur.getItem() && key(out).equals(ck)) {
                    continue;
                }
                String ok = key(out);
                if (!stateOf.containsKey(ok)) {
                    stateOf.put(ok, out);
                    prev.put(ok, ck);
                    via.put(ok, in);
                    queue.add(out);
                }
            }
        }
        return null;
    }
}

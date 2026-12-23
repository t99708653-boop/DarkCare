package dev.darkcare.module.impl;

import dev.darkcare.badge.DcUsers;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Косметика: китайская шляпа, крылья, питомец, очки, рюкзак.
 * Свою косметику вы выбираете здесь. Другим пользователям DarkCare она видна, если ваш ник
 * вписан в cosmetics файла users.json (кнопка внизу копирует нужную строку).
 */
public final class Cosmetics extends DcModule {
    public final ModeSetting hat = add(new ModeSetting("hat_style", "Шляпа",
            List.of("Нет", "Китайская", "Цилиндр", "Корона", "Колпак мага", "Нимб"), 0));
    public final ModeSetting wings = add(new ModeSetting("wings_style", "Крылья",
            List.of("Нет", "Ангельские", "Демонические", "Бабочка", "Неоновые чёрные"), 0));
    public final ModeSetting pet = add(new ModeSetting("pet_style", "Питомец рядом",
            List.of("Нет", "Розовый кот", "Белая сова", "Зелёный слайм"), 0));
    public final ModeSetting backpack = add(new ModeSetting("backpack_style", "Рюкзак",
            List.of("Нет", "Кожаный", "Походный", "Мини"), 0));
    public final BoolSetting glasses = add(new BoolSetting("glasses", "Очки", false));
    public final BoolSetting others = add(new BoolSetting("others", "Показывать косметику других игроков", true));

    public Cosmetics() {
        super("cosmetics", "Косметика", "Шляпы, крылья, питомцы, рюкзаки и очки на вашем персонаже", Category.EFFECTS, true);
    }

    private List<String> mine() {
        List<String> out = new ArrayList<>();
        if (hat.index() > 0) {
            out.add("hat" + hat.index());
        }
        if (wings.index() > 0) {
            out.add("wings" + wings.index());
        }
        if (pet.index() > 0) {
            out.add("pet" + pet.index());
        }
        if (glasses.get()) {
            out.add("glasses");
        }
        if (backpack.index() > 0) {
            out.add("backpack" + backpack.index());
        }
        return out;
    }

    /** Косметика для игрока-сущности: свой персонаж определяется по сущности, а не по нику (ник мог смениться). */
    public static Set<String> forPlayer(net.minecraft.client.player.AbstractClientPlayer p) {
        Cosmetics m = Modules.COSMETICS;
        if (m == null || !m.isEnabled()) {
            return Set.of();
        }
        if (p == Minecraft.getInstance().player) {
            return Set.copyOf(m.mine());
        }
        return m.others.get() ? DcUsers.cosmeticsOf(p.getGameProfile().name()) : Set.of();
    }

    /** Список косметики, которую нужно нарисовать на игроке с таким ником. */
    public static Set<String> forPlayer(String name) {
        Cosmetics m = Modules.COSMETICS;
        if (m == null || !m.isEnabled() || name == null) {
            return Set.of();
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getUser() != null && name.equalsIgnoreCase(mc.getUser().getName())) {
            return Set.copyOf(m.mine());
        }
        return m.others.get() ? DcUsers.cosmeticsOf(name) : Set.of();
    }

    @Override
    public String actionLabel() {
        return "Скопировать строку для users.json";
    }

    @Override
    public void action() {
        Minecraft mc = Minecraft.getInstance();
        StringBuilder sb = new StringBuilder("\"").append(mc.getUser().getName()).append("\": [");
        List<String> list = mine();
        for (int i = 0; i < list.size(); i++) {
            sb.append(i > 0 ? ", " : "").append('"').append(list.get(i)).append('"');
        }
        sb.append(']');
        mc.keyboardHandler.setClipboard(sb.toString());
    }
}

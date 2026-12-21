package dev.darkcare.module.impl;

import dev.darkcare.badge.DcUsers;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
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
    public static final String[] IDS = {"hat", "wings", "pet", "glasses", "backpack"};

    public final BoolSetting hat = add(new BoolSetting("hat", "Китайская шляпа", false));
    public final BoolSetting wings = add(new BoolSetting("wings", "Крылья", false));
    public final BoolSetting pet = add(new BoolSetting("pet", "Питомец рядом", false));
    public final BoolSetting glasses = add(new BoolSetting("glasses", "Очки", false));
    public final BoolSetting backpack = add(new BoolSetting("backpack", "Рюкзак", false));
    public final BoolSetting others = add(new BoolSetting("others", "Показывать косметику других игроков", true));

    public Cosmetics() {
        super("cosmetics", "Косметика", "Шляпа, крылья, питомец, очки и рюкзак на вашем персонаже", Category.EFFECTS, true);
    }

    private List<String> mine() {
        List<String> out = new ArrayList<>();
        if (hat.get()) {
            out.add("hat");
        }
        if (wings.get()) {
            out.add("wings");
        }
        if (pet.get()) {
            out.add("pet");
        }
        if (glasses.get()) {
            out.add("glasses");
        }
        if (backpack.get()) {
            out.add("backpack");
        }
        return out;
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

package dev.darkcare.module.impl;

import dev.darkcare.badge.DcUsers;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Красивое поле имени над игроком: значок DC (если установлен клиент), донат-статус и ник. */
public final class NameTag extends DcModule {
    public final BoolSetting badge = add(new BoolSetting("badge", "Значок DC у обладателей клиента", true));
    public final BoolSetting donor = add(new BoolSetting("donor", "Донат-статус", true));
    public final BoolSetting health = add(new BoolSetting("health", "Здоровье рядом с ником", false));

    public NameTag() {
        super("name_tag", "NameTag", "Значок DC, донат и здоровье в поле имени над игроком", Category.EFFECTS, true);
    }

    /** Вызывается миксином: возвращает украшенное имя или null, если менять не нужно. */
    public static Component decorate(AbstractClientPlayer p, Component original) {
        NameTag m = Modules.NAME_TAG;
        if (m == null || !m.isEnabled()) {
            return null;
        }
        String name = p.getGameProfile().name();
        MutableComponent out = Component.empty();
        boolean any = false;
        String alias = DcUsers.alias(name);
        if (alias != null) {
            original = Component.literal(alias).withStyle(original.getStyle());
            any = true;
        }
        if (Friends.highlighted(name)) {
            original = Component.literal("").append(original).withColor(0x55FF55);
            any = true;
        }
        if (m.badge.get() && DcUsers.isDcUser(name)) {
            out.append(DcUsers.badge()).append(Component.literal(" ").withColor(0x777777));
            any = true;
        }
        String d = m.donor.get() ? DcUsers.donor(name) : null;
        if (d != null) {
            out.append(Component.literal("[").withColor(0x777777)).append(DcUsers.donorTag(d))
                    .append(Component.literal("] ").withColor(0x777777));
            any = true;
        }
        if (!any && !m.health.get()) {
            return null;
        }
        out.append(original);
        if (m.health.get()) {
            int hp = Math.round(p.getHealth() + p.getAbsorptionAmount());
            out.append(Component.literal(" " + hp + "\u2764").withColor(0xFF5555));
        }
        return out;
    }
}

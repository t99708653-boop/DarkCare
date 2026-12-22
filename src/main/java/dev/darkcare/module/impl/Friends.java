package dev.darkcare.module.impl;

import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.util.KeyPoller;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Друзья: по ним нельзя случайно ударить. Добавить можно в меню (вкладка "Друзья"), командой
 * /dc friend add ник или клавишей на игрока под прицелом (клавиша задаётся в настройках функции).
 */
public final class Friends extends DcModule {
    private static java.util.Set<String> onlineNow = java.util.Set.of();
    private java.util.Set<String> prev;
    private int tick;
    private int grace;

    public final BoolSetting protect = add(new BoolSetting("protect", "Нельзя ударить друга", true));
    public final BoolSetting highlight = add(new BoolSetting("highlight", "Друзья зелёные в нике и в Tab", true));
    public final BoolSetting joinNotes = add(new BoolSetting("join_notes", "Уведомление о входе/выходе друга (Dynamic Island)", true));
    public final BoolSetting tracers = add(new BoolSetting("note", "Сообщение при добавлении/удалении", true));

    public Friends() {
        super("friends", "Друзья", "Друзей нельзя ударить; добавить: вкладка Друзья, /dc friend add ник или клавиша на игрока под прицелом",
                Category.UTILITY, true);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    public static boolean isFriend(Entity e) {
        Friends m = Modules.FRIENDS;
        return m != null && m.isEnabled() && e instanceof Player p && FriendManager.isFriend(p.getGameProfile().name());
    }

    /** true, если удар по этой цели нужно отменить. */
    public static boolean blocksAttack(Entity target) {
        Friends m = Modules.FRIENDS;
        return m != null && m.protect.get() && isFriend(target);
    }

    public static boolean highlighted(String name) {
        Friends m = Modules.FRIENDS;
        return m != null && m.isEnabled() && m.highlight.get() && FriendManager.isFriend(name);
    }

    public static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("[DarkCare] ").withColor(0xA855F7)
                    .append(Component.literal(text).withColor(0xFFFFFF)), false);
        }
    }

    /** В сети ли друг (по списку игроков сервера). */
    public static boolean online(String name) {
        return name != null && onlineNow.contains(name.toLowerCase(java.util.Locale.ROOT));
    }

    private void trackOnline(Minecraft mc) {
        if (mc.getConnection() == null) {
            onlineNow = java.util.Set.of();
            prev = null;
            return;
        }
        if (++tick % 20 != 0) {
            return;
        }
        java.util.Set<String> cur = new java.util.HashSet<>();
        for (var info : mc.getConnection().getOnlinePlayers()) {
            String n = info.getProfile().name().toLowerCase(java.util.Locale.ROOT);
            if (FriendManager.isFriend(n)) {
                cur.add(n);
            }
        }
        onlineNow = cur;
        if (prev == null) {
            prev = cur;
            grace = 3;
            return;
        }
        if (grace > 0) {
            grace--;
            prev = cur;
            return;
        }
        if (joinNotes.get()) {
            for (String n : cur) {
                if (!prev.contains(n)) {
                    DynamicIsland.push("Друг " + n + " в сети", 0xFF69DB7C);
                }
            }
            for (String n : prev) {
                if (!cur.contains(n)) {
                    DynamicIsland.push("Друг " + n + " вышел", 0xFFFF8787);
                }
            }
        }
        prev = cur;
    }

    @Override
    public void onTick(Minecraft mc) {
        trackOnline(mc);
        if (mc.player == null || mc.screen != null || key() < 0 || !KeyPoller.edge(key())) {
            return;
        }
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY
                && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player p) {
            String name = p.getGameProfile().name();
            boolean now = FriendManager.toggle(name);
            if (tracers.get()) {
                say(now ? name + " добавлен в друзья" : name + " удалён из друзей");
            }
        } else if (tracers.get()) {
            say("Наведите прицел на игрока");
        }
    }
}

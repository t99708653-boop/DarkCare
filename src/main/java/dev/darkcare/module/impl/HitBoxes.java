package dev.darkcare.module.impl;

import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.module.Secret;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** HitBoxes: увеличивает область наведения на игроков и мобов (клиентская часть; сервер всё равно проверяет дистанцию). */
public final class HitBoxes extends DcModule {
    public final ModeSetting targets = add(new ModeSetting("targets", "Цели", List.of("Игроки и мобы", "Только игроки", "Только мобы"), 0));
    public final NumberSetting size = add(new NumberSetting("size", "Увеличение хитбокса (блоки)", 0.6, 0.1, 3.0, 0.1));
    public final BoolSetting skipFriends = add(new BoolSetting("skip_friends", "Не трогать друзей", true));

    public HitBoxes() {
        super("hitboxes", "HitBoxes", "Увеличивает область попадания по игрокам и мобам (бить можно с большего расстояния)", Category.HIDDEN, false);
    }

    public static float extra(Entity e) {
        HitBoxes m = Modules.HITBOXES;
        if (m == null || !m.isEnabled() || !Secret.unlocked || !(e instanceof LivingEntity) || e instanceof ArmorStand) {
            return 0f;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || e == mc.player) {
            return 0f;
        }
        boolean player = e instanceof Player;
        int t = m.targets.index();
        if ((player && t == 2) || (!player && t == 1)) {
            return 0f;
        }
        if (player && m.skipFriends.get() && FriendManager.isFriend(((Player) e).getGameProfile().name())) {
            return 0f;
        }
        return (float) m.size.get();
    }
}

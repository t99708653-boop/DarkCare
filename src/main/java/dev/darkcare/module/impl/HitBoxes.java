package dev.darkcare.module.impl;

import dev.darkcare.friend.FriendManager;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.module.Secret;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** HitBoxes: увеличивает область наведения на других игроков (клиентская часть; сервер всё равно проверяет дистанцию). */
public final class HitBoxes extends DcModule {
    public final NumberSetting size = add(new NumberSetting("size", "Увеличение хитбокса (блоки)", 0.4, 0.1, 1.5, 0.1));
    public final BoolSetting skipFriends = add(new BoolSetting("skip_friends", "Не трогать друзей", true));

    public HitBoxes() {
        super("hitboxes", "HitBoxes", "Увеличивает область попадания по игрокам (можно бить с чуть большего расстояния)", Category.HIDDEN, false);
    }

    public static float extra(Entity e) {
        HitBoxes m = Modules.HITBOXES;
        if (m == null || !m.isEnabled() || !Secret.unlocked || !(e instanceof Player p)) {
            return 0f;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || p == mc.player) {
            return 0f;
        }
        if (m.skipFriends.get() && FriendManager.isFriend(p.getGameProfile().name())) {
            return 0f;
        }
        return (float) m.size.get();
    }
}

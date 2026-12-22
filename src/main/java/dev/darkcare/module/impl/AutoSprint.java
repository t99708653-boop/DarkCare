package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import net.minecraft.client.Minecraft;

/** Автоспринт: бег включается сам, пока вы идёте вперёд. */
public final class AutoSprint extends DcModule {
    public final dev.darkcare.setting.BoolSetting hit = add(new dev.darkcare.setting.BoolSetting("hit",
            "Спринт при каждом ударе (сброс спринта, больше отдача)", true));

    public AutoSprint() {
        super("auto_sprint", "Автоспринт", "Бежите без зажатия клавиши спринта при ходьбе вперёд", Category.UTILITY, false);
    }

    /** Вызывается перед нашим ударом: сбрасывает и снова включает спринт, чтобы удар шёл в беге. */
    public static void onAttack() {
        AutoSprint m = dev.darkcare.module.Modules.AUTO_SPRINT;
        Minecraft mc = Minecraft.getInstance();
        if (m == null || !m.isEnabled() || !m.hit.get() || mc.player == null || mc.getConnection() == null
                || mc.player.isUsingItem() || mc.player.getFoodData().getFoodLevel() <= 6) {
            return;
        }
        var conn = mc.getConnection();
        conn.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc.player,
                net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
        conn.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc.player,
                net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_SPRINTING));
        mc.player.setSprinting(true);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.screen != null) {
            return;
        }
        if (mc.options.keyUp.isDown() && !mc.player.isUsingItem() && !mc.player.horizontalCollision
                && mc.player.getFoodData().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }
    }
}

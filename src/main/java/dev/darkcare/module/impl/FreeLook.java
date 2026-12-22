package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.util.KeyPoller;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * FreeLook: пока зажата клавиша, мышь вращает только камеру вокруг игрока, а сам персонаж смотрит и бежит как прежде.
 * Клавиша задаётся в настройках функции (по умолчанию левый Alt).
 */
public final class FreeLook extends DcModule {
    public final ModeSetting mode = add(new ModeSetting("mode", "Режим", List.of("Пока зажата клавиша", "Переключение клавишей"), 0));
    public final BoolSetting third = add(new BoolSetting("third", "Вид от третьего лица", true));
    public final BoolSetting keepAfter = add(new BoolSetting("keep_after", "После отпускания вернуть камеру в сторону взгляда", true));

    private static boolean active;
    private static float yaw;
    private static float pitch;

    public FreeLook() {
        super("freelook", "FreeLook", "Камера вращается вокруг игрока, пока зажата клавиша; персонаж не поворачивается",
                Category.CAMERA, false);
        loadKey(342);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    public static boolean active() {
        return active && !FreeCam.active();
    }

    public static boolean thirdPerson() {
        FreeLook m = Modules.FREELOOK;
        return m != null && m.third.get();
    }

    public static float[] rotation() {
        return active() ? new float[]{yaw, pitch} : null;
    }

    /** Мышь: true - движение забрала камера. */
    public static boolean turn(double dYaw, double dPitch) {
        if (!active()) {
            return false;
        }
        yaw += (float) dYaw * 0.15f;
        pitch = Mth.clamp(pitch + (float) dPitch * 0.15f, -90f, 90f);
        return true;
    }

    private static void start(Minecraft mc) {
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        active = true;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            active = false;
            return;
        }
        if (key() < 0 || mc.screen != null) {
            if (mc.screen != null && mode.index() == 0) {
                active = false;
            }
            return;
        }
        if (mode.index() == 0) {
            boolean down = Compat.keyDown(key());
            if (down && !active) {
                start(mc);
            } else if (!down && active) {
                active = false;
            }
        } else if (KeyPoller.edge(key())) {
            if (active) {
                active = false;
            } else {
                start(mc);
            }
        }
    }

    @Override
    public void onDisable() {
        active = false;
    }
}

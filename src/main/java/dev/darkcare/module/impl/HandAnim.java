package dev.darkcare.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Красивая анимация, когда берёшь меч (или любой предмет) в руку от первого лица. */
public final class HandAnim extends DcModule {
    public final ModeSetting style = add(new ModeSetting("style", "Анимация",
            List.of("Из ножен", "Вращение", "Выпад", "Взмах сверху", "Кувырок"), 0));
    public final BoolSetting swordsOnly = add(new BoolSetting("swords_only", "Только для мечей", true));
    public final BoolSetting smooth = add(new BoolSetting("smooth", "Плавное движение (замедление в конце)", true));
    public final NumberSetting tiltX = add(new NumberSetting("tilt_x", "Наклон вперёд/назад (градусы)", 0, -90, 90, 1));
    public final NumberSetting tiltY = add(new NumberSetting("tilt_y", "Поворот вбок (градусы)", 0, -90, 90, 1));
    public final NumberSetting tiltZ = add(new NumberSetting("tilt_z", "Крен предмета (градусы)", 0, -90, 90, 1));
    public final NumberSetting power = add(new NumberSetting("power", "Сила анимации", 1.0, 0.3, 2.0, 0.1));

    private static boolean pushed;

    public HandAnim() {
        super("hand_anim", "Анимация предметов", "Красивое доставание меча: из ножен, вращение, выпад, взмах",
                Category.CAMERA, true);
    }

    /** Перед отрисовкой руки с предметом. equip: 1 - предмет опущен, 0 - полностью в руке. */
    public static void before(PoseStack pose, ItemStack stack, float equip) {
        pushed = false;
        HandAnim m = Modules.HAND_ANIM;
        if (m == null || !m.isEnabled() || stack.isEmpty()) {
            return;
        }
        if (m.swordsOnly.get() && !stack.is(ItemTags.SWORDS)) {
            return;
        }
        float tx = (float) m.tiltX.get();
        float ty = (float) m.tiltY.get();
        float tz = (float) m.tiltZ.get();
        boolean tilt = tx != 0f || ty != 0f || tz != 0f;
        if (equip <= 0.001f && !tilt) {
            return;
        }
        pose.pushPose();
        pushed = true;
        if (tilt) {
            pose.mulPose(Axis.XP.rotationDegrees(tx));
            pose.mulPose(Axis.YP.rotationDegrees(ty));
            pose.mulPose(Axis.ZP.rotationDegrees(tz));
        }
        if (equip <= 0.001f) {
            return;
        }
        float k = m.smooth.get() ? equip * equip * (3f - 2f * equip) : equip;
        float e = k * (float) m.power.get();
        switch (m.style.index()) {
            case 0 -> { // из ножен: выезжает справа снизу с разворотом
                pose.translate(0.55f * e, -0.35f * e, -0.15f * e);
                pose.mulPose(Axis.ZP.rotationDegrees(-50f * e));
                pose.mulPose(Axis.YP.rotationDegrees(35f * e));
            }
            case 1 -> { // вращение вокруг продольной оси
                pose.mulPose(Axis.YP.rotationDegrees(360f * e));
                pose.translate(0f, -0.2f * e, 0f);
            }
            case 2 -> { // выпад вперёд
                pose.translate(0.1f * e, -0.15f * e, -0.8f * e);
                pose.mulPose(Axis.XP.rotationDegrees(-70f * e));
            }
            case 3 -> { // взмах сверху вниз
                pose.translate(0f, 0.4f * e, 0f);
                pose.mulPose(Axis.XP.rotationDegrees(110f * e));
            }
            default -> { // кувырок
                pose.translate(0f, -0.25f * e, -0.1f * e);
                pose.mulPose(Axis.XP.rotationDegrees(360f * e));
            }
        }
    }

    public static void after(PoseStack pose) {
        if (pushed) {
            pushed = false;
            pose.popPose();
        }
    }
}

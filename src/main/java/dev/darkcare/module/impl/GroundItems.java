package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.setting.NumberSetting;
import dev.darkcare.util.Projection;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Подписи над предметами на полу: название цветом редкости и количество.
 * Только ближайшие N предметов в заданном радиусе и (по умолчанию) только в прямой видимости,
 * поэтому нагрузка минимальна и сквозь стены ничего не видно.
 */
public final class GroundItems extends DcModule {
    public final NumberSetting distance = add(new NumberSetting("distance", "Дальность (блоки)", 12, 3, 32, 1));
    public final NumberSetting maxLabels = add(new NumberSetting("max_labels", "Макс. подписей", 10, 1, 30, 1));
    public final ModeSetting rarity = add(new ModeSetting("rarity", "Редкость",
            List.of("Все", "Необычные+", "Редкие+", "Эпические"), 0));
    public final BoolSetting showCount = add(new BoolSetting("show_count", "Показывать количество", true));
    public final BoolSetting visibleOnly = add(new BoolSetting("visible_only", "Только в прямой видимости", true));

    public GroundItems() {
        super("ground_items", "Предметы на полу", "Названия и количество над выпавшими предметами рядом с вами",
                Category.EFFECTS, true);
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker deltaTracker, Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float pt = Compat.partialTick(deltaTracker);
        Vec3 eye = p.getEyePosition(pt);
        double max = distance.get();
        double max2 = max * max;
        int minRarity = rarity.index();

        List<ItemEntity> found = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof ItemEntity ie) {
                ItemStack st = ie.getItem();
                if (!st.isEmpty() && st.getRarity().ordinal() >= minRarity && ie.distanceToSqr(eye) <= max2) {
                    found.add(ie);
                }
            }
        }
        if (found.isEmpty()) {
            return;
        }
        found.sort(Comparator.comparingDouble(ie -> ie.distanceToSqr(eye)));

        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        float yaw = p.getViewYRot(pt);
        float pitch = p.getViewXRot(pt);
        int fov = mc.options.fov().get();

        int drawn = 0;
        for (ItemEntity ie : found) {
            if (drawn >= maxLabels.getInt()) {
                break;
            }
            if (visibleOnly.get() && !p.hasLineOfSight(ie)) {
                continue;
            }
            double[] s = Projection.project(eye.x, eye.y, eye.z, yaw, pitch, fov, w, h,
                    ie.getX(), ie.getY() + ie.getBbHeight() + 0.35, ie.getZ());
            if (s == null) {
                continue;
            }
            ItemStack st = ie.getItem();
            Component name = st.getStyledHoverName();
            String suffix = showCount.get() && st.getCount() > 1 ? " x" + st.getCount() : "";
            int nameW = font.width(dev.darkcare.util.UiFont.c(name));
            int total = nameW + font.width(dev.darkcare.util.UiFont.c(suffix));
            int x = (int) s[0] - total / 2;
            int y = (int) s[1] - 4;
            g.fill(x - 3, y - 2, x + total + 3, y + 10, 0x8C000000);
            g.drawString(font, dev.darkcare.util.UiFont.c(name), x, y, 0xFFFFFFFF);
            if (!suffix.isEmpty()) {
                g.drawString(font, dev.darkcare.util.UiFont.c(suffix), x + nameW, y, 0xFFB0B0C8);
            }
            drawn++;
        }
    }
}

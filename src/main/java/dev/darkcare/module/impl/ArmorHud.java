package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Броня и предмет в руке с прочностью (в процентах) в левом нижнем углу. */
public final class ArmorHud extends DcModule {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    public final BoolSetting percent = add(new BoolSetting("percent", "Прочность в процентах", true));

    public ArmorHud() {
        super("armor_hud", "Броня", "Отображение прочности брони и предмета в руке", Category.HUD, false);
        movable = true;
    }

    @Override
    public void onHud(GuiGraphics g, DeltaTracker dt, Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        int[] pos = place(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 64, 95, 6, mc.getWindow().getGuiScaledHeight() - 100);
        int x = pos[0] + 2;
        int y = pos[1];
        for (EquipmentSlot slot : SLOTS) {
            ItemStack st = mc.player.getItemBySlot(slot);
            if (st.isEmpty()) {
                continue;
            }
            g.fill(x - 2, y - 1, x + 62, y + 17, 0x90101018);
            g.renderItem(st, x, y);
            if (st.isDamageableItem()) {
                int left = st.getMaxDamage() - st.getDamageValue();
                int pct = Math.round(100f * left / st.getMaxDamage());
                int col = pct > 60 ? 0xFF7CE0A0 : pct > 30 ? 0xFFE0C87C : 0xFFE07C7C;
                g.drawString(mc.font, dev.darkcare.util.UiFont.c(percent.get() ? pct + "%" : String.valueOf(left)), x + 20, y + 4, col);
            } else if (st.getCount() > 1) {
                g.drawString(mc.font, dev.darkcare.util.UiFont.c("x" + st.getCount()), x + 20, y + 4, 0xFFD8D8EC);
            }
            y += 19;
        }
    }
}

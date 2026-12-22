package dev.darkcare.module.impl;

import dev.darkcare.Compat;
import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.Modules;
import dev.darkcare.setting.ModeSetting;
import dev.darkcare.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Просмотр содержимого шалкера в инвентаре без установки: по умолчанию левый Ctrl + левая кнопка мыши. */
public final class ShulkerPeek extends DcModule {
    public final ModeSetting combo = add(new ModeSetting("combo", "Сочетание", List.of("Ctrl + ЛКМ", "Shift + ЛКМ", "Alt + ЛКМ", "Только ЛКМ с зажатой ПКМ"), 0));

    private static ItemStack shown = ItemStack.EMPTY;
    private static Screen owner;

    public ShulkerPeek() {
        super("shulker_peek", "Просмотр шалкера", "Ctrl + ЛКМ по шалкеру в инвентаре показывает его содержимое без установки",
                Category.UTILITY, true);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    private static boolean isShulker(ItemStack st) {
        return !st.isEmpty() && st.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
    }

    private boolean comboDown() {
        return switch (combo.index()) {
            case 0 -> Compat.keyDown(GLFW.GLFW_KEY_LEFT_CONTROL) || Compat.keyDown(GLFW.GLFW_KEY_RIGHT_CONTROL);
            case 1 -> Compat.keyDown(GLFW.GLFW_KEY_LEFT_SHIFT) || Compat.keyDown(GLFW.GLFW_KEY_RIGHT_SHIFT);
            case 2 -> Compat.keyDown(GLFW.GLFW_KEY_LEFT_ALT) || Compat.keyDown(GLFW.GLFW_KEY_RIGHT_ALT);
            default -> Compat.keyDown(1001);
        };
    }

    /** Вызывается миксином при клике в контейнере. true - клик поглощён (не передавать игре). */
    public static boolean click(Screen screen, Slot hovered, int button) {
        ShulkerPeek m = Modules.SHULKER_PEEK;
        if (m == null || !m.isEnabled()) {
            return false;
        }
        if (!shown.isEmpty()) {
            shown = ItemStack.EMPTY;
            return true;
        }
        if (button == 0 && hovered != null && isShulker(hovered.getItem()) && m.comboDown()) {
            shown = hovered.getItem();
            owner = screen;
            return true;
        }
        return false;
    }

    /** Рисует окно содержимого поверх контейнера. */
    public static void render(Screen screen, GuiGraphics g, int mx, int my) {
        if (shown.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (owner != screen || !(screen instanceof AbstractContainerScreen<?>)) {
            shown = ItemStack.EMPTY;
            return;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        ItemContainerContents c = shown.get(DataComponents.CONTAINER);
        if (c != null) {
            c.copyInto(items);
        }
        int w = 9 * 18 + 14;
        int h = 3 * 18 + 26;
        int x = (g.guiWidth() - w) / 2;
        int y = Math.max(4, (g.guiHeight() - h) / 2 - 40);
        g.nextStratum();
        Draw.rrect(g, x - 1, y - 1, w + 2, h + 2, 8, 0x80A855F7);
        Draw.rrect(g, x, y, w, h, 7, 0xF0101018);
        g.drawString(mc.font, dev.darkcare.util.UiFont.c(shown.getHoverName()), x + 7, y + 6, 0xFFFFFFFF, true);
        for (int i = 0; i < 27; i++) {
            int sx = x + 7 + (i % 9) * 18;
            int sy = y + 19 + (i / 9) * 18;
            Draw.rrect(g, sx, sy, 17, 17, 3, 0x40FFFFFF);
            ItemStack st = items.get(i);
            if (!st.isEmpty()) {
                g.renderItem(st, sx + 1, sy + 1);
                g.renderItemDecorations(mc.font, st, sx + 1, sy + 1);
            }
        }
    }
}

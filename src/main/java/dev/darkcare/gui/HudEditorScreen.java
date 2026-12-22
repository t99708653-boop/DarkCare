package dev.darkcare.gui;

import dev.darkcare.config.ConfigManager;
import dev.darkcare.module.DcModule;
import dev.darkcare.module.ModuleManager;
import dev.darkcare.module.impl.GuiTheme;
import dev.darkcare.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Редактор расположения HUD: перетащите окна Better Near, эффектов и других в любое место. */
public final class HudEditorScreen extends Screen {
    public static boolean editing;

    private final Screen parent;
    private DcModule dragging;
    private int dragDx;
    private int dragDy;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        editing = true;
    }

    @Override
    public void removed() {
        editing = false;
        ConfigManager.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private List<DcModule> movables() {
        List<DcModule> out = new ArrayList<>();
        for (DcModule m : ModuleManager.all()) {
            if (m.movable) {
                out.add(m);
            }
        }
        return out;
    }

    /** Рамка окна: x, y, ширина, высота. У выключенного окна размеры неизвестны, берутся по умолчанию. */
    private int[] rect(DcModule m) {
        if (m.isEnabled() && m.lastW > 0) {
            return new int[]{m.lastX < 0 ? 4 : m.lastX, m.lastY < 0 ? 4 : m.lastY, m.lastW, m.lastH};
        }
        int idx = movables().indexOf(m);
        int w = m.lastW > 0 ? m.lastW : 96;
        int h = m.lastH > 0 ? m.lastH : 34;
        int x = m.hudX >= 0 ? m.hudX : (m.lastX >= 0 ? m.lastX : 8 + (idx % 3) * 104);
        int y = m.hudY >= 0 ? m.hudY : (m.lastY >= 0 ? m.lastY : 24 + (idx / 3) * 42);
        return new int[]{x, y, w, h};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x50000000);
        int accent = GuiTheme.accent();
        for (DcModule m : movables()) {
            int[] r = rect(m);
            int x = r[0];
            int y = r[1];
            int mw = r[2];
            int mh = r[3];
            boolean hot = m == dragging || (mx >= x && mx < x + mw && my >= y && my < y + mh);
            int edge = hot ? accent : (m.isEnabled() ? 0xAAFFFFFF : 0x66FFFFFF);
            if (!m.isEnabled()) {
                g.fill(x, y, x + mw, y + mh, 0x30FFFFFF);
            }
            g.fill(x - 1, y - 1, x + mw + 1, y, edge);
            g.fill(x - 1, y + mh, x + mw + 1, y + mh + 1, edge);
            g.fill(x - 1, y, x, y + mh, edge);
            g.fill(x + mw, y, x + mw + 1, y + mh, edge);
            g.drawString(this.font, dev.darkcare.util.UiFont.c(m.name + (m.isEnabled() ? "" : " (выкл)")), x + 2, y - 10, hot ? accent : 0xFFFFFFFF);
        }
        String hint = "Перетаскивайте окна. Esc или «Готово» - сохранить";
        g.drawString(this.font, dev.darkcare.util.UiFont.c(hint), (this.width - this.font.width(dev.darkcare.util.UiFont.c(hint))) / 2, this.height / 2 - 20, 0xFFFFFFFF);
        drawButton(g, this.width / 2 - 62, this.height / 2 - 4, 60, "Готово", mx, my);
        drawButton(g, this.width / 2 + 2, this.height / 2 - 4, 60, "Сбросить", mx, my);
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, String label, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
        Draw.rrect(g, x, y, w, 16, 4, hover ? GuiTheme.accent() : 0xFF22222C);
        g.drawString(this.font, dev.darkcare.util.UiFont.c(label), x + (w - this.font.width(dev.darkcare.util.UiFont.c(label))) / 2, y + 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (my >= this.height / 2 - 4 && my < this.height / 2 + 12) {
            if (mx >= this.width / 2 - 62 && mx < this.width / 2 - 2) {
                onClose();
                return true;
            }
            if (mx >= this.width / 2 + 2 && mx < this.width / 2 + 62) {
                for (DcModule m : ModuleManager.all()) {
                    m.hudX = -1;
                    m.hudY = -1;
                }
                ConfigManager.markDirty();
                return true;
            }
        }
        List<DcModule> list = movables();
        for (int i = list.size() - 1; i >= 0; i--) {
            DcModule m = list.get(i);
            int[] r = rect(m);
            int x = r[0];
            int y = r[1];
            if (mx >= x && mx < x + r[2] && my >= y && my < y + r[3]) {
                dragging = m;
                dragDx = (int) mx - x;
                dragDy = (int) my - y;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragging.hudX = Math.max(0, (int) event.x() - dragDx);
            dragging.hudY = Math.max(0, (int) event.y() - dragDy);
            ConfigManager.markDirty();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}

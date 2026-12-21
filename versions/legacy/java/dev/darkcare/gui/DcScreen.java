package dev.darkcare.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Базовый экран DarkCare для Minecraft до 1.21.9: старые сигнатуры методов ввода. */
public abstract class DcScreen extends Screen {
    protected DcScreen(Component title) {
        super(title);
    }

    protected boolean dcClick(double x, double y, int button) {
        return false;
    }

    protected boolean dcRelease(double x, double y, int button) {
        return false;
    }

    protected boolean dcDrag(double x, double y, int button, double dx, double dy) {
        return false;
    }

    protected boolean dcKey(int key) {
        return false;
    }

    protected boolean dcChar(int codepoint) {
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return dcClick(x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return dcRelease(x, y, button) || super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return dcDrag(x, y, button, dx, dy) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        return dcKey(key) || super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return dcChar(chr) || super.charTyped(chr, modifiers);
    }
}

package dev.darkcare.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Базовый экран DarkCare: приводит ввод к простым (x, y, кнопка) вызовам.
 * В старых версиях Minecraft методы ввода другие, поэтому для них есть своя копия этого файла.
 */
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return dcClick(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return dcRelease(event.x(), event.y(), event.button()) || super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return dcDrag(event.x(), event.y(), event.button(), dx, dy) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return dcKey(event.key()) || super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return dcChar(event.codepoint()) || super.charTyped(event);
    }
}

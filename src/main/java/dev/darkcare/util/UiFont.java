package dev.darkcare.util;

import dev.darkcare.module.Modules;
import dev.darkcare.module.impl.GuiTheme;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Шрифт текста клиента: Minecraft (по умолчанию), iOS-стиль (Inter), Material (Roboto). */
public final class UiFont {
    private static Style ios;
    private static Style material;

    private UiFont() {
    }

    private static Style style() {
        GuiTheme t = Modules.THEME;
        if (t == null) {
            return null;
        }
        switch (t.font.index()) {
            case 1:
                if (ios == null) {
                    ios = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("darkcare", "ios")));
                }
                return ios;
            case 2:
                if (material == null) {
                    material = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("darkcare", "material")));
                }
                return material;
            default:
                return null;
        }
    }

    public static Component c(String s) {
        Style st = style();
        return st == null ? Component.literal(s) : Component.literal(s).withStyle(st);
    }

    public static Component c(Component c) {
        Style st = style();
        return st == null ? c : Component.empty().withStyle(st).append(c);
    }

    public static FormattedCharSequence c(FormattedCharSequence s) {
        return s;
    }
}

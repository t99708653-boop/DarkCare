package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.BoolSetting;
import dev.darkcare.setting.TextSetting;
import net.minecraft.client.Minecraft;

/**
 * Скрытие: вместо настоящего ника над головой и в Tab показывается любой выбранный ник (русский или английский).
 * Его видят только пользователи DarkCare: строка для users.json (кнопка внизу) публикует псевдоним для всех клиентов.
 * Без записи в users.json другие игроки видят обычный ник, а вы - свой псевдоним.
 */
public final class NickHide extends DcModule {
    public final TextSetting nick = add(new TextSetting("nick", "Отображаемый ник", "", 16, "любой ник"));
    public final BoolSetting self = add(new BoolSetting("self", "Показывать псевдоним мне", true));

    public NickHide() {
        super("nick_hide", "Скрытие", "Любой визуальный ник (рус/англ), виден только владельцам клиента", Category.UTILITY, false);
    }

    /** Псевдоним для собственного ника (или null). */
    public String ownAlias() {
        String v = nick.get().trim();
        return isEnabled() && !v.isEmpty() ? v : null;
    }

    @Override
    public String actionLabel() {
        return "Скопировать строку для users.json";
    }

    @Override
    public void action() {
        Minecraft mc = Minecraft.getInstance();
        String v = nick.get().trim().replace("\\", "").replace("\"", "");
        mc.keyboardHandler.setClipboard("\"" + mc.getUser().getName() + "\": \"" + v + "\"");
    }
}

package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;
import dev.darkcare.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;

/** Стиль мечей: переключает встроенные ресурспаки DarkCare (катана, неоновый клинок, рапира) прямо из меню. */
public final class SwordStyle extends DcModule {
    private static final String[] KEYS = {"", "darkcare_katana", "darkcare_neon", "darkcare_rapier"};
    public final ModeSetting style = add(new ModeSetting("style", "Стиль меча",
            List.of("Ванильный", "Катана", "Неоновый клинок", "Рапира"), 1));

    private int applied = -1;
    private int cooldown;

    public SwordStyle() {
        super("sword_style", "Стиль меча", "Выбор вида мечей: катана, неоновый клинок, рапира (переключает ресурспак)",
                Category.EFFECTS, true);
    }

    private static boolean ours(String id) {
        for (int i = 1; i < KEYS.length; i++) {
            if (id.contains(KEYS[i])) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onTick(Minecraft mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        PackRepository repo = mc.getResourcePackRepository();
        if (repo == null || mc.options == null) {
            return;
        }
        int want = style.index();
        if (applied < 0) {
            // первый запуск: запоминаем, что уже выбрано в игре, не перезагружая ресурсы
            int cur = 0;
            for (String id : repo.getSelectedIds()) {
                for (int i = 1; i < KEYS.length; i++) {
                    if (id.contains(KEYS[i])) {
                        cur = i;
                    }
                }
            }
            applied = cur;
            if (want == cur) {
                return;
            }
        }
        if (want == applied) {
            return;
        }
        List<String> sel = new ArrayList<>(repo.getSelectedIds());
        sel.removeIf(SwordStyle::ours);
        if (want > 0) {
            String found = null;
            for (String id : repo.getAvailableIds()) {
                if (id.contains(KEYS[want])) {
                    found = id;
                }
            }
            if (found == null) {
                applied = want;
                return;
            }
            sel.add(found);
        }
        repo.setSelected(sel);
        mc.options.updateResourcePacks(repo);
        applied = want;
        cooldown = 40;
    }
}

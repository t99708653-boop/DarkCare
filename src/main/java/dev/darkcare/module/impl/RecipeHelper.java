package dev.darkcare.module.impl;

import dev.darkcare.module.Category;
import dev.darkcare.module.DcModule;

/** Подсказки рецептов: клавиша (по умолчанию правый Alt) + ЛКМ по предмету в инвентаре или контейнере. */
public final class RecipeHelper extends DcModule {
    public RecipeHelper() {
        super("recipe_helper", "Рецепты", "Правый Alt + ЛКМ по предмету показывает крафт, переплавку и варку зелья",
                Category.UTILITY, true);
        loadKey(346);
    }

    @Override
    public boolean togglesOnKey() {
        return false;
    }

    public boolean comboDown() {
        return key() >= 0 && dev.darkcare.Compat.keyDown(key());
    }
}

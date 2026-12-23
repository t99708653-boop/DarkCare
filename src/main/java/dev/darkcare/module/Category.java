package dev.darkcare.module;

public enum Category {
    OPTIMIZATION("Оптимизация"),
    EFFECTS("Визуал"),
    CAMERA("Камера"),
    HUD("HUD"),
    UTILITY("Утилиты"),
    INTERFACE("Интерфейс"),
    HIDDEN("Скрытое");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}

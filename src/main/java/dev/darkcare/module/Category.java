package dev.darkcare.module;

public enum Category {
    OPTIMIZATION("Оптимизация"),
    EFFECTS("Эффекты"),
    CAMERA("Камера"),
    HUD("HUD");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}

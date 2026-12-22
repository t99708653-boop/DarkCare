package dev.darkcare.gui;

import java.util.List;

/** Список изменений по версиям для вкладки «Что нового». */
public final class NewsData {
    public record Entry(String version, List<String> lines) {
    }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("1.8.0", List.of(
                    "Исправлен чат: убрана невидимая метка, Enter и стрелка вверх больше не открывают редактор HUD",
                    "Шрифт клиента: Minecraft, iOS-стиль (Inter), Material (Roboto) в «Теме окна»",
                    "Рецепты: правый Alt + ЛКМ по предмету (крафт, печь, камнерез, зельеварка)",
                    "Сброс и загрузка конфига сохраняют бинды, макросы и положение HUD",
                    "Редактор HUD показывает все окна, в том числе выключенные")),
            new Entry("1.7.0", List.of(
                    "Донат-ранг игрока берётся с сервера (префикс команды) в поле ника",
                    "AutoShift: приседание при каждом крите",
                    "AutoPotion: бросает полезные взрывные зелья под ноги",
                    "StaffWatch: наблюдатели и модерация сервера",
                    "Сердца и еда по бокам хотбара, полоска HP над игроком",
                    "Сброс конфига в «Профиле»; вкладка «Что нового»",
                    "8-значный ID установки (не меняется при смене ника)")),
            new Entry("1.6.0", List.of(
                    "FreeLook, AutoSprint при ударе, координаты друзей",
                    "Дизайн Tab, Scoreboard и чата",
                    "Исправлены частицы эффектов и троп, новые опции FPS")),
            new Entry("1.5.0", List.of(
                    "FreeCam, AutoFarm, AutoFish, просмотр шалкера",
                    "Скруглённое поле ника, статус друзей, Dynamic Island")),
            new Entry("1.4.0", List.of(
                    "NightVision, друзья, FastBow, следы, Скрытие, EventTracker, растяжка экрана")));

    private NewsData() {
    }
}

package dev.darkcare.waypoint;

/** Метка: название и координаты. */
public final class Waypoint {
    public String name = "Метка";
    public int x;
    public int y;
    public int z;
    public String dim = "";
    public boolean visible = true;
    /** Метка создана автоматически (событие сервера): не сохраняется в файл. */
    public boolean auto;
    public long expires;
}

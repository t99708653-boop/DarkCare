package dev.darkcare.util;

/** Дополнительное поле состояния отрисовки предмета на земле: в воздухе ли он (читается и пишется миксинами). */
public interface DcItemState {
    boolean darkcare$airborne();

    void darkcare$setAirborne(boolean value);
}

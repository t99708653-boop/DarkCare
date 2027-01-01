package dev.darkcare.compat;

/** Stand-in for the 1.21.9+ input event so that the same GUI code works on 1.21.8. */
public record MouseButtonEvent(double x, double y, int button) {
}

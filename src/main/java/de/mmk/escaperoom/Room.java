package de.mmk.escaperoom;

/** Ein Raum des Escape Rooms. Wer alle Aufgaben löst, bekommt die Ziffer für den Schlitten-Code. */
public record Room(int id, String icon, String name, String topic, int digit) {
}

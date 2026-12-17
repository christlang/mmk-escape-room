package de.mmk.escaperoom;

import java.util.List;

/** Daten der grafischen Rätsel. Lösungen, die davon abhängen, stehen als Platzhalter in den Aufgaben-Dateien. */
public final class Visuals {

    public static final List<String> DIGITS = List.of(
            "58290617485926", "71863402958174", "40592873610852", "96317058246913",
            "28504961782035", "65173829405617", "09428516730984", "83761940528671",
            "17098254639502", "52849370165248");

    /** '#' = Stern, '.' = Kugel: ergibt die Zahl 47. */
    public static final List<String> STARS = List.of(
            ".............",
            ".#...#.#####.",
            ".#...#.....#.",
            ".#...#....#..",
            ".#####...#...",
            ".....#..#....",
            ".....#..#....",
            ".....#..#....",
            ".............");

    /** Was passiert, wenn man einen der unbeschrifteten Knöpfe drückt. */
    public static final List<PanelButton> PANEL = List.of(
            new PanelButton("◐", "Rentier Nr. 4 hat geniest."),
            new PanelButton("⌁", "Buchstabe 3: P"),
            new PanelButton("⊞", "Die Sitzheizung läuft. Auf Stufe 11."),
            new PanelButton("⟁", "Buchstabe 1: H"),
            new PanelButton("◍", "Last Christmas startet. Es lässt sich nicht stoppen."),
            new PanelButton("≋", "Buchstabe 4: E"),
            new PanelButton("⌬", "Es wurden 4.000 Socken bestellt."),
            new PanelButton("⊘", "Buchstabe 2: U"),
            new PanelButton("⍟", "Schleudersitz entsichert. Bitte nichts mehr anfassen."));

    public record PanelButton(String symbol, String message) {
    }

    private Visuals() {
    }

    static long countThrees() {
        return String.join("", DIGITS).chars().filter(c -> c == '3').count();
    }
}

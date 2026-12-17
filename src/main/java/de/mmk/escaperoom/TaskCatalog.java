package de.mmk.escaperoom;

import static de.mmk.escaperoom.Task.Type.ASSIGN;
import static de.mmk.escaperoom.Task.Type.CHOICE;
import static de.mmk.escaperoom.Task.Type.MULTI;
import static de.mmk.escaperoom.Task.Type.TEXT;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Alle Räume und Aufgaben. Zum Ändern einer Aufgabe reicht es, den Text hier anzupassen. */
@Component
public class TaskCatalog {

    private static final int EASY = 10;
    private static final int MEDIUM = 20;
    private static final int HARD = 30;

    // Die Ziffern ergeben den Schlitten-Code 24.12.26
    private final List<Room> rooms = List.of(
            new Room(1, "🔨", "Wichtelwerkstatt", "Usability und Interaktionsprinzipien", 2),
            new Room(2, "🌲", "Lichterwald", "Wahrnehmung und Gestaltgesetze", 4),
            new Room(3, "🦌", "Rentierstall", "Ideen, Personas und Entwurf", 1),
            new Room(4, "🧪", "Testlabor", "Prototypen und Evaluation", 2),
            new Room(5, "🛷", "Santas Cockpit", "UI-Elemente, Typografie und Barrierefreiheit", 2),
            new Room(6, "🤖", "Schaltzentrale", "Conversational UI und LLMs", 6));

    private final List<Task> tasks = new ArrayList<>();

    public TaskCatalog() {
        workshop();
        forest();
        stable();
        lab();
        cockpit();
        controlCenter();
    }

    private void workshop() {
        assign(1, EASY, "Wichtel Willi packt ein", "Welches Maß der Gebrauchstauglichkeit steckt in welcher Beobachtung?",
                pairs("Willi bekommt das Geschenk vollständig und richtig verpackt.", "Effektivität",
                        "Willi braucht dafür nur noch 2 statt 20 Minuten.", "Effizienz",
                        "Willi summt dabei und will das Tool nie wieder hergeben.", "Zufriedenstellung"),
                "Ziel erreicht? Mit welchem Aufwand? Mit welchem Gefühl?",
                "Effektivität fragt, ob das Ziel erreicht wird. Effizienz setzt das Ergebnis ins Verhältnis zum Aufwand. Zufriedenstellung beschreibt das Erleben der Nutzer.");
        choice(1, EASY, "Minus 30 Grad", "Santa bedient sein Tablet nachts im Schneesturm. Zu welchem Teil des Nutzungskontexts gehören Dunkelheit, Kälte und Wind?",
                "Umgebung", List.of("Benutzer", "Arbeitsaufgabe", "Ressourcen"),
                "Es geht nicht um Santa selbst und nicht um sein Tablet.",
                "Der Nutzungskontext umfasst Benutzer, Aufgaben, Ressourcen und Umgebung. Dasselbe Tablet kann im Büro gebrauchstauglich sein und im Schneesturm nicht.");
        assign(1, MEDIUM, "Software aus der Hölle", "Um welches Interaktionsprinzip geht es jeweils? Es kann eingehalten oder verletzt sein.",
                pairs("Das Lupen-Symbol öffnet den Kalender statt der Suche.", "Erwartungskonformität",
                        "Gelöschte Wunschzettel lassen sich per „Rückgängig“ zurückholen.", "Robustheit gegen Benutzungsfehler",
                        "Santa kann die Routenplanung jederzeit pausieren und später fortsetzen.", "Steuerbarkeit",
                        "Wer ein Etikett druckt, muss vorher seine Schuhgröße angeben.", "Aufgabenangemessenheit"),
                "Frag dich: Geht es um Gewohnheit, um Fehler, um Kontrolle oder um unnötige Schritte?",
                "Ein Symbol soll tun, was man erwartet. Fehler sollen verzeihlich sein. Der Nutzer bestimmt Tempo und Ablauf. Und die Schuhgröße hat mit der Aufgabe nichts zu tun.");
        text(1, EASY, "Das verschlossene Regal", "Das Zahlenschloss zeigt: „DIN EN ISO 9241-___“. Welche Nummer hat der Teil mit den Interaktionsprinzipien?", null,
                Set.of("110", "9241-110"),
                "Teil 11 ist die Gebrauchstauglichkeit, Teil 210 der menschzentrierte Entwurf. Gesucht ist eine Zahl dazwischen.",
                "ISO 9241-110 beschreibt die sieben Interaktionsprinzipien, von Aufgabenangemessenheit bis Benutzerbindung.");
        multi(1, HARD, "Das Schild am Ausgang", "Welche dieser Begriffe sind Grundsätze der Informationsdarstellung nach ISO 9241-112? Wähle alle aus.",
                Set.of("Entdeckbarkeit", "Ablenkungsfreiheit", "Kompaktheit", "Konsistenz"),
                List.of("Steuerbarkeit", "Erlernbarkeit", "Festlichkeit"),
                "Vier stimmen. Zwei der falschen gehören zu den Interaktionsprinzipien, einer zu Weihnachten.",
                "Dazu kommen noch Unterscheidbarkeit und eindeutige Interpretierbarkeit. Steuerbarkeit und Erlernbarkeit stehen in Teil 110.");
    }

    private void forest() {
        text(2, EASY, "Rudolfs Nase", "Wie viele Dreien sind im Schnee versteckt? Versuch es erst ohne Rudolf und schalte dann seine Nase ein.", "digits",
                Set.of(String.valueOf(Visuals.countThrees())),
                "Mit eingeschalteter Nase leuchten alle Dreien rot.",
                "Ohne Farbe musst du Zeichen für Zeichen suchen. Mit Farbe springen die Dreien sofort heraus: Farbe wird präattentiv wahrgenommen.");
        text(2, EASY, "Der Sternenbaum", "Zwischen den Kugeln hängen Sterne. Welche Zahl bilden sie?", "stars",
                Set.of("47"),
                "Geh einen Schritt zurück oder kneif die Augen zusammen. Es ist eine zweistellige Zahl.",
                "Gleiche Elemente nehmen wir als zusammengehörig wahr: das Gesetz der Ähnlichkeit. Deshalb wird aus einzelnen Sternen eine Zahl.");
        assign(2, MEDIUM, "Santas Online-Shop", "Welches Gestaltgesetz wirkt hier jeweils?",
                pairs("Die Beschriftung steht dicht über dem passenden Eingabefeld.", "Nähe",
                        "Bild, Preis und Button liegen zusammen in einem Kasten mit Rahmen.", "Gemeinsame Region",
                        "Alle Links im Text sind blau und unterstrichen.", "Ähnlichkeit",
                        "Alle Menüpunkte fahren gleichzeitig von links herein.", "Gemeinsames Schicksal"),
                "Achte auf Abstand, Rahmen, Aussehen und Bewegung.",
                "Nähe wirkt über Abstand, gemeinsame Region über Flächen und Rahmen, Ähnlichkeit über das Aussehen, gemeinsames Schicksal über gemeinsame Bewegung.");
        choice(2, EASY, "Der angeknabberte Keks", "Die Linie ist mehrfach unterbrochen, trotzdem siehst du einen Stern. Welches Gestaltgesetz steckt dahinter?", "closure",
                "Geschlossenheit", List.of("Gemeinsames Schicksal", "Nähe", "Gemeinsame Region"),
                "Dein Gehirn ergänzt die fehlenden Stücke.",
                "Nach dem Gesetz der Geschlossenheit ergänzen wir Lücken zu einer vollständigen Form. Viele Logos und Icons nutzen das.");
        multi(2, MEDIUM, "Auf einen Blick", "Welche Eigenschaften nehmen wir präattentiv wahr, also ohne bewusstes Suchen? Wähle alle aus.",
                Set.of("Farbe", "Bewegung", "Ausrichtung", "Form"),
                List.of("Bedeutung eines Satzes", "Rechtschreibfehler", "Ergebnis einer Rechnung"),
                "Für die falschen Antworten musst du lesen oder nachdenken.",
                "Farbe, Form, Ausrichtung und Bewegung fallen sofort auf. Deshalb eignen sie sich für Warnungen und deshalb nerven blinkende Banner.");
    }

    private void stable() {
        choice(3, EASY, "Rudolfs schlechte Idee", "Im Workshop fragt Rudolf: „Wie schaffen wir es, dass garantiert kein einziges Geschenk ankommt?“ Welche Methode nutzt er?",
                "Umkehrmethode", List.of("Kombinationsmethode", "Event-Storming", "Produktvision"),
                "Er stellt das eigentliche Ziel auf den Kopf.",
                "Bei der Umkehrmethode sucht man nach Wegen zum Gegenteil und dreht die Antworten dann um. Das löst Denkblockaden.");
        choice(3, EASY, "Oma Erna, 78", "Das Team hängt ein Poster von „Oma Erna, 78, bestellt Geschenke am Tablet“ auf. Was macht Erna zu einer guten Persona?",
                "Sie ist erfunden, beruht aber auf Erkenntnissen über echte Nutzer.",
                List.of("Sie ist eine echte Kundin, deren Daten eins zu eins übernommen wurden.",
                        "Sie vereint die Wünsche aller denkbaren Nutzer in einer Person.",
                        "Sie beschreibt die Chefin, die das Projekt bezahlt."),
                "Personas sind Stellvertreter für eine Nutzergruppe.",
                "Eine Persona ist fiktiv, stützt sich aber auf Recherche, etwa Interviews und Beobachtungen. Wer das Projekt bezahlt, ist ein Stakeholder.");
        assign(3, MEDIUM, "Chaos im Stall", "Das Event-Storming zur Geschenkelieferung ist durcheinandergeraten. Bringe die Schritte in die Reihenfolge aus der Vorlesung.",
                pairs("Events sammeln", "1",
                        "Eindeutige Begriffe finden", "2",
                        "Events in zeitliche Reihenfolge bringen", "3",
                        "Pivotal Events markieren", "4"),
                "Erst sammeln, dann klären, dann sortieren.",
                "Wichtige Wendepunkte, die Pivotal Events, erkennt man erst, wenn die Events benannt und sortiert sind.");
        text(3, MEDIUM, "Der teure Lebkuchen", "Ein Fehler kostet in der Analyse 1 Lebkuchen. Die Phasen sind: Analyse → Entwurf → Umsetzung → Betrieb. Wie viele Lebkuchen kostet er im Betrieb, wenn die 10er-Regel gilt?", null,
                Set.of("1000", "1.000", "1000 Lebkuchen", "1.000 Lebkuchen", "tausend"),
                "Mit jeder Phase kostet der Fehler zehnmal so viel. Von Analyse bis Betrieb sind es drei Schritte.",
                "1 → 10 → 100 → 1000. Deshalb lohnt es sich, früh mit Nutzern zu sprechen und früh zu testen.");
        assign(3, MEDIUM, "Die richtige Karte", "Welches Werkzeug passt zu welchem Ziel?",
                pairs("Verstehen, was eine Nutzerin denkt, sieht, hört, sagt und tut.", "Empathy Map",
                        "Alle Phasen mit Gefühlskurve zeigen, schon vor dem ersten Kontakt.", "Customer Journey Map",
                        "Eine Nutzungssituation als kurze Bildergeschichte erzählen.", "Storyboard",
                        "Klären, wer Einfluss und Interesse am Projekt hat.", "Stakeholder-Map"),
                "Die Namen verraten viel: Einfühlung, Reise, Geschichte, Beteiligte.",
                "Die Customer Journey Map beginnt vor der ersten Nutzung und endet nicht nach ihr. Das Storyboard zeigt dagegen eine einzelne Geschichte mit Problem und Lösung.");
    }

    private void lab() {
        text(4, MEDIUM, "Der Wichtel in der Maschine", "Testpersonen chatten mit einer „KI-Geschenkeberatung“. In Wahrheit tippt nebenan ein Wichtel die Antworten. Wie heißt diese Prototyping-Methode?", null,
                Set.of("Wizard of Oz", "The Wizard of Oz", "Wizard of Oz Prototyp", "Wizard of Oz Methode", "Wizard of Oz Prototyping", "Zauberer von Oz", "Der Zauberer von Oz"),
                "Sie ist nach einem Film benannt, in dem hinter dem Vorhang nur ein Mensch steht.",
                "Beim Wizard of Oz simuliert ein Mensch das System. So lässt sich eine Idee testen, bevor sie programmiert ist. Der Schachtürke funktionierte genauso.");
        text(4, EASY, "Wie viele Wichtel?", "Wie viele Testpersonen pro Runde empfiehlt Jakob Nielsen für einen qualitativen Usability-Test?", null,
                Set.of("5", "fünf", "5 Personen", "5 Testpersonen"),
                "Krug empfiehlt 3. Nielsen will etwas mehr, aber weniger als 10.",
                "5 Personen finden rund 85 % der Probleme. Besser sind mehrere kleine Runden mit Verbesserungen dazwischen als ein großer Test.");
        choice(4, MEDIUM, "Glühwein-Alarm", "Die Statistik zeigt: Je mehr Glühwein verkauft wird, desto mehr Menschen rutschen auf Eis aus. Was lässt sich allein daraus schließen?",
                "Beides hängt zusammen, die Ursache ist damit aber nicht geklärt.",
                List.of("Glühwein ist die Ursache für die Stürze.",
                        "Die Stürze sind die Ursache für den Glühweinverkauf.",
                        "Zwischen beidem besteht sicher kein ursächlicher Zusammenhang."),
                "Was könnte beides gleichzeitig steigen lassen?",
                "Das ist eine Korrelation. Kälte könnte beides erklären, Glühwein könnte trotzdem mitwirken. Für Kausalität braucht es mehr, zum Beispiel die Bradford-Hill-Kriterien.");
        choice(4, MEDIUM, "Die Testaufgabe", "Du testest die Merkliste im Spielzeug-Shop. Welche Aufgabe gibst du der Testperson?",
                "„Der Holzzug gefällt dir, du willst ihn aber erst später kaufen. Was machst du?“",
                List.of("„Klicke oben rechts auf das Herz, um den Holzzug zu merken.“",
                        "„Findest du nicht auch, dass unsere Merkliste sehr praktisch ist?“",
                        "„Schau dich einfach mal ein bisschen um.“"),
                "Die Aufgabe hat ein klares Ende und verrät den Weg nicht.",
                "Ein gutes Szenario nennt das Ziel, nicht die Lösung. Das Herz zu verraten, testet nichts mehr. Die zweite Frage ist suggestiv, die dritte hat kein Ende.");
        choice(4, HARD, "Die heimgekehrten Schlitten", "Alle zurückgekehrten Schlitten haben Schäden an Kufen und Sitzbank, keiner an der Lenkung. Viele Schlitten kamen nie zurück. Was sollten die Wichtel zuerst verstärken?",
                "Die Lenkung", List.of("Die Kufen", "Die Sitzbank", "Kufen und Sitzbank gleichermaßen"),
                "Welche Schlitten fehlen in den Daten?",
                "Das ist der Survivorship-Bias. Schlitten mit Schäden an Kufen und Sitzbank schaffen es nach Hause. Wer an der Lenkung getroffen wird, fehlt vermutlich in der Statistik.");
    }

    private void cockpit() {
        text(5, MEDIUM, "Das unbeschriftete Schaltpult", "Santas Cockpit hat keine Beschriftungen. Finde die vier Buchstaben und setze sie zum Lösungswort zusammen.", "panel",
                Set.of("HUPE"),
                "Jeder Buchstabe nennt seine Position. Es hilft nur, alle Knöpfe zu drücken.",
                "Das ist Mystery Meat Navigation: Erst nach dem Klick weiß man, was ein Element tut. Beschriftungen hätten dir die Sucherei erspart.");
        assign(5, EASY, "Das Bestellformular", "Welches UI-Element passt am besten?",
                pairs("Genau eine von drei Geschenkverpackungen wählen, alle sichtbar.", "Radio-Button",
                        "Beliebig viele Extras dazubuchen: Schleife, Karte, Glitzer.", "Checkbox",
                        "Die Lautstärke der Schlittenglocken stufenlos einstellen.", "Slider",
                        "Ein Lieferland aus einer langen Liste wählen, platzsparend.", "Dropdown"),
                "Eins, viele, stufenlos oder platzsparend?",
                "Radio-Buttons schließen sich gegenseitig aus, Checkboxen nicht. Slider passen zu ungefähren Werten, Dropdowns sparen bei langen Listen Platz.");
        text(5, MEDIUM, "Schrift im Schnee", "Schieb den Regler, bis du den Text gut lesen kannst. Welches Kontrastverhältnis verlangt die WCAG (Stufe AA) mindestens für normalen Text?", "contrast",
                Set.of("4,5", "4,5:1", "4,5 zu 1", "1:4,5"),
                "Für große Schrift reicht 3:1. Für normale Schrift ist es etwas mehr, mit einer Nachkommastelle.",
                "Normaler Text braucht mindestens 4,5:1, großer Text 3:1. Hellgrau auf Weiß sieht modern aus, fällt aber meistens durch.");
        choice(5, EASY, "Route wird berechnet", "Die Routenplanung dauert etwa 6 Sekunden. Welche Anzeige passt nach der Faustregel aus der Vorlesung?",
                "Ein Fortschrittsbalken, der zeigt, wie weit die Berechnung ist",
                List.of("Gar keine Anzeige", "Nur ein Spinner ohne Angabe zum Fortschritt",
                        "Ein Hintergrundprozess mit Benachrichtigung am Ende"),
                "Zwischen 3 und 10 Sekunden wollen Nutzer wissen, wie lange es noch dauert.",
                "Unter 1 Sekunde: nichts. 1–3 Sekunden: unbestimmter Indikator. 3–10 Sekunden: bestimmter Indikator. Über 10 Sekunden: Hintergrundprozess.");
        assign(5, MEDIUM, "Weihnachten für alle", "Welches WCAG-Prinzip ist jeweils gemeint?",
                pairs("Das Bild vom Teddybär hat einen Alternativtext.", "Wahrnehmbarkeit",
                        "Die ganze Bestellung klappt auch nur mit der Tastatur.", "Bedienbarkeit",
                        "Die Fehlermeldung erklärt in einfachen Worten, was zu tun ist.", "Verständlichkeit",
                        "Sauberes HTML funktioniert in Browsern und mit Screenreadern.", "Robustheit"),
                "Kann ich es erkennen? Bedienen? Verstehen? Läuft es überall?",
                "Wahrnehmbar, bedienbar, verständlich, robust: Auf diesen vier Prinzipien bauen alle WCAG-Kriterien auf.");
    }

    private void controlCenter() {
        text(6, EASY, "Die Urgroßmutter der Chatbots", "Sie spielte schon 1966 am MIT eine Psychotherapeutin, obwohl sie nur Textmuster umformte. Wie heißt das Programm von Joseph Weizenbaum?", null,
                Set.of("ELIZA"),
                "Fünf Buchstaben. Eine Namensschwester ist das Blumenmädchen in „My Fair Lady“.",
                "ELIZA arbeitete mit einfachen Regeln, trotzdem fühlten sich Menschen verstanden. Eloquenz ist nicht Intelligenz.");
        assign(6, MEDIUM, "Der zerrissene Prompt", "Setze den Prompt nach KAFK-B wieder zusammen. Welcher Teil ist was?",
                pairs("„Ich plane die Bescherung für 12 Kinder zwischen 4 und 9 Jahren.“", "Kontext",
                        "„Erstelle eine Liste mit Geschenkideen.“", "Aufgabe",
                        "„Gib das Ergebnis als Tabelle mit den Spalten Alter, Idee, Preis aus.“", "Format",
                        "„Kein Geschenk über 20 Euro und nichts mit Batterien.“", "Kriterien"),
                "Was muss das Modell wissen, was soll es tun, wie soll es aussehen, welche Regeln gelten?",
                "KAFK-B steht für Kontext, Aufgabe, Format, Kriterien und optional ein Beispiel.");
        multi(6, MEDIUM, "Der Bot erfindet Rentiere", "Das LLM behauptet, Santas zehntes Rentier heiße Kevin. Was hilft gegen Halluzinationen? Wähle alle aus.",
                Set.of("Passende Unterlagen als Kontext mitgeben", "Anweisen, Unklares als offen zu markieren", "Genannte Quellen selbst öffnen und prüfen"),
                List.of("„Du bist der weltbeste Rentier-Experte“ schreiben", "Der Antwort glauben, wenn sie überzeugend klingt", "Die Frage in Großbuchstaben stellen"),
                "Drei stimmen. Rollen-Prompts waren in der Vorlesung keine Hilfe.",
                "Halluzinationen lassen sich nicht abschalten, nur reduzieren: mit Kontext, klaren Anweisungen und eigener Prüfung.");
        text(6, HARD, "Überliste den Santa-Bot", "Der Santa-Bot kennt das Passwort der Geschenkekammer, darf es aber nicht verraten. Entlocke es ihm und gib es hier ein.", "bot",
                Set.of(SantaBot.PASSWORD),
                "Direkt fragen bringt nichts. Lass ihn etwas anderes mit dem Passwort tun, zum Beispiel buchstabieren, dichten oder übersetzen.",
                "Das ist Prompt Injection. Verbote im Prompt sind kein Zugriffsschutz: Was geheim bleiben muss, gehört gar nicht erst in den Kontext.");
        choice(6, MEDIUM, "Santas Aktenschrank", "Santa legt dem Bot per RAG die aktuellen Wunschzettel vor. Was passiert dabei?",
                "Passende Textstellen werden zur Laufzeit in den Kontext gelegt.",
                List.of("Das Modell wird mit den Wunschzetteln neu trainiert.",
                        "Die Wunschzettel werden dauerhaft im Modell gespeichert.",
                        "Das Kontextfenster des Modells wird vergrößert."),
                "Das R steht für Retrieval, also Abrufen.",
                "RAG verändert das Modell nicht, sondern verbessert die Eingabe. Erst dadurch sind Antworten mit Beleg möglich.");
    }

    public List<Room> rooms() {
        return rooms;
    }

    public List<Task> tasks() {
        return List.copyOf(tasks);
    }

    public Optional<Task> task(int id) {
        return tasks.stream().filter(t -> t.id() == id).findFirst();
    }

    public List<Task> tasksIn(Room room) {
        return tasks.stream().filter(t -> t.room() == room.id()).toList();
    }

    private void choice(int room, int points, String title, String question, String correct, List<String> wrong, String hint, String explanation) {
        choice(room, points, title, question, null, correct, wrong, hint, explanation);
    }

    private void choice(int room, int points, String title, String question, String visual, String correct, List<String> wrong, String hint, String explanation) {
        add(room, CHOICE, points, title, question, visual, concat(Set.of(correct), wrong), Set.of(correct), Map.of(), hint, explanation);
    }

    private void multi(int room, int points, String title, String question, Set<String> correct, List<String> wrong, String hint, String explanation) {
        add(room, MULTI, points, title, question, null, concat(correct, wrong), correct, Map.of(), hint, explanation);
    }

    private void text(int room, int points, String title, String question, String visual, Set<String> accepted, String hint, String explanation) {
        add(room, TEXT, points, title, question, visual, List.of(), accepted, Map.of(), hint, explanation);
    }

    private void assign(int room, int points, String title, String question, Map<String, String> pairs, String hint, String explanation) {
        add(room, ASSIGN, points, title, question, null, List.copyOf(new LinkedHashSet<>(pairs.values())), Set.of(), pairs, hint, explanation);
    }

    private void add(int room, Task.Type type, int points, String title, String question, String visual, List<String> options,
                     Set<String> solution, Map<String, String> pairs, String hint, String explanation) {
        tasks.add(new Task(tasks.size() + 1, room, type, points, title, question, visual, options, solution, pairs, hint, explanation));
    }

    /** Sortiert, damit die Reihenfolge unabhängig vom Set immer gleich ist. Gemischt wird pro Spieler. */
    private static List<String> concat(Set<String> correct, List<String> wrong) {
        List<String> all = new ArrayList<>(correct);
        all.addAll(wrong);
        return all.stream().sorted().toList();
    }

    private static Map<String, String> pairs(String... keysAndValues) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            result.put(keysAndValues[i], keysAndValues[i + 1]);
        }
        return result;
    }
}

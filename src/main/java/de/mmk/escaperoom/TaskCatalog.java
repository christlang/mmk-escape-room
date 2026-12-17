package de.mmk.escaperoom;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Alle Räume und Aufgaben. Sie stehen als AsciiDoc in {@code src/main/resources/aufgaben}, eine Datei pro Raum.
 * Die Zahl am Anfang des Dateinamens ist die Raumnummer. Das Format ist in der readme.adoc beschrieben.
 */
@Component
public class TaskCatalog {

    private static final Pattern FILE_NAME = Pattern.compile("(\\d+)-.*\\.adoc");
    /** Raum: Dokument-Attribut „:name: Wert“. */
    private static final Pattern ATTRIBUTE = Pattern.compile(":([^:]+):\\s*(.*)");
    /** Aufgabe: Beschreibungsliste „Name:: Wert“. */
    private static final Pattern PROPERTY = Pattern.compile("([^:]+)::\\s*(.*)");
    private static final Pattern CHECKBOX = Pattern.compile("\\*\\s*\\[([ xX*])]\\s*(.*)");
    private static final String ARROW = "→";

    /** Lösungen, die sich aus dem Code ergeben. */
    private static final Map<String, String> PLACEHOLDERS = Map.of(
            "{anzahl-dreien}", String.valueOf(Visuals.countThrees()),
            "{bot-passwort}", SantaBot.PASSWORD);

    private final List<Room> rooms = new ArrayList<>();
    private final List<Task> tasks = new ArrayList<>();

    private static final String LOCATION = "classpath:aufgaben/*.adoc";

    public TaskCatalog() {
        String location = LOCATION;
        List<Resource> files = new ArrayList<>(List.of(resources(location)));
        files.sort(Comparator.comparingInt(TaskCatalog::roomNumber));
        for (Resource file : files) {
            try {
                parseRoom(roomNumber(file), file.getContentAsString(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (RuntimeException e) {
                throw new IllegalStateException("Fehler in " + file.getFilename() + ": " + e.getMessage(), e);
            }
        }
        if (rooms.isEmpty()) {
            throw new IllegalStateException("Keine Aufgaben gefunden unter " + location);
        }
        for (int i = 0; i < rooms.size(); i++) {
            if (rooms.get(i).id() != i + 1) {
                throw new IllegalStateException("Räume müssen lückenlos ab 1 nummeriert sein, Raum " + (i + 1) + " fehlt.");
            }
        }
    }

    public List<Room> rooms() {
        return List.copyOf(rooms);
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

    private static Resource[] resources(String location) {
        try {
            return new PathMatchingResourcePatternResolver().getResources(location);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int roomNumber(Resource file) {
        Matcher m = FILE_NAME.matcher(String.valueOf(file.getFilename()));
        if (!m.matches()) {
            throw new IllegalStateException("Dateiname muss mit der Raumnummer beginnen, z. B. 1-werkstatt.adoc: " + file.getFilename());
        }
        return Integer.parseInt(m.group(1));
    }

    // ---------- AsciiDoc ----------

    /** Ein Abschnitt: Überschrift und die Zeilen bis zur nächsten Überschrift gleicher oder höherer Ebene. */
    private record Section(String heading, List<String> lines) {
    }

    private void parseRoom(int id, String asciidoc) {
        List<Section> parts = split(asciidoc.lines().toList(), "= ");
        if (parts.size() != 1) {
            throw new IllegalStateException("Erwartet genau einen Titel „= Symbol Name“.");
        }
        Section room = parts.getFirst();
        String[] iconAndName = room.heading().split("\\s+", 2);
        if (iconAndName.length < 2) {
            throw new IllegalStateException("Überschrift braucht Symbol und Name: " + room.heading());
        }
        List<Section> taskSections = split(room.lines(), "== ");
        Map<String, String> props = properties(preamble(room.lines(), "== "), ATTRIBUTE);
        rooms.add(new Room(id, iconAndName[0], iconAndName[1].trim(), required(props, "thema"),
                Integer.parseInt(required(props, "ziffer"))));
        for (Section task : taskSections) {
            try {
                parseTask(id, task);
            } catch (RuntimeException e) {
                throw new IllegalStateException("Aufgabe „" + task.heading() + "“: " + e.getMessage(), e);
            }
        }
    }

    private void parseTask(int room, Section section) {
        List<String> intro = preamble(section.lines(), "=== ");
        Map<String, String> props = properties(intro, PROPERTY);
        String question = paragraph(intro.stream().filter(l -> !PROPERTY.matcher(l.trim()).matches()).toList());
        Map<String, List<String>> sub = new LinkedHashMap<>();
        for (Section s : split(section.lines(), "=== ")) {
            sub.put(s.heading(), s.lines());
        }
        List<String> answers = listItems(required(sub, "Antworten"));
        String hint = paragraph(required(sub, "Tipp"));
        String explanation = paragraph(required(sub, "Erklärung"));
        String visual = props.get("Grafik");
        int points = points(required(props, "Schwierigkeit"));
        if (question.isEmpty()) {
            throw new IllegalStateException("Fragetext fehlt.");
        }

        String type = required(props, "Typ");
        switch (type.toLowerCase()) {
            case "auswahl", "mehrfachauswahl" -> {
                Set<String> correct = new LinkedHashSet<>();
                List<String> all = new ArrayList<>();
                for (String item : answers) {
                    Matcher m = CHECKBOX.matcher(item);
                    if (!m.matches()) {
                        throw new IllegalStateException("Antworten brauchen „* [x]“ oder „* [ ]“: " + item);
                    }
                    all.add(m.group(2).trim());
                    if (!m.group(1).isBlank()) {
                        correct.add(m.group(2).trim());
                    }
                }
                boolean single = type.equalsIgnoreCase("auswahl");
                if (single ? correct.size() != 1 : correct.isEmpty()) {
                    throw new IllegalStateException(single ? "Auswahl braucht genau eine richtige Antwort [x]." : "Mindestens eine Antwort muss [x] sein.");
                }
                // Sortiert, damit die Reihenfolge nicht verrät, was richtig ist. Gemischt wird pro Spieler.
                add(room, single ? Task.Type.CHOICE : Task.Type.MULTI, points, section.heading(), question, visual,
                        all.stream().sorted().toList(), Set.copyOf(correct), Map.of(), hint, explanation);
            }
            case "text" -> add(room, Task.Type.TEXT, points, section.heading(), question, visual, List.of(),
                    Set.copyOf(answers.stream().map(a -> PLACEHOLDERS.getOrDefault(text(a), text(a))).toList()),
                    Map.of(), hint, explanation);
            case "zuordnung" -> {
                Map<String, String> pairs = new LinkedHashMap<>();
                for (String item : answers) {
                    int arrow = item.lastIndexOf(ARROW);
                    if (arrow < 0) {
                        throw new IllegalStateException("Zuordnung braucht „Aussage " + ARROW + " Lösung“: " + item);
                    }
                    pairs.put(text(item.substring(0, arrow)), item.substring(arrow + 1).trim());
                }
                add(room, Task.Type.ASSIGN, points, section.heading(), question, visual,
                        List.copyOf(new LinkedHashSet<>(pairs.values())), Set.of(), pairs, hint, explanation);
            }
            default -> throw new IllegalStateException("Unbekannter Typ „" + type + "“. Erlaubt: Auswahl, Mehrfachauswahl, Text, Zuordnung.");
        }
    }

    private void add(int room, Task.Type type, int points, String title, String question, String visual, List<String> options,
                     Set<String> solution, Map<String, String> pairs, String hint, String explanation) {
        tasks.add(new Task(tasks.size() + 1, room, type, points, title, question, visual, options, solution, pairs, hint, explanation));
    }

    private static int points(String level) {
        return switch (level.toLowerCase()) {
            case "leicht" -> 10;
            case "mittel" -> 20;
            case "schwer" -> 30;
            default -> throw new IllegalStateException("Schwierigkeit muss leicht, mittel oder schwer sein: " + level);
        };
    }

    private static List<Section> split(List<String> lines, String prefix) {
        List<Section> result = new ArrayList<>();
        Section current = null;
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                current = new Section(line.substring(prefix.length()).trim(), new ArrayList<>());
                result.add(current);
            } else if (current != null) {
                current.lines().add(line);
            }
        }
        return result;
    }

    /** Zeilen vor der ersten Überschrift mit diesem Präfix. */
    private static List<String> preamble(List<String> lines, String prefix) {
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                break;
            }
            result.add(line);
        }
        return result;
    }

    private static Map<String, String> properties(List<String> lines, Pattern pattern) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String line : lines) {
            Matcher m = pattern.matcher(line.trim());
            if (m.matches()) {
                result.put(m.group(1).trim(), m.group(2).trim());
            }
        }
        return result;
    }

    private static List<String> listItems(List<String> lines) {
        List<String> items = lines.stream().map(String::trim).filter(l -> l.startsWith("*")).toList();
        if (items.isEmpty()) {
            throw new IllegalStateException("Keine Antworten als Liste „* …“ gefunden.");
        }
        return items;
    }

    /** Text eines Listenpunkts ohne „* “. */
    private static String text(String item) {
        return item.replaceFirst("^\\*\\s*", "").trim();
    }

    /** Fügt Zeilen zu einem Absatz zusammen. Leerzeilen trennen Absätze nur optisch, Kommentare „//“ fallen weg. */
    private static String paragraph(List<String> lines) {
        return String.join(" ", lines.stream().map(String::trim).filter(l -> !l.isEmpty() && !l.startsWith("//")).toList());
    }

    private static <T> T required(Map<String, T> map, String key) {
        T value = map.get(key);
        if (value == null) {
            throw new IllegalStateException("„" + key + "“ fehlt.");
        }
        return value;
    }
}

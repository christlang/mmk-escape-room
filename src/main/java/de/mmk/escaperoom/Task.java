package de.mmk.escaperoom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Eine Aufgabe.
 *
 * @param visual   Name des Fragments in visuals.html oder null
 * @param options  Auswahlmöglichkeiten (leer bei TEXT)
 * @param solution richtige Antworten (bei TEXT: alle akzeptierten Schreibweisen)
 * @param pairs    nur ASSIGN: Aussage -> richtige Option
 */
public record Task(int id, int room, Type type, int points, String title, String question, String visual,
                   List<String> options, Set<String> solution, Map<String, String> pairs,
                   String hint, String explanation) {

    public enum Type { CHOICE, MULTI, TEXT, ASSIGN }

    /** Aussagen in der Reihenfolge, in der dieser Spieler sie sieht. */
    public List<String> itemsFor(long playerId) {
        return shuffled(new ArrayList<>(pairs.keySet()), playerId);
    }

    /** Optionen in der Reihenfolge, in der dieser Spieler sie sieht. Positionen (1, 2, 3 ...) bleiben sortiert. */
    public List<String> optionsFor(long playerId) {
        boolean positions = options.stream().allMatch(o -> o.matches("\\d+"));
        return positions ? options : shuffled(new ArrayList<>(options), playerId + 7);
    }

    public boolean isCorrect(List<String> answers, long playerId) {
        return switch (type) {
            case CHOICE, MULTI -> Set.copyOf(answers).equals(solution);
            case TEXT -> answers.size() == 1
                    && solution.stream().anyMatch(s -> normalize(s).equals(normalize(answers.getFirst())));
            case ASSIGN -> correctAssignments(answers, playerId) == pairs.size();
        };
    }

    /** Wie viele Zuordnungen stimmen? Die Antworten kommen in der Reihenfolge von {@link #itemsFor}. */
    public int correctAssignments(List<String> answers, long playerId) {
        List<String> items = itemsFor(playerId);
        int correct = 0;
        for (int i = 0; i < Math.min(items.size(), answers.size()); i++) {
            if (pairs.get(items.get(i)).equals(answers.get(i))) {
                correct++;
            }
        }
        return correct;
    }

    private List<String> shuffled(List<String> values, long seed) {
        Collections.shuffle(values, new Random(seed * 1_000_003 + id * 7919L));
        return values;
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.GERMAN).replaceAll("[\\s\\-–\"„“!?]", "").replace(',', '.');
    }
}

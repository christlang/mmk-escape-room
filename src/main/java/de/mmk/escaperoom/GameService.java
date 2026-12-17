package de.mmk.escaperoom;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {

    static final int MIN_NAME = 2;
    static final int MAX_NAME = 24;

    private final JdbcClient jdbc;

    public GameService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Player(long id, String token, String name) {
    }

    public record Progress(int taskId, int wrong, int points, boolean solved) {
    }

    public record Rank(long playerId, String name, int points, int solved) {
    }

    public static class RegistrationException extends RuntimeException {
        RegistrationException(String message) {
            super(message);
        }
    }

    public Player register(String rawName) {
        String name = rawName.strip().replaceAll("\\s+", " ");
        if (name.length() < MIN_NAME || name.length() > MAX_NAME) {
            throw new RegistrationException("Dein Name braucht %d bis %d Zeichen.".formatted(MIN_NAME, MAX_NAME));
        }
        String token = UUID.randomUUID().toString();
        try {
            jdbc.sql("insert into player (token, name, name_key) values (?, ?, ?)")
                    .params(token, name, name.toLowerCase(Locale.GERMAN)).update();
        } catch (DuplicateKeyException e) {
            throw new RegistrationException("„%s“ ist schon vergeben. Häng zum Beispiel einen Buchstaben an.".formatted(name));
        }
        return findByToken(token).orElseThrow();
    }

    public Optional<Player> findByToken(String token) {
        return jdbc.sql("select id, token, name from player where token = ?").param(token).query(Player.class).optional();
    }

    public Map<Integer, Progress> progress(long playerId) {
        return jdbc.sql("select task_id, wrong, points, solved_at is not null as solved from progress where player_id = ?")
                .param(playerId).query(Progress.class).list().stream()
                .collect(Collectors.toMap(Progress::taskId, p -> p));
    }

    /**
     * Wertet eine Antwort. Die Zeile des Spielers wird gesperrt, damit ein Doppelklick nicht doppelt zählt.
     *
     * @return true, wenn die Aufgabe jetzt (oder schon vorher) gelöst ist
     */
    @Transactional
    public boolean answer(Player player, Task task, List<String> answers) {
        jdbc.sql("select id from player where id = ? for update").param(player.id()).query(Long.class).single();
        Progress before = progress(player.id()).get(task.id());
        if (before != null && before.solved()) {
            return true;
        }
        if (before == null) {
            jdbc.sql("insert into progress (player_id, task_id) values (?, ?)").params(player.id(), task.id()).update();
        }
        if (!task.isCorrect(answers, player.id())) {
            jdbc.sql("update progress set wrong = wrong + 1 where player_id = ? and task_id = ?")
                    .params(player.id(), task.id()).update();
            return false;
        }
        int points = pointsFor(task, before == null ? 0 : before.wrong());
        jdbc.sql("update progress set points = ?, solved_at = ? where player_id = ? and task_id = ?")
                .params(points, System.currentTimeMillis(), player.id(), task.id()).update();
        return true;
    }

    /** Jeder Fehlversuch kostet 20 % der Punkte, 20 % bleiben immer übrig. */
    public static int pointsFor(Task task, int wrong) {
        return task.points() * Math.max(1, 5 - wrong) / 5;
    }

    /** Bei Gleichstand liegt vorn, wer die Punkte früher hatte. */
    public List<Rank> ranking() {
        return jdbc.sql("""
                select p.id as player_id, p.name, coalesce(sum(g.points), 0) as points, count(g.solved_at) as solved
                from player p left join progress g on g.player_id = p.id
                group by p.id, p.name
                order by points desc, max(g.solved_at) asc nulls last, p.id
                """).query(Rank.class).list();
    }
}

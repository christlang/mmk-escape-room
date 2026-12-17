package de.mmk.escaperoom;

import de.mmk.escaperoom.GameService.Player;
import de.mmk.escaperoom.GameService.Progress;
import de.mmk.escaperoom.GameService.RegistrationException;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Controller
public class GameController {

    static final String COOKIE = "spieler";
    private static final int MAX_BOT_MESSAGE = 300;

    private final GameService game;
    private final TaskCatalog catalog;
    private final SantaBot bot;
    private final Wlan wlan;

    public GameController(GameService game, TaskCatalog catalog, SantaBot bot, Wlan wlan) {
        this.game = game;
        this.catalog = catalog;
        this.bot = bot;
        this.wlan = wlan;
    }

    public record TaskView(Task task, boolean solved, int points) {
    }

    public record RoomView(Room room, List<TaskView> tasks, long solved) {
        public boolean isOpen() {
            return solved == tasks.size();
        }
    }

    @GetMapping("/")
    String start(@CookieValue(name = COOKIE, required = false) String token) {
        return player(token) == null ? "start" : "redirect:/raeume";
    }

    @PostMapping("/anmelden")
    String register(@RequestParam(defaultValue = "") String name, Model model, HttpServletResponse response) {
        try {
            Player player = game.register(name);
            response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, player.token())
                    .httpOnly(true).sameSite("Lax").path("/").maxAge(Duration.ofDays(2)).build().toString());
            return "redirect:/raeume";
        } catch (RegistrationException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("name", name);
            return "start";
        }
    }

    @GetMapping("/raeume")
    String rooms(@CookieValue(name = COOKIE, required = false) String token, Model model) {
        Player player = player(token);
        if (player == null) {
            return "redirect:/";
        }
        Map<Integer, Progress> progress = addPlayer(model, player);
        List<RoomView> rooms = catalog.rooms().stream().map(room -> roomView(room, progress)).toList();
        model.addAttribute("rooms", rooms);
        model.addAttribute("finished", rooms.stream().allMatch(RoomView::isOpen));
        return "rooms";
    }

    @GetMapping("/aufgabe/{id}")
    String task(@PathVariable int id, @CookieValue(name = COOKIE, required = false) String token, Model model) {
        Player player = player(token);
        if (player == null) {
            return "redirect:/";
        }
        Task task = findTask(id);
        Map<Integer, Progress> progress = addPlayer(model, player);
        Progress current = progress.getOrDefault(id, new Progress(id, 0, 0, false));
        Room room = catalog.rooms().get(task.room() - 1);
        model.addAttribute("task", task);
        model.addAttribute("roomView", roomView(room, progress));
        model.addAttribute("progress", current);
        model.addAttribute("possible", GameService.pointsFor(task, current.wrong()));
        model.addAttribute("items", task.itemsFor(player.id()));
        model.addAttribute("options", task.optionsFor(player.id()));
        model.addAttribute("digits", Visuals.DIGITS);
        model.addAttribute("stars", Visuals.STARS);
        model.addAttribute("panel", Visuals.PANEL);
        model.addAttribute("next", nextUnsolved(id, progress));
        return "task";
    }

    @PostMapping("/aufgabe/{id}")
    String answer(@PathVariable int id, @RequestParam MultiValueMap<String, String> form,
                  @CookieValue(name = COOKIE, required = false) String token, RedirectAttributes flash) {
        Player player = player(token);
        if (player == null) {
            return "redirect:/";
        }
        Task task = findTask(id);
        // Nicht als @RequestParam List<String>: Spring würde eine einzelne Antwort wie "4,5" am Komma zerlegen.
        List<String> answers = form.getOrDefault("answer", List.of());
        if (answers.isEmpty() || answers.stream().anyMatch(String::isBlank)) {
            // unvollständig: kein Fehlversuch
            flash.addFlashAttribute("notice", "Da fehlt noch etwas. Das zählt nicht als Versuch.");
        } else if (!game.answer(player, task, answers)) {
            flash.addFlashAttribute("wrong", true);
            if (task.type() == Task.Type.ASSIGN) {
                flash.addFlashAttribute("notice", "%d von %d sind richtig."
                        .formatted(task.correctAssignments(answers, player.id()), task.pairs().size()));
            }
        }
        flash.addFlashAttribute("given", answers);
        return "redirect:/aufgabe/" + id;
    }

    @GetMapping("/rangliste")
    String ranking(@CookieValue(name = COOKIE, required = false) String token, Model model) {
        Player player = player(token);
        if (player != null) {
            addPlayer(model, player);
        }
        String joinUrl = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        model.addAttribute("joinUrl", joinUrl);
        model.addAttribute("joinQr", QrCode.svg(joinUrl));
        model.addAttribute("wlan", wlan.access().orElse(null));
        addRanking(model);
        return "ranking";
    }

    /** QR-Code des WLANs aus dem config-Verzeichnis. */
    @GetMapping("/wlan.png")
    ResponseEntity<FileSystemResource> wlanImage() {
        return wlan.access()
                .map(a -> ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(new FileSystemResource(a.image())))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** Nur die Tabelle, zum Nachladen. */
    @GetMapping("/rangliste/tabelle")
    String rankingTable(@CookieValue(name = COOKIE, required = false) String token, Model model) {
        model.addAttribute("player", player(token));
        addRanking(model);
        return "ranking :: table";
    }

    @PostMapping(value = "/santa-bot", produces = "text/plain;charset=UTF-8")
    @ResponseBody
    String bot(@RequestParam String message) {
        return bot.reply(message.substring(0, Math.min(message.length(), MAX_BOT_MESSAGE)));
    }

    private void addRanking(Model model) {
        model.addAttribute("ranking", game.ranking());
        model.addAttribute("total", catalog.tasks().size());
    }

    private Map<Integer, Progress> addPlayer(Model model, Player player) {
        Map<Integer, Progress> progress = game.progress(player.id());
        model.addAttribute("player", player);
        model.addAttribute("score", progress.values().stream().mapToInt(Progress::points).sum());
        return progress;
    }

    private RoomView roomView(Room room, Map<Integer, Progress> progress) {
        List<TaskView> tasks = catalog.tasksIn(room).stream().map(t -> {
            Progress p = progress.get(t.id());
            boolean solved = p != null && p.solved();
            return new TaskView(t, solved, solved ? p.points() : t.points());
        }).toList();
        return new RoomView(room, tasks, tasks.stream().filter(TaskView::solved).count());
    }

    /** Nächste offene Aufgabe nach dieser, sonst von vorn; null, wenn alles gelöst ist. */
    private Integer nextUnsolved(int id, Map<Integer, Progress> progress) {
        int count = catalog.tasks().size();
        for (int step = 1; step < count; step++) {
            int candidate = (id - 1 + step) % count + 1;
            if (!progress.containsKey(candidate) || !progress.get(candidate).solved()) {
                return candidate;
            }
        }
        return null;
    }

    private Task findTask(int id) {
        return catalog.task(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Player player(String token) {
        return token == null ? null : game.findByToken(token).orElse(null);
    }
}

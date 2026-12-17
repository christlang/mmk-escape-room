package de.mmk.escaperoom;

import de.mmk.escaperoom.FeedbackService.FeedbackException;
import de.mmk.escaperoom.GameService.Player;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Nimmt Feedback aus dem Dialog in feedback.js entgegen. Geht auch ohne Anmeldung. */
@RestController
public class FeedbackController {

    private final FeedbackService feedback;
    private final GameService game;

    public FeedbackController(FeedbackService feedback, GameService game) {
        this.feedback = feedback;
        this.game = game;
    }

    @PostMapping(value = "/feedback", produces = "text/plain;charset=UTF-8")
    ResponseEntity<String> send(@RequestParam(defaultValue = "") String text,
                                @RequestParam(defaultValue = "") String page,
                                @RequestParam(required = false) MultipartFile screenshot,
                                @RequestHeader(name = HttpHeaders.USER_AGENT, required = false) String browser,
                                @CookieValue(name = GameController.COOKIE, required = false) String token) throws IOException {
        if (screenshot != null && screenshot.getSize() > FeedbackService.MAX_IMAGE) {
            return ResponseEntity.badRequest().body("Das Bildschirmfoto ist zu groß.");
        }
        String player = token == null ? null : game.findByToken(token).map(Player::name).orElse(null);
        byte[] image = screenshot == null || screenshot.isEmpty() ? null : screenshot.getBytes();
        try {
            feedback.save(player, page, browser, text, image);
            return ResponseEntity.ok("Danke für dein Feedback!");
        } catch (FeedbackException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}

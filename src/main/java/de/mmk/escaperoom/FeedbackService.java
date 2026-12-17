package de.mmk.escaperoom;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Speichert Feedback als Dateien: Text in .txt, das markierte Bildschirmfoto daneben als .jpg. */
@Service
public class FeedbackService {

    static final int MAX_TEXT = 2000;
    static final int MAX_IMAGE = 8 * 1024 * 1024;

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter TEXT_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final Path dir;

    public FeedbackService(@Value("${feedback.dir:./data/feedback}") Path dir) {
        this.dir = dir;
    }

    public static class FeedbackException extends RuntimeException {
        FeedbackException(String message) {
            super(message);
        }
    }

    /** @param jpeg Bildschirmfoto oder null */
    public Path save(String player, String page, String browser, String text, byte[] jpeg) throws IOException {
        if (text == null || text.isBlank()) {
            throw new FeedbackException("Bitte schreib ein paar Worte dazu.");
        }
        if (text.length() > MAX_TEXT) {
            throw new FeedbackException("Bitte höchstens " + MAX_TEXT + " Zeichen.");
        }
        if (jpeg != null && !isJpeg(jpeg)) {
            throw new FeedbackException("Das Bildschirmfoto ist kein JPEG.");
        }
        LocalDateTime now = LocalDateTime.now();
        // Dateiname ohne Eingaben der Spieler
        String name = now.format(FILE_TIME) + "_" + UUID.randomUUID().toString().substring(0, 8);
        Files.createDirectories(dir);
        if (jpeg != null) {
            Files.write(dir.resolve(name + ".jpg"), jpeg);
        }
        Path file = dir.resolve(name + ".txt");
        Files.writeString(file, """
                Zeit: %s
                Spieler: %s
                Seite: %s
                Browser: %s
                Bildschirmfoto: %s

                %s
                """.formatted(now.format(TEXT_TIME), oneLine(player), oneLine(page), oneLine(browser),
                jpeg == null ? "nein" : name + ".jpg", text.strip()));
        return file;
    }

    private static boolean isJpeg(byte[] data) {
        return data.length > 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF;
    }

    /** Kopfzeilen bleiben einzeilig, damit niemand zusätzliche Zeilen unterschieben kann. */
    private static String oneLine(String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }
        String line = value.replaceAll("\\p{Cntrl}", " ").strip();
        return line.length() > 300 ? line.substring(0, 300) + " …" : line;
    }
}

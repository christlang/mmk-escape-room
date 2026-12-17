package de.mmk.escaperoom;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * WLAN-Zugang für die Rangliste. Name und Passwort stehen im Dateinamen des QR-Codes:
 * config/qrcode_wlan_NAME_PASSWORT.png. Das Passwort beginnt nach dem letzten Unterstrich.
 */
@Component
public class Wlan {

    private static final Pattern FILE = Pattern.compile("qrcode_wlan_(.+)_([^_]+)\\.png");

    public record Access(String name, String password, Path image) {
    }

    private final Access access;

    public Wlan(@Value("${wlan.dir:./config}") Path dir) {
        access = find(dir);
    }

    private static Access find(Path dir) {
        if (!Files.isDirectory(dir)) {
            return null;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "qrcode_wlan_*.png")) {
            for (Path file : files) {
                Matcher m = FILE.matcher(file.getFileName().toString());
                if (m.matches() && Files.isRegularFile(file)) {
                    return new Access(m.group(1), m.group(2), file);
                }
            }
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Leer, wenn kein QR-Code abgelegt ist; dann zeigt die Rangliste keinen WLAN-Kasten. */
    public Optional<Access> access() {
        return Optional.ofNullable(access);
    }
}

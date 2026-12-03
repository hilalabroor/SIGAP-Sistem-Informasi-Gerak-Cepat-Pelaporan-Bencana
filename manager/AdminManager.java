package manager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.stream.Stream;

public class AdminManager {
    private final Path file = Paths.get("data", "admin.txt");

    public AdminManager() {
        try {
            Files.createDirectories(file.getParent());
            if (Files.notExists(file)) {
                Files.writeString(file, "admin|admin123" + System.lineSeparator(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Tidak dapat menyiapkan data/admin.txt", e);
        }
    }

    public boolean valid(String username, String password) {
        try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
            return lines.map(s -> s.split("\\|", -1))
                .anyMatch(p -> p.length == 2 && p[0].equals(username) && p[1].equals(password));
        } catch (IOException e) {
            return false;
        }
    }
}

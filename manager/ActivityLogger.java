package manager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;

public class ActivityLogger {
    private final Path file = Paths.get("data", "aktivitas.log");
    public ActivityLogger() {
        try { Files.createDirectories(file.getParent()); }
        catch (IOException e) { throw new IllegalStateException(e); }
    }
    public synchronized void catat(String message) {
        String row = LocalDateTime.now() + " | " + message.replace('\n', ' ') + System.lineSeparator();
        try { Files.writeString(file, row, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (IOException e) { System.err.println("Gagal menulis log: " + e.getMessage()); }
    }
}

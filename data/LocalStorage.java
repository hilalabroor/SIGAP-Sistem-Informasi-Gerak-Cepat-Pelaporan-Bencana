package data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class LocalStorage {

    private static final String FOLDER = "client_data";

    public static void save(String filename, String content) {
        try {
            Files.createDirectories(Paths.get(FOLDER));

            Files.write(
                Paths.get(FOLDER, filename),
                content.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String load(String filename) {
        try {
            Path path = Paths.get(FOLDER, filename);

            if (!Files.exists(path)) {
                return "";
            }

            return new String(
                Files.readAllBytes(path),
                StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            e.printStackTrace();
            return "";
        }
    }
}

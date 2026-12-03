package client;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Koneksi TCP dan protokol request-response aplikasi. */
public class NetworkClient implements AutoCloseable {
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    public NetworkClient(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setKeepAlive(true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        String welcome = in.readLine();
        if (welcome == null || !welcome.startsWith("CONNECTED|")) {
            close();
            throw new IOException("Server tidak mengirim salam koneksi yang valid.");
        }
    }

    public synchronized String request(String command) throws IOException {
        if (socket.isClosed()) throw new IOException("Koneksi sudah ditutup.");
        out.println(command);
        String response = in.readLine();
        if (response == null) throw new IOException("Koneksi ke server terputus.");
        String[] parts = response.split("\\|", 2);
        String message;
        try {
            message = parts.length == 2
                    ? new String(Base64.getDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                    : response;
        } catch (IllegalArgumentException ex) {
            message = response;
        }
        if (parts[0].equals("OK")) return message;
        throw new IOException(message);
    }

    public static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    @Override public void close() {
        try { socket.close(); } catch (IOException ignored) { }
    }
}

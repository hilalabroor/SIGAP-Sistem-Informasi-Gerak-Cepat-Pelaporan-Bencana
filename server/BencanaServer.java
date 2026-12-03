package server;

import manager.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BencanaServer {
    private static final int TCP_PORT = 5000;
    public static void main(String[] args) {
        ExecutorService pool = Executors.newFixedThreadPool(30);
        LaporanManager laporan = new LaporanManager();
        AdminManager admin = new AdminManager();
        ClientManager clients = new ClientManager();
        ActivityLogger logger = new ActivityLogger();
        UDPAlertSender sender;
        try {
            sender = new UDPAlertSender(clients);
        } catch (Exception e) {
            System.err.println("Gagal menyiapkan UDP: " + e.getMessage());
            pool.shutdown(); return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { sender.close(); pool.shutdown(); }));
        try (ServerSocket server = new ServerSocket(TCP_PORT)) {
            System.out.println("==============================================");
            System.out.println("   SERVER SISTEM PELAPORAN BENCANA BPBD");
            System.out.println("==============================================");
            System.out.println("TCP berjalan pada port " + TCP_PORT);
            System.out.println("UDP Unicast siap mengirim peringatan.");
            System.out.println("Menunggu koneksi client...\n");
            while (true) {
                Socket socket = server.accept();
                System.out.println("Client TCP terhubung: " + socket.getRemoteSocketAddress());
                pool.execute(new ClientHandler(socket, laporan, admin, clients, logger, sender));
            }
        } catch (Exception e) {
            System.err.println("Server berhenti: " + e.getMessage());
        } finally {
            sender.close(); pool.shutdown();
        }
    }
}

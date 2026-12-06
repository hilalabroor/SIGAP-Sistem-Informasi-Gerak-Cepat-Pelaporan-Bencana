package client;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Scanner;

public class BencanaClient {
    private static final String HOST = "192.168.43.123";
    private static final int PORT = 5000;
    private static final Scanner input = new Scanner(System.in);
    private static PrintWriter out;
    private static BufferedReader in;
    private static UDPAlertReceiver udpReceiver;
    private static Thread udpThread;

    private static String enc(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String dec(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String request(String command) throws IOException {
        out.println(command);
        String response = in.readLine();
        if (response == null)
            throw new IOException("Koneksi ke server terputus.");
        String[] p = response.split("\\|", 2);
        String message = p.length == 2 ? dec(p[1]) : response;
        if (p[0].equals("OK"))
            return message;
        throw new IOException(message);
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

    public static void main(String[] args) {
        try (Socket socket = new Socket(HOST, PORT)) {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            String welcome = in.readLine();
            if (welcome != null && welcome.startsWith("CONNECTED|"))
                System.out.println(dec(welcome.substring(10)));

            System.out.println("\n========================================");
            System.out.println(" SISTEM PELAPORAN BENCANA");
            System.out.println("========================================");
            System.out.println("1. Masyarakat");
            System.out.println("2. Petugas BPBD");
            String role = ask("Pilih peran: ");
            if (role.equals("1"))
                menuMasyarakat();
            else if (role.equals("2"))
                menuPetugas();
            else
                System.out.println("Pilihan tidak valid.");
        } catch (Exception e) {
            System.out.println("Tidak dapat terhubung ke server: " + e.getMessage());
        } finally {
            if (udpReceiver != null)
                udpReceiver.close();
        }
    }

    private static void menuMasyarakat() throws Exception {
        System.out.println(request("ROLE|MASYARAKAT"));
        udpReceiver = new UDPAlertReceiver();
        udpThread = new Thread(udpReceiver, "UDP-Alert-Receiver");
        udpThread.setDaemon(true);
        udpThread.start();
        System.out.println(request("REGISTER_UDP|" + udpReceiver.getPort()));

        boolean running = true;
        while (running) {
            System.out.println("\n========== MENU MASYARAKAT ==========");
            System.out.println("1. Mengirim laporan bencana");
            System.out.println("2. Melihat status laporan");
            System.out.println("3. Keluar");
            String choice = ask("Pilih menu: ");
            try {
                switch (choice) {
                    case "1" -> {
                        String nama = ask("Nama pelapor       : ");
                        String jenis = ask("Jenis bencana      : ");
                        String lokasi = ask("Lokasi kejadian    : ");
                        String ket = ask("Keterangan         : ");
                        System.out.println(
                                request("SUBMIT|" + enc(nama) + "|" + enc(jenis) + "|" + enc(lokasi) + "|" + enc(ket)));
                    }
                    case "2" -> {
                        String id = ask("Masukkan kode laporan: ");
                        System.out.println("\n" + request("STATUS|" + id));
                    }
                    case "3" -> {
                        System.out.println(request("EXIT"));
                        running = false;
                    }
                    default -> System.out.println("Pilihan tidak tersedia.");
                }
            } catch (IOException e) {
                System.out.println("Gagal: " + e.getMessage());
            }
        }
    }

    private static void menuPetugas() throws Exception {
        System.out.println(request("ROLE|PETUGAS"));
        System.out.println("\n========== LOGIN PETUGAS ==========");
        String username = ask("Username: ");
        String password = ask("Password: ");
        try {
            System.out.println(request("LOGIN|" + username + "|" + enc(password)));
        } catch (IOException e) {
            System.out.println(e.getMessage());
            request("EXIT");
            return;
        }

        boolean running = true;
        while (running) {
            System.out.println("\n========== MENU PETUGAS BPBD ==========");
            System.out.println("1. Melihat daftar laporan");
            System.out.println("2. Memperbarui status laporan");
            System.out.println("3. Mengirim peringatan bencana");
            System.out.println("4. Melihat jumlah client aktif");
            System.out.println("5. Logout");
            String choice = ask("Pilih menu: ");
            try {
                switch (choice) {
                    case "1" -> System.out.println("\n" + request("LIST"));
                    case "2" -> {
                        String id = ask("kode laporan: ");
                        System.out
                                .println("Status tersedia: MENUNGGU, DIVERIFIKASI, SEDANG_DITANGANI, SELESAI, DITOLAK");
                        String status = ask("Status baru: ").toUpperCase();
                        System.out.println(request("UPDATE|" + id + "|" + status));
                    }
                    case "3" -> {
                        String jenis = ask("Jenis bencana : ");
                        String lokasi = ask("Lokasi        : ");
                        String tingkat = ask("Tingkat       : ");
                        String pesan = ask("Pesan/perintah: ");
                        String full = "Jenis bencana : " + jenis + "\nLokasi        : " + lokasi +
                                "\nTingkat       : " + tingkat + "\nPesan          : " + pesan;
                        System.out.println(request("ALERT|" + enc(full)));
                    }
                    case "4" -> System.out.println(request("COUNT"));
                    case "5" -> {
                        System.out.println("Logout berhasil.");
                        request("EXIT");
                        running = false;
                    }
                    default -> System.out.println("Pilihan tidak tersedia.");
                }
            } catch (IOException e) {
                System.out.println("Gagal: " + e.getMessage());
            }
        }
    }
}

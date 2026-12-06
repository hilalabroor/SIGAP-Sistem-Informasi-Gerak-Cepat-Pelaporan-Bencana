package server;

import manager.*;
import model.Laporan;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final LaporanManager laporanManager;
    private final AdminManager adminManager;
    private final ClientManager clientManager;
    private final ActivityLogger logger;
    private final UDPAlertSender alertSender;
    private final String clientId = UUID.randomUUID().toString();
    private String role = "UNKNOWN";
    private boolean adminLogin = false;

    public ClientHandler(Socket socket, LaporanManager lm, AdminManager am,
                         ClientManager cm, ActivityLogger logger, UDPAlertSender sender) {
        this.socket = socket; this.laporanManager = lm; this.adminManager = am;
        this.clientManager = cm; this.logger = logger; this.alertSender = sender;
    }

    private String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
    private String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private void reply(PrintWriter out, boolean ok, String message) {
        out.println((ok ? "OK|" : "ERR|") + encode(message));
    }
    private boolean requireAdmin(PrintWriter out) {
        if (!adminLogin) { reply(out, false, "Silakan login sebagai petugas terlebih dahulu."); return false; }
        return true;
    }

    @Override public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
            out.println("CONNECTED|" + encode("Terhubung ke Server Sistem Pelaporan Bencana."));
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\\|", -1);
                try {
                    switch (p[0]) {
                        case "ROLE" -> {
                            if (p.length != 2 || !(p[1].equals("MASYARAKAT") || p[1].equals("PETUGAS"))) { reply(out, false, "Peran tidak valid."); break; }
                            role = p[1]; clientManager.tambahAktif(clientId, role);
                            logger.catat("Client " + clientId + " terhubung sebagai " + role);
                            reply(out, true, "Peran " + role + " berhasil dipilih.");
                        }
                        case "REGISTER_UDP" -> {
                            if (!role.equals("MASYARAKAT")) { reply(out, false, "Hanya masyarakat yang mendaftarkan penerima UDP."); break; }
                            int port = Integer.parseInt(p[1]);
                            if (port < 1 || port > 65535) { reply(out, false, "Port UDP tidak valid."); break; }
                            clientManager.daftarkanUdp(clientId, socket.getInetAddress(), port);
                            reply(out, true, "Penerima peringatan UDP berhasil didaftarkan.");
                            logger.catat("Penerima UDP terdaftar: " + socket.getInetAddress().getHostAddress() + ":" + port);
                        }
                        case "SUBMIT" -> {
                            if (!role.equals("MASYARAKAT") || p.length != 5) { reply(out, false, "Format pengiriman laporan tidak valid."); break; }
                            Laporan l = laporanManager.tambah(decode(p[1]), decode(p[2]), decode(p[3]), decode(p[4]));
                            logger.catat("Laporan baru " + l.getId() + " dari " + l.getNamaPelapor());
                            reply(out, true, "Laporan berhasil dikirim. Kode laporan Anda: " + l.getId() + ". Simpan kode ini untuk mengecek status.");
                        }
                        case "STATUS" -> {
                            if (!role.equals("MASYARAKAT") || p.length != 2) { reply(out, false, "Permintaan status tidak valid."); break; }
                            Laporan l = laporanManager.cari(p[1]);
                            if (l == null) reply(out, false, "Laporan dengan Kode tersebut tidak ditemukan.");
                            else reply(out, true, l.toString());
                        }
                        case "LOGIN" -> {
                            if (!role.equals("PETUGAS") || p.length != 3) { reply(out, false, "Permintaan login tidak valid."); break; }
                            adminLogin = adminManager.valid(p[1], decode(p[2]));
                            if (adminLogin) { logger.catat("Petugas " + p[1] + " login"); reply(out, true, "Login berhasil. Selamat datang, " + p[1] + "."); }
                            else reply(out, false, "Username atau password salah.");
                        }
                        case "LIST" -> {
                            if (!requireAdmin(out)) break;
                            reply(out, true, laporanManager.formatSemua());
                        }
                        case "UPDATE" -> {
                            if (!requireAdmin(out)) break;
                            if (p.length != 3) { reply(out, false, "Format perubahan status tidak valid."); break; }
                            boolean changed = laporanManager.ubahStatus(p[1], p[2]);
                            if (changed) { logger.catat("Status laporan " + p[1] + " diubah menjadi " + p[2]); reply(out, true, "Status laporan " + p[1] + " berhasil diperbarui menjadi " + p[2] + "."); }
                            else reply(out, false, "Kode laporan tidak ditemukan atau status tidak valid.");
                        }
                        case "COUNT" -> {
                            if (!requireAdmin(out)) break;
                            reply(out, true, "Jumlah client aktif: " + clientManager.jumlahAktif() + "\nMasyarakat aktif: " + clientManager.jumlahMasyarakatAktif());
                        }
                        case "ALERT" -> {
                            if (!requireAdmin(out)) break;
                            if (p.length != 2) { reply(out, false, "Format peringatan tidak valid."); break; }
                            String message = decode(p[1]);
                            int sent = alertSender.kirim("PERINGATAN BENCANA BPBD\n" + message);
                            logger.catat("Peringatan bencana dikirim ke " + sent + " client masyarakat");
                            reply(out, true, "Peringatan UDP Unicast dikirim ke " + sent + " client masyarakat yang terdaftar.");
                        }
                        case "EXIT" -> { reply(out, true, "Koneksi ditutup. Terima kasih."); return; }
                        default -> reply(out, false, "Perintah tidak dikenal.");
                    }
                } catch (Exception ex) {
                    reply(out, false, "Permintaan gagal diproses: " + ex.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Client terputus: " + e.getMessage());
        } finally {
            clientManager.hapusAktif(clientId);
            try { socket.close(); } catch (IOException ignored) {}
            logger.catat("Client " + clientId + " terputus");
        }
    }
}

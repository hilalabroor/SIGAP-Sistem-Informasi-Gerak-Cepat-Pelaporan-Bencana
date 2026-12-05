package manager;

import model.Laporan;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class LaporanManager {
    private final Path file = Paths.get("data", "laporan.txt");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String KARAKTER = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public LaporanManager() {
        try {
            Files.createDirectories(file.getParent());
            if (Files.notExists(file)) Files.createFile(file);
        } catch (IOException e) {
            throw new IllegalStateException("Tidak dapat menyiapkan data/laporan.txt", e);
        }
    }

    private String bersihkan(String value) {
        return value == null ? "" : value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
    }

    private Laporan parse(String line) {
        String[] p = line.split("\\|", -1);
        if (p.length != 7) return null;
        return new Laporan(p[0], p[1], p[2], p[3], p[4], p[5], p[6]);
    }

    public synchronized List<Laporan> semua() {
        try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
            return lines.map(this::parse).filter(Objects::nonNull).collect(Collectors.toList());
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca laporan", e);
        }
    }

    
    private String idBerikutnya() {
        while (true) {
            StringBuilder acak = new StringBuilder();

            for (int i = 0; i < 8; i++) {
                int index = RANDOM.nextInt(KARAKTER.length());
                acak.append(KARAKTER.charAt(index));
            }

            // Format kode: SIG-XXXX-XXXX
            String kandidat = "SIG-" + acak.substring(0, 4)
                    + "-" + acak.substring(4, 8);

            boolean sudahAda = semua().stream()
                    .anyMatch(l -> l.getId().equals(kandidat));

            if (!sudahAda) {
                return kandidat;
            }
        }
    }

    public synchronized Laporan tambah(String nama, String jenis, String lokasi, String keterangan) {
        String id = idBerikutnya();
        Laporan l = new Laporan(id, bersihkan(nama), bersihkan(jenis), bersihkan(lokasi),
            bersihkan(keterangan), "MENUNGGU", LocalDateTime.now().format(FORMAT));
        String row = String.join("|", l.getId(), l.getNamaPelapor(), l.getJenisBencana(),
            l.getLokasi(), l.getKeterangan(), l.getStatus(), l.getWaktu()) + System.lineSeparator();
        try {
            Files.writeString(file, row, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return l;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan laporan", e);
        }
    }

    public synchronized Laporan cari(String id) {
        return semua().stream().filter(l -> l.getId().equalsIgnoreCase(id.trim())).findFirst().orElse(null);
    }

    public synchronized boolean ubahStatus(String id, String statusBaru) {
        Set<String> valid = Set.of("MENUNGGU", "DIVERIFIKASI", "SEDANG_DITANGANI", "SELESAI", "DITOLAK");
        String status = statusBaru.trim().toUpperCase(Locale.ROOT);
        if (!valid.contains(status)) return false;
        List<Laporan> list = semua();
        Optional<Laporan> target = list.stream().filter(l -> l.getId().equalsIgnoreCase(id.trim())).findFirst();
        if (target.isEmpty()) return false;
        target.get().setStatus(status);
        List<String> rows = list.stream().map(l -> String.join("|", l.getId(), l.getNamaPelapor(),
            l.getJenisBencana(), l.getLokasi(), l.getKeterangan(), l.getStatus(), l.getWaktu())).collect(Collectors.toList());
        try {
            Path temp = file.resolveSibling("laporan.tmp");
            Files.write(temp, rows, StandardCharsets.UTF_8);
            try { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal memperbarui status laporan", e);
        }
    }

    public synchronized String formatSemua() {
        List<Laporan> list = semua();
        if (list.isEmpty()) return "Belum ada laporan yang masuk.";
        return list.stream().map(Laporan::toString).collect(Collectors.joining("\n\n------------------------------\n\n"));
    }
}

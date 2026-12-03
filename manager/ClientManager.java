package manager;

import java.net.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClientManager {
    private final Map<String, InetSocketAddress> masyarakatUdp = new ConcurrentHashMap<>();
    private final Map<String, String> active = new ConcurrentHashMap<>();

    public void tambahAktif(String id, String role) { active.put(id, role); }
    public void hapusAktif(String id) { active.remove(id); masyarakatUdp.remove(id); }
    public int jumlahAktif() { return active.size(); }
    public long jumlahMasyarakatAktif() { return active.values().stream().filter("MASYARAKAT"::equals).count(); }
    public void daftarkanUdp(String id, InetAddress address, int port) {
        masyarakatUdp.put(id, new InetSocketAddress(address, port));
    }
    public int kirimUnicast(DatagramSocket socket, String message) {
        byte[] data = message.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        int sent = 0;
        for (Map.Entry<String, InetSocketAddress> entry : masyarakatUdp.entrySet()) {
            try {
                InetSocketAddress target = entry.getValue();
                DatagramPacket packet = new DatagramPacket(data, data.length, target.getAddress(), target.getPort());
                socket.send(packet);
                sent++;
            } catch (Exception e) {
                System.err.println("Gagal mengirim UDP ke " + entry.getKey() + ": " + e.getMessage());
            }
        }
        return sent;
    }
}

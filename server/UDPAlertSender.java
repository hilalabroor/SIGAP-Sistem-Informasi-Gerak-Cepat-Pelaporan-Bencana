package server;

import manager.ClientManager;
import java.net.DatagramSocket;

public class UDPAlertSender {
    private final DatagramSocket socket;
    private final ClientManager clients;
    public UDPAlertSender(ClientManager clients) throws Exception {
        this.clients = clients;
        this.socket = new DatagramSocket();
    }
    public int kirim(String message) { return clients.kirimUnicast(socket, message); }
    public void close() { socket.close(); }
}

package model;

public class Laporan {
    private final String id, namaPelapor, jenisBencana, lokasi, keterangan, waktu;
    private String status;

    public Laporan(String id, String namaPelapor, String jenisBencana,
                   String lokasi, String keterangan, String status, String waktu) {
        this.id = id;
        this.namaPelapor = namaPelapor;
        this.jenisBencana = jenisBencana;
        this.lokasi = lokasi;
        this.keterangan = keterangan;
        this.status = status;
        this.waktu = waktu;
    }

    public String getId() { return id; }
    public String getNamaPelapor() { return namaPelapor; }
    public String getJenisBencana() { return jenisBencana; }
    public String getLokasi() { return lokasi; }
    public String getKeterangan() { return keterangan; }
    public String getStatus() { return status; }
    public String getWaktu() { return waktu; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return "ID             : " + id + "\n" +
               "Pelapor        : " + namaPelapor + "\n" +
               "Jenis bencana  : " + jenisBencana + "\n" +
               "Lokasi         : " + lokasi + "\n" +
               "Keterangan     : " + keterangan + "\n" +
               "Status         : " + status + "\n" +
               "Waktu          : " + waktu;
    }
}

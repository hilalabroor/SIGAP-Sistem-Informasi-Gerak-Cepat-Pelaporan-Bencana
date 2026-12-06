SIGAP - Sistem Informasi Gerak Cepat Pelaporan Bencana Berbasis Jaringan Menggunakan Java
================================================

FITUR MASYARAKAT
1. Mengirim laporan bencana.
2. Melihat status laporan menggunakan kode laporan.
3. Menerima peringatan bencana melalui UDP Unicast selama aplikasi aktif.

FITUR PETUGAS BPBD
1. Login petugas.
2. Melihat daftar laporan.
3. Memperbarui status laporan.
4. Mengirim peringatan bencana melalui UDP Unicast.
5. Melihat jumlah client aktif.

MATERI PEMROGRAMAN INTERNET
- TCP Socket: ServerSocket dan Socket untuk komunikasi request-response.
- UDP Socket: DatagramSocket dan DatagramPacket untuk peringatan Unicast.
- Multithreading: ExecutorService menangani koneksi client; listener UDP berjalan pada thread terpisah.
- Stream: InputStream/OutputStream melalui BufferedReader dan PrintWriter, serta Java Stream API untuk membaca dan mengolah laporan.

PERSYARATAN
- JDK 17 atau lebih baru (disarankan JDK 21/24).
- Tidak membutuhkan library eksternal.

STRUKTUR
server/  : server TCP, handler client, pengirim UDP
client/  : GUI Swing, koneksi TCP, penerima UDP
model/   : model data laporan
manager/ : pengelolaan laporan, admin, client aktif, log
data/    : file data otomatis dibuat saat server dijalankan
bin/     : hasil kompilasi

CARA MENJALANKAN DI WINDOWS (POWERSHELL)
1. Buka terminal pada folder utama proyek (folder yang berisi server, client, model, manager).
2. Compile:
   javac -encoding UTF-8 -d bin server\*.java client\*.java model\*.java manager\*.java
3. Terminal pertama, jalankan server:
   java -cp bin server.BencanaServer
4. Biarkan server berjalan.
5. Terminal kedua, jalankan GUI:
   java -cp bin client.BencanaGUI
6. Untuk simulasi beberapa masyarakat, jalankan GUI lagi dari terminal ketiga/keempat.

CARA CEPAT
- Klik dua kali Compile.bat untuk kompilasi.
- Jalankan Server.bat dan biarkan jendela server terbuka.
- Jalankan GUI.bat untuk membuka aplikasi.

AKUN DEMO PETUGAS
Username: admin
Password: admin123
Akun demo dibuat otomatis pada data/admin.txt ketika server pertama kali dijalankan.
Ganti password untuk penggunaan selain demonstrasi. Password demo disimpan sebagai teks biasa.

PORT DEFAULT
TCP Server: 5000
UDP: port client dipilih otomatis oleh sistem (ephemeral port).
Host default: localhost

CATATAN UDP UNICAST
Masyarakat mendaftarkan port UDP penerimanya kepada server melalui koneksi TCP. Server mengirim satu datagram secara terpisah kepada setiap masyarakat yang terdaftar dan masih terhubung. UDP tidak menjamin paket sampai; penerima harus tetap menjalankan aplikasi dan berada pada jaringan yang dapat dijangkau server.

CATATAN DATA
File laporan.txt, admin.txt, dan aktivitas.log dibuat otomatis di folder data saat server dijalankan. Jangan menghapus data jika ingin mempertahankan laporan sebelumnya.

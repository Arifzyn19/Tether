# Tether

Aplikasi Android yang membuat VPS milik user bisa mengontrol HP milik user lewat ADB: aplikasi mengaktifkan ADB TCP di `localhost:5555`, lalu membuka SSH keluar dengan remote forwarding `127.0.0.1:15555` (VPS) ke `5555` (HP).

- Package: `com.arprojects.tether`
- Spesifikasi lengkap dan daftar phase: `PROMPT-SAMBUNG.md`. "Sambung" di sana adalah nama kerja lama; nama finalnya Tether.
- Kerjakan hanya phase yang diminta. Status: Phase 0 sampai 4 lolos di HP Android 16 dan VPS milik user.

Prinsip: setup sekali, sesudahnya satu tombol. Tanpa backend, akun, analytics, iklan, atau root. Satu HP ke satu VPS, Android 11+.

## Perintah

```
./gradlew assembleDebug
./gradlew installDebug
./gradlew lint test
```

Di Windows pakai `gradlew.bat`. Butuh JDK 17+ dan `sdk.dir` di `local.properties`.

Release: `./gradlew assembleRelease` dengan `keystore.properties` (lihat `README.md`). Tanpa file itu APK release tidak ditandatangani; jangan commit keystore atau sandinya. APK rilis publik harus selalu memakai keystore milik user yang sama (sertifikatnya ada di `README.md`) dan `versionCode` yang naik.

## Modul

| Modul | Tanggung jawab |
|---|---|
| `:app` | Entry point, navigasi, wiring Hilt |
| `:core:model` | Model domain dan tipe error, Kotlin murni |
| `:core:designsystem` | Token, tema, font, ikon, komponen |
| `:core:data` | Config, SSH key terenkripsi, log |
| `:core:adb` | Pairing, discovery, ADB TCP |
| `:core:tunnel` | SSH, verifikasi host key, forwarding |
| `:core:connection` | Orkestrator, state machine, foreground service, reconnect |
| `:feature:setup`, `:feature:home`, `:feature:settings` | Layar |

- `feature` boleh ke `core`, tidak ke sesama `feature`.
- `:core:adb` dan `:core:tunnel` tidak saling mengenal; hanya `:core:connection` yang menggabungkannya.
- Tipe library ADB dan SSH tidak keluar dari modulnya.
- `ConnectionState` di `:core:connection` adalah satu-satunya sumber state untuk UI dan notifikasi (tipenya di `:core:model`).

Konfigurasi build bersama ada di `build-logic` (plugin `tether.*`), versi di `gradle/libs.versions.toml`. AGP 9 memakai Kotlin bawaan, jadi jangan pasang `org.jetbrains.kotlin.android`. Versi Kotlin dibatasi oleh dukungan Hilt.

## Keputusan teknis

- `TunnelClient.withTunnel` memegang tunnel selama bloknya berjalan. Membatalkan coroutine menutup socket.
- Di Android nama provider "BC" dipakai BouncyCastle terpotong. `SshjTunnelClient` menggantinya dengan versi lengkap.
- Jangan pakai `Channel.reject` dari sshj: pesannya cacat dan OpenSSH memutus seluruh sesi. Lihat `LocalServiceForwarder`.
- OpenSSH bawaan bisa menahan port remote berjam-jam setelah HP hilang mendadak. Skrip di `VpsScripts` memasang `ClientAliveInterval` khusus akun Tether; user sendiri yang menjalankannya.
- `ClientAliveInterval` baru bekerja jika VPS diam. `adb connect` yang diulang-ulang ke port mati menahan port itu terus.
- SSH tidak menyebutkan alasan penolakan bind, jadi `RemotePortBusy` bisa juga berarti forwarding dilarang. `ConnectionEngine` baru berhenti setelah 30 menit ditolak terus; jangan dipersingkat, karena sesi macet bisa menahan port sekitar 15 menit.
- Jangan pakai `AbsAdbConnectionManager`, `AdbStream.open` tanpa batas waktu, atau `Builder.connect` dari libadb-android; ketiganya cacat. `LibadbClient` menilai hasil dari port TCP, bukan dari balasan library.
- libadb-android menyimpan konteks TLS secara statis bersama key pertama, jadi key ADB tidak boleh diganti selama proses hidup. Karena itu Reset tidak menghapusnya.
- `PairingConnectionCtx.close` hanya boleh dipanggil sekali; dua kali merusak memori native.
- Saat WiFi lepas, Debugging nirkabel ikut mati. adbd tetap hidup hanya jika Debugging USB menyala.
- Android mematikan Debugging nirkabel setiap restart. `WirelessDebugging` menyalakannya lagi lewat `WRITE_SECURE_SETTINGS`, yang hanya diberikan setelah user menekan Izinkan. Tanpa izin itu user menyalakannya sendiri.
- Menyalakannya butuh WiFi. Di WiFi yang belum dipercaya, Android mengembalikan setelannya ke 0 dan menampilkan popup persetujuan.
- Tanpa pengecualian optimasi baterai, Android tidak menghidupkan lagi `ConnectionService` setelah prosesnya mati di latar belakang.
- `CpuLock` menahan CPU selama ada jaringan. Tanpa itu jeda keepalive dan reconnect ikut berhenti saat HP tidur.
- Sejak Android 17, mDNS butuh izin `ACCESS_LOCAL_NETWORK`.
- Emulator selalu membuka port 5555, jadi uji mode TCP di sana dengan port lain.
- Tanpa notifikasi yang terlihat, `ConnectionManager` menolak menyambung.
- Rute navigasi tidak boleh `private`; serializer-nya dicari lewat refleksi dan aplikasi akan crash.

## Aturan kode

- State satu arah: ViewModel mengeluarkan satu state immutable, layar mengirim event.
- Composable layar dipisah: yang terhubung ViewModel dan yang stateless dengan preview.
- Error berupa sealed type di `:core:model`, bukan exception mentah ke UI.
- Tidak ada God class, folder "utils", TODO, stub, atau data palsu.
- Komentar hanya menjelaskan "kenapa".
- Teks UI di string resource, bahasa Indonesia singkat dan natural.
- I/O tidak di main thread. Pembatalan coroutine harus menutup socket.
- Cek versi dan API library di sumber resmi, jangan menebak.

## Keamanan (tidak boleh dikurangi)

- Forwarding hanya bind ke `127.0.0.1` di VPS. Jangan pernah `0.0.0.0` dan jangan sediakan opsinya.
- SSH hanya dengan key Ed25519 buatan HP. Tidak ada password.
- Private key dienkripsi dengan Android Keystore dan tidak ikut backup (lihat `data_extraction_rules.xml`).
- Fingerprint host key disetujui user saat pertama; jika berubah, blokir. Jangan menerima semua host key.
- `authorized_keys` dibatasi: tanpa shell, tanpa PTY, hanya remote forwarding ke loopback pada port terpilih.
- Selama tersambung, notifikasi selalu terlihat dengan aksi Putuskan. Jangan sembunyikan ikon atau status aplikasi.
- Jangan mengotomatiskan ketukan pada popup izin debugging.
- Log tidak memuat private key atau kode pairing.
- Jelaskan di aplikasi bahwa port 5555 juga terbuka di WiFi yang sama, dan sediakan tombol untuk mematikannya.
- Jangan mengubah konfigurasi SSH di VPS; tampilkan perintahnya untuk dijalankan user.

## Desain: alat presisi monokrom

- Ambil warna, tipografi, jarak, bentuk, dan gerak dari `TetherTheme` dan token di `core/designsystem/theme`. Jangan menulis nilai langsung di layar.
- Hijau hanya untuk titik tersambung, merah hanya untuk error, dan status selalu disertai teks. Dynamic color mati.
- Geist untuk UI, Geist Mono untuk IP, port, fingerprint, perintah, dan log. Hanya regular dan medium.
- Kelipatan 4dp, margin layar 24dp, radius 12dp, border 1dp, target sentuh minimal 48dp.
- Ikon Lucide sebagai vector drawable, stroke 1.5.
- Gerak 150 sampai 250ms lewat `TetherMotion`, tidak ada animasi terus-menerus. Compose otomatis mengikuti pengaturan "Hapus animasi" sistem.
- Dilarang: gradient, glow, blur, bayangan tebal, ungu, biru neon, emoji, kartu dalam kartu, badge di mana-mana, ikon dalam lingkaran berwarna, teks marketing, komponen Material mentah.
- Tombol utama di bawah layar memakai `TetherActionLayout`, supaya isinya tetap terbaca di layar pendek dan font besar.
- Saat ikon tombol berganti, node tombolnya harus tetap sama. Jika diganti, fokus TalkBack hilang.
- Setiap komponen dan layar punya preview gelap dan terang (`@ThemePreviews`).

## Akhir phase

Build, lint, dan test harus lolos; laporkan hasil sebenarnya. Hal yang hanya bisa dibuktikan di HP atau VPS asli jangan diklaim berhasil; beri user daftar cek singkat.

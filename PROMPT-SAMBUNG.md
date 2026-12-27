# SAMBUNG: ADB HP ke VPS

Prompt kit untuk Claude Code. Nama "Sambung" adalah nama kerja, boleh diganti di Phase 0.

## Cara pakai

1. Buat folder kosong, taruh file ini di dalamnya, lalu buka Claude Code di folder itu.
2. Kirim: `Baca PROMPT-SAMBUNG.md sampai habis, lalu kerjakan Phase 0 saja.`
3. Cek hasilnya di HP asli, commit, lalu lanjut: `Kerjakan Phase 1.`

Kerjakan satu phase per sesi. Jangan minta semua phase sekaligus.

---

## 1. Context

Sambung adalah aplikasi Android yang membuat VPS milik user bisa mengontrol HP milik user lewat ADB.

HP biasanya berada di belakang NAT, jadi VPS tidak bisa menghubungi HP langsung. Arah koneksinya dibalik:

1. Aplikasi menjadi klien ADB untuk HP itu sendiri lewat localhost, memakai Wireless Debugging.
2. Lewat koneksi itu, aplikasi mengaktifkan mode ADB TCP di port 5555.
3. Aplikasi membuka koneksi SSH keluar ke VPS dan meminta remote port forwarding: port 15555 di loopback VPS diteruskan ke port 5555 di HP.
4. Di VPS, user menjalankan `adb connect 127.0.0.1:15555`, lalu memakai adb seperti biasa.

Prinsip produk: **setup sekali, sesudahnya satu tombol.** Tidak ada backend, akun, analytics, atau iklan. VPS hanya butuh OpenSSH server dan adb.

Batas versi pertama: satu HP ke satu VPS, Android 11 ke atas, tanpa root.

## 2. Stack

- Kotlin, Jetpack Compose, Material 3 sebagai fondasi saja (tampilannya ditimpa design system sendiri)
- Coroutines dan Flow, Hilt, Navigation Compose, DataStore
- Gradle Kotlin DSL, version catalog, convention plugins
- minSdk 30, compileSdk dan targetSdk versi stabil terbaru yang terpasang
- ADB: `libadb-android` dari MuntashirAkon (JitPack)
- SSH: `sshj` dari hierynomus, dengan BouncyCastle versi lengkap
- Discovery port: NsdManager bawaan Android

Sebelum menulis dependency, cek versi terbaru dan README resminya. Jangan menebak versi atau nama API.

## 3. Struktur modul

| Modul | Tanggung jawab |
|---|---|
| `:app` | Entry point, navigasi, wiring Hilt |
| `:core:model` | Model domain dan tipe error. Kotlin murni, tanpa Android |
| `:core:designsystem` | Token, tema, tipografi, ikon, komponen dasar |
| `:core:data` | Penyimpanan config, SSH key terenkripsi, log |
| `:core:adb` | Pairing, discovery port, aktivasi dan penonaktifan ADB TCP |
| `:core:tunnel` | Koneksi SSH, verifikasi host key, port forwarding |
| `:core:connection` | Orkestrator, state machine, foreground service, reconnect |
| `:feature:setup` | Onboarding |
| `:feature:home` | Layar utama |
| `:feature:settings` | Pengaturan dan log |

Aturan dependency:

- `feature` boleh bergantung pada `core`, tidak boleh ke sesama `feature`.
- `:core:adb` dan `:core:tunnel` tidak saling mengenal. Hanya `:core:connection` yang menggabungkan keduanya.
- Tipe milik library ADB dan SSH tidak boleh bocor keluar modulnya. Ekspos lewat interface sendiri supaya mudah diganti dan dites.

## 4. Aturan kode

- UI state satu arah: ViewModel mengeluarkan satu state immutable, layar mengirim event.
- Composable layar dipisah: bagian yang terhubung ViewModel dan bagian stateless yang bisa di-preview.
- Error memakai sealed type di `:core:model`. Jangan melempar exception mentah ke UI.
- Tidak ada God class, folder "utils" serba ada, atau abstraksi yang hanya dipakai sekali tanpa alasan.
- Komentar hanya menjelaskan "kenapa". Jangan menulis komentar yang mengulang isi kode.
- Tidak ada TODO, stub, data palsu, atau fitur setengah jadi di akhir phase.
- Semua teks UI di string resource, bahasa Indonesia yang singkat dan natural.
- I/O tidak pernah di main thread. Pembatalan coroutine harus menutup socket dengan benar.

## 5. Aturan keamanan (wajib)

ADB memberi kontrol hampir penuh atas HP, jadi bagian ini tidak boleh dikurangi demi kemudahan.

- Port forwarding hanya bind ke `127.0.0.1` di VPS. Jangan pernah `0.0.0.0`, dan jangan sediakan opsi untuk itu.
- Autentikasi SSH hanya dengan key Ed25519 yang dibuat di HP. Tidak ada input atau penyimpanan password.
- Private key dienkripsi memakai kunci dari Android Keystore dan tidak ikut backup.
- Koneksi pertama menampilkan fingerprint host key untuk disetujui user. Jika nanti berubah, blokir koneksi dan jelaskan alasannya. Jangan pernah menerima semua host key.
- Entri `authorized_keys` dibatasi: tanpa shell, tanpa PTY, hanya boleh remote forwarding ke loopback pada port yang dipilih, dan tidak bisa dipakai sebagai jalan ke layanan lain di VPS.
- Selama tersambung, notifikasi selalu terlihat dan punya aksi Putuskan. Jangan menyembunyikan ikon aplikasi atau statusnya.
- Popup izin debugging untuk VPS disetujui user sendiri di layar HP. Jangan mengotomatiskan ketukannya.
- Log tidak boleh memuat private key atau kode pairing.
- Saat ADB TCP aktif, port 5555 juga terbuka di jaringan WiFi yang sama. ADB tetap meminta izin key, tetapi jelaskan ini di aplikasi dan sediakan tombol untuk mematikannya.

## 6. Perilaku teknis yang mudah salah

**Pairing**
- Port pairing dan port koneksi Wireless Debugging berbeda, dan keduanya berubah-ubah. Cari lewat mDNS dengan tipe layanan `_adb-tls-pairing._tcp` dan `_adb-tls-connect._tcp`. Pastikan layanan yang ditemukan milik HP ini, bukan perangkat lain di jaringan.
- Dialog kode pairing tertutup saat user pindah aplikasi. Karena itu kode diketik lewat kolom balasan di notifikasi.
- Sediakan input port manual jika discovery gagal.
- Wireless Debugging butuh WiFi saat setup. Setelah ADB TCP aktif, tunnel harus bisa berjalan lewat data seluler.

**ADB TCP**
- Cek dulu apakah port 5555 di localhost sudah aktif. Jika sudah, lewati Wireless Debugging.
- Mengaktifkan mode TCP me-restart adbd, jadi putusnya koneksi sesaat adalah normal. Tunggu port siap dengan batas waktu, jangan memakai delay tetap.
- Mode ini hilang setelah HP restart.

**SSH**
- Android membawa BouncyCastle versi terpotong. Pastikan versi lengkap yang dipakai agar Ed25519 dan key exchange modern berjalan, termasuk di build release dengan R8.
- Pakai keepalive. Jika koneksi mati mendadak, VPS bisa menahan port lama beberapa saat. Kenali kegagalan bind ini sebagai error tersendiri dan coba lagi.

**Service**
- Pakai foreground service tipe `specialUse`. Tipe `dataSync` tidak cocok karena punya batas durasi di Android baru.
- Reconnect memakai exponential backoff dengan jitter, dan langsung mencoba saat jaringan kembali.
- Error yang tidak akan sembuh sendiri (key ditolak, host key berubah) menghentikan reconnect dan meminta tindakan user.

**State koneksi**
Satu sumber kebenaran di `:core:connection`: Belum disetel, Terputus, Menyiapkan ADB, Menghubungkan VPS, Tersambung, Menyambung ulang, Butuh tindakan. UI dan notifikasi membaca state yang sama.

## 7. Desain

Arah: **alat presisi monokrom.** Hitam, putih, tenang, terasa seperti utilitas buatan orang yang teliti.

**Warna**

| Token | Gelap (default) | Terang |
|---|---|---|
| Background | `#0A0A0A` | `#FFFFFF` |
| Surface | `#141414` | `#F6F6F6` |
| Border | `#262626` | `#E4E4E4` |
| Teks utama | `#F5F5F5` | `#0A0A0A` |
| Teks sekunder | `#A0A0A0` | `#5F5F5F` |
| Aksi utama | putih, teks hitam | hitam, teks putih |

Hijau hanya untuk titik status tersambung. Merah hanya untuk error. Status selalu disertai teks, tidak mengandalkan warna saja. Dynamic color dimatikan.

**Tipografi:** Geist untuk UI, Geist Mono untuk IP, port, fingerprint, perintah, dan log. Dibundel sebagai font lokal. Cukup dua ketebalan: regular dan medium.

**Bentuk dan jarak:** kelipatan 4dp, margin layar 24dp, radius 12dp konsisten, border 1dp sebagai pemisah. Target sentuh minimal 48dp.

**Ikon:** Lucide sebagai vector drawable, stroke seragam. Hanya jika membantu mengenali fungsi.

**Gerak:** 150 sampai 250ms, dengan easing halus dan bisa disela. Perubahan status memakai crossfade, tombol mengecil tipis saat ditekan, haptic ringan saat tersambung dan terputus. Hormati pengaturan kurangi animasi. Tidak ada animasi yang berjalan terus saat diam.

**Dilarang**
- Gradient, glow, glassmorphism, blur dekoratif, bayangan tebal
- Ungu, biru neon, emoji, ilustrasi roket atau robot
- Kartu di dalam kartu, grid kartu statistik, badge di mana-mana
- Ikon dalam lingkaran berwarna di setiap baris
- Teks marketing seperti "Powerful", "Seamless", atau "Kendalikan tanpa batas"
- Komponen Material mentah tanpa penyesuaian

**Layar**

*Home.* Satu layar, tanpa bottom navigation. Atas: nama aplikasi dan ikon pengaturan. Tengah: status dalam teks besar, dan di bawahnya alamat VPS dengan font mono. Bawah: satu tombol lebar, Sambungkan atau Putuskan. Saat tersambung, tampilkan durasi dan perintah `adb connect` yang bisa disalin. Saat gagal, tampilkan satu kalimat penyebab dan satu tombol solusi.

*Setup.* Satu tugas per layar dengan indikator langkah sederhana, bisa dilanjutkan jika aplikasi tertutup:
1. Isi host, port SSH, dan username
2. Salin perintah pemasangan key ke VPS, lalu tes koneksi dan setujui fingerprint
3. Aktifkan Wireless Debugging dan pairing lewat notifikasi
4. Selesai, sambungkan

*Pengaturan.* Daftar datar: VPS, port remote, mulai otomatis, optimasi baterai, matikan ADB TCP, log, reset. Reset meminta konfirmasi dan mengingatkan user menghapus key di VPS.

## 8. Phase

### Phase 0: Fondasi
- Tanyakan ke user nama final dan package name. Jika tidak dijawab, pakai "Sambung" dan `dev.arifzyn.sambung`.
- Siapkan struktur modul, convention plugins, version catalog, dan git.
- Tulis `CLAUDE.md` ringkas berisi arsitektur, aturan kode, keamanan, desain, dan perintah build dari dokumen ini.
- Bangun design system beserta preview gelap dan terang.

**Selesai jika:** aplikasi terpasang di HP dan menampilkan layar Home statis yang sudah mengikuti desain.

### Phase 1: Tunnel SSH
- Pembuatan dan penyimpanan key, form VPS dengan validasi, perintah pemasangan key.
- Koneksi SSH, persetujuan host key, remote forwarding.
- State machine, foreground service, notifikasi, dan reconnect.

**Selesai jika:** port 15555 muncul di loopback VPS saat tersambung, tidak bisa diakses dari luar, dan pulih sendiri setelah mode pesawat dinyalakan lalu dimatikan.

### Phase 2: ADB
- Discovery, pairing lewat notifikasi, dan fallback manual.
- Aktivasi dan penonaktifan ADB TCP.
- Gabungkan ke state machine sehingga satu tombol menjalankan seluruh alur.

**Selesai jika:** setelah setup, menekan Sambungkan lalu menjalankan `adb connect` dan `adb shell` di VPS berhasil, baik lewat WiFi maupun data seluler.

### Phase 3: Ketahanan
- Mulai otomatis setelah boot, sebagai opsi yang mati secara default.
- Tawarkan pemberian izin `WRITE_SECURE_SETTINGS` ke aplikasi sendiri lewat ADB agar Wireless Debugging bisa dinyalakan ulang setelah restart. Jelaskan fungsinya dan minta persetujuan. Jika ditolak atau gagal, arahkan user ke langkah manual.
- Panduan optimasi baterai untuk Xiaomi, Oppo, Vivo, dan Samsung.
- Layar log dengan tombol salin.

**Selesai jika:** tunnel bertahan semalaman dengan layar mati, dan alur setelah restart jelas bagi user.

### Phase 4: Poles dan rilis
- Audit setiap layar terhadap bagian 7: gelap, terang, font besar, layar kecil, TalkBack.
- Unit test untuk state machine, backoff, validasi, dan pembuatan perintah VPS.
- Build release dengan R8, lalu uji ulang seluruh alur di build itu.
- README singkat berisi cara pasang, cara pakai, cara mencabut akses, dan lisensi library.

**Selesai jika:** APK release lolos seluruh alur di HP asli.

## 9. Aturan kerja untuk agent

- Awali tiap phase dengan rencana singkat berisi file yang akan dibuat, lalu langsung kerjakan.
- Kerjakan hanya phase yang diminta.
- Akhiri dengan build, lint, dan test yang lolos. Laporkan hasil sebenarnya, termasuk yang gagal.
- Hal yang hanya bisa dibuktikan di HP atau VPS asli jangan diklaim berhasil. Beri user daftar cek singkat.
- Jika library tidak bekerja seperti di dokumen ini, sampaikan temuan dan alternatifnya. Jangan menutupi dengan implementasi palsu.
- Jangan mengubah konfigurasi SSH di VPS. Tampilkan perintahnya agar user yang menjalankan.

## 10. Setup

Di PC, pastikan JDK yang sesuai versi Android Gradle Plugin tersedia dan lokasi Android SDK tercatat di `local.properties`. Cari SDK yang sudah ada sebelum mengunduh yang baru. Di PC Windows user, SDK berada di drive D.

Perintah yang dipakai sepanjang project (di Windows, pakai `gradlew.bat`):

```
./gradlew assembleDebug
./gradlew installDebug
./gradlew lint test
```

Di VPS Debian atau Ubuntu:

```
sudo apt update && sudo apt install -y adb
```

Verifikasi setelah Phase 2, dijalankan di VPS:

```
ss -ltn | grep 15555
adb connect 127.0.0.1:15555
adb devices
```

Baris pertama harus menampilkan `127.0.0.1:15555`, bukan `0.0.0.0:15555`.

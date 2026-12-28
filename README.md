# Tether

Aplikasi Android agar VPS milikmu bisa mengontrol HP milikmu lewat ADB, dari WiFi maupun data seluler. Setup sekali, sesudahnya satu tombol.

<p>
  <img src="docs/images/home.png" width="240" alt="Layar utama saat tersambung, dengan perintah adb connect">
  <img src="docs/images/setup.png" width="240" alt="Setup langkah 2, perintah pemasangan key di VPS">
  <img src="docs/images/pengaturan.png" width="240" alt="Layar Pengaturan">
</p>

- **Tanpa IP publik dan tanpa root.** HP yang membuka koneksi ke VPS, bukan sebaliknya.
- **Menyambung ulang sendiri** saat koneksi putus atau jaringan berganti, dan bisa mulai otomatis setelah HP restart.
- **Tanpa server perantara, akun, iklan, atau analytics.** Koneksinya langsung dari HP ke VPS kamu.
- **Kode terbuka**, dengan lisensi Apache-2.0.

Butuh Android 11 ke atas dan VPS Linux dengan OpenSSH serta akses sudo. Satu HP untuk satu VPS.

## Cara kerja

```
HP                                      VPS
adbd :5555  <--  Tether  == SSH ==>  sshd, 127.0.0.1:15555  <--  adb connect
```

1. Tether memasangkan diri dengan Debugging nirkabel di HP itu sendiri, lalu mengaktifkan ADB TCP di port 5555.
2. Tether membuka koneksi SSH ke VPS dan meneruskan port 15555 di VPS ke port 5555 di HP.
3. Di VPS, `adb connect 127.0.0.1:15555` tersambung ke HP, lalu adb dipakai seperti biasa.

## Pasang

Unduh APK dari [halaman Releases](https://github.com/Arifzyn19/Tether/releases/latest), lalu buka di HP. Android akan meminta izin memasang aplikasi dari sumber ini.

APK resmi ditandatangani dengan sertifikat SHA-256 berikut. Cek dengan `apksigner verify --print-certs`.

```
c73154512d0bfde4716b6eac21f681fcefc2575bd9742acfe4d0e33fe9593910
```

### Build sendiri

Butuh JDK 17+ dan Android SDK.

```
./gradlew installDebug
```

Di Windows pakai `gradlew.bat`. Lokasi SDK diisi di `local.properties` (`sdk.dir=...`).

### Build rilis

Buat keystore sekali, lalu simpan cadangannya. Tanpa keystore yang sama, versi baru tidak bisa dipasang menimpa yang lama.

```
keytool -genkeypair -v -keystore tether.jks -alias tether -keyalg RSA -keysize 4096 -validity 10000
```

Buat `keystore.properties` di folder utama repo. File ini dan keystore-nya tidak ikut masuk git.

```
storeFile=tether.jks
storePassword=...
keyAlias=tether
keyPassword=...
```

```
./gradlew assembleRelease
```

Hasilnya di `app/build/outputs/apk/release/`. Tanpa `keystore.properties`, APK-nya tidak ditandatangani dan tidak bisa dipasang.

## Pakai

Setup cukup sekali, dipandu di aplikasi:

1. Isi alamat VPS, port SSH, dan username. Sebaiknya pakai akun khusus seperti `tether`.
2. Salin perintah yang ditampilkan dan jalankan di VPS. Tekan **Tes koneksi**, lalu cocokkan fingerprint-nya dengan milik VPS.
3. Nyalakan Debugging USB dan Debugging nirkabel, lalu balas notifikasi Tether dengan kode pairing.
4. Tekan **Sambungkan**.

Setelah itu cukup tombol **Sambungkan** dan **Putuskan**. Selama tersambung, jalankan di VPS:

```
adb connect 127.0.0.1:15555
adb shell
```

Saat pertama kali, setujui izin debugging di layar HP.

Agar koneksi bertahan dengan layar mati, buka **Pengaturan > Optimasi baterai** dan ikuti langkah untuk merek HP kamu. Agar menyambung sendiri setelah HP restart, nyalakan **Mulai otomatis**.

Jika tidak tersambung, buka **Pengaturan > Log**.

| Masalah | Penyebab dan solusi |
|---|---|
| Butuh tindakan setelah HP restart | Android mematikan Debugging nirkabel setiap restart. Nyalakan lagi, atau izinkan **Pulihkan ADB**. |
| Menunggu WiFi | Debugging nirkabel hanya bisa dinyalakan saat HP ada di WiFi. |
| Port di VPS masih dipakai sesi lama | Biasanya lepas dalam dua menit. Jangan ulangi `adb connect` sebelum status Tersambung, karena itu menahan portnya. |
| VPS terus menolak membuka port | Port dipakai program lain, atau SSH di VPS melarang port forwarding. Jalankan `sudo sshd -T -C user=tether,host=localhost,addr=127.0.0.1` dan pastikan `allowtcpforwarding` bernilai `yes`, `all`, atau `remote`. Ganti `tether` dengan username yang kamu pakai. |
| ADB mati saat pindah ke data seluler | Nyalakan Debugging USB. Kabel tidak diperlukan. |

## Keamanan

- Port di VPS hanya terbuka di `127.0.0.1`. **Setiap pengguna VPS bisa mencoba port itu**, tetapi HP tetap menolak key ADB yang belum kamu setujui.
- Siapa pun yang menguasai akun VPS dengan key ADB yang sudah disetujui juga menguasai HP kamu. Jaga VPS-nya.
- HP masuk ke VPS dengan key Ed25519 buatannya sendiri. Key itu dienkripsi Android Keystore dan tidak ikut backup. Di VPS, key itu tidak bisa membuka shell atau menjangkau layanan lain.
- Selama ADB TCP aktif, port 5555 HP juga terbuka untuk perangkat di WiFi yang sama. ADB tetap meminta persetujuanmu untuk perangkat baru. Matikan lewat **Pengaturan > Matikan ADB TCP**.

## Cabut akses

Lakukan sebelum HP atau VPS dijual, atau saat tidak dipakai lagi:

1. **Izin memulihkan ADB**, jika pernah diberikan. Buka **Pengaturan > Pulihkan ADB**, lalu jalankan perintahnya di VPS selama masih tersambung. Izin ini juga hilang saat aplikasi dihapus.
2. **ADB TCP.** Pilih **Pengaturan > Matikan ADB TCP**.
3. **Key di VPS.** Buka **Pengaturan > Reset**, salin perintahnya, lalu jalankan di VPS. Setelah itu tekan **Reset** untuk menghapus VPS dan key dari HP.
4. **Izin debugging di HP.** Di opsi pengembang, pilih **Cabut otorisasi debugging USB**, lalu hapus Tether dari daftar di Debugging nirkabel. Matikan kedua debugging jika tidak dipakai.
5. **Akun di VPS**, jika dibuat khusus untuk Tether: `sudo userdel -r tether`.

Jika HP hilang, jalankan ini di VPS. Ganti `tether` dengan username yang kamu pakai.

```
sudo sed -i '/ tether-android$/d' ~tether/.ssh/authorized_keys
sudo pkill -u tether
```

## Lisensi

Kode Tether memakai lisensi [Apache-2.0](LICENSE). Library dan aset di dalamnya memakai lisensi masing-masing:

| Library | Lisensi |
|---|---|
| [AndroidX, Jetpack Compose](https://developer.android.com/jetpack/androidx) | Apache-2.0 |
| [Kotlin, kotlinx.coroutines, kotlinx.serialization](https://github.com/JetBrains/kotlin) | Apache-2.0 |
| [Dagger, Hilt](https://github.com/google/dagger) | Apache-2.0 |
| [Okio](https://github.com/square/okio) | Apache-2.0 |
| [sshj](https://github.com/hierynomus/sshj), [asn-one](https://github.com/hierynomus/asn-one) | Apache-2.0 |
| [Conscrypt](https://github.com/google/conscrypt) | Apache-2.0 |
| [libadb-android](https://github.com/MuntashirAkon/libadb-android) | Apache-2.0 (pilihan ganda dengan GPL-3.0-or-later) |
| [spake2-java](https://github.com/MuntashirAkon/spake2-java), dipakai libadb-android | LGPL-3.0, teksnya di `licenses/lgpl-3.0.txt` dan `licenses/gpl-3.0.txt` |
| [Bouncy Castle](https://www.bouncycastle.org/licence.html) | MIT, teksnya di `licenses/bouncycastle.md` |
| [SLF4J](https://www.slf4j.org/license.html) | MIT, teksnya di `licenses/slf4j-MIT.txt` |
| [Geist, Geist Mono](https://github.com/vercel/geist-font) | OFL-1.1, teksnya di `licenses/geist-OFL.txt` |
| [Lucide](https://github.com/lucide-icons/lucide) | ISC, teksnya di `licenses/lucide-ISC.txt` |

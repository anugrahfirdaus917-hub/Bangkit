# Bangkit

Aplikasi alarm Android berbasis **Jetpack Compose** yang dirancang untuk mencegah tidur lagi (*oversleeping*). Alarm hanya bisa dimatikan setelah pengguna menyelesaikan 5 misi wajib yang diambil dari pengaturan tugas.

## Fitur Utama

- **Jadwal Alarm Fleksibel**: Tambah, aktifkan/nonaktifkan, dan hapus jadwal alarm dengan pilihan hari berulang (Senin–Jumat, Sabtu–Minggu, setiap hari, atau kustom).
- **Sistem 5 Misi Wajib**: Memutar otomatis dari misi yang diaktifkan pada tab *Tugas* sehingga total selalu 5 misi sebelum alarm mati.
  - Misi olahraga berbasis kamera (Push-Up, Squat, Plank, Jumping Jack) menggunakan **CameraX** dan **Google ML Kit Pose Detection**.
  - Bank soal acak (penjumlahan, pengurangan, perkalian, pembagian bulat, serta pengetahuan umum singkat).
- **Kontrol Anti-Kabur & Anti-Silent**:
  - Blokir tombol *Back* dan *Volume* saat alarm berbunyi.
  - Menarik layar alarm kembali ke depan via `PendingIntent` saat pengguna mencoba keluar.
  - Pengaturan volume alarm langsung dari aplikasi (5%–100%).
  - Dukungan izin *Display over other apps* dan *Device Admin* (anti-uninstall).
- **Antarmuka Gelap Minimalis**: Menggunakan font **Nunito** dengan ukuran teks terkunci (`fontScale = 1f`) agar tampilan tetap konsisten di berbagai pengaturan ukuran font HP.

## Tech Stack

- **Bahasa**: Kotlin
- **UI**: Jetpack Compose & Material 3
- **Kamera & AI**: CameraX, Google ML Kit Pose Detection
- **Layanan Latar & Sistem**: `AlarmManager`, `ForegroundService`, `DevicePolicyManager`, `SharedPreferences`
- **Minimum SDK**: Android 8.0 (API 26)

## Cara Menjalankan

1. Clone repository ini:
   ```bash
   git clone [https://github.com/anugrahfirdaus917-hub/Bangkit.git](https://github.com/anugrahfirdaus917-hub/Bangkit.git)

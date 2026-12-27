# SkyCleaner

Aplikasi Android untuk membersihkan cache, file sampah, dan sisa aplikasi yang sudah di-uninstall. Membutuhkan akses root.

## Yang dibersihkan

- **Cache aplikasi**: isi folder cache dan code_cache milik aplikasi. Otomatis tercentang.
- **File sampah**: folder .thumbnails. Akan dibuat ulang otomatis oleh HP. Otomatis tercentang.
- **Sisa aplikasi**: folder di Android/data atau Android/obb milik aplikasi yang sudah tidak terpasang. Tidak tercentang otomatis, karena bisa berisi data game atau save.

## Yang TIDAK disentuh

- Foto, video, dan dokumen
- Database, login, dan pengaturan aplikasi yang masih terpasang
- Folder sistem (/system, /vendor, /data/system, dan sejenisnya)
- Aplikasi sistem inti (android, systemui, settings, phone, providers)

Penghapusan hanya menyentuh lokasi yang ada di daftar aman di `Cleaner.java`.

## Cara mendapatkan APK lewat GitHub

1. Buka tab **Actions** di repo ini.
2. Pilih workflow **Build APK**, lalu tekan **Run workflow**. Workflow juga berjalan otomatis setiap ada perubahan di branch `main`.
3. Tunggu sampai tanda centang hijau muncul.
4. Buka hasil run tersebut, lalu unduh **pembersih-cache-apk** di bagian Artifacts.
5. Buka file zip yang diunduh, lalu pasang `app-debug.apk` di HP. Izinkan pemasangan dari sumber ini jika diminta.
6. Buka aplikasi. Saat diminta izin root, pilih **Izinkan**.
7. Tekan **Pindai**, centang yang ingin dihapus, lalu tekan **Hapus yang dipilih**.

## Status

Belum diuji di HP. Jika build gagal atau aplikasi error saat dipakai, kirim pesan errornya.

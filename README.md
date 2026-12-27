# SkyCleaner

Aplikasi Android untuk membersihkan cache, file sampah, log crash, dan sisa aplikasi. Membutuhkan akses root.

## Yang dipindai

Pemindaian hanya membaca. Tidak ada yang dihapus sebelum Anda memilih dan menekan **Hapus yang dipilih**.

- **Cache aplikasi** (otomatis tercentang): folder cache dan code_cache di data aplikasi, termasuk cache WebView, di `/data/data`, `/data/user_de`, dan `Android/data`.
- **Thumbnail** (otomatis tercentang): folder .thumbnails di penyimpanan. HP akan membuatnya lagi nanti.
- **File sampah** (tidak tercentang): file `.tmp`, `.temp`, `.log`, dan `.trashed-*` di penyimpanan, kecuali folder `Android`. Dikelompokkan per folder. Di folder Download, file `.tmp` bisa saja unduhan yang belum selesai, jadi periksa dulu.
- **Log crash sistem** (tidak tercentang): isi `/data/tombstones` dan `/data/anr`.
- **Sisa aplikasi** (tidak tercentang): folder di `Android/data` dan `Android/obb` milik aplikasi yang sudah tidak terpasang. Bisa berisi data game atau save.

## Yang TIDAK pernah disentuh

- Foto, video, dan dokumen Anda
- Database, login, dan pengaturan aplikasi yang masih terpasang
- Folder sistem seperti `/system`, `/vendor`, `/data/system`, dan `/data/adb`
- Isi folder `Android` selain cache dan sisa aplikasi
- Aplikasi sistem inti (android, systemui, settings, phone, shell, providers)

Aturan ini ada di `Cleaner.java`. Setiap path dicek ulang sebelum dihapus.

## Cara memakai

- **Pindai**: mencari semua yang bisa dibersihkan. Pemindaian seluruh penyimpanan bisa butuh beberapa menit.
- **Pilih semua aman**: mencentang semua item kecuali sisa aplikasi.
- **Hapus yang dipilih**: menghapus item yang tercentang setelah Anda konfirmasi.

## Cara mendapatkan APK lewat GitHub

1. Buka tab **Actions** di repo ini.
2. Pilih workflow **Build APK**, lalu tekan **Run workflow**. Workflow juga berjalan otomatis setiap ada perubahan di branch `main`.
3. Tunggu sampai tanda centang hijau muncul.
4. Buka hasil run tersebut, lalu unduh **pembersih-cache-apk** di bagian Artifacts.
5. Buka file zip yang diunduh, lalu pasang `app-debug.apk` di HP. Izinkan pemasangan dari sumber ini jika diminta.
6. Buka aplikasi. Saat diminta izin root, pilih **Izinkan**.

## Status

Logika pemindaian dan perintah hapus sudah diuji dengan data contoh, tapi belum diuji di HP. Jika build gagal atau aplikasi error saat dipakai, kirim pesan errornya.

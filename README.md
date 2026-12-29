# SkyCleaner

Aplikasi Android untuk membersihkan cache, file sementara, log crash, dan sisa aplikasi. Membutuhkan akses root.

## Yang dipindai

Pemindaian hanya membaca. Yang dipindai adalah seluruh root (`/`) dan penyimpanan internal (`/storage/emulated/0`). Hanya item yang aman dihapus dan berisi data yang ditampilkan. Folder kosong ditampilkan terpisah. Tidak ada yang dihapus sebelum Anda memilih dan menekan **Hapus yang dipilih**.

- **Cache aplikasi** (otomatis tercentang): folder cache dan code_cache di `/data/data`, `/data/user_de`, dan `Android/data`, termasuk cache WebView dan folder cache yang lebih dalam.
- **Thumbnail** (otomatis tercentang): folder `.thumbnails` di penyimpanan. HP akan membuatnya lagi nanti.
- **File sampah** (tidak tercentang): file `.tmp`, `.temp`, `.trashed-*`, dan `.thumbdata*` di penyimpanan, kecuali folder `Android`. Dikelompokkan per folder.
- **Folder LOST.DIR** (tidak tercentang): isi folder `LOST.DIR` di root penyimpanan. Folder ini berisi file hasil pemulihan sistem file, jadi periksa dulu. Yang dihapus hanya isinya, folder tetap ada.
- **Log crash sistem** (tidak tercentang): isi `/data/tombstones`, `/data/anr`, dan `/data/system/dropbox`.
- **Sisa aplikasi** (tidak tercentang): folder di `Android/data` dan `Android/obb` milik aplikasi yang sudah tidak terpasang. Bisa berisi data game atau save.
- **Cache kosong** (otomatis tercentang): folder cache yang kosong di data aplikasi.
- **Folder kosong** (tidak tercentang): folder kosong di dalam folder pengguna di penyimpanan, misalnya `Pictures/nama` yang kosong.

Folder kosong dihapus dengan `rmdir`, yang hanya menghapus folder yang benar-benar kosong. Folder tingkat atas seperti `Download` dan `DCIM` tidak pernah dihapus, meskipun kosong. Nama folder kosong ditampilkan satu per satu di dalam item. Folder yang namanya memakai karakter selain huruf, angka, titik, garis bawah, strip, dan spasi, misalnya tanda kurung atau `&`, tidak ditampilkan karena tidak aman untuk perintah hapus.

File `.log`, `.tmp`, dan `.temp` di `/data` tidak ditampilkan dan tidak pernah dihapus, karena sering dipakai sebagai database atau data sistem.

## Yang TIDAK pernah disentuh

- Foto, video, dan dokumen Anda
- Database, login, dan pengaturan aplikasi yang masih terpasang
- Folder sistem seperti `/system`, `/vendor`, dan `/data/system` (kecuali `dropbox`)
- Modul root di `/data/adb`
- Folder tingkat atas penyimpanan (Download, DCIM, Pictures, dan sebagainya), meskipun kosong
- Isi folder `Android` selain cache dan sisa aplikasi
- Aplikasi sistem inti (android, systemui, settings, phone, shell, providers)

Aturan ini ada di `Cleaner.java`. Setiap path dicek ulang sebelum dihapus.

## Cara memakai

- **Pindai**: mencari semua yang bisa dibersihkan di root dan penyimpanan internal.
- **Pilih semua aman**: mencentang semua item yang bisa dihapus, kecuali sisa aplikasi, folder kosong di penyimpanan, dan LOST.DIR.
- **Hapus yang dipilih**: menghapus item yang tercentang setelah Anda konfirmasi.

## Cara mendapatkan APK lewat GitHub

1. Buka tab **Actions** di repo ini.
2. Pilih workflow **Build APK**, lalu tekan **Run workflow**. Workflow juga berjalan otomatis setiap ada perubahan di branch `main`.
3. Tunggu sampai tanda centang hijau muncul.
4. Buka hasil run tersebut, lalu unduh **pembersih-cache-apk** di bagian Artifacts.
5. Buka file zip yang diunduh, lalu pasang `app-debug.apk` di HP. Izinkan pemasangan dari sumber ini jika diminta.
6. Buka aplikasi. Saat diminta izin root, pilih **Izinkan**.

## Status

Logika pemindaian dan perintah hapus sudah diuji dengan data contoh dan sintaks shell, tapi belum diuji di HP. Jika build gagal atau aplikasi error saat dipakai, kirim pesan errornya.

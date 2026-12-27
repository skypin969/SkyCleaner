package com.skypin.pembersihcache;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pemindaian dan penghapusan.
 *
 * Pemindaian boleh luas karena hanya membaca, dan hasilnya bisa mencakup seluruh /data dan /cache.
 * Penghapusan hanya menyentuh path yang lolos pengecekan di bawah ini. Yang tidak pernah disentuh:
 * - folder sistem (/system, /vendor, /data/system, /data/adb, dan sejenisnya)
 * - data aplikasi yang masih terpasang, kecuali folder cache-nya
 * - isi folder Android/ di penyimpanan, kecuali cache dan sisa aplikasi
 * - file di folder pengguna (Download, DCIM, dan sebagainya), kecuali .tmp, .temp, dan .trashed-*
 * - aplikasi sistem inti (android, systemui, settings, phone, shell, providers)
 * Item JENIS_INFO hanya ditampilkan dan tidak punya perintah hapus.
 */
public class Cleaner {

    public static final int JENIS_CACHE = 0;        // cache aplikasi, dicentang otomatis
    public static final int JENIS_THUMBNAIL = 1;    // folder .thumbnails, dicentang otomatis
    public static final int JENIS_FILE_SAMPAH = 2;  // .tmp/.temp/.trashed per folder penyimpanan, tidak dicentang
    public static final int JENIS_LOG_SISTEM = 3;   // crash log di /data/tombstones dan /data/anr, tidak dicentang
    public static final int JENIS_SISA = 4;         // sisa aplikasi yang sudah di-uninstall, tidak dicentang
    public static final int JENIS_INFO = 5;         // hanya info (.tmp/.temp/.log di /data), tidak bisa dihapus

    public static class Item {
        public final int jenis;
        public final String path;
        public final String paket;
        public final long ukuranKb;
        public final int jumlahFile;
        public boolean dipilih;

        Item(int jenis, String path, String paket, long ukuranKb, int jumlahFile, boolean dipilih) {
            this.jenis = jenis;
            this.path = path;
            this.paket = paket;
            this.ukuranKb = ukuranKb;
            this.jumlahFile = jumlahFile;
            this.dipilih = dipilih;
        }

        public String judul() {
            switch (jenis) {
                case JENIS_CACHE: return "Cache aplikasi";
                case JENIS_THUMBNAIL: return "Thumbnail";
                case JENIS_FILE_SAMPAH: return "File sampah";
                case JENIS_LOG_SISTEM: return "Log crash sistem";
                case JENIS_INFO: return "Hanya info, tidak bisa dihapus dari sini (sistem atau data aplikasi)";
                default: return "Sisa aplikasi (periksa dulu, bisa berisi data game)";
            }
        }
    }

    // Nama paket Android, misalnya com.contoh.app. Tidak mungkin mengandung ".." atau "/".
    private static final String PAKET = "[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)*";

    // Nama folder di dalam paket. Tidak boleh diawali titik, jadi tidak mungkin ".." atau ".".
    private static final String SEGMEN = "[A-Za-z0-9_][A-Za-z0-9_. -]*";

    private static final String NAMA_CACHE = "(?:cache|Cache|code_cache|Code Cache)";

    private static final Pattern POLA_CACHE_DATA = Pattern.compile(
            "^/data/(?:data|user_de/0)/(" + PAKET + ")(?:/" + SEGMEN + ")*/" + NAMA_CACHE + "$");
    private static final Pattern POLA_CACHE_SD = Pattern.compile(
            "^/storage/emulated/0/Android/data/(" + PAKET + ")(?:/" + SEGMEN + ")*/" + NAMA_CACHE + "$");
    private static final Pattern POLA_SISA = Pattern.compile(
            "^/storage/emulated/0/Android/(?:data|obb)/(" + PAKET + ")$");

    // Pola find untuk mencari folder cache dan file sampah.
    private static final String CARI_CACHE =
            "\\( -name cache -o -name Cache -o -name code_cache -o -name 'Code Cache' \\)";
    private static final String CARI_SAMPAH_PENYIMPANAN =
            "\\( -name '*.tmp' -o -name '*.temp' -o -name '.trashed-*' \\)";
    private static final String CARI_SAMPAH_DATA =
            "\\( -name '*.tmp' -o -name '*.temp' -o -name '*.log' \\)";

    /** Memindai seluruh lokasi yang dicek. Dipanggil di luar thread utama. */
    public static List<Item> pindai() throws Exception {
        return urai(jalankanRoot(skripPindai()));
    }

    /** Perintah pemindaian. Hanya membaca, tidak mengubah apa pun. */
    public static String skripPindai() {
        return
                "pm list packages 2>/dev/null;" +
                "for d in /data/data/*; do for c in cache code_cache; do [ -d \"$d/$c\" ] && du -sk \"$d/$c\"; done; done 2>/dev/null;" +
                "for d in /data/user_de/0/*; do for c in cache code_cache; do [ -d \"$d/$c\" ] && du -sk \"$d/$c\"; done; done 2>/dev/null;" +
                "for d in /storage/emulated/0/Android/data/*; do [ -d \"$d/cache\" ] && du -sk \"$d/cache\"; done 2>/dev/null;" +
                "find /data/data /data/user_de/0 /storage/emulated/0/Android/data -mindepth 3 -maxdepth 4 -type d " + CARI_CACHE + " -exec du -sk {} \\; 2>/dev/null;" +
                "find /storage/emulated/0 -path /storage/emulated/0/Android -prune -o -type d -name .thumbnails -exec du -sk {} \\; 2>/dev/null;" +
                "find /storage/emulated/0 -path /storage/emulated/0/Android -prune -o -type f " + CARI_SAMPAH_PENYIMPANAN + " -exec du -sk {} + 2>/dev/null;" +
                "find /data /cache \\( -path /data/media -o -path /data/adb \\) -prune -o -type f " + CARI_SAMPAH_DATA + " -exec du -sk {} + 2>/dev/null;" +
                "du -sk /data/tombstones /data/anr 2>/dev/null;" +
                "du -sk /storage/emulated/0/Android/data/* /storage/emulated/0/Android/obb/* 2>/dev/null";
    }

    /** Mengubah keluaran shell menjadi daftar item. Dipisah dari pindai() agar bisa diuji. */
    public static List<Item> urai(String keluaran) {
        String[] baris = keluaran.split("\n");

        // Baris "package:..." berasal dari `pm list packages`.
        Set<String> terpasang = new HashSet<>();
        for (String b : baris) {
            if (b.startsWith("package:")) {
                terpasang.add(b.substring("package:".length()).trim());
            }
        }
        boolean daftarPaketAda = !terpasang.isEmpty();

        List<Item> hasil = new ArrayList<>();
        Set<String> sudahDiproses = new HashSet<>();
        // File dikelompokkan per folder: folder -> [jumlah file, total KB]
        Map<String, long[]> grupSampah = new LinkedHashMap<>();
        Map<String, long[]> grupInfo = new LinkedHashMap<>();

        for (String b : baris) {
            int tab = b.indexOf('\t');
            if (tab < 0) continue;

            long kb;
            try {
                kb = Long.parseLong(b.substring(0, tab).trim());
            } catch (NumberFormatException e) {
                continue;
            }

            String path = b.substring(tab + 1).trim();
            // Duplikat penyimpanan (/data/media) dan folder modul root (/data/adb) tidak pernah diproses.
            if (path.startsWith("/data/media/") || path.startsWith("/data/adb/")) continue;
            if (!sudahDiproses.add(path)) continue;

            String paketCache = paketCache(path);
            if (paketCache != null) {
                if (!dilindungi(paketCache)) {
                    hasil.add(new Item(JENIS_CACHE, path, paketCache, kb, 0, true));
                }
            } else if (apakahThumbnail(path)) {
                hasil.add(new Item(JENIS_THUMBNAIL, path, "", kb, 0, true));
            } else if (apakahLogSistem(path)) {
                hasil.add(new Item(JENIS_LOG_SISTEM, path, "", kb, 0, false));
            } else if (apakahSampahPenyimpanan(path)) {
                tambahKeGrup(grupSampah, path, kb);
            } else if (apakahSampahData(path)) {
                tambahKeGrup(grupInfo, path, kb);
            } else if (daftarPaketAda) {
                String paketSisa = ambil(POLA_SISA, path, 1);
                if (paketSisa != null && !dilindungi(paketSisa) && !terpasang.contains(paketSisa)) {
                    hasil.add(new Item(JENIS_SISA, path, paketSisa, kb, 0, false));
                }
            }
        }

        // Cache yang sudah berada di dalam cache lain ikut terhapus, jadi dibuang agar tidak terhitung dua kali.
        List<Item> bersih = new ArrayList<>();
        for (Item it : hasil) {
            if (it.jenis == JENIS_CACHE && adaIndukCache(it.path, hasil)) continue;
            bersih.add(it);
        }

        tambahGrup(bersih, grupSampah, JENIS_FILE_SAMPAH, null);
        // File di dalam folder cache sudah ikut terhitung di item cache, jadi tidak ditampilkan lagi.
        tambahGrup(bersih, grupInfo, JENIS_INFO, bersih);
        return bersih;
    }

    /** Menghapus item yang dipilih. Dipanggil di luar thread utama. */
    public static String hapus(List<Item> pilihan) throws Exception {
        String skrip = buatSkripHapus(pilihan);
        if (skrip.isEmpty()) return "";
        return jalankanRoot(skrip);
    }

    /**
     * Membuat perintah shell untuk item yang dipilih.
     * Setiap path dicek ulang di sini, jadi item yang tidak lolos pengecekan dilewati.
     */
    public static String buatSkripHapus(List<Item> pilihan) {
        StringBuilder skrip = new StringBuilder();

        for (Item it : pilihan) {
            if (!it.dipilih) continue;
            String p = it.path;
            if (!aman(p)) continue;

            if (it.jenis == JENIS_CACHE) {
                String paket = paketCache(p);
                if (paket != null && !dilindungi(paket)) {
                    skrip.append(kosongkanIsi(p));
                }

            } else if (it.jenis == JENIS_THUMBNAIL) {
                if (apakahThumbnail(p)) {
                    skrip.append(kosongkanIsi(p));
                }

            } else if (it.jenis == JENIS_LOG_SISTEM) {
                if (apakahLogSistem(p)) {
                    skrip.append(kosongkanIsi(p));
                }

            } else if (it.jenis == JENIS_FILE_SAMPAH) {
                // Hanya file langsung di folder itu (tidak masuk subfolder), dengan pola yang sama dengan pemindaian.
                if (apakahFolderPenyimpanan(p)) {
                    skrip.append("find '").append(p).append("' -maxdepth 1 -type f ")
                         .append(CARI_SAMPAH_PENYIMPANAN).append(" -exec rm -f {} \\; 2>/dev/null; ");
                }

            } else if (it.jenis == JENIS_SISA) {
                String paket = ambil(POLA_SISA, p, 1);
                if (paket != null && !dilindungi(paket)) {
                    // Hanya dihapus kalau paketnya memang sudah tidak terpasang.
                    skrip.append("[ -z \"$(pm path ").append(paket).append(" 2>/dev/null)\" ] && rm -rf -- '")
                         .append(p).append("'; ");
                }
            }
            // JENIS_INFO sengaja tidak punya perintah hapus.
        }
        return skrip.toString();
    }

    /** Perintah shell untuk mengosongkan isi sebuah folder (termasuk file tersembunyi). Folder tetap ada. */
    private static String kosongkanIsi(String p) {
        return "rm -rf -- '" + p + "'/* '" + p + "'/.[!.]* '" + p + "'/..?* 2>/dev/null; ";
    }

    /** Path hanya boleh berisi huruf, angka, garis bawah, titik, garis miring, spasi, dan strip. */
    private static boolean aman(String p) {
        return p.matches("^/[A-Za-z0-9_./ -]+$") && !p.contains("..");
    }

    private static String paketCache(String path) {
        String paket = ambil(POLA_CACHE_DATA, path, 1);
        if (paket == null) paket = ambil(POLA_CACHE_SD, path, 1);
        return paket;
    }

    private static boolean apakahThumbnail(String path) {
        return path.startsWith("/storage/emulated/0/")
                && !path.contains("/Android/")
                && path.endsWith("/.thumbnails");
    }

    private static boolean apakahLogSistem(String path) {
        return path.equals("/data/tombstones") || path.equals("/data/anr");
    }

    private static boolean apakahFolderPenyimpanan(String path) {
        return path.startsWith("/storage/emulated/0/") && !path.startsWith("/storage/emulated/0/Android");
    }

    private static boolean apakahSampahPenyimpanan(String path) {
        if (!apakahFolderPenyimpanan(path)) return false;
        String nama = namaFile(path);
        return nama.endsWith(".tmp") || nama.endsWith(".temp") || nama.startsWith(".trashed-");
    }

    private static boolean apakahSampahData(String path) {
        if (!path.startsWith("/data/") && !path.startsWith("/cache/")) return false;
        String nama = namaFile(path);
        return nama.endsWith(".tmp") || nama.endsWith(".temp") || nama.endsWith(".log");
    }

    private static String namaFile(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static void tambahKeGrup(Map<String, long[]> grup, String path, long kb) {
        String folder = path.substring(0, path.lastIndexOf('/'));
        long[] g = grup.get(folder);
        if (g == null) {
            g = new long[2];
            grup.put(folder, g);
        }
        g[0]++;
        g[1] += kb;
    }

    /** Menambahkan satu item per folder. Folder yang berada di dalam item cache dilewati. */
    private static void tambahGrup(List<Item> tujuan, Map<String, long[]> grup, int jenis, List<Item> daftarCache) {
        for (Map.Entry<String, long[]> e : grup.entrySet()) {
            String folder = e.getKey();
            if (daftarCache != null && dalamCache(folder, daftarCache)) continue;
            long[] g = e.getValue();
            tujuan.add(new Item(jenis, folder, "", g[1], (int) g[0], false));
        }
    }

    /** True jika path sama dengan, atau berada di dalam, salah satu item cache. */
    private static boolean dalamCache(String path, List<Item> daftar) {
        for (Item o : daftar) {
            if (o.jenis == JENIS_CACHE && (path.equals(o.path) || path.startsWith(o.path + "/"))) {
                return true;
            }
        }
        return false;
    }

    /** True jika ada item cache lain yang merupakan induk dari path ini. */
    private static boolean adaIndukCache(String path, List<Item> daftar) {
        for (Item o : daftar) {
            if (o.jenis == JENIS_CACHE && !path.equals(o.path) && path.startsWith(o.path + "/")) {
                return true;
            }
        }
        return false;
    }

    private static String jalankanRoot(String skrip) throws Exception {
        Process proses = new ProcessBuilder("su", "-c", skrip)
                .redirectErrorStream(true)
                .start();

        StringBuilder hasil = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(proses.getInputStream()))) {
            String b;
            while ((b = r.readLine()) != null) {
                hasil.append(b).append('\n');
            }
        }
        proses.waitFor();
        return hasil.toString();
    }

    private static String ambil(Pattern pola, String teks, int grup) {
        Matcher m = pola.matcher(teks);
        return m.matches() ? m.group(grup) : null;
    }

    private static boolean dilindungi(String paket) {
        return paket.equals("android")
                || paket.equals("com.android.systemui")
                || paket.equals("com.android.settings")
                || paket.equals("com.android.phone")
                || paket.equals("com.android.shell")
                || paket.startsWith("com.android.providers");
    }

    public static String ukuran(long kb) {
        if (kb < 1024) return kb + " KB";
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}

package com.skypin.pembersihcache;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pemindaian dan penghapusan.
 *
 * Aturan keamanan:
 * 1. Hanya path yang cocok dengan pola di bawah ini yang boleh dihapus.
 * 2. Folder sistem (/system, /vendor, /data/system, dll.) tidak pernah ada di pola.
 * 3. Data aplikasi yang masih terpasang hanya dibersihkan bagian cache-nya.
 * 4. Sisa aplikasi hanya dihapus jika paketnya memang sudah tidak terpasang.
 * 5. Aplikasi sistem inti tidak disentuh sama sekali.
 */
public class Cleaner {

    public static final int JENIS_CACHE = 0;
    public static final int JENIS_SAMPAH = 1;
    public static final int JENIS_SISA = 2;

    public static class Item {
        public final int jenis;
        public final String path;
        public final String paket;
        public final long ukuranKb;
        public boolean dipilih;

        Item(int jenis, String path, String paket, long ukuranKb, boolean dipilih) {
            this.jenis = jenis;
            this.path = path;
            this.paket = paket;
            this.ukuranKb = ukuranKb;
            this.dipilih = dipilih;
        }

        public String judul() {
            if (jenis == JENIS_CACHE) return "Cache aplikasi";
            if (jenis == JENIS_SAMPAH) return "File sampah";
            return "Sisa aplikasi (periksa dulu, bisa berisi data game)";
        }
    }

    // Nama paket Android, misalnya com.contoh.app. Tidak boleh mengandung ".." atau "/".
    private static final String PAKET = "[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)*";

    private static final Pattern POLA_CACHE_DATA =
            Pattern.compile("^/data/data/(" + PAKET + ")/(?:code_)?cache$");
    private static final Pattern POLA_CACHE_SD =
            Pattern.compile("^/storage/emulated/0/Android/data/(" + PAKET + ")/cache$");
    private static final Pattern POLA_SISA =
            Pattern.compile("^/storage/emulated/0/Android/(?:data|obb)/(" + PAKET + ")$");

    private static final List<String> FOLDER_SAMPAH = Arrays.asList(
            "/storage/emulated/0/.thumbnails",
            "/storage/emulated/0/DCIM/.thumbnails",
            "/storage/emulated/0/Pictures/.thumbnails");

    /** Memindai dan mengembalikan daftar yang bisa dibersihkan. Dipanggil di luar thread utama. */
    public static List<Item> pindai() throws Exception {
        String skrip =
                "pm list packages 2>/dev/null;" +
                "du -sk /data/data/*/cache /data/data/*/code_cache 2>/dev/null;" +
                "du -sk /storage/emulated/0/Android/data/*/cache 2>/dev/null;" +
                "du -sk /storage/emulated/0/.thumbnails /storage/emulated/0/DCIM/.thumbnails /storage/emulated/0/Pictures/.thumbnails 2>/dev/null;" +
                "du -sk /storage/emulated/0/Android/data/* /storage/emulated/0/Android/obb/* 2>/dev/null";
        String[] baris = jalankanRoot(skrip).split("\n");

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
            if (!sudahDiproses.add(path)) continue;

            String paket = ambil(POLA_CACHE_DATA, path, 1);
            if (paket == null) paket = ambil(POLA_CACHE_SD, path, 1);

            if (paket != null) {
                if (!dilindungi(paket)) {
                    hasil.add(new Item(JENIS_CACHE, path, paket, kb, true));
                }
            } else if (FOLDER_SAMPAH.contains(path)) {
                hasil.add(new Item(JENIS_SAMPAH, path, "", kb, true));
            } else if (daftarPaketAda) {
                paket = ambil(POLA_SISA, path, 1);
                if (paket != null && !dilindungi(paket) && !terpasang.contains(paket)) {
                    hasil.add(new Item(JENIS_SISA, path, paket, kb, false));
                }
            }
        }
        return hasil;
    }

    /**
     * Menghapus item yang dipilih. Setiap path dicek ulang sebelum dihapus.
     * Untuk cache dan file sampah, yang dikosongkan hanya isinya, folder tetap ada.
     */
    public static String hapus(List<Item> pilihan) throws Exception {
        StringBuilder skrip = new StringBuilder();

        for (Item it : pilihan) {
            if (!it.dipilih) continue;
            String p = it.path;

            if (it.jenis == JENIS_CACHE) {
                String paket = ambil(POLA_CACHE_DATA, p, 1);
                if (paket == null) paket = ambil(POLA_CACHE_SD, p, 1);
                if (paket == null || dilindungi(paket)) continue;
                skrip.append(kosongkanIsi(p));

            } else if (it.jenis == JENIS_SAMPAH) {
                if (!FOLDER_SAMPAH.contains(p)) continue;
                skrip.append(kosongkanIsi(p));

            } else {
                String paket = ambil(POLA_SISA, p, 1);
                if (paket == null || dilindungi(paket)) continue;
                // Hanya dihapus kalau paketnya memang sudah tidak terpasang.
                skrip.append("[ -z \"$(pm path ").append(paket).append(" 2>/dev/null)\" ] && rm -rf -- '")
                     .append(p).append("'; ");
            }
        }

        if (skrip.length() == 0) return "";
        return jalankanRoot(skrip.toString());
    }

    /** Perintah shell untuk mengosongkan isi sebuah folder (termasuk file tersembunyi). */
    private static String kosongkanIsi(String p) {
        return "rm -rf -- '" + p + "'/* '" + p + "'/.[!.]* '" + p + "'/..?* 2>/dev/null; ";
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

package com.skypin.pembersihcache;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private static final int WARNA_PUTIH = 0xFFFFFFFF;
    private static final int WARNA_TEKS = 0xFF202124;
    private static final int WARNA_TEKS_SEKUNDER = 0xFF5F6368;
    private static final int WARNA_TEKS_MUTED = 0xFF80868B;
    private static final int WARNA_GARIS = 0xFFDADCE0;
    private static final int WARNA_GARIS_BARIS = 0xFFE8EAED;
    private static final int WARNA_TEAL = 0xFF00897B;        // warna ikon aplikasi
    private static final int WARNA_TEAL_TUA = 0xFF00695C;    // judul dan teks bernuansa teal
    private static final int WARNA_TEAL_MUDA = 0xFFE0F2F1;   // latar kartu ringkasan
    private static final int WARNA_TEAL_GARIS = 0xFF80CBC4;  // garis chip
    private static final int WARNA_MERAH = 0xFFD32F2F;       // tombol hapus, aksi yang tidak bisa dibatalkan
    private static final String AWALAN_PENYIMPANAN = "/storage/emulated/0/";
    private static final String[] JUDUL_SEKSI = {
            "Cache dan thumbnail", "File sampah dan log", "Sisa aplikasi", "Folder LOST.DIR", "Folder kosong"};

    private final Handler utama = new Handler(Looper.getMainLooper());
    private final List<Cleaner.Item> daftar = new ArrayList<>();
    private final List<CheckBox> kotakCentang = new ArrayList<>();

    private LinearLayout isiGulir;
    private LinearLayout wadahDaftar;
    private TextView status;
    private TextView totalBesar;
    private TextView totalKeterangan;
    private TextView chipCache;
    private TextView chipSampah;
    private TextView chipKosong;
    private TextView teksDipilih;
    private ImageButton tombolPindai;
    private TextView tombolPilihSemua;
    private Button tombolHapus;

    @Override
    protected void onCreate(Bundle simpan) {
        super.onCreate(simpan);

        LinearLayout akar = new LinearLayout(this);
        akar.setOrientation(LinearLayout.VERTICAL);
        akar.setBackgroundColor(WARNA_PUTIH);
        int jarak = dp(16);
        akar.setPadding(jarak, jarak, jarak, jarak);
        // Android 15+ menampilkan layar edge-to-edge, jadi isi perlu jarak dari status bar dan navigasi.
        akar.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(jarak,
                    jarak + insets.getSystemWindowInsetTop(),
                    jarak,
                    jarak + insets.getSystemWindowInsetBottom());
            return insets;
        });

        // Bar atas: judul dan tombol pindai ulang.
        LinearLayout barAtas = new LinearLayout(this);
        barAtas.setOrientation(LinearLayout.HORIZONTAL);
        barAtas.setGravity(Gravity.CENTER_VERTICAL);
        barAtas.addView(teks("Sky Cleaner", 22, WARNA_TEAL_TUA, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tombolPindai = ikon(R.drawable.ic_refresh, "Pindai ulang");
        tombolPindai.setOnClickListener(v -> pindai());
        barAtas.addView(tombolPindai);
        akar.addView(barAtas);

        // Bagian yang bisa digulir: kartu ringkasan, chip, daftar.
        isiGulir = new LinearLayout(this);
        isiGulir.setOrientation(LinearLayout.VERTICAL);

        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);
        kartu.setBackground(latar(WARNA_TEAL_MUDA, 0, 16));
        int dalamKartu = dp(18);
        kartu.setPadding(dalamKartu, dalamKartu, dalamKartu, dalamKartu);
        kartu.addView(teks("Bisa dibebaskan", 14, WARNA_TEAL_TUA, false));
        totalBesar = teks("\u2014", 34, WARNA_TEAL_TUA, true);
        kartu.addView(totalBesar, lpAtas(dp(4)));
        totalKeterangan = teks("Belum dipindai", 14, WARNA_TEKS_SEKUNDER, false);
        kartu.addView(totalKeterangan, lpAtas(dp(2)));
        isiGulir.addView(kartu, lpAtas(dp(16)));

        chipCache = chip();
        chipSampah = chip();
        LinearLayout baris1 = new LinearLayout(this);
        baris1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pCache = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pCache.rightMargin = dp(8);
        baris1.addView(chipCache, pCache);
        baris1.addView(chipSampah, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        isiGulir.addView(baris1, lpAtas(dp(14)));

        chipKosong = chip();
        LinearLayout baris2 = new LinearLayout(this);
        baris2.setOrientation(LinearLayout.HORIZONTAL);
        baris2.addView(chipKosong, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        isiGulir.addView(baris2, lpAtas(dp(8)));

        // Tombol tambahan dari versi sebelumnya, tidak ada di mockup. Diletakkan kecil di atas daftar.
        tombolPilihSemua = teks("Pilih semua aman", 14, WARNA_TEAL, true);
        tombolPilihSemua.setGravity(Gravity.END);
        tombolPilihSemua.setPadding(0, dp(12), 0, dp(4));
        tombolPilihSemua.setOnClickListener(v -> pilihSemuaAman());
        aktifkan(tombolPilihSemua, false);
        isiGulir.addView(tombolPilihSemua, lpAtas(dp(4)));

        status = teks("Tekan ikon putar di kanan atas untuk memindai.", 14, WARNA_TEKS_SEKUNDER, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(32), 0, dp(32));
        isiGulir.addView(status, lpAtas(0));

        wadahDaftar = new LinearLayout(this);
        wadahDaftar.setOrientation(LinearLayout.VERTICAL);
        isiGulir.addView(wadahDaftar, lpAtas(0));

        ScrollView gulir = new ScrollView(this);
        gulir.addView(isiGulir);
        akar.addView(gulir, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Footer: jumlah item dipilih dan tombol Hapus.
        akar.addView(garis(WARNA_GARIS), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout kaki = new LinearLayout(this);
        kaki.setOrientation(LinearLayout.HORIZONTAL);
        kaki.setGravity(Gravity.CENTER_VERTICAL);
        kaki.setPadding(0, dp(12), 0, 0);
        teksDipilih = teks("0 item dipilih", 15, WARNA_TEKS_SEKUNDER, false);
        kaki.addView(teksDipilih, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tombolHapus = new Button(this);
        tombolHapus.setText("Hapus");
        tombolHapus.setAllCaps(false);
        tombolHapus.setTextColor(WARNA_PUTIH);
        tombolHapus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tombolHapus.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_hapus, 0, 0, 0);
        tombolHapus.setCompoundDrawablePadding(dp(6));
        tombolHapus.setBackground(latar(WARNA_MERAH, 0, 12));
        tombolHapus.setPadding(dp(20), dp(12), dp(20), dp(12));
        tombolHapus.setOnClickListener(v -> konfirmasiHapus());
        kaki.addView(tombolHapus);
        akar.addView(kaki);

        setContentView(akar);
        perbaruiRingkasan();
        perbaruiChip();
    }

    private void pindai() {
        aktifkan(tombolPindai, false);
        aktifkan(tombolPilihSemua, false);
        // Daftar lama dikosongkan dulu, supaya tidak terlihat seolah belum ada yang berubah.
        daftar.clear();
        kotakCentang.clear();
        wadahDaftar.removeAllViews();
        perbaruiRingkasan();
        perbaruiChip();
        tulisStatus("Memindai root dan penyimpanan internal, mohon tunggu. Bisa butuh beberapa detik. Saat pertama kali, HP akan meminta izin root.");

        new Thread(() -> {
            try {
                List<Cleaner.Item> hasil = Cleaner.pindai();
                utama.post(() -> tampilkan(hasil));
            } catch (Exception e) {
                utama.post(() -> gagal("Gagal memindai: " + e.getMessage()));
            }
        }).start();
    }

    private void tampilkan(List<Cleaner.Item> hasil) {
        aktifkan(tombolPindai, true);
        daftar.clear();
        daftar.addAll(hasil);
        // Diurutkan per kelompok supaya baris dan judul kelompok sesuai. Urutan di dalam kelompok tetap.
        daftar.sort(Comparator.comparingInt((Cleaner.Item it) -> urutanSeksi(it.jenis)));
        kotakCentang.clear();
        wadahDaftar.removeAllViews();

        if (daftar.isEmpty()) {
            tulisStatus("Tidak ada yang perlu dibersihkan, atau izin root belum diberikan.");
        } else {
            tulisStatus("");
            int seksiSebelumnya = -1;
            for (Cleaner.Item it : daftar) {
                int seksi = urutanSeksi(it.jenis);
                if (seksi != seksiSebelumnya) {
                    wadahDaftar.addView(judulSeksi(JUDUL_SEKSI[seksi]), lpAtas(0));
                    seksiSebelumnya = seksi;
                }
                wadahDaftar.addView(barisItem(it), lpAtas(0));
                wadahDaftar.addView(garis(WARNA_GARIS_BARIS), new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }
        aktifkan(tombolPilihSemua, !daftar.isEmpty());
        perbaruiRingkasan();
        perbaruiChip();
    }

    private LinearLayout barisItem(Cleaner.Item it) {
        LinearLayout baris = new LinearLayout(this);
        baris.setOrientation(LinearLayout.HORIZONTAL);
        baris.setGravity(Gravity.CENTER_VERTICAL);
        baris.setPadding(0, dp(10), 0, dp(10));

        CheckBox kotak = new CheckBox(this);
        kotak.setButtonTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{WARNA_TEAL, WARNA_TEKS_SEKUNDER}));
        kotak.setChecked(it.dipilih);
        kotak.setOnCheckedChangeListener((tombol, dicentang) -> {
            it.dipilih = dicentang;
            perbaruiRingkasan();
        });
        kotakCentang.add(kotak);
        baris.addView(kotak);

        // Judul dan keterangan mengikuti mockup: cache memakai nama paket, folder kosong memakai nama folder pertama.
        String judul;
        String subjudul;
        if (it.jenis == Cleaner.JENIS_CACHE) {
            judul = it.paket.isEmpty() ? tanpaAwalan(it.path) : it.paket;
            subjudul = tanpaAwalan(it.path);
        } else if (it.adalahKosong()) {
            judul = it.daftarFolder.isEmpty() ? tanpaAwalan(it.path) : tanpaAwalan(it.daftarFolder.get(0));
            int sisa = it.daftarFolder.size() - 1;
            subjudul = sisa > 0 ? "dan " + sisa + " folder lainnya" : "";
        } else {
            judul = tanpaAwalan(it.path);
            subjudul = it.jumlahFile > 0 ? it.jumlahFile + " file" : "";
        }

        LinearLayout kolom = new LinearLayout(this);
        kolom.setOrientation(LinearLayout.VERTICAL);
        TextView tJudul = teks(judul, 16, WARNA_TEKS, false);
        tJudul.setSingleLine(true);
        tJudul.setEllipsize(TextUtils.TruncateAt.END);
        kolom.addView(tJudul);
        if (!subjudul.isEmpty()) {
            TextView tSubjudul = teks(subjudul, 13, WARNA_TEKS_MUTED, false);
            tSubjudul.setSingleLine(true);
            tSubjudul.setEllipsize(TextUtils.TruncateAt.END);
            kolom.addView(tSubjudul);
        }
        LinearLayout.LayoutParams pKolom = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pKolom.leftMargin = dp(8);
        baris.addView(kolom, pKolom);

        LinearLayout.LayoutParams pUkuran = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pUkuran.leftMargin = dp(8);
        baris.addView(teks(Cleaner.ukuran(it.ukuranKb), 15, WARNA_TEKS_SEKUNDER, false), pUkuran);
        return baris;
    }

    /** Centang semua item, kecuali sisa aplikasi, folder kosong, dan LOST.DIR. */
    private void pilihSemuaAman() {
        for (int i = 0; i < daftar.size(); i++) {
            Cleaner.Item it = daftar.get(i);
            boolean pilih = it.jenis != Cleaner.JENIS_SISA && it.jenis != Cleaner.JENIS_FOLDER_KOSONG
                    && it.jenis != Cleaner.JENIS_LOST_DIR;
            it.dipilih = pilih;
            kotakCentang.get(i).setChecked(pilih);
        }
        perbaruiRingkasan();
    }

    private void perbaruiRingkasan() {
        long totalSemua = 0;
        int n = 0;
        for (Cleaner.Item it : daftar) {
            totalSemua += it.ukuranKb;
            if (it.dipilih) n++;
        }
        totalBesar.setText(daftar.isEmpty() ? "\u2014" : Cleaner.ukuran(totalSemua));
        totalKeterangan.setText(daftar.isEmpty()
                ? "Belum dipindai"
                : "dari " + daftar.size() + " item, " + n + " dipilih");
        teksDipilih.setText(n + " item dipilih");
        aktifkan(tombolHapus, n > 0);
    }

    private void perbaruiChip() {
        long cache = 0;
        long sampah = 0;
        int kosong = 0;
        for (Cleaner.Item it : daftar) {
            switch (it.jenis) {
                case Cleaner.JENIS_CACHE:
                case Cleaner.JENIS_THUMBNAIL:
                    cache += it.ukuranKb;
                    break;
                case Cleaner.JENIS_FILE_SAMPAH:
                case Cleaner.JENIS_LOG_SISTEM:
                case Cleaner.JENIS_LOST_DIR:
                    sampah += it.ukuranKb;
                    break;
                case Cleaner.JENIS_FOLDER_KOSONG:
                case Cleaner.JENIS_CACHE_KOSONG:
                    kosong += it.daftarFolder.size();
                    break;
                default:
                    break;
            }
        }
        chipCache.setText("Cache " + Cleaner.ukuran(cache));
        chipSampah.setText("Sampah " + Cleaner.ukuran(sampah));
        chipKosong.setText("Kosong " + kosong);
    }

    private void konfirmasiHapus() {
        int n = 0;
        long total = 0;
        boolean adaSisa = false;
        boolean adaLost = false;
        StringBuilder folder = new StringBuilder();
        for (Cleaner.Item it : daftar) {
            if (it.dipilih) {
                n++;
                total += it.ukuranKb;
                if (it.jenis == Cleaner.JENIS_SISA) adaSisa = true;
                if (it.jenis == Cleaner.JENIS_LOST_DIR) adaLost = true;
                if (it.adalahKosong()) folder.append('\n').append(it.rincianFolder());
            }
        }

        String pesan = "Perkiraan ruang yang dibebaskan: " + Cleaner.ukuran(total) + ".\n\n"
                + "Penghapusan tidak bisa dibatalkan.";
        if (folder.length() > 0) {
            // Nama folder kosong tidak tampil semua di daftar, jadi ditampilkan lengkap di sini.
            pesan += "\n\nFolder yang akan dihapus:" + folder;
        }
        if (adaSisa) {
            pesan += "\n\nAda sisa aplikasi yang dipilih. Pastikan Anda tidak membutuhkan datanya, misalnya save game.";
        }
        if (adaLost) {
            pesan += "\n\nAda isi LOST.DIR yang dipilih. Folder ini berisi file hasil pemulihan sistem, "
                    + "pastikan Anda tidak membutuhkannya.";
        }

        new AlertDialog.Builder(this)
                .setTitle("Hapus " + n + " item?")
                .setMessage(pesan)
                .setPositiveButton("Hapus", (dialog, which) -> hapusSekarang())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void hapusSekarang() {
        List<Cleaner.Item> dipilih = new ArrayList<>();
        for (Cleaner.Item it : daftar) {
            if (it.dipilih) dipilih.add(it);
        }

        aktifkan(tombolPindai, false);
        aktifkan(tombolPilihSemua, false);
        aktifkan(tombolHapus, false);
        tulisStatus("Menghapus...");

        new Thread(() -> {
            try {
                Cleaner.hapus(dipilih);
                utama.post(() -> {
                    Toast.makeText(this, "Selesai. Memindai ulang...", Toast.LENGTH_SHORT).show();
                    pindai();
                });
            } catch (Exception e) {
                utama.post(() -> gagal("Gagal menghapus: " + e.getMessage()));
            }
        }).start();
    }

    private void gagal(String pesan) {
        aktifkan(tombolPindai, true);
        // Daftar dan pilihan tetap ada, jadi tombol Hapus dan Pilih semua aman dihidupkan lagi sesuai isinya.
        aktifkan(tombolPilihSemua, !daftar.isEmpty());
        perbaruiRingkasan();
        tulisStatus(pesan + ". Pastikan HP sudah root dan aplikasi ini diizinkan di pengelola root.");
    }

    /** Urutan kelompok di layar: 0 cache, 1 file sampah dan log, 2 sisa aplikasi, 3 LOST.DIR, 4 folder kosong. */
    private static int urutanSeksi(int jenis) {
        switch (jenis) {
            case Cleaner.JENIS_CACHE:
            case Cleaner.JENIS_THUMBNAIL:
                return 0;
            case Cleaner.JENIS_FILE_SAMPAH:
            case Cleaner.JENIS_LOG_SISTEM:
                return 1;
            case Cleaner.JENIS_SISA:
                return 2;
            case Cleaner.JENIS_LOST_DIR:
                return 3;
            default:
                return 4;
        }
    }

    private static String tanpaAwalan(String path) {
        return path.startsWith(AWALAN_PENYIMPANAN) ? path.substring(AWALAN_PENYIMPANAN.length()) : path;
    }

    private void tulisStatus(String isi) {
        status.setText(isi);
        status.setVisibility(isi.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void aktifkan(View v, boolean hidup) {
        v.setEnabled(hidup);
        v.setAlpha(hidup ? 1f : 0.4f);
    }

    private TextView judulSeksi(String isi) {
        TextView t = teks(isi, 15, WARNA_TEAL_TUA, true);
        t.setPadding(0, dp(20), 0, dp(6));
        return t;
    }

    private View garis(int warna) {
        View v = new View(this);
        v.setBackgroundColor(warna);
        return v;
    }

    private TextView teks(String isi, int sp, int warna, boolean tebal) {
        TextView t = new TextView(this);
        t.setText(isi);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(warna);
        if (tebal) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private TextView chip() {
        TextView c = teks("", 14, WARNA_TEAL_TUA, false);
        c.setGravity(Gravity.CENTER);
        c.setSingleLine(true);
        c.setEllipsize(TextUtils.TruncateAt.END);
        c.setPadding(dp(12), dp(8), dp(12), dp(8));
        c.setBackground(latar(WARNA_PUTIH, WARNA_TEAL_GARIS, 20));
        return c;
    }

    private ImageButton ikon(int gambar, String deskripsi) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(gambar);
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        // Efek sentuh standar Android. Ini atribut tema, jadi nilainya dicari lewat resolveAttribute.
        TypedValue efek = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, efek, true);
        b.setBackgroundResource(efek.resourceId);
        b.setContentDescription(deskripsi);
        int p = dp(8);
        b.setPadding(p, p, p, p);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        return b;
    }

    private GradientDrawable latar(int isi, int garis, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(isi);
        d.setCornerRadius(dp(radiusDp));
        if (garis != 0) d.setStroke(dp(1), garis);
        return d;
    }

    private LinearLayout.LayoutParams lpAtas(int atas) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = atas;
        return p;
    }

    private int dp(int nilai) {
        return Math.round(nilai * getResources().getDisplayMetrics().density);
    }
}

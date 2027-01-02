package com.skypin.pembersihcache;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private static final int WARNA_TEAL = 0xFF00897B;
    private static final int WARNA_MERAH = 0xFFC62828;
    private static final int WARNA_PUTIH = 0xFFFFFFFF;
    private static final int WARNA_TEKS = 0xFF202124;
    private static final int WARNA_TEKS_SEKUNDER = 0xFF5F6368;
    private static final int WARNA_TEKS_MUTED = 0xFF80868B;
    private static final int WARNA_KARTU = 0xFFF1F3F4;
    private static final int WARNA_GARIS = 0xFFDADCE0;
    private static final String[] JUDUL_SEKSI = {
            "Cache dan thumbnail", "File sampah dan log", "Sisa aplikasi", "Folder LOST.DIR", "Folder kosong"};

    private final Handler utama = new Handler(Looper.getMainLooper());
    private final List<Cleaner.Item> daftar = new ArrayList<>();
    private final List<CheckBox> kotakCentang = new ArrayList<>();

    private LinearLayout wadahDaftar;
    private TextView status;
    private TextView totalBesar;
    private TextView totalKeterangan;
    private TextView chipCache;
    private TextView chipSampah;
    private TextView chipKosong;
    private TextView teksDipilih;
    private Button tombolPindai;
    private Button tombolPilihSemua;
    private Button tombolHapus;

    @Override
    protected void onCreate(Bundle simpan) {
        super.onCreate(simpan);

        LinearLayout akar = new LinearLayout(this);
        akar.setOrientation(LinearLayout.VERTICAL);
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

        LinearLayout barAtas = new LinearLayout(this);
        barAtas.setOrientation(LinearLayout.HORIZONTAL);
        barAtas.setGravity(Gravity.CENTER_VERTICAL);
        barAtas.addView(teks("Sky Cleaner", 22, WARNA_TEKS, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tombolPindai = tombol("Pindai", WARNA_TEAL, 0, WARNA_PUTIH);
        tombolPindai.setOnClickListener(v -> pindai());
        barAtas.addView(tombolPindai);
        akar.addView(barAtas);

        LinearLayout isi = new LinearLayout(this);
        isi.setOrientation(LinearLayout.VERTICAL);

        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);
        kartu.setBackground(latar(WARNA_KARTU, 0, 12));
        kartu.setPadding(dp(16), dp(16), dp(16), dp(16));
        kartu.addView(teks("Bisa dibebaskan", 13, WARNA_TEKS_SEKUNDER, false));
        totalBesar = teks("—", 28, WARNA_TEKS, true);
        kartu.addView(totalBesar);
        totalKeterangan = teks("Belum dipindai", 13, WARNA_TEKS_SEKUNDER, false);
        kartu.addView(totalKeterangan);
        isi.addView(kartu, lp(dp(12)));

        status = teks("Tekan Pindai untuk melihat apa saja yang bisa dibersihkan.", 13, WARNA_TEKS_SEKUNDER, false);
        isi.addView(status, lp(dp(8)));

        LinearLayout barisChip = new LinearLayout(this);
        barisChip.setOrientation(LinearLayout.HORIZONTAL);
        chipCache = chip();
        chipSampah = chip();
        chipKosong = chip();
        barisChip.addView(chipCache, parameterChip());
        barisChip.addView(chipSampah, parameterChip());
        barisChip.addView(chipKosong, parameterChip());
        isi.addView(barisChip, lp(dp(12)));

        tombolPilihSemua = tombol("Pilih semua aman", WARNA_PUTIH, WARNA_GARIS, WARNA_TEKS);
        tombolPilihSemua.setEnabled(false);
        tombolPilihSemua.setOnClickListener(v -> pilihSemuaAman());
        LinearLayout.LayoutParams parameterPilih = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parameterPilih.gravity = Gravity.END;
        parameterPilih.topMargin = dp(8);
        isi.addView(tombolPilihSemua, parameterPilih);

        wadahDaftar = new LinearLayout(this);
        wadahDaftar.setOrientation(LinearLayout.VERTICAL);
        isi.addView(wadahDaftar, lp(dp(4)));

        ScrollView gulir = new ScrollView(this);
        gulir.addView(isi);
        akar.addView(gulir, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View garis = new View(this);
        garis.setBackgroundColor(WARNA_GARIS);
        akar.addView(garis, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout kaki = new LinearLayout(this);
        kaki.setOrientation(LinearLayout.HORIZONTAL);
        kaki.setGravity(Gravity.CENTER_VERTICAL);
        kaki.setPadding(0, dp(12), 0, 0);
        teksDipilih = teks("0 item dipilih", 14, WARNA_TEKS_SEKUNDER, false);
        kaki.addView(teksDipilih, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tombolHapus = tombol("Hapus", WARNA_MERAH, 0, WARNA_PUTIH);
        tombolHapus.setOnClickListener(v -> konfirmasiHapus());
        kaki.addView(tombolHapus);
        akar.addView(kaki);

        setContentView(akar);
        perbaruiRingkasan();
        perbaruiChip();
    }

    private void pindai() {
        tombolPindai.setEnabled(false);
        tombolPilihSemua.setEnabled(false);
        // Daftar lama dikosongkan dulu, supaya tidak terlihat seolah belum ada yang berubah.
        daftar.clear();
        kotakCentang.clear();
        wadahDaftar.removeAllViews();
        perbaruiRingkasan();
        perbaruiChip();
        status.setText("Memindai root dan penyimpanan internal, mohon tunggu. Bisa butuh beberapa detik. Saat pertama kali, HP akan meminta izin root.");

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
        tombolPindai.setEnabled(true);
        daftar.clear();
        daftar.addAll(hasil);
        // Diurutkan per kelompok supaya baris dan judul kelompok sesuai. Urutan di dalam kelompok tetap.
        daftar.sort(Comparator.comparingInt((Cleaner.Item it) -> urutanSeksi(it.jenis)));
        kotakCentang.clear();
        wadahDaftar.removeAllViews();

        if (hasil.isEmpty()) {
            status.setText("Tidak ada yang perlu dibersihkan, atau izin root belum diberikan.");
            tombolPilihSemua.setEnabled(false);
            perbaruiRingkasan();
            perbaruiChip();
            return;
        }

        int seksiSebelumnya = -1;
        for (Cleaner.Item it : daftar) {
            int seksi = urutanSeksi(it.jenis);
            if (seksi != seksiSebelumnya) {
                wadahDaftar.addView(teks(JUDUL_SEKSI[seksi], 13, WARNA_TEKS_SEKUNDER, true), lp(dp(16)));
                seksiSebelumnya = seksi;
            }
            wadahDaftar.addView(barisItem(it));
        }
        status.setText("Centang item yang ingin dihapus, lalu tekan Hapus.");
        tombolPilihSemua.setEnabled(true);
        perbaruiRingkasan();
        perbaruiChip();
    }

    private LinearLayout barisItem(Cleaner.Item it) {
        LinearLayout baris = new LinearLayout(this);
        baris.setOrientation(LinearLayout.HORIZONTAL);
        baris.setGravity(Gravity.CENTER_VERTICAL);
        baris.setPadding(0, dp(4), 0, dp(4));

        CheckBox kotak = new CheckBox(this);
        kotak.setChecked(it.dipilih);
        kotak.setOnCheckedChangeListener((tombolKotak, dicentang) -> {
            it.dipilih = dicentang;
            perbaruiRingkasan();
        });
        kotakCentang.add(kotak);
        baris.addView(kotak);

        // Folder kosong menampilkan nama foldernya, supaya jelas folder mana yang akan dihapus.
        boolean kelompokKosong = it.jenis == Cleaner.JENIS_FOLDER_KOSONG || it.jenis == Cleaner.JENIS_CACHE_KOSONG;
        String lokasi = kelompokKosong ? it.rincianFolder() : it.path;
        String keterangan;
        if (kelompokKosong) {
            keterangan = it.daftarFolder.size() + " folder kosong";
        } else if (it.jumlahFile > 0) {
            keterangan = it.jumlahFile + " file";
        } else {
            keterangan = "";
        }

        LinearLayout kolom = new LinearLayout(this);
        kolom.setOrientation(LinearLayout.VERTICAL);
        kolom.addView(teks(lokasi, 14, WARNA_TEKS, false));
        if (!keterangan.isEmpty()) {
            kolom.addView(teks(keterangan, 12, WARNA_TEKS_MUTED, false));
        }
        baris.addView(kolom, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView ukuran = teks(Cleaner.ukuran(it.ukuranKb), 13, WARNA_TEKS_SEKUNDER, false);
        LinearLayout.LayoutParams parameterUkuran = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parameterUkuran.leftMargin = dp(8);
        baris.addView(ukuran, parameterUkuran);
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
        long totalDipilih = 0;
        int n = 0;
        for (Cleaner.Item it : daftar) {
            totalSemua += it.ukuranKb;
            if (it.dipilih) {
                n++;
                totalDipilih += it.ukuranKb;
            }
        }
        totalBesar.setText(daftar.isEmpty() ? "—" : Cleaner.ukuran(totalSemua));
        totalKeterangan.setText(daftar.isEmpty()
                ? "Belum dipindai"
                : "dari " + daftar.size() + " item, " + n + " dipilih");
        teksDipilih.setText(n + " item dipilih · " + Cleaner.ukuran(totalDipilih));
        tombolHapus.setEnabled(n > 0);
        tombolHapus.setAlpha(n > 0 ? 1f : 0.4f);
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
        for (Cleaner.Item it : daftar) {
            if (it.dipilih) {
                n++;
                total += it.ukuranKb;
                if (it.jenis == Cleaner.JENIS_SISA) adaSisa = true;
                if (it.jenis == Cleaner.JENIS_LOST_DIR) adaLost = true;
            }
        }

        String pesan = "Perkiraan ruang yang dibebaskan: " + Cleaner.ukuran(total) + ".\n\n"
                + "Penghapusan tidak bisa dibatalkan.";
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

        tombolPindai.setEnabled(false);
        tombolPilihSemua.setEnabled(false);
        tombolHapus.setEnabled(false);
        status.setText("Menghapus...");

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
        tombolPindai.setEnabled(true);
        // Daftar dan pilihan tetap ada, jadi tombol Hapus dan Pilih semua aman dihidupkan lagi sesuai isinya.
        tombolPilihSemua.setEnabled(!daftar.isEmpty());
        perbaruiRingkasan();
        status.setText(pesan + ". Pastikan HP sudah root dan aplikasi ini diizinkan di pengelola root.");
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

    private TextView teks(String isi, int sp, int warna, boolean tebal) {
        TextView t = new TextView(this);
        t.setText(isi);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(warna);
        if (tebal) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private TextView chip() {
        TextView c = teks("", 12, WARNA_TEKS_SEKUNDER, false);
        c.setGravity(Gravity.CENTER);
        c.setSingleLine(true);
        c.setEllipsize(TextUtils.TruncateAt.END);
        c.setPadding(dp(6), dp(6), dp(6), dp(6));
        c.setBackground(latar(0, WARNA_GARIS, 8));
        return c;
    }

    private LinearLayout.LayoutParams parameterChip() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(4), 0, dp(4), 0);
        return p;
    }

    private Button tombol(String isi, int isiLatar, int garis, int warnaTeks) {
        Button b = new Button(this);
        b.setText(isi);
        b.setAllCaps(false);
        b.setTextColor(warnaTeks);
        b.setBackground(latar(isiLatar, garis, 8));
        return b;
    }

    private GradientDrawable latar(int isi, int garis, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(isi);
        d.setCornerRadius(dp(radiusDp));
        if (garis != 0) d.setStroke(dp(1), garis);
        return d;
    }

    private LinearLayout.LayoutParams lp(int atas) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = atas;
        return p;
    }

    private int dp(int nilai) {
        return Math.round(nilai * getResources().getDisplayMetrics().density);
    }
}

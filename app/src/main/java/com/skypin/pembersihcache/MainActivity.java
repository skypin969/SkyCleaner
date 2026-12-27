package com.skypin.pembersihcache;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private final Handler utama = new Handler(Looper.getMainLooper());
    private final List<Cleaner.Item> daftar = new ArrayList<>();

    private LinearLayout wadahDaftar;
    private TextView status;
    private Button tombolPindai;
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

        TextView judul = new TextView(this);
        judul.setText("Pembersih Cache (Root)");
        judul.setTextSize(22);
        akar.addView(judul);

        status = new TextView(this);
        status.setText("Tekan Pindai untuk melihat apa saja yang bisa dibersihkan.");
        akar.addView(status);

        LinearLayout baris = new LinearLayout(this);
        baris.setOrientation(LinearLayout.HORIZONTAL);

        tombolPindai = new Button(this);
        tombolPindai.setText("Pindai");
        tombolPindai.setOnClickListener(v -> pindai());
        baris.addView(tombolPindai);

        tombolHapus = new Button(this);
        tombolHapus.setText("Hapus yang dipilih");
        tombolHapus.setEnabled(false);
        tombolHapus.setOnClickListener(v -> konfirmasiHapus());
        baris.addView(tombolHapus);

        akar.addView(baris);

        ScrollView gulir = new ScrollView(this);
        wadahDaftar = new LinearLayout(this);
        wadahDaftar.setOrientation(LinearLayout.VERTICAL);
        gulir.addView(wadahDaftar);
        akar.addView(gulir, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(akar);
    }

    private void pindai() {
        tombolPindai.setEnabled(false);
        tombolHapus.setEnabled(false);
        status.setText("Memindai... mohon tunggu. Saat pertama kali, HP akan meminta izin root.");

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
        wadahDaftar.removeAllViews();

        if (hasil.isEmpty()) {
            status.setText("Tidak ada yang perlu dibersihkan, atau izin root belum diberikan.");
            tombolHapus.setEnabled(false);
            return;
        }

        for (Cleaner.Item it : daftar) {
            CheckBox kotak = new CheckBox(this);
            kotak.setText(it.judul() + "\n" + it.path + "\n" + Cleaner.ukuran(it.ukuranKb));
            kotak.setChecked(it.dipilih);
            kotak.setOnCheckedChangeListener((tombolKotak, dicentang) -> {
                it.dipilih = dicentang;
                perbaruiRingkasan();
            });
            wadahDaftar.addView(kotak);
        }
        perbaruiRingkasan();
    }

    private void perbaruiRingkasan() {
        int n = 0;
        long total = 0;
        for (Cleaner.Item it : daftar) {
            if (it.dipilih) {
                n++;
                total += it.ukuranKb;
            }
        }
        status.setText("Dipilih " + n + " item, perkiraan " + Cleaner.ukuran(total) + " akan dibebaskan.");
        tombolHapus.setEnabled(n > 0);
    }

    private void konfirmasiHapus() {
        int n = 0;
        long total = 0;
        for (Cleaner.Item it : daftar) {
            if (it.dipilih) {
                n++;
                total += it.ukuranKb;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Hapus " + n + " item?")
                .setMessage("Perkiraan ruang yang dibebaskan: " + Cleaner.ukuran(total) + ".\n\n"
                        + "Yang dihapus hanya isi cache, file sampah, dan sisa aplikasi yang Anda centang. "
                        + "Penghapusan tidak bisa dibatalkan.")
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
        status.setText(pesan + ". Pastikan HP sudah root dan aplikasi ini diizinkan di pengelola root.");
    }

    private int dp(int nilai) {
        return Math.round(nilai * getResources().getDisplayMetrics().density);
    }
}

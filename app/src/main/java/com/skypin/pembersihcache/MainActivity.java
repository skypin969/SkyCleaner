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
    private final List<CheckBox> kotakCentang = new ArrayList<>();

    private LinearLayout wadahDaftar;
    private TextView status;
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

        TextView judul = new TextView(this);
        judul.setText("Pembersih Cache (Root)");
        judul.setTextSize(22);
        akar.addView(judul);

        status = new TextView(this);
        status.setText("Tekan Pindai untuk melihat apa saja yang bisa dibersihkan.");
        akar.addView(status);

        LinearLayout baris1 = new LinearLayout(this);
        baris1.setOrientation(LinearLayout.HORIZONTAL);

        tombolPindai = new Button(this);
        tombolPindai.setText("Pindai");
        tombolPindai.setOnClickListener(v -> pindai());
        baris1.addView(tombolPindai);

        tombolPilihSemua = new Button(this);
        tombolPilihSemua.setText("Pilih semua aman");
        tombolPilihSemua.setEnabled(false);
        tombolPilihSemua.setOnClickListener(v -> pilihSemuaAman());
        baris1.addView(tombolPilihSemua);

        akar.addView(baris1);

        LinearLayout baris2 = new LinearLayout(this);
        baris2.setOrientation(LinearLayout.HORIZONTAL);

        tombolHapus = new Button(this);
        tombolHapus.setText("Hapus yang dipilih");
        tombolHapus.setEnabled(false);
        tombolHapus.setOnClickListener(v -> konfirmasiHapus());
        baris2.addView(tombolHapus);

        akar.addView(baris2);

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
        tombolPilihSemua.setEnabled(false);
        tombolHapus.setEnabled(false);
        // Daftar lama dikosongkan dulu, supaya tidak terlihat seolah belum ada yang berubah.
        daftar.clear();
        kotakCentang.clear();
        wadahDaftar.removeAllViews();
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
        kotakCentang.clear();
        wadahDaftar.removeAllViews();

        if (hasil.isEmpty()) {
            status.setText("Tidak ada yang perlu dibersihkan, atau izin root belum diberikan.");
            tombolPilihSemua.setEnabled(false);
            tombolHapus.setEnabled(false);
            return;
        }

        for (Cleaner.Item it : daftar) {
            CheckBox kotak = new CheckBox(this);
            // Folder kosong menampilkan nama foldernya, supaya jelas folder mana yang akan dihapus.
            String lokasi = it.jenis == Cleaner.JENIS_FOLDER_KOSONG ? it.rincianFolder() : it.path;
            String teks = it.judul() + "\n" + lokasi + "\n" + Cleaner.ukuran(it.ukuranKb);
            if (it.jumlahFile > 0 && !it.adalahKosong()) {
                teks += " · " + it.jumlahFile + " file";
            }
            kotak.setText(teks);
            kotak.setChecked(it.dipilih);
            kotak.setOnCheckedChangeListener((tombolKotak, dicentang) -> {
                it.dipilih = dicentang;
                perbaruiRingkasan();
            });
            kotakCentang.add(kotak);
            wadahDaftar.addView(kotak);
        }
        tombolPilihSemua.setEnabled(true);
        perbaruiRingkasan();
    }

    /** Centang semua item, kecuali sisa aplikasi (karena bisa berisi data game atau save). */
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
        status.setText(pesan + ". Pastikan HP sudah root dan aplikasi ini diizinkan di pengelola root.");
    }

    private int dp(int nilai) {
        return Math.round(nilai * getResources().getDisplayMetrics().density);
    }
}

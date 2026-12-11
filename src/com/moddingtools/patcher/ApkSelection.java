package com.moddingtools.patcher;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Model pilihan APK Extractor v4.5 — Java murni, tanpa Android
 * (pola PressModel v4.1 / EffectOverlayModel v4.4): SEMUA keputusan
 * pilihan pindah ke sini supaya bisa disimulasikan di host.
 *
 * Latar (laporan user 2026-12-11, terbukti di HP + screenshot):
 * ketuk baris aplikasi TIDAK memilih apa-apa — teks tetap "0 Dipilih",
 * tombol Extract tetap nonaktif. Tapi "Pilih Semua" di menu titik tiga
 * BERFUNGSI (screenshot: "374 dipilih", tombol EXTRACT (374) aktif
 * biru). Diagnosis dari kode: ApkAppAdapter.getView() memanggil
 * row.setClickable(true) — baris yang clickable menelan sentuhan
 * sendiri sehingga ListView.setOnItemClickListener (yang mengubah
 * apkSelected + memanggil updateApkExtractButton) TIDAK PERNAH
 * terpanggil. Perbaikan v4.5 ada di MainActivity (hapus
 * row.setClickable(true)); class ini hanya memegang state-nya.
 *
 * Aturan:
 * - toggle(pkg): ketuk baris — tambah bila belum dipilih, batalkan
 *   bila sudah dipilih; mengembalikan keadaan baru (true = terpilih).
 *   null/kosong diabaikan.
 * - selectAll(pkgs): "Pilih Semua" — semua package di daftar tampil
 *   ikut terpilih (pilihan di tab lain TIDAK hilang).
 * - deselectAll(): "Hapus Semua" — semua pilihan batal (dipakai juga
 *   saat reset sesudah install berhasil).
 * - Mode pilih (menu "Pilih"): hanya penanda visual — baris menampilkan
 *   kotak centang "☐" bila belum dipilih (checkMark), + petunjuk di
 *   tvApkStatus (MainActivity). Keluar dari mode pilih TIDAK menghapus
 *   pilihan yang sudah dibuat; ketuk baris tetap mengubah pilihan di
 *   dalam maupun di luar mode pilih.
 * - checkMark(pkg): "✓" bila terpilih; "☐" bila mode pilih nyala tapi
 *   belum terpilih; "" bila tidak terpilih dan mode pilih mati.
 */
public final class ApkSelection {

    private final Set<String> selected = new HashSet<String>();
    private boolean selectMode;

    /** Ketuk baris: tambah/batalkan pilihan; kembalikan keadaan baru. */
    public boolean toggle(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        if (selected.contains(pkg)) {
            selected.remove(pkg);
            return false;
        }
        selected.add(pkg);
        return true;
    }

    /** "Pilih Semua": semua package yang diberikan ikut terpilih. */
    public void selectAll(Collection<String> pkgs) {
        if (pkgs == null) return;
        for (String pkg : pkgs) {
            if (pkg != null && !pkg.isEmpty()) selected.add(pkg);
        }
    }

    /** "Hapus Semua": batalkan semua pilihan. */
    public void deselectAll() {
        selected.clear();
    }

    public boolean isSelected(String pkg) {
        return pkg != null && selected.contains(pkg);
    }

    public int count() {
        return selected.size();
    }

    public boolean isEmpty() {
        return selected.isEmpty();
    }

    /** Mode pilih nyala/mati (menu "Pilih" — hanya penanda visual). */
    public void setSelectMode(boolean on) {
        selectMode = on;
    }

    public boolean isSelectMode() {
        return selectMode;
    }

    /** Tanda di baris: "✓" terpilih; "☐" mode pilih + belum dipilih; "" bila tidak. */
    public String checkMark(String pkg) {
        if (isSelected(pkg)) return "\u2713";
        if (selectMode) return "\u2610";
        return "";
    }
}

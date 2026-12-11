package com.moddingtools.patcher;

/**
 * Model murni tombol scroll melayang (v4.8 tombol ↑, v4.10 tambah tombol ↓)
 * — logika tampil/sembunyi tombol ↑/↓ melayang, TANPA Android view, supaya
 * bisa disimulasikan di host (pola PressModel v4.1 / EffectOverlayModel v4.4
 * / ApkSelection v4.5).
 *
 * Aturan tombol ↑: muncul HANYA bila layar aktif sudah digeser ke bawah
 * (ScrollView.getScrollY() melewati ambang, atau ListView tidak lagi di
 * baris pertama) DAN drawer sedang tidak terbuka. Ketuk tombol -> kembali
 * ke atas secara INSTANT (scrollTo(0,0) / setSelection(0), bukan smooth).
 *
 * Aturan tombol ↓ (v4.10): muncul HANYA bila layar aktif BELUM di paling
 * bawah (ScrollView.getScrollY() < geser maksimum, atau ListView belum
 * menampilkan baris terakhir) DAN drawer sedang tidak terbuka. Ketuk tombol
 * -> langsung INSTANT ke paling bawah (scrollTo(0, maxScrollY) /
 * setSelection(count-1), bukan smooth). Di tengah layar keduanya muncul;
 * di paling atas hanya ↓; di paling bawah hanya ↑.
 */
public final class ScrollTopModel {

    /** Ambang geser sebelum tombol ↑ muncul (dp). */
    public static final int THRESHOLD_DP = 120;

    public static int thresholdPx(float density) {
        return (int) (THRESHOLD_DP * density + 0.5f);
    }

    /** Layar ScrollView: tombol ↑ tampil bila scrollY melewati ambang. */
    public static boolean shouldShowScrollView(int scrollY, int thresholdPx,
            boolean drawerOpen) {
        return !drawerOpen && scrollY > thresholdPx;
    }

    /** Layar ListView (APK Extractor): tombol ↑ tampil bila tidak di baris
     *  pertama, atau baris pertama sudah terpotong ke atas (top < 0). */
    public static boolean shouldShowListView(int firstVisiblePosition,
            int firstChildTop, boolean drawerOpen) {
        return !drawerOpen
                && (firstVisiblePosition > 0 || firstChildTop < 0);
    }

    /** Layar ScrollView: tombol ↓ tampil bila BELUM di paling bawah —
     *  scrollY masih di bawah geser maksimum (tinggi isi - tinggi layar).
     *  Bila isi tidak melebihi layar (maxScrollY <= 0), tombol ↓ tidak
     *  pernah tampil. */
    public static boolean shouldShowBottomScrollView(int scrollY,
            int maxScrollY, boolean drawerOpen) {
        return !drawerOpen && maxScrollY > 0 && scrollY < maxScrollY;
    }

    /** Layar ListView (APK Extractor): tombol ↓ tampil bila baris terakhir
     *  belum terlihat (lastVisiblePosition < count - 1). Daftar kosong
     *  (count <= 0) tidak pernah menampilkan tombol ↓. */
    public static boolean shouldShowBottomListView(int lastVisiblePosition,
            int totalCount, boolean drawerOpen) {
        return !drawerOpen && totalCount > 0
                && lastVisiblePosition < totalCount - 1;
    }

    private ScrollTopModel() {}
}

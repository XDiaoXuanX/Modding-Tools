package com.moddingtools.patcher;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * v4.16: layanan Aksesibilitas menu Power.
 *
 * Satu-satunya tugasnya: memunculkan dialog power SISTEM
 * (Hidupkan ulang / Matikan / Darurat) lewat
 * performGlobalAction(GLOBAL_ACTION_POWER_DIALOG) saat user menekan
 * tombol "Tampilkan Menu Power" — tanpa menekan tombol power fisik.
 *
 * Layanan ini TIDAK membaca isi layar (canRetrieveWindowContent=false
 * di res/xml/power_accessibility_service.xml) dan tidak bereaksi
 * terhadap event apa pun. Aplikasi biasa tidak bisa me-restart atau
 * mematikan HP sendiri (butuh izin sistem/root); dialog yang muncul
 * adalah dialog milik sistem dan pilihan di dalamnya tetap ditekan
 * user sendiri.
 *
 * Diinstansiasi sistem dari nama class (manifest) — WAJIB di-keep di
 * proguard-rules.pro supaya R8 tidak mengganti namanya. Instance
 * aktif disimpan statis supaya MainActivity bisa memanggilnya;
 * dibersihkan saat layanan dihancurkan/diputus.
 */
public class PowerAccessibilityService extends AccessibilityService {

    private static volatile PowerAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Sengaja kosong: layanan ini hanya untuk aksi global power.
    }

    @Override
    public void onInterrupt() {
        // Tidak ada umpan balik yang perlu dihentikan.
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (instance == this) instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    /** Apakah instance layanan sedang terhubung (siap menerima aksi)? */
    public static boolean isConnected() {
        return instance != null;
    }

    /**
     * Munculkan dialog power sistem. Mengembalikan false bila layanan
     * belum terhubung atau sistem menolak aksi — pemanggil menampilkan
     * pesan gagal, bukan mengarang keberhasilan.
     */
    public static boolean showPowerDialog() {
        PowerAccessibilityService s = instance;
        if (s == null) return false;
        try {
            return s.performGlobalAction(PowerMenu.ACTION_POWER_DIALOG);
        } catch (Exception e) {
            return false;
        }
    }
}

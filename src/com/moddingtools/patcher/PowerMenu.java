package com.moddingtools.patcher;

/**
 * v4.16: logika murni menu Power — tanpa Android API supaya bisa
 * disimulasikan di host (PowerMenuTest). MainActivity +
 * PowerAccessibilityService hanya memanggilnya.
 *
 * Batas jujur: aplikasi biasa TIDAK bisa me-restart/mematikan HP
 * sendiri (butuh izin sistem/root). Yang bisa dilakukan layanan
 * Aksesibilitas adalah memunculkan dialog power MILIK SISTEM lewat
 * performGlobalAction(GLOBAL_ACTION_POWER_DIALOG) — pilihan
 * Hidupkan ulang / Matikan tetap ditekan user di dialog itu.
 */
public final class PowerMenu {

    private PowerMenu() {}

    /** Package aplikasi ini (harus sama dengan AndroidManifest). */
    public static final String PACKAGE_NAME = "com.moddingtools.patcher";

    /** Class layanan Aksesibilitas (diinstansiasi sistem dari nama ini). */
    public static final String SERVICE_CLASS =
            "com.moddingtools.patcher.PowerAccessibilityService";

    /** Komponen layanan bentuk pipih (flattened) seperti disimpan sistem
     *  di Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES. */
    public static final String SERVICE_COMPONENT =
            PACKAGE_NAME + "/" + SERVICE_CLASS;

    /** AccessibilityService.GLOBAL_ACTION_POWER_DIALOG (API 21+). */
    public static final int ACTION_POWER_DIALOG = 6;

    /**
     * Apakah layanan kita termasuk daftar layanan Aksesibilitas yang
     * diaktifkan user? Nilai setting sistem adalah daftar komponen
     * pipih dipisah ':'; tiap komponen bisa bentuk penuh
     * "pkg/pkg.Class" atau bentuk pendek "pkg/.Class". Null/kosong =
     * tidak ada layanan aktif.
     */
    public static boolean isServiceEnabled(String enabledServicesSetting) {
        return isServiceEnabled(enabledServicesSetting, PACKAGE_NAME, SERVICE_CLASS);
    }

    public static boolean isServiceEnabled(String enabledServicesSetting,
                                           String packageName, String className) {
        if (enabledServicesSetting == null || packageName == null || className == null) {
            return false;
        }
        String full = packageName + "/" + className;
        String shortForm = null;
        if (className.startsWith(packageName + ".")) {
            shortForm = packageName + "/" + className.substring(packageName.length());
        }
        for (String part : enabledServicesSetting.split(":")) {
            String c = part.trim();
            if (c.equals(full) || (shortForm != null && c.equals(shortForm))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tombol "Tampilkan Menu Power" hanya aktif bila layanan sudah
     * diaktifkan di Pengaturan DAN instance layanan sudah terhubung
     * (onServiceConnected sudah jalan) — tanpa instance, tidak ada
     * yang bisa memanggil performGlobalAction.
     */
    public static boolean canShowPower(boolean serviceEnabled, boolean serviceConnected) {
        return serviceEnabled && serviceConnected;
    }
}

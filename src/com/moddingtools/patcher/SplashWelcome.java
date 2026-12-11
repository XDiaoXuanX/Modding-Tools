package com.moddingtools.patcher;

/**
 * v4.28: logika murni Splash + Login nama pengguna + sambutan suara.
 * Tanpa dependensi Android supaya bisa diuji di host (SplashWelcomeTest).
 *
 * Aturan Fun 2026-12-11 21:23 + 21:29 WIB:
 *  - Splash tampil tiap aplikasi dibuka (loading bar air + hewan berjalan).
 *  - Halaman Login (hanya Nama Pengguna) HANYA muncul bila nama
 *    penyambutan / kata sambutan belum terisi. Bila sudah terisi,
 *    Login tidak dimunculkan lagi: Splash -> Beranda langsung.
 *  - Nama penyambutan + kustom kata sambutan diedit di menu
 *    "Splash Setting" (drawer + Beranda), tersimpan di prefs.
 *  - Suara sambutan menyebut nama dengan kata sambutan custom;
 *    placeholder {nama} (atau {name}) diganti nama penyambutan.
 */
public final class SplashWelcome {

    /** Key prefs (app_prefs) nama penyambutan. */
    public static final String KEY_WELCOME_NAME = "splash_welcome_name";
    /** Key prefs (app_prefs) kustom kata sambutan. */
    public static final String KEY_WELCOME_PHRASE = "splash_welcome_phrase";

    /** Durasi animasi Splash (ms) — cukup untuk melihat hewan berjalan. */
    public static final long SPLASH_DURATION_MS = 2800L;

    private SplashWelcome() {
    }

    /** Trim aman-null. */
    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * Login hanya bila nama penyambutan ATAU kata sambutan masih kosong.
     * Keduanya terisi -> Splash langsung ke Beranda (tanpa Login).
     */
    public static boolean needsLogin(String name, String phrase) {
        return clean(name).isEmpty() || clean(phrase).isEmpty();
    }

    /** Progres Splash 0..100 dari waktu berjalan (clamp kedua ujung). */
    public static int progressPercent(long elapsedMs, long durationMs) {
        if (durationMs <= 0) return 100;
        if (elapsedMs <= 0) return 0;
        if (elapsedMs >= durationMs) return 100;
        return (int) (elapsedMs * 100L / durationMs);
    }

    /** Splash selesai bila progres mencapai 100%. */
    public static boolean isComplete(long elapsedMs, long durationMs) {
        return progressPercent(elapsedMs, durationMs) >= 100;
    }

    /**
     * Kata sambutan final yang diucapkan:
     *  - frasa custom kosong -> frasa bawaan (sudah terlokalisasi,
     *    boleh mengandung placeholder {nama}/{name});
     *  - frasa mengandung placeholder -> placeholder diganti nama;
     *  - frasa tanpa placeholder -> frasa + nama (dipisah koma,
     *    atau spasi bila frasa sudah diakhiri tanda baca . ! ?).
     * Nama kosong -> frasa saja (tanpa placeholder tersisa).
     */
    public static String formatWelcome(String phrase, String name, String defaultPhrase) {
        String n = clean(name);
        String p = clean(phrase);
        if (p.isEmpty()) p = clean(defaultPhrase);
        if (p.isEmpty()) return n;
        if (p.contains("{nama}") || p.contains("{name}")) {
            return p.replace("{nama}", n).replace("{name}", n).trim();
        }
        if (n.isEmpty()) return p;
        char last = p.charAt(p.length() - 1);
        if (last == '.' || last == '!' || last == '?') return p + " " + n;
        return p + ", " + n;
    }
}

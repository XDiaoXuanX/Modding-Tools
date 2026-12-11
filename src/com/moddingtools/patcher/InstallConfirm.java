package com.moddingtools.patcher;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Logika konfirmasi install PackageInstaller yang MURNI Java (tanpa API
 * Android) supaya bisa diuji di host — dipakai InstallReceiver.
 *
 * MASALAH v1.2 (terbukti di HP realme XT Android 10, screenshot user):
 * STATUS_PENDING_USER_ACTION diterima, tapi
 * intent.getParcelableExtra("android.content.pm.extra.INTENT") mengembalikan
 * null, dan receiver langsung menampilkan toast error "intent-nya kosong"
 * lalu berhenti — UI installer tidak pernah muncul, install menggantung.
 * Penyebab pasti di HP itu belum terbukti (bisa jadi OEM memakai kunci
 * lain, atau extra berbentuk PendingIntent, atau sistem tidak menyertakan
 * intent sama sekali). Karena itu v1.3 TIDAK PERNAH mentok di satu kunci:
 *
 *  1. Coba kunci-kunci ini berurutan: "android.content.pm.extra.INTENT"
 *     (PackageInstaller.EXTRA_INTENT, @hide), lalu
 *     "android.intent.extra.INTENT" (Intent.EXTRA_INTENT).
 *  2. Scan SEMUA extra: nilai apa pun yang berupa Intent / PendingIntent.
 *  3. Bila semua gagal -> fallback (lihat fallbackFor): APK tunggal dibuka
 *     lewat installer sistem (ModFileProvider); bundle TIDAK boleh dibuka
 *     lewat ACTION_VIEW satu file (akan menginstall base tanpa mod) —
 *     tampilkan pesan SAI.
 *
 * Cara pakai dari InstallReceiver (sisi Android): bangun peta tag dari
 * Bundle status — untuk tiap key, tag = "intent" bila nilainya instanceof
 * android.content.Intent, "pending" bila instanceof
 * android.app.PendingIntent, selainnya "other" — lalu panggil find(tags).
 * find() hanya membaca string tag, jadi test host bisa memakai peta tag
 * yang sama tanpa runtime Android.
 */
public final class InstallConfirm {

    /** PackageInstaller.EXTRA_INTENT (@hide — literal AOSP). */
    public static final String KEY_PM = "android.content.pm.extra.INTENT";
    /** Intent.EXTRA_INTENT. */
    public static final String KEY_GENERIC = "android.intent.extra.INTENT";

    public static final int KIND_NONE = 0;
    public static final int KIND_INTENT = 1;
    public static final int KIND_PENDING = 2;

    /** Fallback bila confirmation Intent tidak ditemukan sama sekali. */
    public static final int FALLBACK_NONE = 0;
    /** Buka installer sistem via ACTION_VIEW (hanya APK TUNGGAL). */
    public static final int FALLBACK_VIEW = 1;
    /** Tampilkan pesan install bundle lewat SAI (target adalah SPLIT/bundle). */
    public static final int FALLBACK_SAI = 2;

    private InstallConfirm() {}

    public static class Found {
        public final int kind;
        public final String key;
        public Found(int kind, String key) {
            this.kind = kind;
            this.key = key;
        }
        public boolean found() { return kind != KIND_NONE; }
    }

    /**
     * Cari confirmation Intent / PendingIntent dari peta tag extra.
     * Urutan: KEY_PM (intent, lalu pending) -> KEY_GENERIC (intent, lalu
     * pending) -> scan semua key (intent dulu, lalu pending).
     * Mengembalikan KIND_NONE bila tidak ada nilai intent/pending sama sekali.
     */
    public static Found find(Map<String, String> tags) {
        if (tags == null || tags.isEmpty()) return new Found(KIND_NONE, null);
        Found f;
        f = checkKey(tags, KEY_PM);
        if (f.found()) return f;
        f = checkKey(tags, KEY_GENERIC);
        if (f.found()) return f;
        // Scan semua extra: Intent dulu (prioritas), lalu PendingIntent.
        for (Map.Entry<String, String> e : tags.entrySet()) {
            if ("intent".equals(e.getValue())) return new Found(KIND_INTENT, e.getKey());
        }
        for (Map.Entry<String, String> e : tags.entrySet()) {
            if ("pending".equals(e.getValue())) return new Found(KIND_PENDING, e.getKey());
        }
        return new Found(KIND_NONE, null);
    }

    private static Found checkKey(Map<String, String> tags, String key) {
        String tag = tags.get(key);
        if ("intent".equals(tag)) return new Found(KIND_INTENT, key);
        if ("pending".equals(tag)) return new Found(KIND_PENDING, key);
        return new Found(KIND_NONE, null);
    }

    /**
     * Fallback bila confirmation Intent tidak ditemukan sama sekali.
     * Bundle (split) TIDAK BOLEH dibuka lewat ACTION_VIEW satu file —
     * itu akan menginstall base.apk asli tanpa mod. APK tunggal boleh.
     */
    public static int fallbackFor(boolean isBundle, boolean hasSingleApkFile) {
        if (isBundle) return FALLBACK_SAI;
        if (hasSingleApkFile) return FALLBACK_VIEW;
        return FALLBACK_NONE;
    }

    /** Pesan fallback untuk user (dipakai receiver + MainActivity). */
    public static String fallbackMessage(int fallback) {
        switch (fallback) {
            case FALLBACK_VIEW:
                return "Installer meminta konfirmasi — membuka installer sistem...";
            case FALLBACK_SAI:
                // v1.4: JANGAN sarankan "base.apk asli + file mod" begitu
                // saja — base asli (Play-signed) dan split mod
                // (self-signed) beda signature sehingga bundle ditolak
                // SAI/PackageInstaller. Yang benar: pakai base yang sudah
                // di-sign ulang (file *-base-resigned.apk di folder
                // Modding Tools, tersimpan saat tombol Install ditekan).
                return "Konfirmasi installer tidak bisa dibuka otomatis di HP ini. "
                        + "Tekan Install lagi, atau install bundle lewat SAI "
                        + "memakai base yang sudah di-sign ulang "
                        + "(file *-base-resigned.apk di folder Modding Tools) "
                        + "+ file mod ini — JANGAN pakai base.apk asli, "
                        + "signature-nya beda dengan split mod.";
            default:
                return "Installer meminta konfirmasi tapi tidak ada file APK yang bisa dibuka. "
                        + "Rebuild dulu, lalu tekan Install lagi.";
        }
    }

    /** Daftar nama key extra untuk diagnosis (disimpan ke SharedPreferences). */
    public static String describeKeys(Set<String> keys) {
        if (keys == null || keys.isEmpty()) return "(tidak ada extra)";
        TreeSet<String> sorted = new TreeSet<String>(keys);
        StringBuilder sb = new StringBuilder();
        for (String k : sorted) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(k);
        }
        return sb.toString();
    }
}

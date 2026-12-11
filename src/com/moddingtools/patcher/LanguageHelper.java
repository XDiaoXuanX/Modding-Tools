package com.moddingtools.patcher;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * v4.9: logika bahasa murni (tanpa Android) supaya bisa diuji di host.
 *
 * - Bahasa tersimpan: "id", "en", "ja", "fr", "jv", atau "auto"
 *   (Otomatis / Ikuti Sistem). "auto" (dan tidak ada pilihan tersimpan)
 *   -> deteksi bahasa sistem HP.
 * - v4.17: terjemahan lengkap Jepang (values-ja), Prancis (values-fr),
 *   Jawa (values-jv). Peta bahasa sistem: ja -> Jepang, fr -> Prancis,
 *   jv -> Jawa, id/in -> Indonesia, en -> English, bahasa lain -> English.
 * - Format tanggal build dari epoch ms dengan locale bahasa aktif, jadi
 *   nama bulan mengikuti bahasa yang dipilih ("Desember" id,
 *   "December" en, bulan Jepang/Prancis/Jawa di ja/fr/jv).
 */
public final class LanguageHelper {
    public static final String LANG_AUTO = "auto";
    public static final String LANG_ID = "id";
    public static final String LANG_EN = "en";
    public static final String LANG_JA = "ja";
    public static final String LANG_FR = "fr";
    public static final String LANG_JV = "jv";

    /** Semua kode bahasa yang didukung (tanpa "auto"), urutan menu Bahasa. */
    public static final String[] SUPPORTED = {LANG_ID, LANG_EN, LANG_JA, LANG_FR, LANG_JV};

    private LanguageHelper() {}

    /** true bila kode adalah bahasa yang didukung (id/en/ja/fr/jv). */
    public static boolean isSupported(String code) {
        if (code == null) return false;
        for (String s : SUPPORTED) if (s.equals(code)) return true;
        return false;
    }

    /** Petakan kode bahasa sistem (Locale.getDefault().getLanguage()) ke bahasa aplikasi. */
    public static String detectSystemLanguage(String sysLang) {
        if (sysLang == null) return LANG_EN;
        String s = sysLang.toLowerCase(Locale.US);
        if (s.equals("ja")) return LANG_JA;
        if (s.equals("fr")) return LANG_FR;
        if (s.equals("jv")) return LANG_JV;
        if (s.equals("id") || s.equals("in")) return LANG_ID;
        // "en" dan semua bahasa lain -> English.
        return LANG_EN;
    }

    /** Bahasa efektif: "auto"/null/kosong -> deteksi sistem; id/en/ja/fr/jv -> itu; lain -> "id". */
    public static String effectiveLanguage(String stored, String sysLang) {
        if (stored == null || stored.isEmpty() || stored.equals(LANG_AUTO)) {
            return detectSystemLanguage(sysLang);
        }
        if (isSupported(stored)) return stored;
        return LANG_ID;
    }

    /** Format tanggal build "d MMMM yyyy" (zona Asia/Jakarta) dengan locale bahasa aktif. */
    public static String formatBuildDate(long millis, String lang) {
        Locale loc = new Locale(lang == null || lang.isEmpty() ? "id" : lang);
        SimpleDateFormat df = new SimpleDateFormat("d MMMM yyyy", loc);
        df.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
        return df.format(new Date(millis));
    }

    /** Format waktu build "HH:mm WIB" (zona Asia/Jakarta) — "WIB" nama zona, sama di semua bahasa. */
    public static String formatBuildTime(long millis) {
        SimpleDateFormat tf = new SimpleDateFormat("HH:mm 'WIB'", new Locale("id"));
        tf.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
        return tf.format(new Date(millis));
    }
}

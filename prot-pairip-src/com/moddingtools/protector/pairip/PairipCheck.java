package com.moddingtools.protector.pairip;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import java.security.MessageDigest;

/**
 * Cek signature runtime untuk Protector mode Pairip (bagian 3, v3.0).
 *
 * BUKAN PairIP asli: PairIP adalah pembungkus Google Play yang hanya
 * dipasangkan Play saat aplikasi diterbitkan di Play Store — target
 * Protector disebar sebagai APK sideload, jadi tidak ada SDK/kunci
 * PairIP yang bisa dipasang. Yang dibangun di sini adalah padanannya
 * yang bisa dibuat sendiri: verifikasi sertifikat penanda APK saat
 * Activity utama target dibuka. Logika ini mengikuti SignatureCheck
 * v2.5 (cek signature aplikasi ini sendiri).
 *
 * Class ini dikompilasi SEKALI saat build aplikasi (build.sh langkah
 * 4e, javac + d8) dan disimpan sebagai asset pairip-stub.dex.
 * PairipInjector (di HP, saat Build) memuat class ini, MENGGANTI
 * placeholder EXPECTED_SHA256 di bawah dengan sidik jari SHA-256
 * sertifikat kunci signing protector, lalu menyuntikkannya ke dex
 * target dan memanggil check() di awal onCreate Activity launcher.
 *
 * Keputusan fail-open / fail-closed (sama seperti v2.5):
 * - Signature TERBUKTI beda -> fail-closed: Toast + RuntimeException,
 *   target berhenti sebelum gamenya jalan.
 * - Signature TIDAK BISA DIBACA (PackageManager melempar, info kosong)
 *   -> fail-open: catat di log, lanjutkan. Error baca adalah kondisi
 *   langka di perangkat sah, dan menolak jalan atas dasar error baca
 *   akan mengunci user yang sah keluar dari aplikasinya.
 *
 * BATAS JUJUR: cek client-side bisa dihapus analis serius yang
 * membongkar dex target (konstanta ada di dalam APK). Ini menghambat
 * bungkus-ulang kasual, BUKAN perlindungan mutlak. Sidik jari
 * sertifikat BUKAN rahasia (bersifat publik, sama seperti yang
 * ditampilkan `keytool -list -v`), hanya pembanding.
 */
public final class PairipCheck {
    /** Signature cocok dengan kunci signing protector — lanjutkan. */
    static final int OK = 0;
    /** Signature terbukti beda — tolak jalan. */
    static final int MISMATCH = 1;
    /** Signature tidak bisa dibaca — fail-open, lanjutkan. */
    static final int ERROR = 2;

    private static final String TAG = "PairipCheck";

    /**
     * Placeholder — DIGANTI saat Build oleh PairipInjector dengan sidik
     * jari SHA-256 (hex huruf besar, 64 karakter) sertifikat kunci
     * signing protector. Bila placeholder ini masih ada di APK hasil,
     * berarti injeksi gagal dan build HARUS dibatalkan (PairipInjector
     * menegaskan penggantian terjadi; jangan ubah nilai ini manual).
     */
    public static final String EXPECTED_SHA256 =
            "0000000000000000000000000000000000000000000000000000000000000000";

    /** Dipanggil di awal onCreate Activity launcher target. */
    public static void check(Context ctx) {
        int result = verify(ctx);
        if (result == MISMATCH) {
            showBlocked(ctx);
            throw new RuntimeException("Pairip: signature tidak dikenal");
        }
        // OK (0) atau ERROR (2, fail-open) -> lanjutkan aplikasi normal.
    }

    /** Normalisasi sidik jari: buang pemisah (":", spasi, "-"), huruf besar. */
    public static String normalize(String hex) {
        if (hex == null) return "";
        StringBuilder sb = new StringBuilder(hex.length());
        for (int i = 0; i < hex.length(); i++) {
            char c = hex.charAt(i);
            if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F')) {
                sb.append(Character.toUpperCase(c));
            }
        }
        return sb.toString();
    }

    /** True bila sidik jari (format apa pun) sama dengan sertifikat yang diharapkan. */
    public static boolean matches(String fingerprintHex) {
        if (fingerprintHex == null) return false;
        return EXPECTED_SHA256.equals(normalize(fingerprintHex));
    }

    /** SHA-256 (hex huruf besar, tanpa pemisah) dari byte sertifikat DER. */
    public static String sha256Hex(byte[] data) {
        if (data == null) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (int i = 0; i < d.length; i++) {
                sb.append(Character.forDigit((d[i] >> 4) & 0xF, 16));
                sb.append(Character.forDigit(d[i] & 0xF, 16));
            }
            return sb.toString().toUpperCase();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 tidak tersedia", e);
        }
    }

    /**
     * Verifikasi signature APK sendiri.
     * API 28+: GET_SIGNING_CERTIFICATES + SigningInfo (apkContentsSigners,
     * fallback ke signingCertificateHistory). API 24-27: GET_SIGNATURES.
     * @return OK / MISMATCH / ERROR (lihat konstanta di atas).
     */
    static int verify(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            String pkg = ctx.getPackageName();
            Signature[] sigs = null;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = (pi == null) ? null : pi.signingInfo;
                if (si == null) {
                    Log.w(TAG, "signingInfo kosong (ERROR, fail-open)");
                    return ERROR;
                }
                sigs = si.getApkContentsSigners();
                if (sigs == null || sigs.length == 0) {
                    sigs = si.getSigningCertificateHistory();
                }
            } else {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
                sigs = (pi == null) ? null : pi.signatures;
            }
            if (sigs == null || sigs.length == 0) {
                Log.w(TAG, "tidak ada signer terbaca (ERROR, fail-open)");
                return ERROR;
            }
            for (Signature s : sigs) {
                if (s == null) continue;
                if (matches(sha256Hex(s.toByteArray()))) return OK;
            }
            Log.w(TAG, "signature TIDAK COCOK dengan kunci protector (MISMATCH)");
            return MISMATCH;
        } catch (Throwable t) {
            // Fail-open untuk error baca (lihat javadoc class): hanya
            // signature yang TERBUKTI beda yang ditolak.
            Log.w(TAG, "cek signature gagal dibaca (ERROR, fail-open)", t);
            return ERROR;
        }
    }

    /** Pesan penolakan ke user (best-effort: Toast). */
    static void showBlocked(Context ctx) {
        try {
            Toast.makeText(ctx,
                    "Aplikasi ini sudah dimodifikasi / signature tidak dikenal — install ulang dari sumber resmi.",
                    Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Log.w(TAG, "toast penolakan gagal tampil", t);
        }
    }

    private PairipCheck() {}
}

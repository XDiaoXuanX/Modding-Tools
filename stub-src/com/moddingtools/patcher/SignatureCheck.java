package com.moddingtools.patcher;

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
 * Cek signature runtime (v2.5) — proteksi sendiri gaya PairIP.
 *
 * BUKAN PairIP asli: PairIP adalah pembungkus Google Play yang hanya
 * dipasangkan Play saat aplikasi diterbitkan di Play Store — aplikasi ini
 * disebar sebagai APK sideload, jadi tidak ada SDK/kunci PairIP yang bisa
 * dipasang. Yang dibangun di sini adalah padanannya yang bisa dibuat
 * sendiri: verifikasi sertifikat penanda aplikasi saat aplikasi dibuka.
 *
 * Dipanggil dari StubApplication.attachBaseContext SEBELUM DexBootstrap
 * mendekripsi/memuat dex asli: aplikasi hasil bungkus-ulang (ditandatangani
 * keystore lain) berhenti sebelum kode asli sempat jalan.
 *
 * Sidik jari di bawah adalah SHA-256 sertifikat keystore patcher — ini
 * BUKAN rahasia (sidik jari sertifikat bersifat publik, sama seperti yang
 * ditampilkan `keytool -list -v`), hanya pembanding.
 *
 * Keputusan fail-open / fail-closed (dicatat di PATCH_NOTES § v2.5):
 * - Signature TERBUKTI beda -> fail-closed: tolak jalan (Toast + crash
 *   terkendali dari attachBaseContext).
 * - Signature TIDAK BISA DIBACA (PackageManager melempar, info kosong) ->
 *   fail-open: catat di log, lanjutkan bootstrap normal. Alasannya: error
 *   baca adalah kondisi langka di perangkat sah, dan menolak jalan atas
 *   dasar error baca akan mengunci user yang sah keluar dari aplikasinya.
 *
 * BATAS JUJUR: cek client-side bisa dihapus analis serius yang membongkar
 * fake dex (kunci/konstanta ada di dalam APK). Ini menghambat bungkus-ulang
 * kasual, BUKAN perlindungan mutlak.
 */
public final class SignatureCheck {
    /** Signature cocok dengan keystore patcher — lanjutkan bootstrap. */
    static final int OK = 0;
    /** Signature terbukti beda — tolak jalan. */
    static final int MISMATCH = 1;
    /** Signature tidak bisa dibaca — fail-open, lanjutkan bootstrap. */
    static final int ERROR = 2;

    private static final String TAG = "SignatureCheck";

    /** SHA-256 sertifikat patcher.keystore (alias patcher), dari `keytool -list -v`. */
    public static final String EXPECTED_SHA256 =
            "3517D5C723363640D6A17A00355981F03A9A53CFC378A7042966355204FBD0F5";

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

    /** True bila sidik jari (format apa pun) sama dengan sertifikat patcher. */
    public static boolean matches(String fingerprintHex) {
        if (fingerprintHex == null) return false;
        return EXPECTED_SHA256.equals(normalize(fingerprintHex));
    }

    /** True bila SALAH SATU sidik jari cocok (multi-signer). */
    public static boolean matchesAny(String[] fingerprints) {
        if (fingerprints == null) return false;
        for (String fp : fingerprints) {
            if (matches(fp)) return true;
        }
        return false;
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
     * Verifikasi signature aplikasi sendiri.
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
            Log.w(TAG, "signature TIDAK COCOK dengan keystore patcher (MISMATCH)");
            return MISMATCH;
        } catch (Throwable t) {
            // Fail-open untuk error baca (lihat javadoc class): hanya signature
            // yang TERBUKTI beda yang ditolak.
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

    private SignatureCheck() {}
}

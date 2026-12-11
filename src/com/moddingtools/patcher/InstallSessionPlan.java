package com.moddingtools.patcher;

/**
 * Logika install yang MURNI Java (tanpa API Android) supaya bisa diuji di host.
 *
 * Dua hal yang diperbaiki di v1.2 (lihat MainActivity.doInstall):
 *  - Nama entry di session PackageInstaller HARUS berakhiran .apk
 *    ("base.apk" untuk APK tunggal; bundle split = "base.apk" + nama split asli).
 *  - Status install HARUS diformat jadi pesan yang bisa dibaca user
 *    (bukan diam) — dipakai InstallReceiver + MainActivity.onResume.
 *
 * Nilai status di bawah MENIRU android.content.pm.PackageInstaller
 * (diverifikasi dari android.jar API 34 via javap -constants):
 * STATUS_PENDING_USER_ACTION=-1, STATUS_SUCCESS=0, STATUS_FAILURE=1,
 * STATUS_FAILURE_BLOCKED=2, STATUS_FAILURE_ABORTED=3,
 * STATUS_FAILURE_INVALID=4, STATUS_FAILURE_CONFLICT=5,
 * STATUS_FAILURE_STORAGE=6, STATUS_FAILURE_INCOMPATIBLE=7,
 * STATUS_FAILURE_TIMEOUT=8.
 * (Jangan ditebak — urutannya tidak berurutan seperti dugaan awal.)
 */
public final class InstallSessionPlan {

    public static final int STATUS_PENDING_USER_ACTION = -1;
    public static final int STATUS_SUCCESS = 0;
    public static final int STATUS_FAILURE = 1;
    public static final int STATUS_FAILURE_BLOCKED = 2;
    public static final int STATUS_FAILURE_ABORTED = 3;
    public static final int STATUS_FAILURE_INVALID = 4;
    public static final int STATUS_FAILURE_CONFLICT = 5;
    public static final int STATUS_FAILURE_STORAGE = 6;
    public static final int STATUS_FAILURE_INCOMPATIBLE = 7;
    public static final int STATUS_FAILURE_TIMEOUT = 8;

    private InstallSessionPlan() {}

    /** APK tunggal: satu entry bernama "base.apk" (BUKAN "mod" tanpa akhiran). */
    public static String[] planSingle() {
        return new String[]{"base.apk"};
    }

    /** Bundle split: base.apk asli (sudah di-sign ulang) + file split mod. */
    public static String[] planSplit(String splitApkName) {
        return new String[]{"base.apk", splitApkName};
    }

    /** Apakah nama file ini terlihat seperti split APK (bukan APK tunggal)? */
    public static boolean isSplitApkName(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.startsWith("split_") || n.startsWith("split.")
                || n.contains("config.arm64") || n.contains("config.armeabi")
                || n.contains("config.x86");
    }

    public static String statusName(int status) {
        switch (status) {
            case STATUS_PENDING_USER_ACTION: return "PENDING_USER_ACTION";
            case STATUS_SUCCESS: return "SUCCESS";
            case STATUS_FAILURE: return "FAILURE";
            case STATUS_FAILURE_ABORTED: return "FAILURE_ABORTED";
            case STATUS_FAILURE_BLOCKED: return "FAILURE_BLOCKED";
            case STATUS_FAILURE_CONFLICT: return "FAILURE_CONFLICT";
            case STATUS_FAILURE_INCOMPATIBLE: return "FAILURE_INCOMPATIBLE";
            case STATUS_FAILURE_STORAGE: return "FAILURE_STORAGE";
            case STATUS_FAILURE_TIMEOUT: return "FAILURE_TIMEOUT";
            default: return "STATUS_" + status;
        }
    }

    /** Pesan yang TAMPIL ke user untuk sebuah status install + pesan sistem. */
    public static String formatStatus(int status, String message, String pkg) {
        String m = (message == null || message.length() == 0) ? "" : " — " + message;
        String p = (pkg == null || pkg.length() == 0) ? "" : " (" + pkg + ")";
        switch (status) {
            case STATUS_PENDING_USER_ACTION:
                return "Menunggu konfirmasi install..." + p;
            case STATUS_SUCCESS:
                return "Install BERHASIL" + p;
            case STATUS_FAILURE:
                return "Install GAGAL (FAILURE)" + p + m;
            case STATUS_FAILURE_ABORTED:
                return "Install GAGAL (dibatalkan)" + p + m;
            case STATUS_FAILURE_BLOCKED:
                return "Install GAGAL (diblokir sistem)" + p + m;
            case STATUS_FAILURE_CONFLICT:
                return "Install GAGAL (konflik: aplikasi sudah ada dengan signature berbeda — uninstall game asli dulu)" + p + m;
            case STATUS_FAILURE_INCOMPATIBLE:
                return "Install GAGAL (tidak kompatibel dengan perangkat ini)" + p + m;
            case STATUS_FAILURE_INVALID:
                return "Install GAGAL (APK tidak valid)" + p + m;
            case STATUS_FAILURE_STORAGE:
                return "Install GAGAL (penyimpanan tidak cukup)" + p + m;
            case STATUS_FAILURE_TIMEOUT:
                return "Install GAGAL (waktu habis/timeout)" + p + m;
            default:
                return "Install GAGAL (" + statusName(status) + ")" + p + m;
        }
    }
}

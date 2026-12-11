package com.moddingtools.patcher;

import java.io.File;

/**
 * Logika reset setelah install BERHASIL (v2.1) — MURNI Java (tanpa API
 * Android) supaya bisa diuji di host.
 *
 * Keputusan (permintaan user): setelah Install APK Mod BERHASIL, SEMUA
 * fitur kembali seperti semula (aplikasi baru dibuka), siap untuk target
 * baru. Reset HANYA saat status sukses — bila install GAGAL (FAILURE_* /
 * ABORTED / dll.), state DIPERTAHANKAN supaya user bisa tekan Install
 * lagi tanpa mengulang Ekstrak -> Patch -> Rebuild -> Sign -> Simpan.
 *
 * Nilai status MENIRU android.content.pm.PackageInstaller (sama seperti
 * InstallSessionPlan, diverifikasi dari android.jar API 34):
 * STATUS_SUCCESS = 0. Nilai lain: PENDING_USER_ACTION=-1, FAILURE=1,
 * BLOCKED=2, ABORTED=3, INVALID=4, CONFLICT=5, STORAGE=6,
 * INCOMPATIBLE=7, TIMEOUT=8.
 */
public final class InstallReset {

    /** Sama dengan PackageInstaller.STATUS_SUCCESS. */
    public static final int STATUS_SUCCESS = 0;

    private InstallReset() {}

    /** True HANYA bila install sukses — itulah satu-satunya pemicu reset. */
    public static boolean shouldReset(int status) {
        return status == STATUS_SUCCESS;
    }

    /**
     * Hapus ISI workDir (semua file + subfolder, mis. bundle/) dan
     * kembalikan jumlah file/direktori yang berhasil dihapus.
     * workDir sendiri TIDAK dihapus. File di LUAR workDir (file mod hasil
     * di folder Modding Tools, kunci signing di getFilesDir()/signing)
     * TIDAK PERNAH disentuh — pemanggil hanya boleh mengoper workDir.
     * Aman dipanggil dengan null / bukan direktori / tidak ada: return 0.
     */
    public static int clearWorkDir(File workDir) {
        if (workDir == null || !workDir.isDirectory()) return 0;
        File[] children = workDir.listFiles();
        if (children == null) return 0;
        int deleted = 0;
        for (File child : children) {
            deleted += deleteRecursively(child);
        }
        return deleted;
    }

    /** Hapus satu file/direktori (rekursif); return jumlah yang terhapus. */
    private static int deleteRecursively(File f) {
        if (f == null || !f.exists()) return 0;
        int count = 0;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File child : children) {
                    count += deleteRecursively(child);
                }
            }
        }
        if (f.delete()) count++;
        return count;
    }
}

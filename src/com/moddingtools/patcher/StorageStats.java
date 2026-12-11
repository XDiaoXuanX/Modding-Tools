package com.moddingtools.patcher;

import java.util.Locale;

/**
 * Statistik penyimpanan untuk kartu "Pilih Penyimpanan" Mode Smob
 * Protect (v4.11) — meniru kartu "Choose Storage" Smob asli
 * ("Internal Storage (108GiB)" + bar pemakaian + "5GiB free").
 *
 * Class ini murni Java (tanpa API Android) supaya bisa diuji di host:
 * nilai total/kosong diisi pemanggil dari android.os.StatFs,
 * daftar volume diisi dari getExternalFilesDirs().
 */
public final class StorageStats {

    public static final long KIB = 1024L;
    public static final long MIB = 1024L * 1024L;
    public static final long GIB = 1024L * 1024L * 1024L;

    private StorageStats() {}

    /** Satu lokasi penyimpanan (internal / eksternal / USB). */
    public static final class Volume {
        /** Label tampil ("Penyimpanan Internal", ...). */
        public String label;
        /** Akar volume ("/storage/emulated/0", "/storage/XXXX-XXXX"). */
        public String rootPath;
        public long totalBytes;
        public long freeBytes;

        public long usedBytes() {
            long u = totalBytes - freeBytes;
            return u < 0 ? 0 : u;
        }

        /** Persen terpakai 0..100 (0 bila total tidak diketahui). */
        public int usedPercent() {
            if (totalBytes <= 0) return 0;
            int p = (int) (usedBytes() * 100 / totalBytes);
            if (p < 0) return 0;
            if (p > 100) return 100;
            return p;
        }
    }

    public static Volume of(String label, String rootPath, long totalBytes, long freeBytes) {
        Volume v = new Volume();
        v.label = label;
        v.rootPath = rootPath;
        v.totalBytes = totalBytes < 0 ? 0 : totalBytes;
        v.freeBytes = freeBytes < 0 ? 0 : freeBytes;
        if (v.freeBytes > v.totalBytes) v.freeBytes = v.totalBytes;
        return v;
    }

    /**
     * Format ukuran seperti Smob asli: "108GiB", "5GiB", "512MiB",
     * "900KiB", "123B". Satuan terbesar yang nilainya &gt;= 1, pecahan
     * maksimal 1 desimal (dihilangkan bila bulat).
     */
    public static String formatSize(long bytes) {
        if (bytes < 0) bytes = 0;
        if (bytes >= GIB) return fmt(bytes, GIB, "GiB");
        if (bytes >= MIB) return fmt(bytes, MIB, "MiB");
        if (bytes >= KIB) return fmt(bytes, KIB, "KiB");
        return bytes + "B";
    }

    private static String fmt(long bytes, long unit, String suffix) {
        double v = (double) bytes / (double) unit;
        if (v == Math.floor(v)) return String.format(Locale.US, "%d%s", (long) v, suffix);
        return String.format(Locale.US, "%.1f%s", v, suffix);
    }

    /**
     * Akar volume dari path app-specific getExternalFilesDirs(), mis.
     * "/storage/XXXX-XXXX/Android/data/com.x/files" -> "/storage/XXXX-XXXX";
     * "/storage/emulated/0/Android/data/..." -> "/storage/emulated/0".
     * Bila tidak mengandung "/Android/data/", kembalikan path apa adanya.
     */
    public static String volumeRoot(String appFilesPath) {
        if (appFilesPath == null) return null;
        int i = appFilesPath.indexOf("/Android/data/");
        if (i > 0) return appFilesPath.substring(0, i);
        return appFilesPath;
    }

    /** true bila path volume terlihat seperti penyimpanan USB (OTG). */
    public static boolean isUsbPath(String path) {
        return path != null && path.toLowerCase(Locale.US).contains("usb");
    }

    /**
     * true bila dua path menunjuk volume yang sama (bandingkan setelah
     * volumeRoot — dipakai untuk menandai pilihan tersimpan).
     */
    public static boolean sameVolume(String a, String b) {
        if (a == null || b == null) return false;
        String ra = volumeRoot(a);
        String rb = volumeRoot(b);
        return ra != null && ra.equals(rb);
    }
}

package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Pemulihan file kerja (v1.4) — Java murni, bisa diuji di host.
 *
 * Latar: file kerja aplikasi (bundle APK, .so, hasil patch) v1.0–v1.3
 * disimpan di getCacheDir()/il2cpp-work. Sistem Android BOLEH menghapus
 * isi getCacheDir() kapan saja (cache eviction saat storage menipis /
 * aplikasi di-background / update) — sementara field in-memory
 * MainActivity (soSourceApk, patchedSoFile, ...) tetap menunjuk ke path
 * yang sudah tidak ada. Akibatnya Ekstrak + Preview Patch bisa sukses,
 * lalu Rebuild gagal dengan FileNotFoundException mentah
 * "/data/user/0/.../bundle/split_config.arm64_v8a.apk (No such file
 * or directory)" (terbukti di HP realme XT, 2026-12-11).
 *
 * Kelas ini memusatkan tiga hal supaya MainActivity tidak mengulang
 * logika yang sama di banyak tempat:
 *  (1) isUsable() — pemeriksaan keberadaan file sebelum dipakai;
 *  (2) extractInnerApks() + resolveBundleLayout() — ekstraksi bundle
 *      yang bisa dipanggil ulang untuk PEMULIHAN (bukan hanya saat
 *      Ekstrak pertama kali);
 *  (3) missingFileMessage() — pesan gagal yang JELAS (nama file +
 *      langkah yang harus diulang), bukan path mentah /data/user/0/...;
 *  (4) migrateWorkDir() — pindah file kerja lama dari cache ke files dir.
 */
public final class WorkFileRecovery {

    private WorkFileRecovery() {}

    /** File layak dipakai: tidak null, benar-benar file, dan tidak kosong. */
    public static boolean isUsable(File f) {
        return f != null && f.isFile() && f.length() > 0;
    }

    /**
     * Ekstrak semua inner APK (.apk) dari file bundle (.apks/.xapk)
     * ke bundleDir. Setiap file yang ditulis DIVERIFIKASI (ada +
     * length > 0); bila gagal tulis, throw dengan pesan jelas.
     * Return daftar inner APK yang berhasil ditulis.
     */
    public static List<File> extractInnerApks(File bundleFile, File bundleDir)
            throws IOException {
        if (!isUsable(bundleFile)) {
            throw new IOException("File bundle tidak ditemukan: "
                    + (bundleFile == null ? "-" : bundleFile.getName()));
        }
        if (bundleDir == null) throw new IOException("Folder bundle tidak diketahui");
        bundleDir.mkdirs();
        List<File> out = new ArrayList<File>();
        ZipFile zf = new ZipFile(bundleFile);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (!ze.getName().toLowerCase().endsWith(".apk")) continue;
                File f = new File(bundleDir, new File(ze.getName()).getName());
                InputStream in = zf.getInputStream(ze);
                try {
                    FileOutputStream os = new FileOutputStream(f);
                    try { ZipUtil.copyStream(in, os); } finally { os.close(); }
                } finally { in.close(); }
                if (!isUsable(f)) {
                    throw new IOException("Gagal menulis " + f.getName()
                            + " ke folder kerja");
                }
                out.add(f);
            }
        } finally { zf.close(); }
        if (out.isEmpty()) {
            throw new IOException("Tidak ada .apk di dalam bundle");
        }
        return out;
    }

    /** Hasil pemetaan bundle: APK mana sumber .so, mana base, dll. */
    public static class BundleLayout {
        /** APK yang akan dipakai sebagai target utama (base.apk bila ada). */
        public File targetApk;
        /** APK yang berisi libil2cpp.so (bisa split). */
        public File soSourceApk;
        /** base.apk ASLI dari bundle (untuk install split sebagai bundle). */
        public File bundleBaseApk;
        /** Nama split asli, mis. split_config.arm64_v8a.apk. */
        public String splitApkName;
        /** Entry .so yang dipakai, mis. lib/arm64-v8a/libil2cpp.so. */
        public String soEntryName;
        /** Entry metadata yang dipakai. */
        public String metadataEntryName;
        /** APK yang berisi global-metadata.dat (bisa berbeda dari soSourceApk). */
        public File metaSourceApk;
        /** .so berasal dari split .apks. */
        public boolean targetIsSplitSo;
        /** Satu file split dipilih sendirian (bukan bundle) — tidak ada base. */
        public boolean targetIsLoneSplit;
    }

    /**
     * Cari libil2cpp.so + global-metadata.dat di semua inner APK dan
     * tentukan layout bundle. Logika ini SAMA dengan yang dipakai
     * doExtract() — dipusatkan di sini supaya doRebuild() bisa
     * memulihkan layout yang sama saat file bundle hilang.
     * Throw IOException dengan pesan jelas bila .so/metadata tidak ada
     * atau .so bukan arm64-v8a.
     */
    public static BundleLayout resolveBundleLayout(List<File> innerApks,
            String knownSoEntry, String knownMetaEntry) throws IOException {
        if (innerApks == null || innerApks.isEmpty()) {
            throw new IOException("Tidak ada APK untuk dipetakan");
        }
        File foundSoApk = null;
        String foundSoEntry = null;
        File foundMetaApk = null;
        String foundMetaEntry = null;
        for (File apk : innerApks) {
            List<String> names = ApkRebuilder.listEntries(apk);
            for (String n : names) {
                if (knownSoEntry != null && n.equals(knownSoEntry) && foundSoEntry == null) {
                    foundSoApk = apk; foundSoEntry = n;
                } else if (n.equals("lib/arm64-v8a/libil2cpp.so") && foundSoEntry == null) {
                    foundSoApk = apk; foundSoEntry = n;
                } else if (n.endsWith("/libil2cpp.so") && foundSoEntry == null) {
                    foundSoApk = apk; foundSoEntry = n;
                }
                if (n.endsWith("global-metadata.dat") && foundMetaEntry == null) {
                    foundMetaApk = apk; foundMetaEntry = n;
                }
            }
        }
        if (foundSoEntry == null) {
            throw new IOException("libil2cpp.so tidak ditemukan — game ini bukan "
                    + "Unity IL2CPP (atau memakai split lain).");
        }
        if (foundMetaEntry == null) {
            throw new IOException("global-metadata.dat tidak ditemukan.");
        }
        if (!foundSoEntry.contains("arm64-v8a")) {
            throw new IOException("Patcher hanya mendukung libil2cpp arm64-v8a. "
                    + "Ditemukan: " + foundSoEntry);
        }
        // Target utama: base.apk bila ada, kalau tidak yang namanya
        // mengandung "base", kalau tidak inner APK pertama.
        File target = null;
        for (File f : innerApks) {
            if (f.getName().equalsIgnoreCase("base.apk")) { target = f; break; }
        }
        if (target == null) {
            for (File f : innerApks) {
                if (f.getName().toLowerCase().contains("base")) { target = f; break; }
            }
        }
        if (target == null) target = innerApks.get(0);

        BundleLayout l = new BundleLayout();
        l.targetApk = target;
        l.soSourceApk = foundSoApk;
        l.soEntryName = foundSoEntry;
        l.metadataEntryName = (knownMetaEntry != null) ? knownMetaEntry : foundMetaEntry;
        l.metaSourceApk = foundMetaApk;
        l.targetIsSplitSo = !foundSoApk.equals(target);
        l.bundleBaseApk = null;
        l.splitApkName = null;
        l.targetIsLoneSplit = false;
        if (l.targetIsSplitSo) {
            if (target.getName().equalsIgnoreCase("base.apk")) {
                l.bundleBaseApk = target;
            }
            l.splitApkName = foundSoApk.getName();
        } else if (InstallSessionPlan.isSplitApkName(foundSoApk.getName())) {
            l.targetIsLoneSplit = true;
            l.splitApkName = foundSoApk.getName();
        }
        return l;
    }

    /**
     * Pesan gagal yang JELAS untuk file kerja yang hilang: nama file
     * saja (bukan path mentah /data/user/0/...) + langkah yang harus
     * diulang user. Selalu mengandung "Ekstrak lagi".
     */
    public static String missingFileMessage(String what, String fileName) {
        String name = (fileName == null || fileName.length() == 0)
                ? "file kerja" : fileName;
        return "File " + what + " (" + name + ") tidak ditemukan — "
                + "tekan Ekstrak lagi, lalu Patch lagi.";
    }

    /**
     * v1.4 (tambahan install): pesan bila base.apk bundle tidak
     * tersimpan dan pemulihan otomatis juga gagal. Baru pesan ini yang
     * boleh menyuruh user memilih .apks lengkap + Ekstrak + Rebuild —
     * jangan tampilkan pesan ini bila pemulihan masih mungkin.
     */
    public static String missingBundleBaseMessage() {
        return "Target adalah SPLIT tapi base.apk bundle tidak tersimpan — "
                + "pilih file .apks lengkap, lalu Ekstrak + Rebuild lagi. "
                + "Split tidak bisa diinstall sendirian.";
    }

    /** v1.4 (tambahan install): pesan bila file APK mod hasil Rebuild hilang. */
    public static String missingModApkMessage() {
        return "File APK mod tidak ditemukan — tekan Rebuild lagi.";
    }

    /**
     * v1.4 (tambahan install): nama file base yang sudah di-sign ulang
     * untuk disimpan ke folder Modding Tools, supaya bundle bisa
     * diinstall lewat SAI bila tombol Install gagal. Base ASLI (Play)
     * TIDAK BOLEH dipakai untuk SAI bersama split mod (self-signed):
     * signature beda -> bundle ditolak.
     */
    public static String resignedBaseFileName(String targetBaseName) {
        String base = (targetBaseName == null || targetBaseName.length() == 0)
                ? "game" : targetBaseName;
        return base + "-base-resigned.apk";
    }

    /**
     * Pindahkan (bukan salin) semua isi oldDir ke newDir, termasuk
     * subfolder. Dipakai sekali saat migrasi cache -> files dir (v1.4).
     * Return daftar path relatif yang berhasil dipindah (kosong bila
     * oldDir tidak ada / sudah kosong). File yang gagal dipindah
     * dibiarkan di tempatnya (tidak dihapus).
     */
    public static List<String> migrateWorkDir(File oldDir, File newDir)
            throws IOException {
        List<String> moved = new ArrayList<String>();
        if (oldDir == null || !oldDir.isDirectory()) return moved;
        if (newDir == null) throw new IOException("Folder tujuan migrasi tidak diketahui");
        newDir.mkdirs();
        File[] children = oldDir.listFiles();
        if (children == null) return moved;
        for (File child : children) {
            File dst = new File(newDir, child.getName());
            if (dst.exists()) continue; // folder baru sudah punya — jangan timpa
            moveRecursively(child, dst);
            moved.add(child.getName());
        }
        return moved;
    }

    private static void moveRecursively(File src, File dst) throws IOException {
        if (src.isDirectory()) {
            dst.mkdirs();
            File[] children = src.listFiles();
            if (children != null) {
                for (File child : children) {
                    moveRecursively(child, new File(dst, child.getName()));
                }
            }
            src.delete(); // hapus folder lama bila sudah kosong
            return;
        }
        if (src.renameTo(dst)) return;
        // renameTo gagal (beda filesystem) — salin lalu hapus.
        File parent = dst.getParentFile();
        if (parent != null) parent.mkdirs();
        FileInputStream in = new FileInputStream(src);
        try {
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { out.close(); }
        } finally { in.close(); }
        if (dst.length() != src.length()) {
            dst.delete();
            throw new IOException("Gagal memindahkan " + src.getName());
        }
        src.delete();
    }

    /** Salin file (dipakai fallback migrasi bila renameTo gagal). */
    public static void copyFile(File src, File dst) throws IOException {
        File parent = dst.getParentFile();
        if (parent != null) parent.mkdirs();
        FileInputStream in = new FileInputStream(src);
        try {
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { out.close(); }
        } finally { in.close(); }
    }
}

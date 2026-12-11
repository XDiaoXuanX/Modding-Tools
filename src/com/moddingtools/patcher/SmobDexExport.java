package com.moddingtools.patcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Export/Extract .dex Mode Smob Protect (v4.13) — SEBELUM Build.
 *
 * Alur yang diminta user (urutan penting):
 *  1. PERTAMA pilih penyimpanan (Internal/External) di kartu
 *     "Pilih Penyimpanan" Mode Smob Protect.
 *  2. Export/Extract .dex: semua classes*.dex dari APK target
 *     diletakkan di folder "Smob Protect" pada penyimpanan terpilih
 *     (Internal: /storage/emulated/0/Smob Protect/).
 *  3. Bagian Penyimpanan memindai (scan) folder itu dan menampilkan
 *     daftar file .dex (nama + ukuran).
 *
 * Urutan ditegakkan di sini juga: exportDex() menolak jalan bila
 * penyimpanan belum dipilih (storageRoot null) — SEBELUM menyentuh
 * APK target sama sekali. Java murni, bisa diuji di host.
 */
public final class SmobDexExport {

    /** Nama folder tujuan di akar penyimpanan terpilih. */
    public static final String FOLDER_NAME = "Smob Protect";

    private SmobDexExport() {}

    /** Satu file .dex hasil scan folder "Smob Protect". */
    public static final class DexFile {
        public final String name;
        public final long size;
        public final File file;

        DexFile(String name, long size, File file) {
            this.name = name;
            this.size = size;
            this.file = file;
        }
    }

    /** Hasil satu operasi export. */
    public static final class Result {
        /** Folder "Smob Protect" tujuan. */
        public final File dir;
        /** File .dex yang tersimpan (urut nama). */
        public final List<DexFile> files;

        Result(File dir, List<DexFile> files) {
            this.dir = dir;
            this.files = files;
        }
    }

    /** Folder "Smob Protect" di akar penyimpanan (null bila belum dipilih). */
    public static File exportDir(File storageRoot) {
        if (storageRoot == null) return null;
        return new File(storageRoot, FOLDER_NAME);
    }

    /**
     * Penjaga urutan: penyimpanan WAJIB dipilih dulu. Melempar
     * IllegalStateException bila belum — dipanggil exportDex() paling
     * awal, sebelum APK target dibuka.
     */
    public static void requireStorageFirst(File storageRoot) {
        if (storageRoot == null) {
            throw new IllegalStateException(
                    "Pilih penyimpanan dulu (Internal/External), lalu Export .dex.");
        }
    }

    /** true bila entry ZIP adalah classes*.dex di akar APK. */
    public static boolean isClassesDexEntry(String entryPath) {
        if (entryPath == null) return false;
        String name = entryPath;
        if (name.indexOf('/') >= 0) return false; // hanya di akar APK
        String lower = name.toLowerCase(Locale.US);
        if (!lower.startsWith("classes") || !lower.endsWith(".dex")) return false;
        String mid = lower.substring("classes".length(), lower.length() - ".dex".length());
        if (mid.length() == 0) return true; // classes.dex
        for (int i = 0; i < mid.length(); i++) {
            if (!Character.isDigit(mid.charAt(i))) return false;
        }
        return true; // classes2.dex, classes3.dex, ...
    }

    /**
     * Ekstrak SEMUA classes*.dex dari APK target (satu APK, atau
     * beberapa inner APK bundle base+split) ke folder "Smob Protect"
     * di penyimpanan terpilih. Byte-identik dengan entry aslinya,
     * ukuran diverifikasi. Bila dua inner APK punya nama dex yang
     * sama, yang berikutnya diberi awalan nama APK sumbernya supaya
     * tidak saling menimpa (mis. "split_config-classes.dex").
     */
    public static Result exportDex(List<File> apks, File storageRoot) throws IOException {
        requireStorageFirst(storageRoot); // urutan: penyimpanan DULU
        if (apks == null || apks.isEmpty()) {
            throw new IOException("Tidak ada APK target untuk di-export .dex-nya.");
        }
        File dir = exportDir(storageRoot);
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("Folder " + dir.getAbsolutePath()
                    + " tidak bisa dibuat (penyimpanan tidak dapat diakses?).");
        }
        List<DexFile> out = new ArrayList<DexFile>();
        Set<String> usedNames = new HashSet<String>();
        for (File apk : apks) {
            if (apk == null || !apk.isFile()) continue;
            ZipFile zf = new ZipFile(apk);
            try {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (ze.isDirectory() || !isClassesDexEntry(ze.getName())) continue;
                    String name = ze.getName();
                    if (usedNames.contains(name.toLowerCase(Locale.US))) {
                        String src = apk.getName().replaceAll("(?i)\\.apk$", "");
                        name = src + "-" + name;
                    }
                    usedNames.add(name.toLowerCase(Locale.US));
                    File dst = new File(dir, name);
                    long copied = copyEntry(zf, ze, dst);
                    long expected = ze.getSize();
                    if (expected >= 0 && copied != expected) {
                        throw new IOException("Verifikasi gagal: " + name
                                + " (seharusnya " + expected + " byte, tertulis "
                                + copied + " byte)");
                    }
                    out.add(new DexFile(name, dst.length(), dst));
                }
            } finally {
                zf.close();
            }
        }
        if (out.isEmpty()) {
            throw new IOException("Tidak ada file classes*.dex di APK target.");
        }
        sortByName(out);
        return new Result(dir, out);
    }

    /**
     * Scan folder "Smob Protect" di penyimpanan terpilih: daftar file
     * .dex di dalamnya (nama + ukuran, urut nama). Folder belum ada /
     * penyimpanan belum dipilih -> daftar kosong (bukan error).
     */
    public static List<DexFile> scanDex(File storageRoot) {
        List<DexFile> out = new ArrayList<DexFile>();
        File dir = exportDir(storageRoot);
        if (dir == null || !dir.isDirectory()) return out;
        File[] files = dir.listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (f == null || !f.isFile()) continue;
            if (!f.getName().toLowerCase(Locale.US).endsWith(".dex")) continue;
            out.add(new DexFile(f.getName(), f.length(), f));
        }
        sortByName(out);
        return out;
    }

    private static void sortByName(List<DexFile> list) {
        Collections.sort(list, new Comparator<DexFile>() {
            @Override public int compare(DexFile a, DexFile b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
    }

    private static long copyEntry(ZipFile zf, ZipEntry ze, File dst) throws IOException {
        InputStream in = zf.getInputStream(ze);
        if (in == null) throw new IOException("Entry tidak bisa dibaca: " + ze.getName());
        long copied = 0;
        try {
            FileOutputStream fos = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) {
                    fos.write(buf, 0, n);
                    copied += n;
                }
            } finally {
                fos.close();
            }
        } finally {
            in.close();
        }
        return copied;
    }
}

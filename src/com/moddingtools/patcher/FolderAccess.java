package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses folder hasil Ekstrak (v1.6) — Java murni, tanpa dependensi Android,
 * supaya logika salin + verifikasi + gating bisa diuji di host
 * (FolderAccessTest) tanpa HP.
 *
 * MASALAH YANG DISELESAIKAN: sejak v1.4 file hasil Ekstrak tinggal di
 * workDir privat aplikasi (getFilesDir()/il2cpp-work): libil2cpp.so,
 * global-metadata.dat, dump.txt, dump.cs, offsets.txt, strings.txt.
 * File-file itu TIDAK BISA dibuka user dari file manager / aplikasi
 * lain — hanya ZIP export yang disalin ke folder publik "Modding Tools".
 * Fitur ini menyalin SEMUA file hasil Ekstrak ke folder publik
 * "Modding Tools/&lt;target&gt;-il2cpp/" supaya bisa dibuka dari mana
 * saja, lalu membuka gerbang ke Fitur 2 (Cari).
 *
 * Alur yang diminta user: Ekstrak -> Ambil Akses Folder -> baru lanjut
 * Fitur 2 dan seterusnya (Cari -> Preview -> Patch -> Rebuild -> Sign
 * -> Simpan -> Install). Tombol "Lewati" tetap ada supaya user tidak
 * pernah mentok bila salinan gagal (mis. penyimpanan penuh).
 */
public final class FolderAccess {

    private FolderAccess() {}

    /** Nama file hasil Ekstrak yang disalin — URUTAN TETAP (dipakai progres "1/6"). */
    public static final String[] RESULT_FILE_NAMES = {
            "libil2cpp.so",
            "global-metadata.dat",
            "dump.txt",
            "dump.cs",
            "offsets.txt",
            "strings.txt"
    };

    /** Listener progres salinan: per file + per byte di dalam file. */
    public interface Listener {
        /** Dipanggil SEBELUM menyalin tiap file (index mulai 1). */
        void onFile(int index, int total, String fileName);
        /** Byte yang sudah disalin di dalam file saat ini. */
        void onProgress(long done, long total);
    }

    /** Gerbang Fitur 2: Cari nonaktif sampai akses folder berhasil ATAU dilewati. */
    public static final class Gate {
        private boolean granted = false;

        public boolean isGranted() { return granted; }
        /** Fitur 2 aktif bila gerbang sudah dibuka (akses berhasil / dilewati). */
        public boolean isSearchEnabled() { return granted; }
        public void grant() { granted = true; }
        public void skip() { granted = true; }
        public void reset() { granted = false; }
    }

    /** Folder tujuan publik: "Modding Tools/&lt;targetBaseName&gt;-il2cpp/". */
    public static File resultDir(File moddingGamesDir, String targetBaseName) {
        String safe = (targetBaseName == null || targetBaseName.length() == 0)
                ? "game" : targetBaseName;
        return new File(moddingGamesDir, safe + "-il2cpp");
    }

    /** Pesan gagal yang JELAS bila satu file sumber hilang — nama file saja, bukan path mentah. */
    public static String missingSourceMessage(String fileName) {
        return "File " + fileName + " tidak ditemukan — tekan Ekstrak lagi.";
    }

    /** Verifikasi satu salinan: file ada + ukuran SAMA dengan aslinya. */
    public static boolean verifyCopy(File src, File dst) {
        return src != null && dst != null
                && dst.isFile() && src.isFile()
                && dst.length() == src.length() && src.length() > 0;
    }

    /**
     * Salin SEMUA file sumber ke folder tujuan (dibuat bila belum ada),
     * lalu verifikasi tiap salinan (ada + ukuran sama).
     * Bila satu file gagal: salinan sebagian dari file itu DIHAPUS dan
     * dilempar IOException yang menyebut NAMA file itu dengan jelas
     * (bukan path mentah) — pemanggil JANGAN mengklaim sukses sebagian.
     * Return daftar file tujuan (urutan sama dengan sumber).
     */
    public static List<File> copyAll(List<File> sources, File destDir, Listener listener)
            throws IOException {
        if (sources == null || sources.isEmpty()) {
            throw new IOException("Tidak ada file hasil Ekstrak untuk disalin — tekan Ekstrak lagi.");
        }
        if (destDir == null) {
            throw new IOException("Folder tujuan tidak diketahui");
        }
        if (!destDir.exists() && !destDir.mkdirs()) {
            throw new IOException("Tidak bisa membuat folder " + destDir.getName());
        }
        List<File> copied = new ArrayList<File>();
        int total = sources.size();
        for (int i = 0; i < total; i++) {
            File src = sources.get(i);
            String name = src == null ? "-" : src.getName();
            if (listener != null) listener.onFile(i + 1, total, name);
            if (src == null || !src.isFile() || src.length() <= 0) {
                throw new IOException(missingSourceMessage(name));
            }
            File dst = new File(destDir, name);
            try {
                copyOne(src, dst, listener);
            } catch (IOException e) {
                // Jangan tinggalkan salinan sebagian yang menyesatkan.
                try { dst.delete(); } catch (Exception ignored) {}
                throw new IOException("Gagal menyalin " + name + ": " + e.getMessage());
            }
            if (!verifyCopy(src, dst)) {
                try { dst.delete(); } catch (Exception ignored) {}
                throw new IOException("Verifikasi gagal: " + name
                        + " (ukuran salinan berbeda dengan aslinya) — coba lagi.");
            }
            copied.add(dst);
        }
        return copied;
    }

    /** Salin satu file sambil melaporkan progres byte (listener boleh null). */
    public static void copyOne(File src, File dst, Listener listener) throws IOException {
        File parent = dst.getParentFile();
        if (parent != null) parent.mkdirs();
        long total = src.length();
        long done = 0;
        FileInputStream in = new FileInputStream(src);
        try {
            FileOutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    done += n;
                    if (listener != null) listener.onProgress(done, total);
                }
            } finally { out.close(); }
        } finally { in.close(); }
        if (listener != null) listener.onProgress(total, total);
    }
}

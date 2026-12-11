package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;

/**
 * Lokasi hasil simpan yang JUJUR (v1.9) + pending-save (Java murni,
 * bisa diuji di host tanpa Android).
 *
 * Bug v1.0–v1.8: jalur SAF di saveToModdingGames() mengembalikan
 * `new File(dir, displayName)` — path PALSU ke folder "Modding Tools",
 * padahal file asli ditulis via DocumentsContract ke folder LAIN yang
 * dipilih user di SAF picker. Akibatnya doSave() menampilkan
 * "APK MOD SELESAI: /storage/emulated/0/Modding Tools/<nama>.apk"
 * sementara file tidak ada di folder itu — persis keluhan user v1.8.
 *
 * Aturan baru: SavedFile TIDAK PERNAH membawa File palsu.
 *  - Jalur langsung: membawa File ASLI (sudah diverifikasi ada +
 *    ukuran == sumber), locationText = path absolutnya.
 *  - Jalur SAF: membawa URI dokumen (string) + NAMA FOLDER ASLI yang
 *    dipilih user, locationText = "<nama folder>/<nama file>".
 * Verifikasi ukuran selalu dilakukan; bila tidak cocok / 0 byte,
 * simpan GAGAL dengan pesan yang menyebut nama file (bukan path mentah).
 */
public final class SaveLocation {

    private SaveLocation() {}

    /** Folder publik TUNGGAL tempat hasil simpan (v2.6 — dulu "Modding Games"). */
    public static final String PUBLIC_FOLDER = "Modding Tools";
    /** Nama folder lama — HANYA untuk migrasi satu kali di MainActivity (v2.6). */
    public static final String OLD_PUBLIC_FOLDER = "Modding Games";

    /** Hasil satu operasi simpan. */
    public static final class SavedFile {
        /** File asli — non-null HANYA bila jalur langsung. */
        public final File file;
        /** URI dokumen SAF (string) — non-null HANYA bila jalur SAF. */
        public final String safUri;
        public final String displayName;
        public final long size;
        /** Teks lokasi ASLI yang ditampilkan ke user. */
        public final String locationText;

        public SavedFile(File file, String safUri, String displayName,
                         long size, String locationText) {
            this.file = file;
            this.safUri = safUri;
            this.displayName = displayName;
            this.size = size;
            this.locationText = locationText;
        }

        public boolean isDirect() {
            return file != null;
        }

        public boolean isSaf() {
            return safUri != null && safUri.length() > 0;
        }
    }

    /**
     * Salin langsung (jalur biasa) + verifikasi: file hasil harus ada
     * dan ukurannya SAMA dengan sumber. Dipakai saveToModdingGames().
     */
    public static SavedFile saveDirect(File src, File destDir, String displayName,
                                       ApkRebuilder.ProgressListener listener)
            throws IOException {
        if (src == null || !src.isFile()) {
            throw new IOException("missing source: "
                    + (src == null ? "null" : src.getName()));
        }
        if (destDir == null) {
            throw new IOException("missing dest dir: " + displayName);
        }
        destDir.mkdirs();
        File dst = new File(destDir, displayName);
        long total = src.length();
        long copied = 0;
        InputStream in = new FileInputStream(src);
        try {
            OutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    copied += n;
                    if (listener != null) listener.onProgress(copied, total);
                }
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
        if (listener != null) listener.onProgress(total, total);
        if (!dst.isFile() || dst.length() != total) {
            throw new IOException("verify failed: " + displayName
                    + " (expected " + total + ", got "
                    + (dst.exists() ? dst.length() : -1) + ")");
        }
        return new SavedFile(dst, null, displayName, total, dst.getAbsolutePath());
    }

    /**
     * Bangun SavedFile jalur SAF SETELAH tulis + verifikasi ukuran
     * (actualSize dari query OpenableColumns.SIZE; -1 = tidak diketahui
     * provider, diterima apa adanya tapi 0 byte tetap ditolak).
     */
    public static SavedFile forSaf(String safUri, String treeFolderName,
                                   String displayName,
                                   long expectedSize, long actualSize)
            throws IOException {
        if (safUri == null || safUri.length() == 0) {
            throw new IOException("missing saf uri: " + displayName);
        }
        if (expectedSize <= 0) {
            throw new IOException("verify failed (empty source): " + displayName);
        }
        if (actualSize == 0) {
            throw new IOException("verify failed (0 byte written): " + displayName);
        }
        if (actualSize >= 0 && actualSize != expectedSize) {
            throw new IOException("verify failed: " + displayName
                    + " (expected " + expectedSize + ", got " + actualSize + ")");
        }
        String folder = (treeFolderName == null || treeFolderName.length() == 0)
                ? "SAF" : treeFolderName;
        return new SavedFile(null, safUri, displayName, expectedSize,
                folder + "/" + displayName);
    }

    /**
     * Nama folder dari string tree URI SAF, mis.
     * "content://com.android.externalstorage.documents/tree/primary%3AModding%20Games"
     * -> "Modding Tools". Bila tidak bisa diparse, "" (pemanggil memakai
     * fallback "SAF").
     */
    public static String folderNameFromTreeUri(String treeUri) {
        if (treeUri == null) return "";
        int i = treeUri.lastIndexOf("/tree/");
        String docId = (i >= 0) ? treeUri.substring(i + 6) : treeUri;
        try {
            docId = URLDecoder.decode(docId, "UTF-8");
        } catch (Exception ignored) {
        }
        return folderNameFromTreeDocumentId(docId);
    }

    /**
     * Nama folder dari tree document ID, mis. "primary:Modding Tools"
     * -> "Modding Tools", "primary:Download" -> "Download".
     */
    public static String folderNameFromTreeDocumentId(String docId) {
        if (docId == null) return "";
        int c = docId.lastIndexOf(':');
        String name = (c >= 0) ? docId.substring(c + 1) : docId;
        return name == null ? "" : name;
    }

    /**
     * v4.7: MIME type untuk DocumentsContract.createDocument() berdasarkan
     * nama file yang akan disimpan (Java murni, bisa diuji di host).
     *
     * Bug v4.5 (laporan user + foto): file hasil APK Extractor bernama
     * "1DM+_20.0.apks.apk" — ekstensi dobel. applyNamePattern() sudah
     * benar menghasilkan "1DM+_20.0.apks"; yang merusak adalah
     * createDocument() dengan MIME "application/vnd.android.package-archive"
     * — provider SAF menambahkan akhiran ".apk" karena nama tidak berakhir
     * ".apk" (".apks" != ".apk").
     *
     * Aturan: HANYA nama ".apk" yang memakai MIME APK (perilaku simpan mod
     * Libil2cpp/Dex/Protector tidak berubah). Nama ".apks" memakai
     * "application/octet-stream" — provider TIDAK menambahkan akhiran apa
     * pun, nama dipertahankan persis. JANGAN pakai "application/zip" untuk
     * .apks — provider akan menambahkan ".zip" dengan alasan yang sama.
     * Nama lain (.idsig/.txt/.zip/dll.) juga octet-stream, supaya simpan
     * via SAF tidak pernah menambahi akhiran ".apk" ke nama file.
     */
    public static final String MIME_APK = "application/vnd.android.package-archive";
    public static final String MIME_OCTET = "application/octet-stream";

    public static String mimeForSave(String displayName) {
        String lower = displayName == null ? "" : displayName.toLowerCase(java.util.Locale.US);
        if (lower.endsWith(".apks")) return MIME_OCTET;
        if (lower.endsWith(".apk")) return MIME_APK;
        return MIME_OCTET;
    }

    /**
     * Simpan yang tertunda karena menunggu user memilih folder SAF.
     * Retry = menjalankan ulang method asal (doSave/doExport/dll.),
     * jadi hanya kind (+ sumber untuk SAVE_BASE) yang perlu disimpan.
     */
    public static final class PendingSave {
        public static final String KIND_SAVE_MOD = "save_mod";
        public static final String KIND_EXPORT_ZIP = "export_zip";
        public static final String KIND_EXPORT_OFFSETS = "export_offsets";
        // v2.2 bagian 1: lanjutkan export .dex ke ZIP setelah user memilih folder.
        public static final String KIND_EXPORT_DEX = "export_dex";
        public static final String KIND_FOLDER_ACCESS = "folder_access";
        public static final String KIND_SAVE_BASE = "save_base";
        // v4.3: lanjutkan simpan .apks hasil extract setelah user memilih folder.
        public static final String KIND_EXTRACT_APK = "extract_apk";
        // v4.12: lanjutkan simpan hasil tool Tool Lain (file sudah jadi di
        // workDir; TIDAK mengulang tool — sama seperti KIND_EXTRACT_APK).
        public static final String KIND_TOOL_OUTPUT = "tool_output";

        public final String kind;
        /** Path file sumber (boleh "" bila retry tidak butuh file, mis. folder_access). */
        public final String srcPath;
        public final String displayName;
        // v3.3: target Log PER LAYAR asal simpan (0=Libil2cpp, 1=Dex,
        // 2=Protector — sama seperti LOG_* di MainActivity). Dipakai
        // retryPendingSave + onActivityResult supaya pesan simpan yang
        // tertunda masuk ke log layar yang memanggilnya.
        public final int logTarget;

        public PendingSave(String kind, String srcPath, String displayName) {
            this(kind, srcPath, displayName, 0);
        }

        public PendingSave(String kind, String srcPath, String displayName, int logTarget) {
            this.kind = kind;
            this.srcPath = srcPath == null ? "" : srcPath;
            this.displayName = displayName == null ? "" : displayName;
            this.logTarget = logTarget;
        }

        public boolean isValid() {
            return kind != null && kind.length() > 0;
        }
    }

    /** Penyimpanan pending-save di memori: set / take (sekali pakai) / peek / clear. */
    public static final class PendingSaveStore {
        private PendingSave pending;

        public synchronized void set(PendingSave p) {
            pending = p;
        }

        /** Ambil pending lalu KOSONGKAN — retry tidak boleh jalan dua kali. */
        public synchronized PendingSave take() {
            PendingSave p = pending;
            pending = null;
            return p;
        }

        public synchronized PendingSave peek() {
            return pending;
        }

        public synchronized void clear() {
            pending = null;
        }

        public synchronized boolean hasPending() {
            return pending != null;
        }
    }
}

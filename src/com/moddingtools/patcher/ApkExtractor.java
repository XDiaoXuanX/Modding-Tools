package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Logika murni APK Extractor (v4.3) — Java murni, bisa diuji di host.
 *
 * Layar "Aplikasi Terinstal": daftar aplikasi dari PackageManager
 * (di MainActivity), dikelompokkan pengguna/sistem, bisa dicari,
 * disortir, dipilih banyak, lalu diekstrak jadi satu file .apks
 * (ZIP berisi base.apk + split APK bila ada).
 *
 * TANDA TANGAN (keputusan user 2026-12-11): APK hasil extract TIDAK
 * ditandatangani ulang — disalin apa adanya supaya mengikuti tanda
 * tangan asli bawaan resmi Play Store, sehingga .apks hasil extract
 * BISA menimpa/update aplikasi aslinya. TIDAK ADA langkah Sign di
 * layar ini; buildApks() hanya menyalin byte APK (ZIP entry content
 * = byte asli, diverifikasi ApkExtractorTest).
 *
 * Verifikasi tanda tangan (toggle Preferensi, default MATI): bila
 * nyala, tiap APK hasil extract dicek validitas tanda tangannya
 * lewat verifyApkSignature() — ZIP berisi META-INF + digest tiap
 * entry di MANIFEST.MF cocok dengan isi entry. Bila mati, langkah
 * itu dilewati dan tanda tangan dianggap valid.
 */
public final class ApkExtractor {

    private ApkExtractor() {
    }

    /** Nilai ApplicationInfo.FLAG_SYSTEM (dipakai isSystemApp). */
    public static final int FLAG_SYSTEM = 1;
    /** Nilai ApplicationInfo.FLAG_UPDATED_SYSTEM_APP — aplikasi sistem
     * yang diperbarui tetap membawa FLAG_SYSTEM, jadi tetap dihitung
     * sistem lewat isSystemApp (flag ini hanya penanda tambahan). */
    public static final int FLAG_UPDATED_SYSTEM_APP = 0x80;

    /** Urutan sortir. */
    public static final int SORT_NAME = 0;
    public static final int SORT_SIZE = 1;
    public static final int SORT_DATE = 2;

    /** Kunci SharedPreferences (app_prefs) untuk Preferensi Extractor. */
    public static final String PREF_SAVE_FOLDER_URI = "apk_save_folder_uri";
    public static final String PREF_NAME_PATTERN = "apk_name_pattern";
    public static final String PREF_VERIFY_SIGNATURE = "apk_verify_signature";

    /** Pola nama default: {AN}=nama aplikasi, {AV}=nama versi. */
    public static final String DEFAULT_NAME_PATTERN = "{AN}_{AV}.apks";

    /** Satu aplikasi terinstal (baris daftar). */
    public static final class AppEntry {
        public final String label;
        public final String packageName;
        public final String versionName;
        public final long versionCode;
        /** Path base.apk (ApplicationInfo.sourceDir). */
        public final String baseApkPath;
        /** Path split APK (ApplicationInfo.splitSourceDirs), boleh kosong. */
        public final String[] splitApkPaths;
        public final long baseApkSize;
        public final long splitApkSize;
        /** PackageInfo.lastUpdateTime (ms) — dipakai sortir tanggal. */
        public final long lastUpdateTime;
        public final boolean isSystem;

        public AppEntry(String label, String packageName, String versionName,
                        long versionCode, String baseApkPath, String[] splitApkPaths,
                        long baseApkSize, long splitApkSize,
                        long lastUpdateTime, boolean isSystem) {
            this.label = label == null ? "" : label;
            this.packageName = packageName == null ? "" : packageName;
            this.versionName = versionName == null ? "" : versionName;
            this.versionCode = versionCode;
            this.baseApkPath = baseApkPath == null ? "" : baseApkPath;
            this.splitApkPaths = splitApkPaths == null ? new String[0] : splitApkPaths;
            this.baseApkSize = baseApkSize;
            this.splitApkSize = splitApkSize;
            this.lastUpdateTime = lastUpdateTime;
            this.isSystem = isSystem;
        }

        /** Ukuran total (base + split) — dipakai sortir ukuran. */
        public long totalSize() {
            return baseApkSize + splitApkSize;
        }

        public boolean hasSplits() {
            return splitApkSize > 0 && splitApkPaths.length > 0;
        }
    }

    /**
     * Sistem vs pengguna dari flags ApplicationInfo — FLAG_SYSTEM.
     * FLAG_UPDATED_SYSTEM_APP (aplikasi sistem yang diperbarui) tetap
     * membawa FLAG_SYSTEM, jadi tetap terhitung sistem.
     */
    public static boolean isSystemApp(int applicationInfoFlags) {
        return (applicationInfoFlags & FLAG_SYSTEM) != 0;
    }

    /**
     * Format ukuran seperti foto referensi: "73.66M", "25.15M",
     * "332.38K", "4.78G" — 2 desimal, tanpa spasi, satuan G/M/K/B.
     * Pembagi 1024 (seperti ukuran file Android).
     */
    public static String formatSize(long bytes) {
        if (bytes < 0) bytes = 0;
        if (bytes >= 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.2fG", bytes / (1024.0 * 1024.0 * 1024.0));
        }
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.2fM", bytes / (1024.0 * 1024.0));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.US, "%.2fK", bytes / 1024.0);
        }
        return bytes + "B";
    }

    /**
     * Baris kedua kartu (foto): versi + ukuran base + "SPLIT+<ukuran>"
     * bila ada split. Contoh: "1.0.9 73.66M SPLIT+25.15M",
     * "2.26.49.7 117.29M SPLIT+332.38K", "1.0 5.00M" (tanpa split).
     */
    public static String rowInfoLine(AppEntry e) {
        String line = e.versionName + " " + formatSize(e.baseApkSize);
        if (e.hasSplits()) line += " SPLIT+" + formatSize(e.splitApkSize);
        return line;
    }

    /** Bersihkan nama file: karakter ilegal (/ \ : * ? " < > | + kontrol)
     * dan spasi jadi "_" (konvensi nama file mod aplikasi ini). */
    public static String sanitizeFileName(String s) {
        if (s == null) return "app";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ' || c < 0x20 || c == '/' || c == '\\' || c == ':' || c == '*'
                    || c == '?' || c == '"' || c == '<' || c == '>' || c == '|') {
                b.append('_');
            } else {
                b.append(c);
            }
        }
        String out = b.toString().trim();
        if (out.isEmpty()) return "app";
        // Nama "." / ".." tidak valid sebagai nama file.
        if (out.equals(".") || out.equals("..")) return "app";
        return out;
    }

    /**
     * Terapkan pola nama dari Preferensi: {AN}=nama aplikasi,
     * {AP}=nama paket, {AV}=nama versi, {AC}=kode versi.
     * Pola kosong/null -> pola default. Hasil selalu berakhiran .apks.
     */
    public static String applyNamePattern(String pattern, AppEntry e) {
        String p = (pattern == null || pattern.trim().isEmpty())
                ? DEFAULT_NAME_PATTERN : pattern.trim();
        String name = p.replace("{AN}", sanitizeFileName(e.label))
                .replace("{AP}", sanitizeFileName(e.packageName))
                .replace("{AV}", sanitizeFileName(e.versionName))
                .replace("{AC}", Long.toString(e.versionCode));
        name = sanitizeFileName(name);
        if (!name.toLowerCase(Locale.US).endsWith(".apks")) name += ".apks";
        return name;
    }

    /** Sortir daftar (salinan baru — daftar asli tidak diubah). */
    public static List<AppEntry> sortApps(List<AppEntry> apps, int sort) {
        List<AppEntry> out = new ArrayList<AppEntry>(apps);
        if (sort == SORT_SIZE) {
            Collections.sort(out, new Comparator<AppEntry>() {
                @Override public int compare(AppEntry a, AppEntry b) {
                    return Long.compare(b.totalSize(), a.totalSize());
                }
            });
        } else if (sort == SORT_DATE) {
            Collections.sort(out, new Comparator<AppEntry>() {
                @Override public int compare(AppEntry a, AppEntry b) {
                    return Long.compare(b.lastUpdateTime, a.lastUpdateTime);
                }
            });
        } else {
            Collections.sort(out, new Comparator<AppEntry>() {
                @Override public int compare(AppEntry a, AppEntry b) {
                    return a.label.toLowerCase(Locale.US)
                            .compareTo(b.label.toLowerCase(Locale.US));
                }
            });
        }
        return out;
    }

    /**
     * Filter daftar berdasarkan nama aplikasi / nama package
     * (case-insensitive, substring). Query kosong/null -> semua.
     */
    public static List<AppEntry> filterApps(List<AppEntry> apps, String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<AppEntry>(apps);
        }
        String q = query.trim().toLowerCase(Locale.US);
        List<AppEntry> out = new ArrayList<AppEntry>();
        for (AppEntry e : apps) {
            if (e.label.toLowerCase(Locale.US).contains(q)
                    || e.packageName.toLowerCase(Locale.US).contains(q)) {
                out.add(e);
            }
        }
        return out;
    }

    /**
     * Bangun file .apks (ZIP berisi APK-APK itu) — TANPA sign ulang:
     * tiap entry ZIP berisi byte APK asli apa adanya (nama entry =
     * nama file APK-nya: base.apk, split_config.*.apk, ...). Nama
     * entry ganda diberi akhiran -2/-3 supaya tidak tertimpa.
     */
    public static void buildApks(List<File> apkFiles, File outFile) throws Exception {
        if (apkFiles == null || apkFiles.isEmpty()) {
            throw new Exception("tidak ada APK untuk diekstrak");
        }
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new Exception("tidak bisa membuat folder: " + parent);
        }
        Set<String> usedNames = new HashSet<String>();
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outFile));
        try {
            byte[] buf = new byte[65536];
            for (File f : apkFiles) {
                if (f == null || !f.isFile()) {
                    throw new Exception("APK tidak ditemukan: " + (f == null ? "null" : f));
                }
                String name = f.getName();
                String base = name;
                String ext = "";
                int dot = name.lastIndexOf('.');
                if (dot > 0) {
                    base = name.substring(0, dot);
                    ext = name.substring(dot);
                }
                String entryName = name;
                int n = 2;
                while (!usedNames.add(entryName)) {
                    entryName = base + "-" + (n++) + ext;
                }
                zos.putNextEntry(new ZipEntry(entryName));
                FileInputStream in = new FileInputStream(f);
                try {
                    int r;
                    while ((r = in.read(buf)) > 0) zos.write(buf, 0, r);
                } finally {
                    in.close();
                }
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
    }

    /** Hasil verifyApkSignature. */
    public static final class SignatureResult {
        public final boolean ok;
        /** OK / NO_SIGNATURE / DIGEST_MISMATCH / NOT_A_ZIP. */
        public final String status;
        public final String detail;

        public SignatureResult(boolean ok, String status, String detail) {
            this.ok = ok;
            this.status = status;
            this.detail = detail == null ? "" : detail;
        }
    }

    /**
     * Cek validitas tanda tangan APK (dipakai bila toggle Preferensi
     * "Aktifkan verifikasi tanda tangan" nyala): APK harus ZIP valid
     * berisi META-INF/MANIFEST.MF + file tanda tangan (.SF/.RSA),
     * dan digest tiap entry di MANIFEST.MF harus cocok dengan isi
     * entry. Ini memeriksa tanda tangan bawaan APK itu sendiri —
     * TIDAK menandatangani ulang apa pun.
     */
    public static SignatureResult verifyApkSignature(File apk) {
        ZipFile zf;
        try {
            zf = new ZipFile(apk);
        } catch (Exception e) {
            return new SignatureResult(false, "NOT_A_ZIP",
                    "bukan file ZIP/APK valid: " + e.getMessage());
        }
        try {
            ZipEntry mf = zf.getEntry("META-INF/MANIFEST.MF");
            if (mf == null) {
                return new SignatureResult(false, "NO_SIGNATURE",
                        "tidak ada META-INF/MANIFEST.MF (APK tidak ditandatangani)");
            }
            boolean hasSigFile = false;
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName();
                if (n.startsWith("META-INF/")
                        && (n.endsWith(".SF") || n.endsWith(".RSA")
                        || n.endsWith(".DSA") || n.endsWith(".EC"))) {
                    hasSigFile = true;
                    break;
                }
            }
            if (!hasSigFile) {
                return new SignatureResult(false, "NO_SIGNATURE",
                        "tidak ada file tanda tangan (.SF/.RSA) di META-INF");
            }
            // Parse MANIFEST.MF: blok per entry -> "Name: x" + "SHA-256-Digest: y"
            // (atau SHA1-Digest). Cocokkan digest tiap entry yang tercantum.
            String manifest = readAll(zf.getInputStream(mf), "UTF-8");
            String[] blocks = manifest.split("\r\n\r\n|\n\n");
            int checked = 0;
            for (String block : blocks) {
                String entryName = null;
                String digestB64 = null;
                String algo = null;
                for (String line : block.split("\r\n|\n")) {
                    if (line.startsWith("Name: ")) {
                        entryName = line.substring(6).trim();
                    } else if (line.startsWith("SHA-256-Digest: ")) {
                        digestB64 = line.substring(16).trim();
                        algo = "SHA-256";
                    } else if (line.startsWith("SHA1-Digest: ") && digestB64 == null) {
                        digestB64 = line.substring(13).trim();
                        algo = "SHA-1";
                    }
                }
                if (entryName == null || digestB64 == null) continue;
                ZipEntry ze = zf.getEntry(entryName);
                if (ze == null) {
                    return new SignatureResult(false, "DIGEST_MISMATCH",
                            "entry di MANIFEST.MF tidak ada di ZIP: " + entryName);
                }
                MessageDigest md = MessageDigest.getInstance(algo);
                InputStream in = zf.getInputStream(ze);
                try {
                    byte[] buf = new byte[65536];
                    int r;
                    while ((r = in.read(buf)) > 0) md.update(buf, 0, r);
                } finally {
                    in.close();
                }
                String actual = base64Encode(md.digest());
                if (!actual.equals(digestB64)) {
                    return new SignatureResult(false, "DIGEST_MISMATCH",
                            "digest tidak cocok: " + entryName);
                }
                checked++;
            }
            return new SignatureResult(true, "OK",
                    "tanda tangan valid (" + checked + " entry dicek)");
        } catch (Exception e) {
            return new SignatureResult(false, "NOT_A_ZIP",
                    "gagal memeriksa: " + e.getMessage());
        } finally {
            try {
                zf.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static String readAll(InputStream in, String charset) throws Exception {
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
            return bos.toString(charset);
        } finally {
            in.close();
        }
    }

    /** Base64 standar (tanpa wrap) — Java murni supaya host-testable
     * dan jalan di semua API (java.util.Base64 baru ada di API 26+,
     * android.util.Base64 tidak ada di host). */
    private static final char[] B64 =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    public static String base64Encode(byte[] data) {
        StringBuilder out = new StringBuilder(((data.length + 2) / 3) * 4);
        for (int i = 0; i < data.length; i += 3) {
            int b0 = data[i] & 0xFF;
            int b1 = (i + 1 < data.length) ? data[i + 1] & 0xFF : 0;
            int b2 = (i + 2 < data.length) ? data[i + 2] & 0xFF : 0;
            out.append(B64[b0 >> 2]);
            out.append(B64[((b0 & 0x3) << 4) | (b1 >> 4)]);
            out.append(i + 1 < data.length ? B64[((b1 & 0xF) << 2) | (b2 >> 6)] : '=');
            out.append(i + 2 < data.length ? B64[b2 & 0x3F] : '=');
        }
        return out.toString();
    }
}

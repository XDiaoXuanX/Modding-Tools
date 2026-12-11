package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Anti-Split (v4.22) — gabungkan APK terpisah (APKS/XAPK/APKM/ZIP berisi
 * base.apk + split_config.*.apk, atau daftar split aplikasi terpasang)
 * menjadi SATU APK biasa, meniru fungsi AntiSplit-M (GUI dari utilitas
 * Merge REAndroid APKEditor). Implementasi sendiri di atas komponen
 * project ini (ApkRebuilder untuk menulis ZIP ter-align, AxmlEditor
 * untuk manifest); tidak ada kode AntiSplit-M/REAndroid yang disalin.
 *
 * Cara gabung:
 *  - AndroidManifest.xml + resources.arsc diambil dari BASE, lalu info
 *    split DIHAPUS dari manifest (AxmlEditor.removeSplitInfo) — tanpa
 *    ini APK hasil bisa ditolak installer ("App not installed").
 *  - classes*.dex dari semua split digabung; nama dex yang bentrok
 *    diganti nomor berikutnya (classes2.dex, classes3.dex, ...).
 *  - lib/<abi>/*.so, assets/, res/, dan entry lain digabung; nama yang
 *    bentrok mempertahankan yang PERTAMA (base menang).
 *  - Manifest + resources.arsc milik split DIBUANG (resource split
 *    config tidak bisa digabung tanpa aapt2 — batas jujur), begitu juga
 *    tanda tangan lama (META-INF/*.SF/.RSA/.DSA/.EC, MANIFEST.MF,
 *    stamp-cert-sha256) karena hasil gabung WAJIB ditandatangani ulang.
 *  - Bila hasil berisi .so, android:extractNativeLibs dipastikan true
 *    supaya library native diekstrak installer seperti APK biasa.
 *
 * Java murni (tanpa dependensi Android) supaya bisa diuji di host.
 */
public final class AntiSplit {

    private AntiSplit() {}

    /** Satu APK bagian (base atau split) yang bisa dipilih user. */
    public static class SplitInfo {
        public String name = "";        // nama file, mis. split_config.arm64_v8a.apk
        public File file;               // file APK bagian ini
        public long size = 0;
        public boolean isBase = false;
        public String packageName = "";
        public String splitName = "";   // atribut split manifest, "" untuk base

        public SplitInfo() {}

        public SplitInfo(String name, File file, boolean isBase) {
            this.name = name == null ? "" : name;
            this.file = file;
            this.isBase = isBase;
            this.size = file == null ? 0 : file.length();
        }
    }

    /** Hasil penggabungan (APK belum ditandatangani). */
    public static class MergeResult {
        public File outFile;
        public String packageName = "";
        public int splitCount = 0;
        public int entryCount = 0;
        public int dexCount = 0;
        public int soCount = 0;
        public int duplicateSkipped = 0;
        public boolean splitInfoRemoved = false;
        public boolean extractNativeLibsSet = false;
        public List<String> mergedNames = new ArrayList<String>();
        public List<String> warnings = new ArrayList<String>();
    }

    // ================= nama file =================

    /** True bila nama file adalah bundle split yang dikenal. */
    public static boolean isBundleFileName(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.US);
        return n.endsWith(".apks") || n.endsWith(".xapk")
                || n.endsWith(".apkm") || n.endsWith(".zip")
                || n.endsWith(".apk");
    }

    /** Nama file hasil gabung dari nama sumber: "Game.apks" -> "Game-merged.apk". */
    public static String outputNameFor(String sourceName) {
        String base = sourceName == null ? "" : sourceName.trim();
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) base = base.substring(slash + 1);
        base = base.replaceAll("(?i)\\.(apks|xapk|apkm|zip|apk)$", "");
        base = base.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (base.length() == 0) base = "antisplit";
        return base + "-merged.apk";
    }

    // ================= daftar split =================

    /**
     * Daftar split dari file bundle (APKS/XAPK/APKM/ZIP): semua entry
     * *.apk di dalamnya diekstrak ke {@code extractDir}. Bila file itu
     * sendiri satu APK tunggal (punya AndroidManifest.xml dan tidak ada
     * APK di dalamnya), hasilnya satu SplitInfo base = file itu sendiri.
     * Base dikenali dari nama base.apk ATAU manifest tanpa atribut
     * split; base selalu di urutan pertama.
     */
    public static List<SplitInfo> listSplits(File bundle, File extractDir)
            throws IOException {
        if (bundle == null || !bundle.isFile()) {
            throw new IOException("File bundle tidak ditemukan");
        }
        List<String> inner = new ArrayList<String>();
        boolean selfIsApk = false;
        ZipFile zf = new ZipFile(bundle);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (ze.isDirectory()) continue;
                String n = ze.getName();
                if ("AndroidManifest.xml".equals(n)) selfIsApk = true;
                if (n.toLowerCase(Locale.US).endsWith(".apk")) inner.add(n);
            }
        } finally { zf.close(); }

        List<SplitInfo> out = new ArrayList<SplitInfo>();
        if (inner.isEmpty()) {
            if (!selfIsApk) {
                throw new IOException("Tidak ada APK di dalam file ini");
            }
            SplitInfo only = new SplitInfo(bundle.getName(), bundle, true);
            fillManifestInfo(only);
            out.add(only);
            return out;
        }
        if (extractDir == null) throw new IOException("Folder ekstrak kosong");
        extractDir.mkdirs();
        // Bersihkan hasil ekstrak lama supaya split basi tidak ikut.
        File[] old = extractDir.listFiles();
        if (old != null) {
            for (File f : old) if (f.isFile()) f.delete();
        }
        ZipFile zf2 = new ZipFile(bundle);
        try {
            for (String entryName : inner) {
                String baseName = entryName;
                int slash = baseName.lastIndexOf('/');
                if (slash >= 0) baseName = baseName.substring(slash + 1);
                File dst = new File(extractDir, baseName);
                int dup = 1;
                while (dst.exists()) {
                    dst = new File(extractDir,
                            baseName.replaceAll("(?i)\\.apk$", "") + "-" + (dup++) + ".apk");
                }
                ZipEntry ze = zf2.getEntry(entryName);
                InputStream in = zf2.getInputStream(ze);
                try {
                    FileOutputStream fos = new FileOutputStream(dst);
                    try { ZipUtil.copyStream(in, fos); } finally { fos.close(); }
                } finally { in.close(); }
                SplitInfo si = new SplitInfo(baseName, dst, false);
                fillManifestInfo(si);
                out.add(si);
            }
        } finally { zf2.close(); }
        markBase(out);
        return out;
    }

    /**
     * Daftar split aplikasi terpasang: base (sourceDir) + split
     * (splitSourceDirs) apa adanya dari path sistem.
     */
    public static List<SplitInfo> splitsFromInstalled(String basePath,
            String[] splitPaths) {
        List<SplitInfo> out = new ArrayList<SplitInfo>();
        if (basePath != null && basePath.length() > 0) {
            File f = new File(basePath);
            SplitInfo si = new SplitInfo(f.getName(), f, true);
            try { fillManifestInfo(si); } catch (Exception ignored) {}
            si.isBase = true;
            out.add(si);
        }
        if (splitPaths != null) {
            for (String p : splitPaths) {
                if (p == null || p.length() == 0) continue;
                File f = new File(p);
                SplitInfo si = new SplitInfo(f.getName(), f, false);
                try { fillManifestInfo(si); } catch (Exception ignored) {}
                si.isBase = false;
                out.add(si);
            }
        }
        return out;
    }

    /** Baca package + nama split dari manifest satu APK bagian. */
    private static void fillManifestInfo(SplitInfo si) throws IOException {
        if (si.file == null || !si.file.isFile()) return;
        ZipFile zf = new ZipFile(si.file);
        try {
            ZipEntry ze = zf.getEntry("AndroidManifest.xml");
            if (ze == null) return;
            InputStream in = zf.getInputStream(ze);
            byte[] manifest;
            try { manifest = ZipUtil.readAll(in); } finally { in.close(); }
            try { si.packageName = AxmlEditor.getPackageName(manifest); }
            catch (Exception ignored) {}
            try { si.splitName = AxmlEditor.getSplitName(manifest); }
            catch (Exception ignored) {}
        } finally { zf.close(); }
    }

    /** Tandai base (nama base.apk atau manifest tanpa atribut split)
     *  dan pindahkan ke urutan pertama. */
    static void markBase(List<SplitInfo> splits) {
        SplitInfo base = null;
        for (SplitInfo si : splits) {
            if ("base.apk".equalsIgnoreCase(si.name)) { base = si; break; }
        }
        if (base == null) {
            for (SplitInfo si : splits) {
                if (si.splitName == null || si.splitName.length() == 0) {
                    base = si;
                    break;
                }
            }
        }
        if (base == null && !splits.isEmpty()) base = splits.get(0);
        for (SplitInfo si : splits) si.isBase = (si == base);
        if (base != null) {
            splits.remove(base);
            splits.add(0, base);
        }
    }

    /** Pilihan awal dialog: semua split terpilih (base + config). */
    public static boolean[] defaultSelection(List<SplitInfo> splits) {
        boolean[] sel = new boolean[splits == null ? 0 : splits.size()];
        for (int i = 0; i < sel.length; i++) sel[i] = true;
        return sel;
    }

    /**
     * Validasi pilihan dialog. Mengembalikan kode error
     * ("empty"/"no_base") atau null bila pilihan sah.
     */
    public static String validateSelection(List<SplitInfo> splits,
            boolean[] selected) {
        if (splits == null || splits.isEmpty() || selected == null) return "empty";
        boolean any = false;
        boolean base = false;
        for (int i = 0; i < splits.size() && i < selected.length; i++) {
            if (!selected[i]) continue;
            any = true;
            if (splits.get(i).isBase) base = true;
        }
        if (!any) return "empty";
        if (!base) return "no_base";
        return null;
    }

    /** Split terpilih sesuai pilihan dialog (urutan tetap, base dulu). */
    public static List<SplitInfo> selectedSplits(List<SplitInfo> splits,
            boolean[] selected) {
        List<SplitInfo> out = new ArrayList<SplitInfo>();
        if (splits == null || selected == null) return out;
        for (int i = 0; i < splits.size() && i < selected.length; i++) {
            if (selected[i]) out.add(splits.get(i));
        }
        return out;
    }

    // ================= penggabungan =================

    /** True bila entry adalah tanda tangan lama yang harus dibuang. */
    public static boolean isSignatureEntry(String name) {
        if (name == null) return false;
        if ("stamp-cert-sha256".equals(name)) return true;
        String up = name.toUpperCase(Locale.US);
        if (!up.startsWith("META-INF/")) return false;
        String leaf = up.substring("META-INF/".length());
        if (leaf.indexOf('/') >= 0) return false; // services/ dll dipertahankan
        return leaf.equals("MANIFEST.MF") || leaf.endsWith(".SF")
                || leaf.endsWith(".RSA") || leaf.endsWith(".DSA")
                || leaf.endsWith(".EC");
    }

    /** Nomor dex dari nama classesN.dex (classes.dex = 1), -1 bila bukan dex. */
    public static int dexIndex(String name) {
        if (name == null) return -1;
        if ("classes.dex".equals(name)) return 1;
        if (name.startsWith("classes") && name.endsWith(".dex")) {
            String num = name.substring("classes".length(),
                    name.length() - ".dex".length());
            try {
                int n = Integer.parseInt(num);
                return n >= 2 ? n : -1;
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    public static String dexName(int index) {
        return index <= 1 ? "classes.dex" : "classes" + index + ".dex";
    }

    /**
     * Gabungkan split terpilih menjadi satu APK (belum ditandatangani)
     * di {@code outUnsigned}. Listener progres (boleh null):
     * done/total entry yang diproses + ditulis.
     */
    public static MergeResult merge(List<SplitInfo> selected, File outUnsigned,
            ApkRebuilder.ProgressListener listener) throws IOException {
        if (selected == null || selected.isEmpty()) {
            throw new IOException("Tidak ada split yang dipilih");
        }
        SplitInfo base = null;
        for (SplitInfo si : selected) if (si.isBase) { base = si; break; }
        if (base == null) throw new IOException("Split base tidak dipilih");
        if (outUnsigned == null) throw new IOException("File hasil kosong");

        long totalEntries = 0;
        for (SplitInfo si : selected) {
            try { totalEntries += ApkRebuilder.listEntries(si.file).size(); }
            catch (Exception ignored) {}
        }
        final long total = Math.max(1, totalEntries * 2);
        long done = 0;

        MergeResult result = new MergeResult();
        result.outFile = outUnsigned;
        result.splitCount = selected.size();
        Map<String, ApkRebuilder.EntryData> merged =
                new LinkedHashMap<String, ApkRebuilder.EntryData>();
        Set<String> dexNames = new HashSet<String>();
        int nextDex = 1;

        // Base dulu (manifest + resources.arsc dari base), lalu split
        // lain sesuai urutan pilihan.
        List<SplitInfo> order = new ArrayList<SplitInfo>();
        order.add(base);
        for (SplitInfo si : selected) if (si != base) order.add(si);

        for (SplitInfo si : order) {
            result.mergedNames.add(si.name);
            List<ApkRebuilder.EntryData> entries =
                    ApkRebuilder.readAllEntries(si.file);
            for (ApkRebuilder.EntryData ed : entries) {
                done++;
                if (listener != null) listener.onProgress(done, total);
                String name = ed.name;
                if (isSignatureEntry(name)) continue;
                if (!si.isBase && ("AndroidManifest.xml".equals(name)
                        || "resources.arsc".equals(name))) {
                    continue; // manifest + resource split dibuang
                }
                if (si.isBase && "AndroidManifest.xml".equals(name)) {
                    try {
                        AxmlEditor.EditResult cleaned =
                                AxmlEditor.removeSplitInfo(ed.data);
                        ed.data = cleaned.manifest;
                        result.splitInfoRemoved = cleaned.changed;
                        try {
                            result.packageName =
                                    AxmlEditor.getPackageName(ed.data);
                        } catch (Exception ignored) {}
                    } catch (Exception e) {
                        result.warnings.add("manifest: " + e.getMessage());
                    }
                    merged.put(name, ed);
                    continue;
                }
                int di = dexIndex(name);
                if (di > 0) {
                    if (dexNames.contains(name)) {
                        while (dexNames.contains(dexName(nextDex))) nextDex++;
                        ed.name = dexName(nextDex);
                    }
                    dexNames.add(ed.name);
                    int idx = dexIndex(ed.name);
                    if (idx >= nextDex) nextDex = idx + 1;
                    merged.put(ed.name, ed);
                    continue;
                }
                if (merged.containsKey(name)) {
                    result.duplicateSkipped++;
                    continue;
                }
                merged.put(name, ed);
            }
        }
        if (!merged.containsKey("AndroidManifest.xml")) {
            throw new IOException("AndroidManifest.xml tidak ditemukan di base");
        }
        result.dexCount = dexNames.size();
        for (String n : merged.keySet()) {
            if (n.startsWith("lib/") && n.endsWith(".so")) result.soCount++;
        }
        // .so hasil gabung harus diekstrak installer seperti APK biasa.
        if (result.soCount > 0) {
            ApkRebuilder.EntryData man = merged.get("AndroidManifest.xml");
            try {
                Boolean cur = AxmlEditor.getApplicationBooleanAttr(
                        man.data, "extractNativeLibs");
                if (cur == null || !cur.booleanValue()) {
                    man.data = AxmlEditor.setApplicationBooleanAttr(
                            man.data, "extractNativeLibs", true);
                    result.extractNativeLibsSet = true;
                }
            } catch (Exception e) {
                result.warnings.add("extractNativeLibs: " + e.getMessage());
            }
        }
        List<ApkRebuilder.EntryData> outEntries =
                new ArrayList<ApkRebuilder.EntryData>(merged.values());
        result.entryCount = outEntries.size();
        final long doneBeforeWrite = done;
        ApkRebuilder.writeApk(outUnsigned, outEntries,
                listener == null ? null : new ApkRebuilder.ProgressListener() {
                    @Override public void onProgress(long d, long t) {
                        listener.onProgress(doneBeforeWrite + d, total);
                    }
                });
        if (listener != null) listener.onProgress(total, total);
        return result;
    }
}

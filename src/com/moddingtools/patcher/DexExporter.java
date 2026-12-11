package com.moddingtools.patcher;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Export / rebuild .dex untuk layar "Dex Patches" (v2.2 bagian 1).
 * Diadaptasi dari SO Extractor SoExporter (bagian dex saja), package
 * diubah ke com.moddingtools.patcher. Java murni, bisa diuji host.
 *
 * Export ZIP per .dex berisi:
 *  (a) file .dex UTUH pada path aslinya (byte-identik),
 *  (b) dex-info/&lt;nama&gt;.dex-info.txt (hasil parse DexInfo),
 *  (c) dex-info/&lt;nama&gt;.strings.txt (printable strings),
 *  (d) extracted/&lt;nama&gt;/tables/&lt;tabel&gt;.bin + tables.txt,
 *  (e) extracted/&lt;nama&gt;/strings-list.txt (string berindeks),
 *  (f) extracted/&lt;nama&gt;/classes/&lt;Class&gt;.txt (+ code item tiap
 *      method -> .../classes/&lt;Class&gt;/&lt;method&gt;.code.bin),
 *  (g) manifest.txt.
 *
 * JUJUR (v2.2 bagian 2): file .txt/.bin hasil pecah hanya INFO —
 * mengeditnya TIDAK mengubah .dex. Untuk mengubah .dex, edit file
 * .smali di folder smali/&lt;nama&gt;/ lalu Rebuild dari ZIP — aplikasi
 * merakit balik smali menjadi .dex baru (SmaliHelper). Bila ZIP tidak
 * berisi folder smali, rebuild memakai file .dex UTUH dari ZIP.
 */
public final class DexExporter {

    public static class DexEntry {
        public String path;       // mis. classes.dex
        public File sourceApk;    // APK yang berisi .dex ini (base/split)
        public String fileName;   // classes.dex
        public long size;
        public String sha256;
        public String sha256Short() {
            return (sha256 == null) ? "?" : sha256.substring(0, Math.min(12, sha256.length()));
        }
        @Override public String toString() {
            return path + " (" + size + " byte, sha256:" + sha256Short() + "...)";
        }
    }

    public static class ExportResult {
        public File zipFile;
        public int dexCount;
        public List<String> zipEntries = new ArrayList<String>();
        public int totalClasses;
        public int totalMethods;
        public int totalFields;
        public int totalStrings;
        public int totalSmaliFiles;   // v2.2 bagian 2: file .smali di folder smali/<nama>/
        public String summary = "";
    }

    public interface Log {
        void log(String s);
    }

    private DexExporter() {}

    public static boolean isDexPath(String path) {
        return path != null && path.toLowerCase().endsWith(".dex") && !path.endsWith("/");
    }

    public static String fileNameOf(String path) {
        int i = path.lastIndexOf('/');
        return (i >= 0) ? path.substring(i + 1) : path;
    }

    /** Baca byte satu entry dari APK. */
    public static byte[] readEntryBytes(File apk, String entryPath) throws IOException {
        ZipFile zf = new ZipFile(apk);
        try {
            ZipEntry ze = zf.getEntry(entryPath);
            if (ze == null) throw new IOException("Entry tidak ditemukan di APK: " + entryPath);
            InputStream in = zf.getInputStream(ze);
            try { return ZipUtil.readAll(in); } finally { in.close(); }
        } finally {
            zf.close();
        }
    }

    private static String sha256Hex(InputStream in) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
            return ZipUtil.toHex(md.digest());
        } catch (IOException ioe) {
            throw ioe;
        } catch (Exception ex) {
            throw new IOException("Gagal hitung SHA-256: " + ex.getMessage());
        }
    }

    /**
     * Daftar semua file .dex di dalam APK-APK yang diberikan (biasanya
     * inner APK hasil ekstrak bundle: base + split), lengkap dengan
     * ukuran dan SHA-256. Streaming per entry.
     */
    public static List<DexEntry> listDexEntries(List<File> apks) throws IOException {
        List<DexEntry> out = new ArrayList<DexEntry>();
        if (apks == null) return out;
        for (File apk : apks) {
            if (apk == null || !apk.isFile()) continue;
            ZipFile zf = new ZipFile(apk);
            try {
                Enumeration<? extends ZipEntry> e = zf.entries();
                while (e.hasMoreElements()) {
                    ZipEntry ze = e.nextElement();
                    if (ze.isDirectory()) continue;
                    if (!isDexPath(ze.getName())) continue;
                    DexEntry de = new DexEntry();
                    de.path = ze.getName();
                    de.sourceApk = apk;
                    de.fileName = fileNameOf(ze.getName());
                    de.size = ze.getSize();
                    InputStream in = zf.getInputStream(ze);
                    try { de.sha256 = sha256Hex(in); } finally { in.close(); }
                    out.add(de);
                }
            } finally {
                zf.close();
            }
        }
        return out;
    }

    /** Daftar path .dex UTUH di dalam sebuah ZIP (dipakai rebuild: cari .dex hasil edit). */
    public static List<String> listDexPathsInZip(File zip) throws IOException {
        List<String> out = new ArrayList<String>();
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (ze.isDirectory()) continue;
                if (isDexPath(ze.getName())) out.add(ze.getName());
            }
        } finally {
            zf.close();
        }
        return out;
    }

    /** Baca byte satu file .dex UTUH dari ZIP hasil export. */
    public static byte[] readDexFromZip(File zip, String entryPath) throws IOException {
        return readEntryBytes(zip, entryPath);
    }

    /** Printable strings ASCII (>=4 karakter, maks 5000) dari byte mentah. */
    public static List<String> extractStrings(byte[] data, int minLen, int maxCount) {
        List<String> out = new ArrayList<String>();
        if (data == null) return out;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < data.length && out.size() < maxCount; i++) {
            int b = data[i] & 0xFF;
            if (b >= 0x20 && b <= 0x7E) {
                cur.append((char) b);
            } else {
                if (cur.length() >= minLen) out.add(cur.toString());
                cur.setLength(0);
            }
        }
        if (cur.length() >= minLen && out.size() < maxCount) out.add(cur.toString());
        return out;
    }

    /**
     * Export .dex yang dipilih ke ZIP (isi dipecah seperti SO Extractor
     * v1.1). chosen kosong -> lempar (pemanggil harus memilih dulu).
     */
    public static ExportResult exportDexZip(List<DexEntry> chosen, File outZip,
                                            String sourceApkName, Log log) throws IOException {
        if (chosen == null || chosen.isEmpty())
            throw new IOException("Tidak ada file .dex yang dipilih untuk diekspor.");
        File parent = outZip.getParentFile();
        if (parent != null) parent.mkdirs();
        ExportResult res = new ExportResult();
        res.zipFile = outZip;
        res.dexCount = chosen.size();
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        StringBuilder manifest = new StringBuilder();
        manifest.append("Modding Tools — manifest export Dex Patches\n");
        manifest.append("Sumber APK: ").append(sourceApkName).append("\n");
        manifest.append("Tanggal export: ").append(date).append("\n");
        manifest.append("Jumlah .dex: ").append(chosen.size()).append("\n\n");
        manifest.append("Catatan: file .dex adalah binary DEX, BUKAN arsip. ZIP ini berisi "
                + "file UTUH + info header + strings + isi yang dipecah (tabel .bin, "
                + "class .txt, strings berindeks) + smali lengkap di folder smali/<nama>/ "
                + "(satu file .smali per class, mengikuti struktur paket). File .txt/.bin "
                + "hanya INFO — mengeditnya TIDAK mengubah .dex; untuk mengubah .dex, "
                + "edit file .smali di folder smali/ lalu Rebuild dari ZIP ini "
                + "(aplikasi merakit balik smali menjadi .dex baru).\n\n");
        manifest.append("Daftar .dex:\n");
        for (DexEntry de : chosen) {
            manifest.append("- ").append(de.path)
                    .append(" | dari ").append(de.sourceApk == null ? "-" : de.sourceApk.getName())
                    .append(" | ").append(de.size).append(" byte")
                    .append(" | SHA-256 ").append(de.sha256).append("\n");
        }

        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outZip));
        try {
            for (DexEntry de : chosen) {
                byte[] dexBytes = readEntryBytes(de.sourceApk, de.path);
                if (!DexInfo.isDex(dexBytes)) {
                    if (log != null) log.log("PERINGATAN: " + de.path
                            + " tidak diawali magic DEX — tetap diekspor utuh, info DEX ditulis sebagai gagal parse.");
                }
                // (a) .dex UTUH pada path aslinya.
                zos.putNextEntry(new ZipEntry(de.path));
                zos.write(dexBytes);
                zos.closeEntry();
                res.zipEntries.add(de.path);
                String base = de.fileName.replaceAll("(?i)\\.dex$", "");
                // (b) info header DEX.
                String infoText;
                try {
                    infoText = DexInfo.parse(dexBytes).describe(de.path);
                } catch (Exception e) {
                    infoText = "DEX info: " + de.path + "\nGAGAL parse DEX: " + e.getMessage()
                            + "\nUkuran file: " + dexBytes.length + " byte\n";
                }
                putText(zos, "dex-info/" + base + ".dex-info.txt", infoText, res);
                // (c) printable strings.
                List<String> strings = extractStrings(dexBytes, 4, 5000);
                StringBuilder sb = new StringBuilder();
                sb.append("Strings: ").append(de.path).append("\n");
                sb.append("Jumlah string (>=4 karakter, maks 5000): ").append(strings.size()).append("\n\n");
                for (String s : strings) sb.append(s).append("\n");
                putText(zos, "dex-info/" + base + ".strings.txt", sb.toString(), res);
                // (d)-(f) isi dipecah.
                int[] dc = exportDexSplit(zos, de, dexBytes, res, log);
                manifest.append("  -> isi dipecah: ").append(dc[0]).append(" class, ")
                        .append(dc[1]).append(" method, ").append(dc[2]).append(" field, ")
                        .append(dc[3]).append(" string\n");
                if (log != null) log.log("  diekspor: " + de.path + " (" + de.size + " byte) — "
                        + dc[0] + " class, " + dc[1] + " method, " + dc[2] + " field, " + dc[3] + " string");
                // (g) smali lengkap (v2.2 bagian 2): dex -> smali/<nama>/... .
                // Gagal -> ZIP tetap valid tanpa folder smali (rebuild fallback
                // ke file .dex utuh). Jangan gagalkan seluruh export.
                try {
                    String smaliBase = de.fileName.replaceAll("(?i)\\.dex$", "");
                    File smaliTmp = new File(outZip.getParentFile(), "smali-tmp-" + smaliBase);
                    SmaliHelper.deleteRecursively(smaliTmp);
                    smaliTmp.mkdirs();
                    SmaliHelper.DisassembleResult sr = SmaliHelper.disassembleDex(dexBytes, smaliTmp,
                            new SmaliHelper.Progress() {
                                @Override public void onProgress(long done, long total) {}
                                @Override public void onLog(String s) { if (log != null) log.log(s); }
                            });
                    int added = addSmaliDirToZip(zos, smaliTmp, "smali/" + smaliBase + "/", res);
                    res.totalSmaliFiles += added;
                    manifest.append("  -> smali: ").append(added).append(" file .smali");
                    if (sr.failedClasses > 0) {
                        manifest.append(" (").append(sr.failedClasses).append(" class gagal di-disassemble)");
                    }
                    manifest.append("\n");
                    if (log != null) log.log("  smali: " + added + " file .smali di smali/" + smaliBase + "/"
                            + (sr.failedClasses > 0 ? " (" + sr.failedClasses + " class gagal)" : ""));
                    SmaliHelper.deleteRecursively(smaliTmp);
                } catch (Exception se) {
                    if (log != null) log.log("  PERINGATAN smali gagal untuk " + de.path + ": " + se.getMessage()
                            + " — export tetap lanjut tanpa folder smali (rebuild memakai .dex utuh).");
                }
            }
            zos.putNextEntry(new ZipEntry("manifest.txt"));
            zos.write(manifest.toString().getBytes("UTF-8"));
            zos.closeEntry();
            res.zipEntries.add("manifest.txt");
        } finally {
            zos.close();
        }
        res.summary = "Export selesai: " + chosen.size() + " .dex -> " + outZip.getName()
                + " (" + outZip.length() + " byte, " + res.zipEntries.size() + " entry di ZIP)"
                + " | Isi dipecah: " + res.totalClasses + " class, " + res.totalMethods
                + " method, " + res.totalFields + " field, " + res.totalStrings + " string"
                + " | Smali: " + res.totalSmaliFiles + " file .smali";
        return res;
    }

    private static void putEntry(ZipOutputStream zos, String name, byte[] data,
                                 ExportResult res) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(data);
        zos.closeEntry();
        res.zipEntries.add(name);
    }

    private static void putText(ZipOutputStream zos, String name, String text,
                                ExportResult res) throws IOException {
        putEntry(zos, name, text.getBytes("UTF-8"), res);
    }

    /**
     * Tambah semua file .smali di bawah dir ke ZIP dengan prefix yang
     * diberikan (mis. "smali/classes/"). Mengembalikan jumlah file.
     */
    private static int addSmaliDirToZip(ZipOutputStream zos, File dir, String prefix,
                                        ExportResult res) throws IOException {
        int count = 0;
        File[] kids = dir.listFiles();
        if (kids == null) return 0;
        java.util.Arrays.sort(kids, new java.util.Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
        });
        for (File k : kids) {
            if (k.isDirectory()) {
                count += addSmaliDirToZip(zos, k, prefix + k.getName() + "/", res);
            } else if (k.getName().toLowerCase().endsWith(".smali")) {
                byte[] data = ZipUtil.readFile(k);
                putEntry(zos, prefix + k.getName(), data, res);
                count++;
            }
        }
        return count;
    }

    private static byte[] slice(byte[] data, long off, long len) {
        if (off < 0 || len <= 0 || off + len > data.length) return null;
        byte[] out = new byte[(int) len];
        System.arraycopy(data, (int) off, out, 0, (int) len);
        return out;
    }

    /**
     * Pecah isi DEX: tiap tabel -> extracted/&lt;base&gt;/tables/&lt;nama&gt;.bin,
     * tiap class -> .../classes/&lt;Class&gt;.txt (+ code item tiap method ->
     * .../classes/&lt;Class&gt;/&lt;method&gt;.code.bin), semua string ->
     * strings-list.txt berindeks. Kembalikan {class, method, field, string}.
     * Tidak pernah melempar (gagal -> file utuh tetap diekspor).
     */
    private static int[] exportDexSplit(ZipOutputStream zos, DexEntry de, byte[] dexBytes,
                                        ExportResult res, Log log) {
        int clsCount = 0, mtdCount = 0, fldCount = 0, strCount = 0;
        try {
            DexInfo info = DexInfo.parse(dexBytes);
            String base = de.fileName.replaceAll("(?i)\\.dex$", "");
            String dir = "extracted/" + base + "/";
            // --- tables ---
            StringBuilder tabTxt = new StringBuilder();
            tabTxt.append("Tables: ").append(de.path).append("\n");
            tabTxt.append("nama | offset | size | jumlah item | ukuran item | SHA-256\n");
            for (DexInfo.Table t : info.tables()) {
                long byteSize = t.byteSize;
                long count = t.count;
                if ("map_list".equals(t.name)) {
                    if (t.offset > 0 && t.offset + 4 <= dexBytes.length) {
                        long n = ByteBuffer.wrap(dexBytes)
                                .order(ByteOrder.LITTLE_ENDIAN).getInt((int) t.offset) & 0xFFFFFFFFL;
                        byteSize = 4 + n * 12;
                        count = n;
                    } else {
                        tabTxt.append("map_list | offset tidak valid, dilewati\n");
                        continue;
                    }
                }
                byte[] raw = slice(dexBytes, t.offset, byteSize);
                String sha = (raw == null) ? "-" : ZipUtil.sha256Hex(raw);
                tabTxt.append(t.name).append(" | 0x").append(Long.toHexString(t.offset))
                        .append(" | ").append(byteSize).append(" | ").append(count)
                        .append(" | ").append(t.itemSize).append(" | ").append(sha).append("\n");
                if (raw != null) putEntry(zos, dir + "tables/" + t.name + ".bin", raw, res);
            }
            putText(zos, dir + "tables.txt", tabTxt.toString(), res);
            // --- strings berindeks ---
            StringBuilder strList = new StringBuilder();
            strList.append("Strings (string_ids): ").append(de.path).append("\n");
            strList.append("Jumlah string: ").append(info.strings.size()).append("\n\n");
            for (int i = 0; i < info.strings.size(); i++) {
                strList.append(i).append(": ").append(info.strings.get(i)).append("\n");
            }
            putText(zos, dir + "strings-list.txt", strList.toString(), res);
            strCount = info.strings.size();
            // --- classes ---
            if (info.classDefs.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("Classes: ").append(de.path).append("\n");
                sb.append("Tidak ada class_def di file ini (class_defs kosong / rusak).\n");
                sb.append("Daftar nama class:\n");
                for (String c : info.classNames) sb.append(c).append("\n");
                putText(zos, dir + "classes.txt", sb.toString(), res);
            } else {
                java.util.Map<String, Integer> nameUse = new java.util.HashMap<String, Integer>();
                for (DexInfo.ClassDef cd : info.classDefs) {
                    String sanitized = DexInfo.sanitizeClassName(cd.className);
                    int use = nameUse.containsKey(sanitized) ? nameUse.get(sanitized) + 1 : 1;
                    nameUse.put(sanitized, use);
                    if (use > 1) sanitized = sanitized + "_" + use;
                    StringBuilder sb = new StringBuilder();
                    sb.append("Class: ").append(cd.className).append("\n");
                    sb.append("Superclass: ").append(cd.superclassName.length() > 0 ? cd.superclassName : "(tidak ada)").append("\n");
                    sb.append("Interfaces: ");
                    if (cd.interfaces.isEmpty()) sb.append("(tidak ada)\n");
                    else { sb.append("\n"); for (String it : cd.interfaces) sb.append("  ").append(it).append("\n"); }
                    sb.append("Source file: ").append(cd.sourceFile.length() > 0 ? cd.sourceFile : "(tidak ada)").append("\n");
                    sb.append("Access flags: 0x").append(Integer.toHexString(cd.accessFlags))
                            .append(" (").append(DexInfo.accessFlagsText(cd.accessFlags, true)).append(")\n");
                    sb.append("\nFields (").append(cd.fields.size()).append("):\n");
                    for (DexInfo.DexField f : cd.fields) {
                        sb.append("  ").append(f.type).append(" ").append(f.name)
                                .append(" [0x").append(Integer.toHexString(f.accessFlags)).append(" ")
                                .append(DexInfo.accessFlagsText(f.accessFlags, false)).append("]\n");
                    }
                    sb.append("\nMethods (").append(cd.allMethods().size()).append("):\n");
                    java.util.Map<String, Integer> mUse = new java.util.HashMap<String, Integer>();
                    for (DexInfo.DexMethod m : cd.allMethods()) {
                        sb.append("  ").append(m.name).append(" : ").append(m.proto)
                                .append(" [0x").append(Integer.toHexString(m.accessFlags)).append(" ")
                                .append(DexInfo.accessFlagsText(m.accessFlags, false)).append("]");
                        if (m.codeOff > 0) {
                            sb.append(" code_off=0x").append(Long.toHexString(m.codeOff))
                                    .append(" registers=").append(m.registersSize)
                                    .append(" ins=").append(m.insSize)
                                    .append(" outs=").append(m.outsSize)
                                    .append(" tries=").append(m.triesSize)
                                    .append(" insns=").append(m.insnsSize);
                        } else {
                            sb.append(" (tanpa code / abstract / native)");
                        }
                        sb.append("\n");
                        if (m.codeOff > 0 && m.codeByteSize > 0) {
                            byte[] code = slice(dexBytes, m.codeOff, m.codeByteSize);
                            if (code != null) {
                                String mName = DexInfo.sanitizeMethodName(m.name);
                                int mu = mUse.containsKey(mName) ? mUse.get(mName) + 1 : 1;
                                mUse.put(mName, mu);
                                if (mu > 1) mName = mName + "_" + mu;
                                putEntry(zos, dir + "classes/" + sanitized + "/" + mName + ".code.bin", code, res);
                            }
                        }
                    }
                    sb.append("\nCatatan: file .txt ini hanya INFO — mengeditnya TIDAK mengubah .dex.\n");
                    putText(zos, dir + "classes/" + sanitized + ".txt", sb.toString(), res);
                    clsCount++;
                    mtdCount += cd.allMethods().size();
                    fldCount += cd.fields.size();
                }
            }
        } catch (Exception e) {
            if (log != null) log.log("  PERINGATAN pecah isi .dex gagal (" + de.path + "): " + e.getMessage()
                    + " — file utuh tetap diekspor.");
        }
        res.totalClasses += clsCount;
        res.totalMethods += mtdCount;
        res.totalFields += fldCount;
        res.totalStrings += strCount;
        return new int[]{clsCount, mtdCount, fldCount, strCount};
    }
}

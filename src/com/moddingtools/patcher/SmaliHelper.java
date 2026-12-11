package com.moddingtools.patcher;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jf.baksmali.Adaptors.ClassDefinition;
import org.jf.baksmali.Baksmali;
import org.jf.baksmali.BaksmaliOptions;
import org.jf.baksmali.formatter.BaksmaliWriter;
import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedClassDef;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.smali.Smali;
import org.jf.smali.SmaliOptions;
import org.jf.util.ClassFileNameHandler;

/**
 * Smali lengkap untuk layar "Dex Patches" (v2.2 bagian 2):
 * dex -> smali (baksmali/dexlib2) dan smali -> dex (smali assembler).
 * Java murni + library smali/baksmali/dexlib2 2.5.2 (Maven Central,
 * hanya di classpath compile + d8 — BUKAN file di APK).
 *
 * - Disassemble: coba Baksmali.disassembleDexFile (cepat, 2 thread).
 *   Bila gagal, fallback per-class (ClassDefinition) supaya satu class
 *   yang rusak tidak menggagalkan seluruh export — class yang gagal
 *   dicatat di log + dihitung, sisanya tetap diekspor.
 * - Assemble: Smali.assemble(SmaliOptions, dirSmali) -> file .dex.
 *   Hasil divalidasi DexInfo.requireDex oleh pemanggil.
 * - Struktur di ZIP: smali/&lt;nama-dex-tanpa-.dex&gt;/&lt;paket&gt;/&lt;Kelas&gt;.smali
 *   (mis. smali/classes/com/example/Foo.smali).
 *
 * BATAS JUJUR: round-trip smali TIDAK byte-identik dengan .dex asli
 * (itu normal — baksmali/smali menulis ulang dex); yang dijamin SAMA
 * adalah jumlah class/method + isi yang diedit. Api level diambil dari
 * versi dex (035->24, 037->26, 038->28, 039->33).
 */
public final class SmaliHelper {

    /** Callback progres + log (boleh null — dipakai doDexExport/doDexRebuild). */
    public interface Progress {
        void onProgress(long done, long total);
        void onLog(String s);
    }

    public static class DisassembleResult {
        public int smaliFiles;        // file .smali yang berhasil ditulis
        public int failedClasses;     // class yang gagal di-disassemble
        public List<String> failedClassNames = new ArrayList<String>();
        public int apiLevel;
        public int totalClasses;
    }

    private SmaliHelper() {}

    /** Versi dex ("035"/"037"/...) -> api level Android untuk dexlib2/smali. */
    public static int apiLevelForDexVersion(String version) {
        if ("035".equals(version)) return 24;
        if ("037".equals(version)) return 26;
        if ("038".equals(version)) return 28;
        if ("039".equals(version)) return 33;
        return 28;
    }

    /** 3 digit versi dari magic dex (byte 4-6), "" bila bukan dex. */
    public static String dexVersion(byte[] dexBytes) {
        if (dexBytes == null || dexBytes.length < 7) return "";
        if (dexBytes[0] != 'd' || dexBytes[1] != 'e' || dexBytes[2] != 'x' || dexBytes[3] != '\n') return "";
        try {
            return new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]}, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    /** Prefix folder smali di ZIP untuk satu file .dex ("smali/classes/"). */
    public static String smaliPrefix(String dexFileName) {
        String name = DexExporter.fileNameOf(dexFileName);
        String base = name.replaceAll("(?i)\\.dex$", "");
        return "smali/" + base + "/";
    }

    public static int countSmaliFiles(File dir) {
        if (dir == null || !dir.isDirectory()) return 0;
        int n = 0;
        File[] kids = dir.listFiles();
        if (kids == null) return 0;
        for (File k : kids) {
            if (k.isDirectory()) n += countSmaliFiles(k);
            else if (k.getName().toLowerCase().endsWith(".smali")) n++;
        }
        return n;
    }

    public static void deleteRecursively(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    private static void log(Progress p, String s) {
        if (p != null) p.onLog(s);
    }

    /**
     * Disassemble satu file .dex (byte) ke folder outDir (file .smali
     * mengikuti struktur paket). Mengembalikan hasil + jumlah gagal.
     */
    public static DisassembleResult disassembleDex(byte[] dexBytes, File outDir,
                                                   Progress progress) throws IOException {
        DexInfo.requireDex(dexBytes, "data DEX untuk smali");
        String version = dexVersion(dexBytes);
        int api = apiLevelForDexVersion(version);
        DisassembleResult res = new DisassembleResult();
        res.apiLevel = api;
        if (outDir == null) throw new IOException("Folder output smali null");
        outDir.mkdirs();

        File tmpDex = File.createTempFile("smali-in-", ".dex");
        try {
            FileOutputStream fos = new FileOutputStream(tmpDex);
            try { fos.write(dexBytes); } finally { fos.close(); }
            DexBackedDexFile dexFile = DexFileFactory.loadDexFile(tmpDex, Opcodes.forApi(api));
            Set<? extends DexBackedClassDef> classes = dexFile.getClasses();
            res.totalClasses = (classes == null) ? 0 : classes.size();
            BaksmaliOptions options = new BaksmaliOptions();
            options.apiLevel = api;
            if (progress != null) progress.onProgress(0, 1);
            boolean ok = false;
            try {
                ok = Baksmali.disassembleDexFile(dexFile, outDir, 2, options);
            } catch (Exception e) {
                log(progress, "  disassemble cepat gagal (" + e.getMessage()
                        + ") — fallback per-class.");
                ok = false;
            }
            if (ok) {
                res.smaliFiles = countSmaliFiles(outDir);
                if (res.smaliFiles <= 0) {
                    // disassemble "berhasil" tapi tidak ada file — anggap gagal, fallback.
                    log(progress, "  disassemble cepat tidak menghasilkan file .smali — fallback per-class.");
                    ok = false;
                }
            }
            if (!ok) {
                // Fallback per-class: bersihkan hasil parsial, tulis ulang class per class.
                deleteRecursively(outDir);
                outDir.mkdirs();
                int done = 0;
                int total = res.totalClasses;
                for (ClassDef cd : classes) {
                    done++;
                    try {
                        writeSingleClass(options, cd, outDir);
                        res.smaliFiles++;
                    } catch (Exception e) {
                        res.failedClasses++;
                        String name = cd.getType();
                        res.failedClassNames.add(name);
                        log(progress, "  smali gagal untuk class " + name + ": " + e.getMessage());
                    }
                    if (progress != null) progress.onProgress(done, Math.max(total, 1));
                }
            } else {
                if (progress != null) progress.onProgress(1, 1);
            }
        } finally {
            tmpDex.delete();
        }
        return res;
    }

    /** Tulis satu class menjadi satu file .smali (dipakai fallback per-class). */
    private static void writeSingleClass(BaksmaliOptions options, ClassDef classDef,
                                         File outDir) throws IOException {
        ClassFileNameHandler handler = new ClassFileNameHandler(outDir, ".smali");
        File outFile = handler.getUniqueFilenameForClass(classDef.getType());
        File parent = outFile.getParentFile();
        if (parent != null) parent.mkdirs();
        Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(outFile), "UTF-8"));
        try {
            BaksmaliWriter bw = new BaksmaliWriter(w);
            new ClassDefinition(options, classDef).writeTo(bw);
            bw.flush();
        } finally {
            w.close();
        }
    }

    /**
     * Rakit balik folder .smali (rekursif) menjadi file .dex.
     * Melempar IOException bila assemble gagal (return false / exception).
     */
    public static void assembleSmaliDir(File smaliDir, File outDex, int apiLevel,
                                        Progress progress) throws IOException {
        if (smaliDir == null || !smaliDir.isDirectory())
            throw new IOException("Folder smali tidak ditemukan: "
                    + (smaliDir == null ? "-" : smaliDir.getAbsolutePath()));
        int count = countSmaliFiles(smaliDir);
        if (count <= 0)
            throw new IOException("Folder smali kosong (tidak ada file .smali): "
                    + smaliDir.getAbsolutePath());
        File parent = outDex.getParentFile();
        if (parent != null) parent.mkdirs();
        SmaliOptions opts = new SmaliOptions();
        opts.apiLevel = apiLevel;
        opts.outputDexFile = outDex.getAbsolutePath();
        opts.jobs = 2;
        if (progress != null) progress.onProgress(0, 1);
        boolean ok;
        try {
            ok = Smali.assemble(opts, smaliDir.getAbsolutePath());
        } catch (Exception e) {
            throw new IOException("Smali assemble gagal: " + e.getMessage());
        }
        if (!ok) {
            throw new IOException("Smali assemble gagal (return false) — periksa file .smali "
                    + "(kemungkinan ada sintaks smali yang salah di salah satu file).");
        }
        if (progress != null) progress.onProgress(1, 1);
        if (!outDex.isFile() || outDex.length() <= 0)
            throw new IOException("Smali assemble selesai tapi file .dex hasil tidak ada/kosong: "
                    + outDex.getAbsolutePath());
    }

    /** True bila ZIP berisi folder smali untuk .dex ini (minimal 1 file .smali). */
    public static boolean hasSmaliInZip(File zip, String dexEntryPath) throws IOException {
        String prefix = smaliPrefix(dexEntryPath);
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (!ze.isDirectory() && ze.getName().startsWith(prefix)
                        && ze.getName().toLowerCase().endsWith(".smali")) return true;
            }
        } finally {
            zf.close();
        }
        return false;
    }

    /** Daftar path .smali untuk .dex ini di dalam ZIP. */
    public static List<String> listSmaliPathsInZip(File zip, String dexEntryPath) throws IOException {
        String prefix = smaliPrefix(dexEntryPath);
        List<String> out = new ArrayList<String>();
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (!ze.isDirectory() && ze.getName().startsWith(prefix)
                        && ze.getName().toLowerCase().endsWith(".smali")) out.add(ze.getName());
            }
        } finally {
            zf.close();
        }
        return out;
    }

    /**
     * Ekstrak semua file .smali untuk .dex ini dari ZIP ke outDir
     * (struktur paket dipertahankan). Mengembalikan jumlah file.
     */
    public static int extractSmaliToDir(File zip, String dexEntryPath, File outDir) throws IOException {
        String prefix = smaliPrefix(dexEntryPath);
        int count = 0;
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                String name = ze.getName();
                if (ze.isDirectory() || !name.startsWith(prefix)
                        || !name.toLowerCase().endsWith(".smali")) continue;
                String rel = name.substring(prefix.length());
                if (rel.length() == 0 || rel.contains("..")) continue;
                File out = new File(outDir, rel);
                File parent = out.getParentFile();
                if (parent != null) parent.mkdirs();
                InputStream in = zf.getInputStream(ze);
                try {
                    FileOutputStream fos = new FileOutputStream(out);
                    try { ZipUtil.copyStream(in, fos); } finally { fos.close(); }
                } finally {
                    in.close();
                }
                count++;
            }
        } finally {
            zf.close();
        }
        return count;
    }
}

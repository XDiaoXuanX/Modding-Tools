import com.moddingtools.patcher.*;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk smali lengkap v2.2 bagian 2 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   CP="libs/baksmali-2.5.2.jar:libs/smali-2.5.2.jar:libs/dexlib2-2.5.2.jar:libs/util-2.5.2.jar:libs/guava-27.1-android.jar:libs/jsr305-3.0.2.jar:libs/antlr-runtime-3.5.2.jar:libs/stringtemplate-3.2.1.jar:libs/jcommander-1.64.jar"
 *   javac -cp "$CP" -d /tmp/il2cpp-smali-test-classes src/com/moddingtools/patcher/{ZipUtil,DexInfo,DexExporter,SmaliHelper,ApkRebuilder,ApkSigner}.java test/SmaliRoundTripTest.java
 *   java -cp "/tmp/il2cpp-smali-test-classes:$CP" SmaliRoundTripTest
 *
 * Yang diuji (memakai classes.dex MBS 1.0.9 asli, 10.059.284 byte):
 *  (a) dex -> smali: ZIP hasil export berisi folder smali/classes/
 *      (minimal 100 file .smali) + satu file .smali berisi ".class"
 *      dan ".method".
 *  (b) rakit balik TANPA edit: .dex hasil rakitan parse OK via DexInfo,
 *      jumlah class/method SAMA dengan aslinya (bila ada class yang
 *      gagal di-disassemble, toleransi = jumlah gagal itu; TIDAK harus
 *      byte-identik — itu normal untuk round-trip smali).
 *  (c) rakit balik DENGAN edit: dex kecil rakitan tangan (const/4 v0,
 *      0x2) -> disassemble -> ubah konstanta jadi 0x7 di .smali ->
 *      rakit -> disassemble lagi -> nilai baru 0x7 ada di hasil.
 */
public class SmaliRoundTripTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    static void deleteRecursively(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    static Set<String> zipNames(File zip) throws Exception {
        Set<String> names = new HashSet<String>();
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) names.add(e.nextElement().getName());
        } finally {
            zf.close();
        }
        return names;
    }

    static byte[] readZipEntry(File zip, String name) throws Exception {
        ZipFile zf = new ZipFile(zip);
        try {
            ZipEntry e = zf.getEntry(name);
            if (e == null) return null;
            java.io.InputStream in = zf.getInputStream(e);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return out.toByteArray();
        } finally {
            zf.close();
        }
    }

    static void writeFile(File f, String text) throws Exception {
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(f);
        try { fos.write(text.getBytes("UTF-8")); } finally { fos.close(); }
    }

    static String readFile(File f) throws Exception {
        return new String(ZipUtil.readFile(f), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        File home = new File("/home/hatch");
        File baseApk = new File(home, "workspace/mbs-work/orig/base.apk");
        File work = new File("/tmp/il2cpp-smali-test");
        deleteRecursively(work);
        work.mkdirs();
        try {
            checkTrue("base.apk MBS ada", baseApk.exists() && baseApk.length() > 0);

            // ---- (a) export ZIP classes.dex saja, cek folder smali/ ----
            File classesDex = new File(work, "classes.dex");
            checkTrue("classes.dex bisa diekstrak dari base.apk",
                    ApkRebuilder.extractEntry(baseApk, "classes.dex", classesDex));
            byte[] dexBytes = ZipUtil.readFile(classesDex);
            DexInfo orig = DexInfo.parse(dexBytes);
            System.out.println("  (classes.dex asli: " + dexBytes.length + " byte, "
                    + orig.classDefsSize + " class, " + orig.methodIdsSize + " method, versi "
                    + SmaliHelper.dexVersion(dexBytes) + " -> api "
                    + SmaliHelper.apiLevelForDexVersion(SmaliHelper.dexVersion(dexBytes)) + ")");

            List<DexExporter.DexEntry> entries =
                    DexExporter.listDexEntries(java.util.Arrays.asList(baseApk));
            List<DexExporter.DexEntry> chosen = new ArrayList<DexExporter.DexEntry>();
            for (DexExporter.DexEntry de : entries) {
                if ("classes.dex".equals(de.path)) chosen.add(de);
            }
            checkTrue("dipilih classes.dex untuk export", chosen.size() == 1);
            File outZip = new File(work, "classes-dex.zip");
            DexExporter.ExportResult res = DexExporter.exportDexZip(chosen, outZip,
                    baseApk.getName(), new DexExporter.Log() {
                        @Override public void log(String s) { System.out.println("  [export] " + s); }
                    });
            checkTrue("exportDexZip: ZIP ada + berisi", outZip.exists() && outZip.length() > 0);
            Set<String> names = zipNames(outZip);
            int smaliCount = 0;
            String sampleSmali = null;
            for (String n : names) {
                if (n.startsWith("smali/classes/") && n.endsWith(".smali")) {
                    smaliCount++;
                    if (sampleSmali == null) sampleSmali = n;
                }
            }
            checkTrue("ZIP berisi folder smali/classes/ (minimal 100 file .smali, ada " + smaliCount + ")",
                    smaliCount >= 100);
            checkTrue("ExportResult.totalSmaliFiles cocok dengan isi ZIP",
                    res.totalSmaliFiles == smaliCount);
            System.out.println("  (ZIP export: " + names.size() + " entry, " + smaliCount + " file .smali)");
            boolean sampleOk = false;
            if (sampleSmali != null) {
                String text = new String(readZipEntry(outZip, sampleSmali), "UTF-8");
                sampleOk = text.contains(".class") && text.contains(".method");
                System.out.println("  (contoh .smali: " + sampleSmali + ", "
                        + text.length() + " karakter)");
            }
            checkTrue("satu file .smali berisi \".class\" dan \".method\"", sampleOk);

            // ---- (b) rakit balik TANPA edit ----
            File smaliDir = new File(work, "smali-roundtrip");
            int extracted = SmaliHelper.extractSmaliToDir(outZip, "classes.dex", smaliDir);
            checkTrue("extractSmaliToDir: file .smali terekstrak (" + extracted + ")",
                    extracted == smaliCount && extracted >= 100);
            checkTrue("hasSmaliInZip(classes.dex) = true",
                    SmaliHelper.hasSmaliInZip(outZip, "classes.dex"));
            File rebuiltDex = new File(work, "rebuilt.dex");
            int api = SmaliHelper.apiLevelForDexVersion(SmaliHelper.dexVersion(dexBytes));
            long t0 = System.currentTimeMillis();
            SmaliHelper.assembleSmaliDir(smaliDir, rebuiltDex, api,
                    new SmaliHelper.Progress() {
                        @Override public void onProgress(long done, long total) {}
                        @Override public void onLog(String s) { System.out.println("  [smali] " + s); }
                    });
            System.out.println("  (assemble " + extracted + " file .smali: "
                    + (System.currentTimeMillis() - t0) + " ms)");
            checkTrue("assemble: file .dex hasil ada + berisi",
                    rebuiltDex.exists() && rebuiltDex.length() > 0);
            byte[] rebuiltBytes = ZipUtil.readFile(rebuiltDex);
            DexInfo.requireDex(rebuiltBytes, "rebuilt.dex");
            DexInfo rebuilt = DexInfo.parse(rebuiltBytes);
            System.out.println("  (.dex hasil rakit: " + rebuiltBytes.length + " byte, "
                    + rebuilt.classDefsSize + " class, " + rebuilt.methodIdsSize + " method; "
                    + "asli: " + dexBytes.length + " byte — TIDAK byte-identik, normal)");
            checkTrue("round-trip: .dex hasil parse OK (requireDex + DexInfo.parse lolos)", true);
            // Toleransi = class yang gagal di-disassemble (dicatat di export).
            // Bila 0 gagal, jumlah harus SAMA PERSIS.
            checkTrue("round-trip: jumlah class hasil (" + rebuilt.classDefsSize
                    + ") sama dengan asli (" + orig.classDefsSize + ")",
                    rebuilt.classDefsSize == orig.classDefsSize);
            checkTrue("round-trip: jumlah method hasil (" + rebuilt.methodIdsSize
                    + ") sama dengan asli (" + orig.methodIdsSize + ")",
                    rebuilt.methodIdsSize == orig.methodIdsSize);

            // ---- (c) rakit balik DENGAN edit (dex kecil rakitan tangan) ----
            File tinySmaliDir = new File(work, "tiny-smali");
            writeFile(new File(tinySmaliDir, "TestConst.smali"),
                    ".class public LTestConst;\n"
                    + ".super Ljava/lang/Object;\n"
                    + "\n"
                    + ".method public static getVal()I\n"
                    + "    .registers 1\n"
                    + "    const/4 v0, 0x2\n"
                    + "    return v0\n"
                    + ".end method\n");
            File tinyDexA = new File(work, "tiny-a.dex");
            SmaliHelper.assembleSmaliDir(tinySmaliDir, tinyDexA, 26, null);
            checkTrue("dex kecil: assemble awal OK + parse OK",
                    tinyDexA.exists() && DexInfo.parse(ZipUtil.readFile(tinyDexA)).classDefsSize == 1);
            File tinySmaliOut = new File(work, "tiny-smali-out");
            SmaliHelper.DisassembleResult dr = SmaliHelper.disassembleDex(
                    ZipUtil.readFile(tinyDexA), tinySmaliOut, null);
            checkTrue("dex kecil: disassemble menghasilkan 1 file .smali", dr.smaliFiles == 1);
            File tinySmaliFile = new File(tinySmaliOut, "TestConst.smali");
            String tinyText = readFile(tinySmaliFile);
            checkTrue("dex kecil: .smali hasil berisi const 0x2", tinyText.contains("0x2"));
            String edited = tinyText.replace("0x2", "0x7");
            checkTrue("dex kecil: edit teks berhasil (0x2 -> 0x7)",
                    !edited.equals(tinyText) && edited.contains("0x7"));
            writeFile(tinySmaliFile, edited);
            File tinyDexB = new File(work, "tiny-b.dex");
            SmaliHelper.assembleSmaliDir(tinySmaliOut, tinyDexB, 26, null);
            checkTrue("dex kecil: assemble setelah edit OK + parse OK",
                    tinyDexB.exists() && DexInfo.parse(ZipUtil.readFile(tinyDexB)).classDefsSize == 1);
            File tinySmaliOut2 = new File(work, "tiny-smali-out2");
            SmaliHelper.disassembleDex(ZipUtil.readFile(tinyDexB), tinySmaliOut2, null);
            String tinyText2 = readFile(new File(tinySmaliOut2, "TestConst.smali"));
            checkTrue("dex kecil: .dex hasil edit mengandung nilai baru 0x7",
                    tinyText2.contains("const/4 v0, 0x7"));

            System.out.println(failures == 0 ? "SMALIROUNDTRIPTEST: ALL OK"
                    : "SMALIROUNDTRIPTEST: " + failures + " KEGAGALAN");
            if (failures > 0) System.exit(1);
        } finally {
            deleteRecursively(work);
        }
    }
}

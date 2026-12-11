import com.moddingtools.patcher.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk layar Dex Patches v2.2 bagian 1 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/DexExportTest.java
 *   java -cp /tmp/il2cpp-test-classes DexExportTest
 *
 * Yang diuji (tanpa HP, memakai base.apk MBS 1.0.9 asli):
 *  (a) DexInfo: classes.dex asli lolos requireDex + parse (header + class).
 *  (b) DexExporter.listDexEntries: menemukan classes.dex (+ classes2/3.dex)
 *      di base.apk, dengan ukuran + SHA-256 yang benar.
 *  (c) DexExporter.exportDexZip: ZIP hasil export berisi file .dex UTUH +
 *      tables/<nama>.bin + classes/<Nama>.txt (minimal 1 class file) +
 *      info header (dex-info/*.dex-info.txt).
 *  (d) DexExporter.readDexFromZip + listDexPathsInZip: .dex yang dibaca
 *      balik dari ZIP SHA-256-nya SAMA dengan .dex asli.
 *  (e) Rebuild dari ZIP: ApkRebuilder.rebuildApk(base.apk, dexDariZip,
 *      "classes.dex", ...) -> APK hasil berisi classes.dex yang SAMA
 *      (SHA-256 cocok) + bisa di-sign V1+V2 (verifySchemes v1+v2 true).
 *
 * BATAS bagian 1 yang sengaja TIDAK diuji di sini: rakit balik edit
 * .txt/.bin menjadi .dex (smali lengkap adalah bagian 2).
 */
public class DexExportTest {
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

    public static void main(String[] args) throws Exception {
        File home = new File("/home/hatch");
        File baseApk = new File(home, "workspace/mbs-work/orig/base.apk");
        File work = new File("/tmp/il2cpp-dex-test");
        deleteRecursively(work);
        work.mkdirs();
        try {
            checkTrue("base.apk MBS ada", baseApk.exists() && baseApk.length() > 0);

            // ---- (a) DexInfo: parse classes.dex asli ----
            File classesDex = new File(work, "classes.dex");
            checkTrue("classes.dex bisa diekstrak dari base.apk",
                    ApkRebuilder.extractEntry(baseApk, "classes.dex", classesDex));
            byte[] dexBytes = ZipUtil.readFile(classesDex);
            DexInfo.requireDex(dexBytes, "classes.dex");
            checkTrue("requireDex(classes.dex) lolos", true);
            DexInfo dex = DexInfo.parse(dexBytes);
            checkTrue("DexInfo.parse: class_count > 0 (" + dex.classDefsSize + ")",
                    dex.classDefsSize > 0);
            checkTrue("DexInfo.parse: string_ids > 0 (" + dex.stringIdsSize + ")",
                    dex.stringIdsSize > 0);
            System.out.println("  (classes.dex: " + dexBytes.length + " byte, "
                    + dex.classDefsSize + " class, "
                    + dex.stringIdsSize + " string, "
                    + dex.methodIdsSize + " method)");

            // ---- (b) listDexEntries ----
            List<DexExporter.DexEntry> entries =
                    DexExporter.listDexEntries(Arrays.asList(baseApk));
            checkTrue("listDexEntries menemukan >= 1 .dex (" + entries.size() + ")",
                    entries.size() >= 1);
            DexExporter.DexEntry first = null;
            for (DexExporter.DexEntry de : entries) {
                if ("classes.dex".equals(de.path)) first = de;
            }
            checkTrue("listDexEntries menemukan classes.dex", first != null);
            if (first != null) {
                checkTrue("entry classes.dex ukuran cocok",
                        first.size == dexBytes.length);
                checkTrue("entry classes.dex SHA-256 cocok",
                        first.sha256.equals(ZipUtil.sha256Hex(classesDex)));
                System.out.println("  (daftar .dex: " + entries.size() + " file)");
            }

            // ---- (c) exportDexZip (semua .dex) ----
            File outZip = new File(work, "Mobile_Bus_Simulator_1.0.9-dex.zip");
            DexExporter.ExportResult res = DexExporter.exportDexZip(entries, outZip,
                    baseApk.getName(), new DexExporter.Log() {
                        @Override public void log(String s) { /* diam */ }
                    });
            checkTrue("exportDexZip: ZIP ada + berisi", outZip.exists() && outZip.length() > 0);
            Set<String> names = zipNames(outZip);
            checkTrue("ZIP berisi file .dex utuh (classes.dex)",
                    names.contains("classes.dex"));
            boolean hasTable = false, hasClass = false, hasHeaderInfo = false;
            int classCount = 0;
            for (String n : names) {
                if (n.startsWith("extracted/") && n.contains("/tables/") && n.endsWith(".bin")) hasTable = true;
                if (n.startsWith("extracted/") && n.contains("/classes/") && n.endsWith(".txt")) {
                    hasClass = true;
                    classCount++;
                }
                if (n.startsWith("dex-info/") && n.endsWith(".dex-info.txt")) hasHeaderInfo = true;
            }
            checkTrue("ZIP berisi tables/*.bin", hasTable);
            checkTrue("ZIP berisi classes/*.txt (minimal 1 class, ada " + classCount + ")", hasClass);
            checkTrue("ZIP berisi dex-info/*.dex-info.txt (info header)", hasHeaderInfo);
            System.out.println("  (ZIP export: " + names.size() + " entry, " + res.summary.replace("\n", " | ") + ")");

            // ---- (d) baca balik .dex dari ZIP ----
            List<String> zipDex = DexExporter.listDexPathsInZip(outZip);
            checkTrue("listDexPathsInZip menemukan classes.dex", zipDex.contains("classes.dex"));
            byte[] back = DexExporter.readDexFromZip(outZip, "classes.dex");
            checkTrue("readDexFromZip: SHA-256 sama dengan .dex asli",
                    ZipUtil.sha256Hex(back).equals(ZipUtil.sha256Hex(classesDex)));
            DexInfo.requireDex(back, "classes.dex");
            checkTrue("readDexFromZip: .dex hasil baca tetap valid (requireDex lolos)", true);

            // ---- (e) rebuild dari ZIP + sign V1+V2 ----
            File rebuilt = new File(work, "rebuilt.apk");
            ApkRebuilder.rebuildApk(baseApk, back, "classes.dex", rebuilt);
            checkTrue("rebuild: APK hasil ada + berisi", rebuilt.exists() && rebuilt.length() > 0);
            File rebuiltDex = new File(work, "classes-rebuilt.dex");
            checkTrue("rebuild: classes.dex bisa diekstrak dari APK hasil",
                    ApkRebuilder.extractEntry(rebuilt, "classes.dex", rebuiltDex));
            checkTrue("rebuild: classes.dex di APK hasil SHA-256 sama dengan asli",
                    ZipUtil.sha256Hex(rebuiltDex).equals(ZipUtil.sha256Hex(classesDex)));

            File keyDir = new File(work, "signing");
            File signed = new File(work, "rebuilt-signed.apk");
            ApkSigner.SignOptions o = new ApkSigner.SignOptions();
            o.v1 = true; o.v2 = true; o.v3 = false; o.v4 = false;
            ApkSigner.SignResult sr = ApkSigner.signApkWithOptions(rebuilt, signed, keyDir, o,
                    new File(work, "rebuilt-signed.apk.idsig"));
            checkTrue("sign V1+V2: signed.apk ada + berisi", signed.exists() && signed.length() > 0);
            ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, null);
            checkTrue("sign V1+V2: verifySchemes.v1=true", rep.v1);
            checkTrue("sign V1+V2: verifySchemes.v2=true", rep.v2);
            System.out.println("  (laporan skema: " + rep.details + ")");

            System.out.println(failures == 0 ? "DEXEXPORTTEST: ALL OK"
                    : "DEXEXPORTTEST: " + failures + " KEGAGALAN");
            if (failures > 0) System.exit(1);
        } finally {
            deleteRecursively(work);
        }
    }
}

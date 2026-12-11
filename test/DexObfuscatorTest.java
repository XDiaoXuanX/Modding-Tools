import com.moddingtools.patcher.*;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk Protector v2.6 BAGIAN 1A — DexObfuscator (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -encoding UTF-8 -d /tmp/il2cpp-test-classes <logic sources> test/DexObfuscatorTest.java
 *   java -cp /tmp/il2cpp-test-classes DexObfuscatorTest
 *
 * Yang diuji (tanpa HP, memakai base.apk MBS 1.0.9 asli):
 *  (a) dex hasil parse OK via DexInfo.requireDex + parse; jumlah class,
 *      method dan field SAMA dengan asli; versi dex tetap 037.
 *  (b) keep dari manifest: keepClassNamesFromManifest menemukan class
 *      activity utama MBS (UnityPlayerActivity); class keep itu TIDAK
 *      berubah nama di dex hasil (cek di daftar class DexInfo.parse),
 *      begitu pula semua keep lain yang didefinisikan di dex itu.
 *  (c) sebagian besar nama class/method lain berubah jadi nama pendek:
 *      renamedClasses > 50% dari class yang didefinisikan (di luar keep)
 *      dan contoh method hasil rename bernama pendek (panjang <= 3) yang
 *      TIDAK ADA di dex asli (jadi terbukti hasil rename, bukan nama
 *      pendek yang sudah ada).
 *  (d) rebuild: ApkRebuilder.rebuildApk(base.apk, dexHasilObfuscate,
 *      "classes.dex", outApk) berhasil + APK hasil bisa di-sign V1+V2
 *      (verifySchemes v1+v2 true, pola SignSchemesTest).
 *  (e) multi-dex: classes.dex + classes2.dex + classes3.dex dalam SATU
 *      Session, obfuscateAll mengembalikan jumlah dex yang sama,
 *      ketiganya parse OK dengan jumlah class sama, dan rename
 *      konsisten lintas dex (descriptor lama hilang dari dex pendefinisi
 *      maupun dari referensi di dex lain, dan dex1 hasil mereferensi
 *      class yang didefinisikan di dex2 hasil).
 */
public class DexObfuscatorTest {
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

    static Set<String> classDescriptors(DexInfo dex) {
        Set<String> out = new HashSet<String>();
        for (DexInfo.ClassDef cd : dex.classDefs) out.add(cd.className);
        return out;
    }

    public static void main(String[] args) throws Exception {
        File home = new File("/home/hatch");
        File baseApk = new File(home, "workspace/mbs-work/orig/base.apk");
        File work = new File("/tmp/il2cpp-obf-test");
        deleteRecursively(work);
        work.mkdirs();
        try {
            checkTrue("base.apk MBS ada", baseApk.exists() && baseApk.length() > 0);
            byte[] dex1 = readZipEntry(baseApk, "classes.dex");
            byte[] dex2 = readZipEntry(baseApk, "classes2.dex");
            byte[] dex3 = readZipEntry(baseApk, "classes3.dex");
            byte[] axml = readZipEntry(baseApk, "AndroidManifest.xml");
            checkTrue("classes.dex ada", dex1 != null && dex1.length > 0);
            checkTrue("classes2.dex ada", dex2 != null && dex2.length > 0);
            checkTrue("classes3.dex ada", dex3 != null && dex3.length > 0);
            checkTrue("AndroidManifest.xml ada", axml != null && axml.length > 0);

            // ---- keep dari manifest ----
            Set<String> keep = DexObfuscator.keepClassNamesFromManifest(axml);
            checkTrue("keepClassNamesFromManifest menemukan >= 10 class (" + keep.size() + ")",
                    keep.size() >= 10);
            checkTrue("keep menemukan UnityPlayerActivity",
                    keep.contains("com.unity3d.player.UnityPlayerActivity"));
            System.out.println("  (keep: " + keep.size() + " class dari manifest)");

            DexObfuscator.Log quiet = new DexObfuscator.Log() {
                @Override public void log(String s) { /* diam */ }
            };

            // ---- (a) obfuscate classes.dex ----
            DexInfo orig1 = DexInfo.parse(dex1);
            System.out.println("  (classes.dex asli: " + dex1.length + " byte, "
                    + orig1.classDefsSize + " class, " + orig1.methodIdsSize + " method, "
                    + orig1.fieldIdsSize + " field)");
            DexObfuscator.Session s1 = new DexObfuscator.Session();
            s1.addDex(dex1, keep);
            List<byte[]> out1 = s1.obfuscateAll(quiet);
            byte[] obf1 = out1.get(0);
            DexInfo.requireDex(obf1, "classes.dex hasil obfuscate");
            checkTrue("(a) requireDex(dex hasil) lolos", true);
            DexInfo res1 = DexInfo.parse(obf1);
            checkTrue("(a) dex hasil versi tetap 037 (\"" + res1.version + "\")",
                    "037".equals(res1.version));
            checkTrue("(a) jumlah class sama (" + res1.classDefsSize + ")",
                    res1.classDefsSize == orig1.classDefsSize);
            checkTrue("(a) jumlah method sama (" + res1.methodIdsSize + ")",
                    res1.methodIdsSize == orig1.methodIdsSize);
            checkTrue("(a) jumlah field sama (" + res1.fieldIdsSize + ")",
                    res1.fieldIdsSize == orig1.fieldIdsSize);
            DexObfuscator.ObfuscateResult r1 = s1.results().get(0);
            System.out.println("  (hasil: " + r1.summary + ")");

            // ---- (b) keep di classes3.dex (tempat UnityPlayerActivity didefinisikan) ----
            DexInfo orig3 = DexInfo.parse(dex3);
            byte[] obf3 = DexObfuscator.obfuscateDex(dex3, keep, quiet);
            DexInfo res3 = DexInfo.parse(obf3);
            Set<String> orig3Classes = classDescriptors(orig3);
            Set<String> res3Classes = classDescriptors(res3);
            checkTrue("(b) UnityPlayerActivity tidak berubah nama",
                    res3Classes.contains("Lcom/unity3d/player/UnityPlayerActivity;"));
            int keepDefined3 = 0, keepUnchanged3 = 0;
            for (String k : keep) {
                String d = DexObfuscator.toDescriptor(k);
                if (orig3Classes.contains(d)) {
                    keepDefined3++;
                    if (res3Classes.contains(d)) keepUnchanged3++;
                }
            }
            checkTrue("(b) semua keep yang didefinisikan di classes3.dex tidak berubah ("
                    + keepUnchanged3 + "/" + keepDefined3 + ")",
                    keepDefined3 > 0 && keepUnchanged3 == keepDefined3);
            System.out.println("  (keep di classes3.dex: " + keepDefined3 + " class)");

            // ---- (c) rename mayoritas + contoh method pendek ----
            int nonKeep = r1.classCount - r1.keptClasses;
            checkTrue("(c) renamedClasses > 50% class non-keep ("
                    + r1.renamedClasses + "/" + nonKeep + ")",
                    nonKeep > 0 && r1.renamedClasses * 2 > nonKeep);
            checkTrue("(c) renamedMethods > 0 (" + r1.renamedMethods + ")",
                    r1.renamedMethods > 0);
            checkTrue("(c) renamedFields > 0 (" + r1.renamedFields + ")",
                    r1.renamedFields > 0);
            // Nama method asli (semua method_ids) — contoh rename harus nama yang
            // TIDAK ADA di dex asli, supaya terbukti hasil rename.
            Set<String> origMethodNames = new HashSet<String>();
            for (DexInfo.DexMethod m : orig1.methods) origMethodNames.add(m.name);
            String example = null;
            for (DexInfo.ClassDef cd : res1.classDefs) {
                if (!cd.className.matches("L[a-z]{1,3};")) continue; // class hasil rename
                for (DexInfo.DexMethod m : cd.allMethods()) {
                    if (m.name.length() <= 3 && !"<init>".equals(m.name)
                            && !"<clinit>".equals(m.name)
                            && !origMethodNames.contains(m.name)) {
                        example = cd.className + "." + m.name;
                        break;
                    }
                }
                if (example != null) break;
            }
            checkTrue("(c) contoh method hasil rename bernama pendek (<= 3): " + example,
                    example != null);
            System.out.println("  (contoh rename: " + example + ")");

            // ---- (d) rebuild + sign V1+V2 ----
            File rebuilt = new File(work, "rebuilt-obf.apk");
            ApkRebuilder.rebuildApk(baseApk, obf1, "classes.dex", rebuilt);
            checkTrue("(d) rebuild: APK hasil ada + berisi",
                    rebuilt.exists() && rebuilt.length() > 0);
            File rebuiltDex = new File(work, "classes-obf.dex");
            checkTrue("(d) rebuild: classes.dex bisa diekstrak dari APK hasil",
                    ApkRebuilder.extractEntry(rebuilt, "classes.dex", rebuiltDex));
            checkTrue("(d) rebuild: classes.dex di APK hasil SHA-256 sama dengan dex obfuscate",
                    ZipUtil.sha256Hex(rebuiltDex).equals(ZipUtil.sha256Hex(obf1)));
            File keyDir = new File(work, "signing");
            File signed = new File(work, "rebuilt-obf-signed.apk");
            ApkSigner.SignOptions o = new ApkSigner.SignOptions();
            o.v1 = true; o.v2 = true; o.v3 = false; o.v4 = false;
            ApkSigner.signApkWithOptions(rebuilt, signed, keyDir, o,
                    new File(work, "rebuilt-obf-signed.apk.idsig"));
            checkTrue("(d) sign V1+V2: signed.apk ada + berisi",
                    signed.exists() && signed.length() > 0);
            ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, null);
            checkTrue("(d) sign V1+V2: verifySchemes.v1=true", rep.v1);
            checkTrue("(d) sign V1+V2: verifySchemes.v2=true", rep.v2);
            System.out.println("  (laporan skema: " + rep.details + ")");
            // Hemat /tmp: hapus APK besar setelah dicek.
            rebuilt.delete();
            signed.delete();

            // ---- (e) multi-dex: 3 dex dalam SATU Session ----
            DexInfo orig2 = DexInfo.parse(dex2);
            DexObfuscator.Session s = new DexObfuscator.Session();
            s.addDex(dex1, keep);
            s.addDex(dex2, keep);
            s.addDex(dex3, keep);
            List<byte[]> outs = s.obfuscateAll(quiet);
            checkTrue("(e) obfuscateAll mengembalikan 3 dex (" + outs.size() + ")",
                    outs.size() == 3);
            DexInfo e1 = DexInfo.parse(outs.get(0));
            DexInfo e2 = DexInfo.parse(outs.get(1));
            DexInfo e3 = DexInfo.parse(outs.get(2));
            checkTrue("(e) dex1 hasil parse OK, class sama (" + e1.classDefsSize + ")",
                    e1.classDefsSize == orig1.classDefsSize);
            checkTrue("(e) dex2 hasil parse OK, class sama (" + e2.classDefsSize + ")",
                    e2.classDefsSize == orig2.classDefsSize);
            checkTrue("(e) dex3 hasil parse OK, class sama (" + e3.classDefsSize + ")",
                    e3.classDefsSize == orig3.classDefsSize);
            List< DexObfuscator.ObfuscateResult> er = s.results();
            checkTrue("(e) results() mengembalikan 3 hasil (" + er.size() + ")",
                    er.size() == 3);
            System.out.println("  (multi-dex: " + er.get(0).summary + " | "
                    + er.get(1).summary + " | " + er.get(2).summary + ")");
            // Konsistensi lintas dex: class dari classes2.dex yang direferensi classes.dex.
            Set<String> def2 = classDescriptors(orig2);
            Set<String> def1 = classDescriptors(orig1);
            String cross = null;
            for (DexInfo.DexMethod m : orig1.methods) {
                if (def2.contains(m.className) && !def1.contains(m.className)) {
                    cross = m.className;
                    break;
                }
            }
            checkTrue("(e) ada class classes2.dex yang direferensi classes.dex", cross != null);
            if (cross != null) {
                Set<String> resE2Classes = classDescriptors(e2);
                checkTrue("(e) dex2 hasil tidak mendefinisikan descriptor lama " + cross,
                        !resE2Classes.contains(cross));
                boolean stillRef = false;
                for (DexInfo.DexMethod m : e1.methods) {
                    if (cross.equals(m.className)) { stillRef = true; break; }
                }
                checkTrue("(e) dex1 hasil tidak mereferensi descriptor lama " + cross,
                        !stillRef);
                int crossRefs = 0;
                for (DexInfo.DexMethod m : e1.methods) {
                    if (resE2Classes.contains(m.className)) crossRefs++;
                }
                checkTrue("(e) dex1 hasil mereferensi class yang didefinisikan di dex2 hasil ("
                        + crossRefs + " ref)", crossRefs > 0);
            }

            System.out.println(failures == 0 ? "DEXOBFUSCATORTEST: ALL OK"
                    : "DEXOBFUSCATORTEST: " + failures + " KEGAGALAN");
            if (failures > 0) System.exit(1);
        } finally {
            deleteRecursively(work);
        }
    }
}

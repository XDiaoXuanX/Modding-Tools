import com.moddingtools.patcher.*;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk Protector v2.9 BAGIAN 2 — FakeDex (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -encoding UTF-8 -cp <libs> -d /tmp/il2cpp-test-classes <logic sources> test/FakeDexTest.java
 *   java -cp /tmp/il2cpp-test-classes FakeDexTest [patcher-v2.9.apk] [base.apk]
 *
 * Yang diuji (tanpa HP, memakai base.apk MBS 1.0.9 asli):
 *  (a) AXML editor: manifest MBS asli TIDAK punya android:name di
 *      <application> -> setApplicationName MENAMBAH atribut (hadName
 *      false, original ""); aapt2 dump xmltree mengonfirmasi nama stub
 *      terbaca + entry lain utuh (10 activity, UnityPlayerActivity
 *      ada). Kasus GANTI: edit kedua dengan nama lain -> original =
 *      nama stub pertama, hadName true.
 *  (b) FakeDex build pada base.apk: APK hasil berisi classes.dex KECIL
 *      (fake), assets/fakedex/dex0-2.enc + config.txt, TIDAK ada dex
 *      asli tersisa; manifest android:name = stub; dekripsi offline
 *      tiap blob byte-identik dengan dex asli; config valid.
 *  (c) dexdump + DexInfo.parse pada classes.dex hasil: HANYA class
 *      stub (FdApplication/FdBootstrap/FdInjector), tidak ada nama
 *      class target yang bocor.
 *  (d) rebuild + sign V1+V2 OK pada APK hasil FakeDex
 *      (verifySchemes v1+v2 true, pola SignSchemesTest).
 *  (e) Rantai mode Semuanya (R8 -> FakeDex): dex hasil obfuscate
 *      dienkripsi -> blob terdekripsi byte-identik dengan dex
 *      obfuscate, manifest tetap stub.
 */
public class FakeDexTest {
    static int checks = 0;
    static int fails = 0;

    static final String STUB = FakeDexBuilder.STUB_APPLICATION;
    // user.home di JDK host ini bisa /root — pakai $HOME dulu.
    static String HOME = System.getenv("HOME") != null
            ? System.getenv("HOME") : System.getProperty("user.home");
    static String BT = HOME + "/workspace/tools/bt/android-14";

    static void check(boolean cond, String name) {
        checks++;
        if (cond) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        File patcherApk = new File(args.length > 0 ? args[0]
                : HOME + "/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v2.9.apk");
        File baseApk = new File(args.length > 1 ? args[1]
                : HOME + "/workspace/mbs-work/orig/base.apk");
        // /tmp di VM ini tmpfs kecil (512M) sementara base.apk ~84MB dan
        // test menulis beberapa salinan APK — pakai disk project.
        File work = new File(args.length > 2 ? args[2] : "build/fakedex-test");
        deleteRecursively(work);
        work.mkdirs();

        System.out.println("== (a) AXML editor pada manifest MBS asli ==");
        byte[] manifest = DexExporter.readEntryBytes(baseApk, "AndroidManifest.xml");
        check("".equals(AxmlEditor.getApplicationName(manifest)),
                "(a) manifest asli: application TIDAK punya android:name (kasus tambah-atribut)");
        check("com.Locos.MBS".equals(AxmlEditor.getPackageName(manifest)),
                "(a) package terbaca: com.Locos.MBS");
        AxmlEditor.Result edited = AxmlEditor.setApplicationName(manifest, STUB);
        check(!edited.hadName, "(a) atribut android:name DITAMBAH (hadName=false)");
        check("".equals(edited.originalAppClass),
                "(a) Application asli kosong (MBS tanpa Application sendiri)");
        check(edited.manifest.length > manifest.length,
                "(a) manifest hasil lebih besar (" + edited.manifest.length
                + " vs " + manifest.length + " byte)");
        File axmlApk = new File(work, "axml-edited.apk");
        replaceEntry(baseApk, axmlApk, "AndroidManifest.xml", edited.manifest);
        String tree = runAapt2Xmltree(axmlApk);
        check(tree.contains(STUB), "(a) aapt2 xmltree: android:name stub terbaca");
        check(tree.contains("UnityPlayerActivity"),
                "(a) aapt2 xmltree: entry lain utuh (UnityPlayerActivity ada)");
        check(countOccurrences(tree, "E: activity") == 10,
                "(a) aapt2 xmltree: jumlah activity tetap 10");
        // Kasus GANTI atribut yang sudah ada.
        AxmlEditor.Result edited2 =
                AxmlEditor.setApplicationName(edited.manifest, "com.example.FakeApp");
        check(edited2.hadName, "(a) edit kedua: atribut sudah ada -> DIGANTI (hadName=true)");
        check(STUB.equals(edited2.originalAppClass),
                "(a) edit kedua: original = stub pertama");
        check(STUB.equals(AxmlEditor.getApplicationName(edited.manifest)),
                "(a) getApplicationName(manifest hasil) = stub");
        File axmlApk2 = new File(work, "axml-edited2.apk");
        replaceEntry(baseApk, axmlApk2, "AndroidManifest.xml", edited2.manifest);
        check(runAapt2Xmltree(axmlApk2).contains("com.example.FakeApp"),
                "(a) aapt2 xmltree: nama ganti terbaca (com.example.FakeApp)");
        axmlApk.delete();
        axmlApk2.delete();

        System.out.println("== (b) FakeDex build pada base.apk MBS ==");
        check(patcherApk.isFile(), "(b) APK patcher v2.9 ada: " + patcherApk.getName());
        byte[] stubDex = readZipEntry(patcherApk, "assets/fd-stub.dex");
        check(stubDex != null && stubDex.length > 100,
                "(b) stub dex dibaca dari asset patcher (" + (stubDex == null ? 0 : stubDex.length) + " byte)");
        DexInfo.requireDex(stubDex, "fd-stub.dex");
        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        List<byte[]> origDex = new ArrayList<byte[]>();
        for (String p : new String[]{"classes.dex", "classes2.dex", "classes3.dex"}) {
            byte[] d = DexExporter.readEntryBytes(baseApk, p);
            inputs.add(new FakeDexBuilder.DexInput(p, d));
            origDex.add(d);
        }
        File outApk = new File(work, "fakedex-out.apk");
        FakeDexBuilder.Result r = FakeDexBuilder.build(baseApk, inputs, stubDex, outApk, null);
        check(outApk.exists() && outApk.length() > 0, "(b) APK hasil FakeDex ada + berisi");
        check(r.dexCount == 3, "(b) 3 dex dienkripsi");
        check("".equals(r.originalAppClass), "(b) Application asli kosong (MBS)");
        List<String> entries = ApkRebuilder.listEntries(outApk);
        byte[] outClasses = DexExporter.readEntryBytes(outApk, "classes.dex");
        check(outClasses.length < 100000,
                "(b) classes.dex hasil KECIL (fake: " + outClasses.length + " byte)");
        check(entries.contains("assets/fakedex/dex0.enc")
                && entries.contains("assets/fakedex/dex1.enc")
                && entries.contains("assets/fakedex/dex2.enc"),
                "(b) blob dex0-2.enc ada di assets/fakedex/");
        check(entries.contains("assets/fakedex/config.txt"),
                "(b) config.txt ada di assets/fakedex/");
        check(!entries.contains("classes2.dex") && !entries.contains("classes3.dex"),
                "(b) TIDAK ada dex asli tersisa (classes2/3.dex hilang)");
        check(!entries.contains("META-INF/MANIFEST.MF"),
                "(b) signature lama dibuang (META-INF hilang)");
        byte[] outManifest = DexExporter.readEntryBytes(outApk, "AndroidManifest.xml");
        check(STUB.equals(AxmlEditor.getApplicationName(outManifest)),
                "(b) manifest hasil: android:name = stub");
        check(runAapt2Xmltree(outApk).contains(STUB),
                "(b) aapt2 xmltree APK hasil: android:name stub terbaca");
        byte[] configBytes = DexExporter.readEntryBytes(outApk, "assets/fakedex/config.txt");
        Map<String, String> cfg = FakeDexBuilder.parseConfig(configBytes);
        check("3".equals(cfg.get("count")), "(b) config: count=3");
        check("".equals(cfg.get("app")), "(b) config: app kosong (MBS)");
        String keyHex = cfg.get("key");
        check(keyHex != null && keyHex.length() == 64, "(b) config: key hex 32 byte");
        byte[] key = FakeDexBuilder.deobfuscateKey(FakeDexBuilder.hexToBytes(keyHex));
        boolean blobsOk = true;
        for (int i = 0; i < 3; i++) {
            byte[] blob = DexExporter.readEntryBytes(outApk, "assets/fakedex/dex" + i + ".enc");
            byte[] dec = FakeDexBuilder.decryptBlob(blob, key);
            if (!Arrays.equals(dec, origDex.get(i))) blobsOk = false;
        }
        check(blobsOk, "(b) dekripsi offline tiap blob byte-identik dengan dex asli");

        System.out.println("== (c) isi fake dex (classes.dex hasil) ==");
        DexInfo info = DexInfo.parse(outClasses);
        check(info.classNames.size() == 3,
                "(c) fake dex berisi 3 class stub (FdApplication/FdBootstrap/FdInjector)");
        boolean onlyStub = true;
        for (String c : info.classNames) {
            if (!c.startsWith("Lcom/moddingtools/protector/fakedex/")) onlyStub = false;
        }
        check(onlyStub, "(c) semua class fake dex di package stub (tidak ada class target)");
        File outDexFile = new File(work, "out-classes.dex");
        ApkRebuilder.extractEntry(outApk, "classes.dex", outDexFile);
        String dump = runDexdump(outDexFile);
        check(dump.contains("FdApplication") && dump.contains("FdBootstrap")
                && dump.contains("FdInjector"),
                "(c) dexdump: 3 class stub terbaca");
        check(!dump.contains("Lcom/locos") && !dump.contains("Lcom/unity3d"),
                "(c) dexdump: tidak ada nama class target yang bocor");

        System.out.println("== (d) sign V1+V2 pada APK hasil FakeDex ==");
        File keyDir = new File(work, "signing");
        File signed = new File(work, "fakedex-out-signed.apk");
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        o.v1 = true; o.v2 = true; o.v3 = false; o.v4 = false;
        ApkSigner.signApkWithOptions(outApk, signed, keyDir, o,
                new File(work, "fakedex-out-signed.apk.idsig"));
        check(signed.exists() && signed.length() > 0, "(d) signed.apk ada + berisi");
        ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, null);
        check(rep.v1, "(d) verifySchemes.v1=true");
        check(rep.v2, "(d) verifySchemes.v2=true");
        System.out.println("  (laporan skema: " + rep.details + ")");

        System.out.println("== (e) rantai Semuanya: R8 -> FakeDex ==");
        Set<String> keep = DexObfuscator.keepClassNamesFromManifest(manifest);
        DexObfuscator.Session s = new DexObfuscator.Session();
        for (int i = 0; i < 3; i++) s.addDex(origDex.get(i), keep);
        List<byte[]> obf = s.obfuscateAll(new DexObfuscator.Log() {
            @Override public void log(String x) {}
        });
        check(obf.size() == 3, "(e) obfuscateAll mengembalikan 3 dex");
        File cur = baseApk;
        File tmp1 = new File(work, "e-tmp1.apk");
        File tmp2 = new File(work, "e-tmp2.apk");
        String[] paths = {"classes.dex", "classes2.dex", "classes3.dex"};
        for (int i = 0; i < 3; i++) {
            File next = (i == 2) ? new File(work, "e-r8-tmp.apk")
                    : ((i % 2 == 0) ? tmp1 : tmp2);
            ApkRebuilder.rebuildApk(cur, obf.get(i), paths[i], next);
            cur = next;
        }
        File r8Tmp = new File(work, "e-r8-tmp.apk");
        List<FakeDexBuilder.DexInput> obfInputs = new ArrayList<FakeDexBuilder.DexInput>();
        for (int i = 0; i < 3; i++) obfInputs.add(new FakeDexBuilder.DexInput(paths[i], obf.get(i)));
        File out2 = new File(work, "fakedex-all-out.apk");
        FakeDexBuilder.Result r2 = FakeDexBuilder.build(r8Tmp, obfInputs, stubDex, out2, null);
        check(r2.dexCount == 3, "(e) FakeDex di atas hasil R8: 3 dex");
        byte[] cfg2 = DexExporter.readEntryBytes(out2, "assets/fakedex/config.txt");
        Map<String, String> cfgMap2 = FakeDexBuilder.parseConfig(cfg2);
        byte[] key2 = FakeDexBuilder.deobfuscateKey(
                FakeDexBuilder.hexToBytes(cfgMap2.get("key")));
        boolean blobs2Ok = true;
        for (int i = 0; i < 3; i++) {
            byte[] blob = DexExporter.readEntryBytes(out2, "assets/fakedex/dex" + i + ".enc");
            if (!Arrays.equals(FakeDexBuilder.decryptBlob(blob, key2), obf.get(i))) blobs2Ok = false;
        }
        check(blobs2Ok, "(e) blob terdekripsi byte-identik dengan dex OBFUSCATE (bukan dex asli)");
        byte[] man2 = DexExporter.readEntryBytes(out2, "AndroidManifest.xml");
        check(STUB.equals(AxmlEditor.getApplicationName(man2)),
                "(e) manifest hasil rantai: android:name = stub");
        outApk.delete();
        signed.delete();
        out2.delete();
        r8Tmp.delete();
        tmp1.delete();
        tmp2.delete();

        System.out.println("== HASIL: " + checks + " cek, " + fails + " GAGAL ==");
        if (fails > 0) System.exit(1);
        System.out.println("FakeDexTest: ALL OK");
    }

    // ---- helper ----

    static void replaceEntry(File apk, File out, String entryName, byte[] newData)
            throws Exception {
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(apk);
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).name.equals(entryName)) entries.get(i).data = newData;
        }
        ApkRebuilder.writeApk(out, entries);
    }

    static byte[] readZipEntry(File zip, String name) throws Exception {
        ZipFile zf = new ZipFile(zip);
        try {
            ZipEntry ze = zf.getEntry(name);
            if (ze == null) return null;
            InputStream in = zf.getInputStream(ze);
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toByteArray();
            } finally {
                in.close();
            }
        } finally {
            zf.close();
        }
    }

    static String runAapt2Xmltree(File apk) throws Exception {
        Process p = new ProcessBuilder(BT + "/aapt2", "dump", "xmltree",
                apk.getAbsolutePath(), "--file", "AndroidManifest.xml")
                .redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int rc = p.waitFor();
        if (rc != 0) throw new RuntimeException("aapt2 xmltree gagal (rc=" + rc + ")");
        return new String(out.toByteArray(), "UTF-8");
    }

    static String runDexdump(File dex) throws Exception {
        Process p = new ProcessBuilder(BT + "/dexdump", dex.getAbsolutePath())
                .redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        InputStream in = p.getInputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        int rc = p.waitFor();
        if (rc != 0) throw new RuntimeException("dexdump gagal (rc=" + rc + ")");
        return new String(out.toByteArray(), "UTF-8");
    }

    static int countOccurrences(String s, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = s.indexOf(sub, idx)) >= 0) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (int i = 0; i < kids.length; i++) deleteRecursively(kids[i]);
        }
        f.delete();
    }
}

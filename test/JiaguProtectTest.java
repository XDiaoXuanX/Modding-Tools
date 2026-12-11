import com.moddingtools.patcher.*;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host v4.14 — Mode Protect Jiagu (mode Protect ke-8).
 * Memakai base.apk MBS 1.0.9 asli + stub jiagu-stub.dex dari APK
 * final v4.14 (fallback build/jiagu-stub.dex):
 *  (A) wiring statis (mode ke-8, string, versi, Semuanya tanpa Jiagu);
 *  (B) build Jiagu pada MBS: dex asli terenkripsi di assets/jiagu/,
 *      classes.dex hanya stub com.stub.StubApp, manifest menunjuk
 *      stub (kasus tambah android:name), libjiagu.so ada, blob
 *      terdekripsi byte-identik, META-INF lama dibuang;
 *  (C) deteksi Pembuka Jiagu Tool Lain (v4.12) mengenali hasil
 *      sebagai Jiagu; MBS asli TIDAK terdeteksi Jiagu;
 *  (D) hasil bisa di-sign V1+V2 (signable).
 */
public class JiaguProtectTest {
    static int checks = 0, fails = 0;
    static String HOME = System.getenv("HOME") != null
            ? System.getenv("HOME") : System.getProperty("user.home");

    static void check(boolean c, String name) {
        checks++;
        System.out.println((c ? "  OK: " : "  FAIL: ") + name);
        if (!c) fails++;
    }

    static String read(String p) throws Exception {
        return new String(Files.readAllBytes(new File(p).toPath()), "UTF-8");
    }

    static byte[] entry(File apk, String name) throws Exception {
        ZipFile z = new ZipFile(apk);
        try {
            ZipEntry e = z.getEntry(name);
            return e == null ? null : ZipUtil.readAll(z.getInputStream(e));
        } finally { z.close(); }
    }

    static Set<String> entries(File apk) throws Exception {
        Set<String> s = new HashSet<String>();
        ZipFile z = new ZipFile(apk);
        try {
            java.util.Enumeration<? extends ZipEntry> e = z.entries();
            while (e.hasMoreElements()) s.add(e.nextElement().getName());
        } finally { z.close(); }
        return s;
    }

    static void deleteRec(File f) {
        if (f.isDirectory()) {
            File[] k = f.listFiles();
            if (k != null) for (File c : k) deleteRec(c);
        }
        f.delete();
    }

    public static void main(String[] args) throws Exception {
        File baseApk = new File(HOME + "/workspace/mbs-work/orig/base.apk");
        File work = new File("build/jiagu-test");
        deleteRec(work); work.mkdirs();

        System.out.println("== (A) wiring statis ==");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("PROT_MODE_JIAGU = 7"), "(A) PROT_MODE_JIAGU = 7 (mode ke-8)");
        check(main.contains("R.string.prot_mode_jiagu"), "(A) spinner memuat Mode Protect Jiagu");
        check(main.contains("runProtJiaguOnly()"), "(A) dispatch runProtJiaguOnly");
        check(main.indexOf("JiaguBuilder.build") == main.lastIndexOf("JiaguBuilder.build"),
                "(A) Jiagu hanya jalur mandiri (Semuanya tidak menyertakan Jiagu)");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""), "(A) manifest 45/4.14");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28")
                && buildSh.contains("jiagu-stub.dex"), "(A) build.sh OUT_APK + flag + stub Jiagu");
        String id = read("res/values/strings.xml");
        String en = read("res/values-en/strings.xml");
        check(id.contains("prot_mode_jiagu") && en.contains("prot_mode_jiagu")
                && id.contains("prot_jiagu_mulai") && en.contains("prot_jiagu_mulai"),
                "(A) string Jiagu id+en ada");

        System.out.println("== (B) build Jiagu pada MBS asli ==");
        byte[] stubDex = null;
        File finalApk = new File(HOME
                + "/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.28.apk");
        if (finalApk.isFile()) stubDex = entry(finalApk, "assets/jiagu-stub.dex");
        if (stubDex == null) {
            File f = new File("build/jiagu-stub.dex");
            if (f.isFile()) stubDex = Files.readAllBytes(f.toPath());
        }
        check(stubDex != null && stubDex.length > 100, "(B) stub jiagu-stub.dex tersedia");
        String stubText = new String(stubDex, "ISO-8859-1");
        check(stubText.contains("com/stub/StubApp"), "(B) stub berisi com.stub.StubApp");
        check(stubText.contains("jiagu"), "(B) stub memuat pemuat jiagu");

        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        List<byte[]> origDex = new ArrayList<byte[]>();
        for (String n : new String[]{"classes.dex", "classes2.dex", "classes3.dex"}) {
            byte[] b = DexExporter.readEntryBytes(baseApk, n);
            origDex.add(b);
            inputs.add(new FakeDexBuilder.DexInput(n, b));
        }
        File out = new File(work, "jiagu-out.apk");
        FakeDexBuilder.Result r = JiaguBuilder.build(baseApk, inputs, stubDex, out, null);
        check(r.dexCount == 3, "(B) 3 dex dienkripsi");
        check(!r.hadAppName && "".equals(r.originalAppClass),
                "(B) MBS tanpa Application sendiri (kasus tambah android:name)");
        Set<String> names = entries(out);
        check(names.contains("classes.dex"), "(B) classes.dex stub ada");
        check(!names.contains("classes2.dex") && !names.contains("classes3.dex"),
                "(B) dex asli lain hilang dari APK");
        for (int i = 0; i < 3; i++) {
            check(names.contains("assets/jiagu/dex" + i + ".enc"),
                    "(B) payload assets/jiagu/dex" + i + ".enc ada");
        }
        check(names.contains("assets/jiagu/config.txt"), "(B) config jiagu ada");
        boolean libjiagu = false;
        for (String n : names) if (n.contains("libjiagu.so")) libjiagu = true;
        check(libjiagu, "(B) lib/<abi>/libjiagu.so ada");
        boolean metaInf = false;
        for (String n : names) if (n.startsWith("META-INF/")) metaInf = true;
        check(!metaInf, "(B) signature lama (META-INF) dibuang");
        byte[] outManifest = entry(out, "AndroidManifest.xml");
        check("com.stub.StubApp".equals(AxmlEditor.getApplicationName(outManifest)),
                "(B) manifest android:name = com.stub.StubApp");
        byte[] outDex = entry(out, "classes.dex");
        check(outDex.length < 200000, "(B) classes.dex hanya stub kecil (" + outDex.length + " byte)");
        String outDexText = new String(outDex, "ISO-8859-1");
        check(outDexText.contains("com/stub/StubApp"), "(B) stub dex = StubApp");
        check(!outDexText.contains("UnityPlayerActivity"), "(B) class target tidak bocor di stub");
        Map<String, String> cfg = FakeDexBuilder.parseConfig(
                entry(out, "assets/jiagu/config.txt"));
        check("3".equals(cfg.get("count")), "(B) config count=3");
        byte[] key = FakeDexBuilder.deobfuscateKey(
                FakeDexBuilder.hexToBytes(cfg.get("key")));
        for (int i = 0; i < 3; i++) {
            byte[] dec = FakeDexBuilder.decryptBlob(
                    entry(out, "assets/jiagu/dex" + i + ".enc"), key);
            check(Arrays.equals(dec, origDex.get(i)),
                    "(B) blob dex" + i + " terdekripsi byte-identik");
        }

        System.out.println("== (C) deteksi Pembuka Jiagu (Tool Lain) ==");
        ToolLain.ApkInfo info = ToolLain.inspect(out);
        check(info.isJiagu, "(C) hasil Jiagu terdeteksi Jiagu (" + info.jiaguReason + ")");
        check(ToolLain.isEnabled(ToolLain.T_JIAGU, info),
                "(C) tool Pembuka Jiagu aktif untuk hasil proteksi");
        ToolLain.JiaguInfo ji = ToolLain.jiaguInfo(info);
        check(ji.isJiagu && !ji.payloadCandidates.isEmpty(),
                "(C) kandidat payload ditemukan: " + ji.payloadCandidates);
        ToolLain.ApkInfo orig = ToolLain.inspect(baseApk);
        check(!orig.isJiagu, "(C) MBS asli TIDAK terdeteksi Jiagu");

        System.out.println("== (D) signable ==");
        File signed = new File(work, "jiagu-out-signed.apk");
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        ApkSigner.signApkWithOptions(out, signed, new File(work, "signing"), o,
                new File(work, "jiagu-out-signed.apk.idsig"));
        check(signed.isFile() && signed.length() > 0, "(D) hasil Jiagu bisa di-sign");
        ToolLain.ApkInfo signedInfo = ToolLain.inspect(signed);
        check(signedInfo.isJiagu, "(D) hasil signed tetap terdeteksi Jiagu");

        System.out.println("JiaguProtectTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) { System.out.println("JiaguProtectTest FAIL"); System.exit(1); }
        System.out.println("JiaguProtectTest ALL OK");
    }
}

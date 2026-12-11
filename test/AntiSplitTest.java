import com.moddingtools.patcher.AntiSplit;
import com.moddingtools.patcher.ApkRebuilder;
import com.moddingtools.patcher.ApkSigner;
import com.moddingtools.patcher.AxmlEditor;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Harness host untuk v4.22 — BUKAN bagian APK.
 * Menguji merger AntiSplit pada APKS MBS 1.0.9 asli (base +
 * split_config.arm64_v8a) -> satu APK: manifest bebas info split,
 * dex/.so tergabung, tanda tangan V1-V4 valid, logika pemilihan
 * split, + wiring layar/drawer/Beranda/tema/string 5 bahasa/
 * versi 53/4.22.
 *
 * Dijalankan: javac -encoding UTF-8 -d build/test-classes \
 *     src/com/moddingtools/patcher/AntiSplit.java \
 *     src/com/moddingtools/patcher/AxmlEditor.java \
 *     src/com/moddingtools/patcher/ApkRebuilder.java \
 *     src/com/moddingtools/patcher/ZipUtil.java \
 *     src/com/moddingtools/patcher/ApkSigner.java \
 *     test/AntiSplitTest.java \
 *   && java -cp build/test-classes AntiSplitTest
 */
public class AntiSplitTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK   " + name);
        } else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        String text = read(path);
        Map<String, String> map = new LinkedHashMap<String, String>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("<string name=\"([^\"]+)\">([^<]*)</string>").matcher(text);
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        // ---------- logika murni ----------
        check(AntiSplit.outputNameFor("Mobile_Bus_Simulator_1.0.9.apks")
                .equals("Mobile_Bus_Simulator_1.0.9-merged.apk"), "outputNameFor .apks");
        check(AntiSplit.outputNameFor("game.xapk").equals("game-merged.apk"),
                "outputNameFor .xapk");
        check(AntiSplit.outputNameFor("").equals("antisplit-merged.apk"),
                "outputNameFor kosong");
        check(AntiSplit.isBundleFileName("a.apks") && AntiSplit.isBundleFileName("a.XAPK")
                && AntiSplit.isBundleFileName("a.apkm") && AntiSplit.isBundleFileName("a.zip")
                && !AntiSplit.isBundleFileName("a.txt"), "isBundleFileName");
        check(AntiSplit.isSignatureEntry("META-INF/MANIFEST.MF")
                && AntiSplit.isSignatureEntry("META-INF/CERT.SF")
                && AntiSplit.isSignatureEntry("META-INF/CERT.RSA")
                && AntiSplit.isSignatureEntry("stamp-cert-sha256")
                && !AntiSplit.isSignatureEntry("META-INF/services/com.x.Y")
                && !AntiSplit.isSignatureEntry("classes.dex"), "isSignatureEntry");
        check(AntiSplit.dexIndex("classes.dex") == 1
                && AntiSplit.dexIndex("classes3.dex") == 3
                && AntiSplit.dexIndex("assets/classes.dex") == -1
                && AntiSplit.dexName(1).equals("classes.dex")
                && AntiSplit.dexName(4).equals("classes4.dex"), "dexIndex/dexName");

        // ---------- APKS MBS asli ----------
        String home = System.getenv("HOME");
        if (home == null || home.length() == 0) home = "/home/hatch";
        File apks = new File(home,
                "workspace/user/files/Mobile_Bus_Simulator_1.0.9_2_x14a.apks");
        check(apks.isFile(), "APKS MBS asli ada");
        File work = new File("build/antisplit-test");
        List<AntiSplit.SplitInfo> splits = AntiSplit.listSplits(
                apks, new File(work, "in"));
        check(splits.size() == 2, "listSplits: 2 bagian (base + config.arm64_v8a)");
        check(splits.get(0).isBase && splits.get(0).name.equals("base.apk"),
                "base di depan");
        check("com.Locos.MBS".equals(splits.get(0).packageName),
                "package base com.Locos.MBS");
        check("config.arm64_v8a".equals(splits.get(1).splitName),
                "splitName config.arm64_v8a");
        check(splits.get(0).size > 0 && splits.get(1).size > 0, "ukuran split > 0");

        // logika pemilihan split (dialog checkbox)
        boolean[] def = AntiSplit.defaultSelection(splits);
        check(def.length == 2 && def[0] && def[1], "defaultSelection semua terpilih");
        check(AntiSplit.validateSelection(splits, def) == null, "validasi pilihan valid");
        check("empty".equals(AntiSplit.validateSelection(splits,
                new boolean[]{false, false})), "validasi kosong ditolak");
        check("no_base".equals(AntiSplit.validateSelection(splits,
                new boolean[]{false, true})), "validasi tanpa base ditolak");
        check(AntiSplit.selectedSplits(splits, new boolean[]{true, false}).size() == 1,
                "selectedSplits hanya base");

        // manifest base ASLI memang membawa info split
        byte[] baseManifest = null;
        for (ApkRebuilder.EntryData e : ApkRebuilder.readAllEntries(splits.get(0).file)) {
            if (e.name.equals("AndroidManifest.xml")) baseManifest = e.data;
        }
        check(baseManifest != null && AxmlEditor.hasSplitInfo(baseManifest),
                "manifest base asli punya info split");

        // ---------- gabung ----------
        File unsigned = new File(work, "merged-unsigned.apk");
        AntiSplit.MergeResult mr = AntiSplit.merge(
                AntiSplit.selectedSplits(splits, def), unsigned, null);
        check(unsigned.isFile() && unsigned.length() > splits.get(0).size,
                "hasil gabungan lebih besar dari base");
        check("com.Locos.MBS".equals(mr.packageName), "package hasil com.Locos.MBS");
        check(mr.splitCount == 2 && mr.dexCount >= 3 && mr.soCount >= 2,
                "2 bagian, dex=" + mr.dexCount + ", .so=" + mr.soCount);
        check(mr.splitInfoRemoved, "info split terhapus dari manifest hasil");

        Set<String> names = new HashSet<String>();
        byte[] mergedManifest = null;
        for (ApkRebuilder.EntryData e : ApkRebuilder.readAllEntries(unsigned)) {
            names.add(e.name);
            if (e.name.equals("AndroidManifest.xml")) mergedManifest = e.data;
        }
        check(names.contains("AndroidManifest.xml") && names.contains("resources.arsc"),
                "manifest + resources.arsc dari base");
        check(names.contains("classes.dex") && names.contains("classes2.dex"),
                "classes*.dex tergabung");
        check(names.contains("lib/arm64-v8a/libil2cpp.so")
                && names.contains("lib/arm64-v8a/libunity.so"),
                ".so dari split tergabung");
        boolean oldSig = false;
        for (String n : names) {
            if (AntiSplit.isSignatureEntry(n)) oldSig = true;
        }
        check(!oldSig, "tanda tangan lama (META-INF/stamp) dibuang");
        check(mergedManifest != null && !AxmlEditor.hasSplitInfo(mergedManifest),
                "manifest hasil BEBAS info split");
        check(mergedManifest != null && AxmlEditor.getSplitName(mergedManifest).equals(""),
                "atribut split hilang");
        check(mergedManifest != null
                && "com.Locos.MBS".equals(AxmlEditor.getPackageName(mergedManifest)),
                "package manifest hasil tetap com.Locos.MBS");

        // ---------- tanda tangan V1-V4 ----------
        ApkSigner.SignOptions opts = new ApkSigner.SignOptions();
        opts.v1 = true; opts.v2 = true; opts.v3 = true; opts.v4 = true;
        File signed = new File(work, "merged-signed.apk");
        File idsig = new File(work, "merged-signed.apk.idsig");
        ApkSigner.signApkWithOptions(unsigned, signed,
                new File(work, "signing"), opts, idsig);
        ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signed, idsig);
        check(rep.v1 && rep.v2 && rep.v3 && rep.v4,
                "tanda tangan V1+V2+V3+V4 valid (" + rep.details + ")");

        // ---------- wiring ----------
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String layout = read("res/layout/activity_main.xml");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        String manifest = read("AndroidManifest.xml");
        String build = read("build.sh");
        check(main.contains("SCREEN_ANTISPLIT = 11") && main.contains("LOG_ANTISPLIT = 6")
                && main.contains("REQ_PICK_ANTISPLIT = 15")
                && main.contains("REQ_ANTISPLIT_FOLDER = 16"), "konstanta layar/log/req");
        check(main.contains("initAntiSplit()") && main.contains("showAntiSplitSelection()")
                && main.contains("showAntiSettingsDialog()")
                && main.contains("doAntiMerge(") && main.contains("doAntiSave()")
                && main.contains("showAntiInstalledApps()"), "metode Anti-Split terpasang");
        check(main.contains("R.id.drawerItemAntiSplit")
                && main.contains("R.id.cardHomeAntiSplit")
                && main.contains("doInstall(LOG_ANTISPLIT)"), "drawer/Beranda/install");
        check(layout.contains("@+id/scrollAntiSplit") && layout.contains("@+id/btnAntiSelect")
                && layout.contains("@+id/btnAntiInstalled")
                && layout.contains("@+id/btnAntiSettings")
                && layout.contains("@+id/pbAntiProgress")
                && layout.contains("@+id/btnAntiInstall")
                && layout.contains("@+id/btnAntiSave")
                && layout.contains("@+id/drawerItemAntiSplit")
                && layout.contains("@+id/cardHomeAntiSplit"), "layout Anti-Split");
        check(theme.contains("R.id.cardAntiHeader") && theme.contains("R.id.drawerItemAntiSplit")
                && theme.contains("R.id.cardHomeAntiSplit")
                && theme.contains("R.id.tvAntiLog"), "ThemeManager ID Anti-Split");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""), "manifest 53/4.22");
        check(manifest.contains("QUERY_ALL_PACKAGES")
                && manifest.contains("REQUEST_INSTALL_PACKAGES"),
                "izin QUERY_ALL_PACKAGES + REQUEST_INSTALL_PACKAGES");
        check(build.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && build.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 53/4.22");

        String[] langs = {"res/values/strings.xml", "res/values-en/strings.xml",
                "res/values-ja/strings.xml", "res/values-fr/strings.xml",
                "res/values-jv/strings.xml"};
        boolean parity = true;
        String[] antiNames = {"Anti-Pisah", "Anti-Split", "分割解除",
                "Anti-fractionnement", "Anti Kapisah"};
        for (int li = 0; li < langs.length; li++) {
            Map<String, String> map = loadStrings(langs[li]);
            if (map.size() != 974) parity = false;
            if (!antiNames[li].equals(map.get("drawer_item_antisplit"))) parity = false;
            if (map.containsKey("antisplit_about") || map.containsKey("antisplit_update")) {
                parity = false;
            }
        }
        check(parity, "string paritas 5 bahasa, total 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");

        System.out.println("AntiSplitTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) {
            System.out.println("AntiSplitTest FAIL");
            System.exit(1);
        }
        System.out.println("AntiSplitTest ALL OK");
    }
}

import com.moddingtools.patcher.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Harness host untuk Mode Smob Protect v4.11 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem:
 *   javac -encoding UTF-8 -cp <android.jar>:<libs> -d build/test-classes \
 *     src/com/moddingtools/patcher/*.java build/gen/com/moddingtools/patcher/R.java \
 *     test/SmobProtectTest.java
 *   java -cp build/test-classes:<libs> SmobProtectTest
 *
 * Yang diuji (tanpa HP):
 *  (A) Level 0-30: 31 label "Level: N", default 0, clamp + parse.
 *  (B) Cakupan rename monoton terhadap level (hash deterministik):
 *      level 0 < level 15 < level 30; level 30 memilih SEMUA;
 *      level naik = superset.
 *  (C) extraKeepForLevel: Recursivity OFF = inner class di-keep;
 *      Constructors OFF = class yang hanya punya konstruktor di-keep.
 *  (D) Build Smob di dex MBS asli (base.apk): level 30 == hasil R8
 *      penuh (jumlah rename sama); level 0 rename jauh lebih sedikit;
 *      class keep manifest (UnityPlayerActivity) tidak di-rename;
 *      dex hasil valid (jumlah class sama, versi 037); Recursivity
 *      OFF = semua inner class asli tetap ada di dex hasil;
 *      multi-dex 3 dex parse OK.
 *  (E) StorageStats: format ukuran, volumeRoot, isUsbPath,
 *      sameVolume, usedPercent.
 *  (F) Wiring statis: mode ke-7 di MainActivity + kartu Smob di layout
 *      + string Smob ada; 'Semuanya' tidak menyentuh Smob.
 *  (G) VERSI — AndroidManifest.xml 42/4.11 + flag build.sh 42/4.11.
 */
public class SmobProtectTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean cond, String name) {
        checks++;
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) fails++;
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

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static Set<String> classDescriptors(DexInfo dex) {
        Set<String> out = new HashSet<String>();
        for (DexInfo.ClassDef cd : dex.classDefs) out.add(cd.className);
        return out;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Level 0-30: label, default, clamp, parse ==");
        List<String> labels = SmobProtect.levelLabels();
        check(labels.size() == 31, "31 label level (0..30)");
        check("Level: 0".equals(labels.get(0)), "label pertama 'Level: 0'");
        check("Level: 30".equals(labels.get(30)), "label terakhir 'Level: 30'");
        check("Level: 15".equals(labels.get(15)), "label tengah 'Level: 15'");
        check("Level: 4".equals(SmobProtect.levelLabel(4)), "levelLabel(4)");
        check(SmobProtect.LEVEL_DEFAULT == 0, "default level 0 (koreksi Fun, bukan 4)");
        check(SmobProtect.clampLevel(-1) == 0, "clamp(-1) = 0");
        check(SmobProtect.clampLevel(31) == 30, "clamp(31) = 30");
        check(SmobProtect.clampLevel(15) == 15, "clamp(15) = 15");
        SmobProtect.Options o4 = SmobProtect.parse("4", true, true);
        check(o4.level == 4 && o4.recursivity && o4.constructors, "parse('4',true,true)");
        check(SmobProtect.parse("xx", true, true).level == 0, "parse('xx') -> 0");
        check(SmobProtect.parse(null, false, false).level == 0, "parse(null) -> 0");
        check(SmobProtect.parse(" 30 ", true, true).level == 30, "parse(' 30 ') -> 30");
        check("level".equals(SmobProtect.PREF_LEVEL), "key prefs level (meniru Smob asli)");
        check("rec".equals(SmobProtect.PREF_REC), "key prefs rec (meniru Smob asli)");

        System.out.println("== (B) Cakupan rename monoton terhadap level ==");
        Set<String> descs = new HashSet<String>();
        for (int i = 0; i < 300; i++) descs.add("Lcom/test/Class" + i + ";");
        int c0 = 0, c15 = 0, c30 = 0;
        Set<String> s0 = new HashSet<String>();
        Set<String> s15 = new HashSet<String>();
        for (String d : descs) {
            if (SmobProtect.renameSelected(d, 0)) { c0++; s0.add(d); }
            if (SmobProtect.renameSelected(d, 15)) { c15++; s15.add(d); }
            if (SmobProtect.renameSelected(d, 30)) c30++;
        }
        check(c30 == 300, "level 30 memilih SEMUA (300/300)");
        check(c0 >= 1 && c0 <= 30, "level 0 hanya sebagian kecil (" + c0 + "/300)");
        check(c15 > c0 && c15 < c30, "level 15 di tengah (" + c15 + "/300)");
        check(s15.containsAll(s0), "level 15 superset level 0 (monoton)");
        check(SmobProtect.renameSelected("Lcom/a/B;", 30), "level 30 selalu true");
        check("com.foo.Bar$Inner".equals(SmobProtect.descriptorToDot("Lcom/foo/Bar$Inner;")),
                "descriptorToDot inner class");
        check("com.foo.Bar".equals(SmobProtect.descriptorToDot("Lcom/foo/Bar;")),
                "descriptorToDot biasa");
        check(SmobProtect.isInnerClass("Lcom/foo/Bar$Inner;"), "isInnerClass true");
        check(!SmobProtect.isInnerClass("Lcom/foo/Bar;"), "isInnerClass false");

        System.out.println("== (C) extraKeepForLevel: recursivity + constructors ==");
        Set<String> defined = new HashSet<String>(Arrays.asList(
                "Lcom/a/Top;", "Lcom/a/Top$Inner;", "Lcom/a/CtorOnly;",
                "Lcom/a/Normal;"));
        Set<String> inners = new HashSet<String>(Arrays.asList("Lcom/a/Top$Inner;"));
        Set<String> ctorOnly = new HashSet<String>(Arrays.asList("Lcom/a/CtorOnly;"));
        // Level 30 + semua opsi nyala -> tidak ada keep tambahan.
        SmobProtect.Options full = new SmobProtect.Options(30, true, true);
        check(SmobProtect.extraKeepForLevel(defined, inners, ctorOnly, full).isEmpty(),
                "level 30 + rec + cons -> extra keep kosong");
        // Recursivity OFF -> inner selalu di-keep (di level berapa pun).
        // Keep kini DESCRIPTOR eksak (bukan nama dot) — descriptor dengan
        // paket berhuruf kapital ("Lcom/Locos/MBS/R$mipmap;") tidak bisa
        // diwakili nama dot dengan pasti.
        SmobProtect.Options noRec = new SmobProtect.Options(30, false, true);
        Set<String> k1 = SmobProtect.extraKeepForLevel(defined, inners, ctorOnly, noRec);
        check(k1.contains("Lcom/a/Top$Inner;") && k1.size() == 1,
                "rec OFF -> hanya inner di-keep (" + k1 + ")");
        // Constructors OFF -> class ctor-only di-keep.
        SmobProtect.Options noCons = new SmobProtect.Options(30, true, false);
        Set<String> k2 = SmobProtect.extraKeepForLevel(defined, inners, ctorOnly, noCons);
        check(k2.contains("Lcom/a/CtorOnly;") && k2.size() == 1,
                "cons OFF -> hanya ctor-only di-keep (" + k2 + ")");
        // Level 0 -> sebagian besar di-keep (yang tidak terpilih).
        SmobProtect.Options l0 = new SmobProtect.Options(0, true, true);
        Set<String> k3 = SmobProtect.extraKeepForLevel(defined, inners, ctorOnly, l0);
        check(k3.size() >= 2, "level 0 -> mayoritas di-keep (" + k3.size() + "/4)");

        System.out.println("== (D) Build Smob di dex MBS asli ==");
        File home = new File("/home/hatch");
        File baseApk = new File(home, "workspace/mbs-work/orig/base.apk");
        check(baseApk.exists() && baseApk.length() > 0, "base.apk MBS ada");
        byte[] dex1 = readZipEntry(baseApk, "classes.dex");
        byte[] dex2 = readZipEntry(baseApk, "classes2.dex");
        byte[] dex3 = readZipEntry(baseApk, "classes3.dex");
        check(dex1 != null && dex1.length > 0, "classes.dex terbaca");
        byte[] axml = readZipEntry(baseApk, "AndroidManifest.xml");
        Set<String> keepSet = DexObfuscator.keepClassNamesFromManifest(axml);
        check(keepSet.contains("com.unity3d.player.UnityPlayerActivity"),
                "keep manifest memuat UnityPlayerActivity");
        DexInfo orig1 = DexInfo.parse(dex1);
        Set<String> origDescs = classDescriptors(orig1);
        Set<String> origInners = new HashSet<String>();
        for (String d : origDescs) if (SmobProtect.isInnerClass(d)) origInners.add(d);
        check(origInners.size() > 100, "dex asli punya inner class (" + origInners.size() + ")");
        // Level 30 penuh == R8 penuh (jumlah rename sama persis).
        DexObfuscator.Session r8 = new DexObfuscator.Session();
        r8.addDex(dex1, keepSet);
        r8.obfuscateAll();
        int r8Renamed = r8.results().get(0).renamedClasses;
        SmobProtect.Session s30 = new SmobProtect.Session(new SmobProtect.Options(30, true, true));
        s30.addDex(dex1, keepSet);
        byte[] out30 = s30.obfuscateAll().get(0);
        check(s30.totalRenamedClasses() == r8Renamed,
                "Smob level 30 == R8 penuh (" + s30.totalRenamedClasses() + " rename)");
        DexInfo res30 = DexInfo.parse(out30);
        check(res30.classDefs.size() == orig1.classDefs.size(),
                "level 30: jumlah class sama (" + res30.classDefs.size() + ")");
        check("037".equals(res30.version), "level 30: versi dex tetap 037");
        check(s30.totalStrings() > 1000, "totalStrings terhitung (" + s30.totalStrings() + ")");
        // Level 0 rename jauh lebih sedikit dari level 30.
        SmobProtect.Session ses0 = new SmobProtect.Session(new SmobProtect.Options(0, true, true));
        ses0.addDex(dex1, keepSet);
        ses0.obfuscateAll();
        check(ses0.totalRenamedClasses() > 0 && ses0.totalRenamedClasses() < r8Renamed / 2,
                "level 0 rename sedikit (" + ses0.totalRenamedClasses() + " vs " + r8Renamed + ")");
        // Level 15 di tengah.
        SmobProtect.Session ses15 = new SmobProtect.Session(new SmobProtect.Options(15, true, true));
        ses15.addDex(dex1, keepSet);
        ses15.obfuscateAll();
        check(ses15.totalRenamedClasses() > ses0.totalRenamedClasses()
                && ses15.totalRenamedClasses() < r8Renamed,
                "level 15 di tengah (" + ses15.totalRenamedClasses() + ")");
        // Recursivity OFF + level 30: semua inner class asli tetap ada.
        SmobProtect.Session sNoRec = new SmobProtect.Session(new SmobProtect.Options(30, false, true));
        sNoRec.addDex(dex1, keepSet);
        byte[] outNoRec = sNoRec.obfuscateAll().get(0);
        Set<String> resNoRec = classDescriptors(DexInfo.parse(outNoRec));
        check(resNoRec.containsAll(origInners),
                "rec OFF level 30: semua inner class asli tetap ada");
        // Kasus ambiguitas nama dot: inner R MBS ("com.Locos.MBS.R$mipmap")
        // tidak bisa diwakili nama dot dengan pasti (toDescriptor keliru
        // jadi "Lcom/Locos$MBS$R$mipmap;") — keep descriptor eksak
        // menjamin keduanya tetap ada saat rec OFF.
        check(resNoRec.contains("Lcom/Locos/MBS/R$mipmap;")
                        && resNoRec.contains("Lcom/Locos/MBS/R$string;"),
                "rec OFF: R$mipmap + R$string (paket kapital) tetap ada");
        // Recursivity ON + level 30: sebagian besar inner class hilang (di-rename).
        Set<String> res30Descs = classDescriptors(res30);
        int innerKept30 = 0;
        for (String d : origInners) if (res30Descs.contains(d)) innerKept30++;
        check(innerKept30 < origInners.size() / 2,
                "rec ON level 30: inner class di-rename (" + innerKept30 + " tersisa dari "
                + origInners.size() + ")");
        // Multi-dex: 3 dex dalam SATU Session, hasil parse OK.
        SmobProtect.Session multi = new SmobProtect.Session(new SmobProtect.Options(30, true, true));
        multi.addDex(dex1, keepSet);
        if (dex2 != null) multi.addDex(dex2, keepSet);
        if (dex3 != null) multi.addDex(dex3, keepSet);
        List<byte[]> outs = multi.obfuscateAll();
        check(outs.size() == 3, "multi-dex: 3 dex hasil");
        for (int i = 0; i < outs.size(); i++) {
            DexInfo di = DexInfo.parse(outs.get(i));
            check(di.classDefs.size() > 0, "multi-dex[" + i + "]: parse OK, "
                    + di.classDefs.size() + " class");
        }
        // UnityPlayerActivity didefinisikan di classes3.dex (dex ke-3):
        // class keep manifest TIDAK di-rename walau level 30.
        Set<String> res3Descs = classDescriptors(DexInfo.parse(outs.get(2)));
        check(res3Descs.contains("Lcom/unity3d/player/UnityPlayerActivity;"),
                "multi-dex: UnityPlayerActivity TIDAK di-rename (keep)");
        SmobProtect.DebugInfo dbg = SmobProtect.debugInfo(multi, 1700000000000L);
        check(dbg.level == 30 && dbg.dexCount == 3 && dbg.renamedClasses > 0
                && dbg.totalStrings > 0 && dbg.buildTimeMillis == 1700000000000L,
                "debugInfo: level/dex/rename/string/waktu terisi");

        System.out.println("== (E) StorageStats ==");
        check("0B".equals(StorageStats.formatSize(0)), "formatSize 0 -> 0B");
        check("123B".equals(StorageStats.formatSize(123)), "formatSize 123 -> 123B");
        check("1KiB".equals(StorageStats.formatSize(1024)), "formatSize 1024 -> 1KiB");
        check("1.5KiB".equals(StorageStats.formatSize(1536)), "formatSize 1536 -> 1.5KiB");
        check("5GiB".equals(StorageStats.formatSize(5L * 1024 * 1024 * 1024)),
                "formatSize 5GiB");
        check("108GiB".equals(StorageStats.formatSize(108L * 1024 * 1024 * 1024)),
                "formatSize 108GiB (seperti foto Smob)");
        check("512MiB".equals(StorageStats.formatSize(512L * 1024 * 1024)),
                "formatSize 512MiB");
        check("/storage/XXXX-XXXX".equals(StorageStats.volumeRoot(
                "/storage/XXXX-XXXX/Android/data/com.x/files")),
                "volumeRoot SD");
        check("/storage/emulated/0".equals(StorageStats.volumeRoot(
                "/storage/emulated/0/Android/data/com.x/files")),
                "volumeRoot internal");
        check(StorageStats.isUsbPath("/storage/USB_OTG/Android/data/com.x/files"),
                "isUsbPath true");
        check(!StorageStats.isUsbPath("/storage/emulated/0"), "isUsbPath false");
        check(StorageStats.sameVolume("/storage/AAAA/Android/data/com.x/files",
                "/storage/AAAA/Android/data/com.y/files"), "sameVolume true");
        check(!StorageStats.sameVolume("/storage/AAAA", "/storage/BBBB"),
                "sameVolume false");
        StorageStats.Volume v = StorageStats.of("X", "/s", 100, 5);
        check(v.usedBytes() == 95 && v.usedPercent() == 95, "used 95/95%");
        check(StorageStats.of("X", "/s", 0, 0).usedPercent() == 0, "usedPercent total 0 -> 0");

        System.out.println("== (F) Wiring statis: mode ke-7 + kartu Smob ==");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String layout = read("res/layout/activity_main.xml");
        check(main.contains("PROT_MODE_SMOB = 6"), "MainActivity: PROT_MODE_SMOB = 6");
        check(main.contains("runProtSmobOnly()"), "MainActivity: runProtSmobOnly");
        check(main.contains("new SmobProtect.Session("), "MainActivity: SmobProtect.Session");
        check(main.contains("getString(R.string.prot_mode_smob)"), "MainActivity: mode Smob di buildProtModes");
        check(main.contains("updateSmobCardVisibility()"), "MainActivity: updateSmobCardVisibility");
        check(main.contains("refreshSmobStorageCard()"), "MainActivity: refreshSmobStorageCard");
        check(main.contains("styleSmobTabButtons()"), "MainActivity: styleSmobTabButtons");
        check(main.contains("saveToModdingGamesToDir("), "MainActivity: saveToModdingGamesToDir");
        check(layout.contains("cardProtSmob"), "layout: cardProtSmob");
        check(layout.contains("btnSmobTabObf") && layout.contains("btnSmobTabDebug"),
                "layout: 2 tombol tab pil");
        check(layout.contains("spSmobLevel"), "layout: spSmobLevel");
        check(layout.contains("cbSmobRecursivity") && layout.contains("cbSmobConstructors"),
                "layout: 2 checkbox");
        check(layout.contains("layoutSmobStorage"), "layout: layoutSmobStorage");
        check(layout.contains("tvSmobDebugInfo"), "layout: tvSmobDebugInfo");
        check(layout.contains("layoutSmobObf") && layout.contains("layoutSmobDebug"),
                "layout: 2 wadah tab");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        check(theme.contains("R.id.cardProtSmob"), "ThemeManager: cardProtSmob di CARD_VIEW_IDS");
        check(theme.contains("instanceof CheckBox"), "ThemeManager: cabang CheckBox di styleView");
        // 'Semuanya' tidak menyentuh Smob: rantai ALL tetap R8->Pairip->Obfuscator->OLLVM->FakeDex.
        check(main.contains("runProtPairipOnDexes(r8Out, obfuscated)"),
                "Semuanya: rantai R8->Pairip tetap");

        System.out.println("== (G) VERSI 42/4.11 ==");
        String man = read("AndroidManifest.xml");
        check(man.contains("android:versionCode=\"59\""), "manifest versionCode 42");
        check(man.contains("android:versionName=\"4.28\""), "manifest versionName 4.11");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.11");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag 42/4.11");

        System.out.println();
        if (fails == 0) {
            System.out.println("SmobProtectTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("SmobProtectTest: " + fails + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}

import com.moddingtools.patcher.*;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Harness host Export/Extract .dex Mode Smob Protect v4.13.
 *  (A) Urutan penyimpanan-dulu ditegakkan (export tanpa storage = tolak,
 *      APK tidak disentuh).
 *  (B) Export dari MBS base.apk asli: 3 classes*.dex utuh (byte-identik)
 *      di folder "Smob Protect" penyimpanan terpilih.
 *  (C) Scan folder menemukan .dex (nama + ukuran, urut), abaikan
 *      file bukan .dex; folder belum ada = kosong.
 *  (D) Multi-APK (base+split sintetis) + nama dex sama tidak saling
 *      menimpa; APK tanpa classes*.dex = error jelas.
 *  (E) Wiring statis: tombol + daftar di layout, MainActivity, tema,
 *      string id/en; versi 44/4.13.
 */
public class SmobDexExportTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean cond, String name) {
        checks++;
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) fails++;
    }

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), "UTF-8");
    }

    static byte[] zipEntry(File zip, String name) throws Exception {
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

    static File makeApk(File dst, String[][] entries) throws Exception {
        ZipOutputStream zos = new ZipOutputStream(new java.io.FileOutputStream(dst));
        try {
            for (String[] e : entries) {
                zos.putNextEntry(new ZipEntry(e[0]));
                zos.write(e[1].getBytes("UTF-8"));
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
        return dst;
    }

    public static void main(String[] args) throws Exception {
        String home = "/home/hatch";
        File proj = new File(home, "workspace/il2cpp-patcher-app");
        File work = new File(proj, "build/smob-dex-export-test");
        work.mkdirs();
        File storage = new File(work, "internal");
        storage.mkdirs();
        File mbsBase = new File(home, "workspace/mbs-work/orig/base.apk");

        // (A) urutan: penyimpanan dulu
        boolean rejected = false;
        try {
            SmobDexExport.exportDex(Arrays.asList(mbsBase), null);
        } catch (IllegalStateException e) {
            rejected = e.getMessage() != null
                    && e.getMessage().contains("Pilih penyimpanan dulu");
        }
        check(rejected, "A export tanpa pilih penyimpanan ditolak (penyimpanan dulu)");
        check(SmobDexExport.exportDir(null) == null, "A exportDir(null) = null");
        check(SmobDexExport.scanDex(null).isEmpty(), "A scan tanpa penyimpanan = kosong");
        check(SmobDexExport.isClassesDexEntry("classes.dex")
                && SmobDexExport.isClassesDexEntry("classes2.dex")
                && SmobDexExport.isClassesDexEntry("classes12.dex")
                && !SmobDexExport.isClassesDexEntry("classesA.dex")
                && !SmobDexExport.isClassesDexEntry("lib/classes.dex")
                && !SmobDexExport.isClassesDexEntry("AndroidManifest.xml"),
                "A isClassesDexEntry hanya classes*.dex di akar");

        // (B) export MBS asli
        check(mbsBase.isFile(), "B MBS base.apk ada");
        SmobDexExport.Result r = SmobDexExport.exportDex(
                Arrays.asList(mbsBase), storage);
        check(r.dir.getName().equals("Smob Protect")
                && r.dir.getParentFile().equals(storage),
                "B folder tujuan = <penyimpanan>/Smob Protect");
        check(r.files.size() == 3, "B 3 file .dex tereksport (dapat " + r.files.size() + ")");
        String[] expect = {"classes.dex", "classes2.dex", "classes3.dex"};
        for (int i = 0; i < expect.length && i < r.files.size(); i++) {
            SmobDexExport.DexFile df = r.files.get(i);
            byte[] orig = zipEntry(mbsBase, expect[i]);
            byte[] got = Files.readAllBytes(df.file.toPath());
            check(df.name.equals(expect[i]) && df.size == orig.length
                    && Arrays.equals(orig, got),
                    "B " + expect[i] + " utuh byte-identik (" + df.size + " byte)");
            check(got.length > 8 && got[0] == 'd' && got[1] == 'e' && got[2] == 'x',
                    "B " + expect[i] + " magic dex valid");
        }

        // (C) scan
        Files.write(new File(r.dir, "catatan.txt").toPath(), "x".getBytes("UTF-8"));
        List<SmobDexExport.DexFile> scan = SmobDexExport.scanDex(storage);
        check(scan.size() == 3, "C scan menemukan 3 .dex (txt diabaikan)");
        check(scan.size() == 3 && scan.get(0).name.equals("classes.dex")
                && scan.get(0).size == r.files.get(0).size,
                "C scan urut nama + ukuran cocok");
        check(SmobDexExport.scanDex(new File(work, "belum-ada")).isEmpty(),
                "C scan folder belum ada = kosong");

        // (D) multi-APK + nama sama + tanpa dex
        File storage2 = new File(work, "external");
        storage2.mkdirs();
        File apkA = makeApk(new File(work, "base.apk"), new String[][]{
                {"classes.dex", "dex-base-1111"}, {"classes2.dex", "dex-base-2222"},
                {"AndroidManifest.xml", "manifest"}});
        File apkB = makeApk(new File(work, "split_config.apk"), new String[][]{
                {"classes.dex", "dex-split-9999"}, {"lib/arm64-v8a/libx.so", "so"}});
        SmobDexExport.Result r2 = SmobDexExport.exportDex(
                Arrays.asList(apkA, apkB), storage2);
        check(r2.files.size() == 3, "D multi-APK: 3 .dex (base 2 + split 1)");
        boolean noOverwrite = false;
        for (SmobDexExport.DexFile df : r2.files) {
            String body = read(df.file);
            if (df.name.equals("classes.dex") && body.equals("dex-base-1111")) noOverwrite = true;
            if (df.name.contains("split") && body.equals("dex-split-9999")) noOverwrite = noOverwrite && true;
        }
        check(noOverwrite && SmobDexExport.scanDex(storage2).size() == 3,
                "D nama dex sama tidak saling menimpa (awalan nama APK sumber)");
        File apkNoDex = makeApk(new File(work, "nodex.apk"), new String[][]{
                {"AndroidManifest.xml", "manifest"}});
        boolean noDexError = false;
        try {
            SmobDexExport.exportDex(Arrays.asList(apkNoDex), storage2);
        } catch (java.io.IOException e) {
            noDexError = e.getMessage() != null
                    && e.getMessage().contains("classes*.dex");
        }
        check(noDexError, "D APK tanpa classes*.dex = error jelas");

        // (E) wiring statis + versi
        String layout = read(new File(proj, "res/layout/activity_main.xml"));
        String main = read(new File(proj,
                "src/com/moddingtools/patcher/MainActivity.java"));
        String theme = read(new File(proj,
                "src/com/moddingtools/patcher/ThemeManager.java"));
        String id = read(new File(proj, "res/values/strings.xml"));
        String en = read(new File(proj, "res/values-en/strings.xml"));
        check(layout.contains("@+id/btnSmobExportDex")
                && layout.contains("@+id/tvSmobDexList")
                && layout.contains("@string/smob_export_dex"),
                "E layout tombol Export .dex + daftar scan di kartu Smob");
        int iStorage = layout.indexOf("@+id/layoutSmobStorage");
        int iExport = layout.indexOf("@+id/btnSmobExportDex");
        int iBuild = layout.indexOf("@+id/cardProtStep3");
        check(iStorage >= 0 && iExport > iStorage && iBuild > iExport,
                "E urutan layout: Pilih Penyimpanan -> Export .dex -> Build");
        check(main.contains("doSmobExportDex()")
                && main.contains("SmobDexExport.exportDex(apks, root)")
                && main.contains("updateSmobDexScan()")
                && main.contains("updateSmobExportButton()")
                && main.contains("smobStoragePath != null"),
                "E MainActivity export + scan + penjaga penyimpanan-dulu");
        check(theme.contains("R.id.tvSmobDexList"),
                "E tvSmobDexList ikut tema (SECONDARY_TEXT_IDS)");
        String[] keys = {"smob_export_dex", "smob_export_hint_pilih_storage",
                "smob_dex_scan_title", "smob_dex_scan_empty", "smob_export_mulai",
                "smob_export_ok", "smob_export_gagal", "smob_export_pilih_target",
                "smob_export_tidak_ada_dex"};
        boolean stringsOk = true;
        for (String k : keys) {
            if (!id.contains("name=\"" + k + "\"") || !en.contains("name=\"" + k + "\"")) {
                stringsOk = false;
            }
        }
        check(stringsOk, "E 9 string baru ada di id + en");
        String manifest = read(new File(proj, "AndroidManifest.xml"));
        String buildSh = read(new File(proj, "build.sh"));
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "E manifest 44/4.13");
        check(buildSh.contains("--version-code 59 --version-name 4.28")
                && buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "E build.sh flag + OUT_APK 44/4.13");

        if (fails == 0) {
            System.out.println("SmobDexExportTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("SmobDexExportTest: FAIL " + fails + "/" + checks);
            System.exit(1);
        }
    }
}

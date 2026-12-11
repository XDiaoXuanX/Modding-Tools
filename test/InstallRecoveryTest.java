import com.moddingtools.patcher.*;

import java.io.File;
import java.util.List;

/**
 * Harness host untuk pemulihan install v1.4 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/InstallRecoveryTest.java
 *   java -cp /tmp/il2cpp-test-classes InstallRecoveryTest
 *
 * Yang diuji (tanpa HP, memakai .apks MBS 1.0.9 asli):
 *  (a) SIMULASI BUG v1.3 (laporan 00:33 WIB): Rebuild BERHASIL tapi
 *      bundle/base.apk "hilang" antara Ekstrak dan Install — pemulihan
 *      mengekstrak ulang dari file .apks asli, lalu install-plan
 *      (nama entry + file base/split) terbentuk dengan benar, sehingga
 *      install bisa LANJUT dengan file mod yang sudah ada (tanpa
 *      Rebuild ulang).
 *  (b) Bila file target asli JUGA hilang -> pesan yang dihasilkan
 *      mengandung "pilih file .apks lengkap" (baru pesan ini boleh
 *      menyuruh user mengulang dari nol).
 *  (c) Penamaan file base re-signed untuk SAI:
 *      "<target>-base-resigned.apk" + simulasi penyimpanannya ke
 *      folder Modding Games.
 *  (d) Pesan bila file APK mod hilang: "File APK mod tidak ditemukan
 *      — tekan Rebuild lagi." (bukan exception mentah).
 */
public class InstallRecoveryTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    static void checkEq(String name, long got, long expected) {
        boolean ok = got == expected;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": " + got
                + (ok ? "" : " (diharapkan " + expected + ")"));
        if (!ok) failures++;
    }

    static void checkEqStr(String name, String got, String want) {
        boolean ok = want.equals(got);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": \"" + got + "\""
                + (ok ? "" : " (diharapkan \"" + want + "\")"));
        if (!ok) failures++;
    }

    static void checkContains(String name, String got, String want) {
        boolean ok = got != null && got.contains(want);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": mengandung \"" + want + "\""
                + (ok ? "" : " — isi: \"" + got + "\""));
        if (!ok) failures++;
    }

    static void deleteRecursively(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    public static void main(String[] args) throws Exception {
        File bundleFile = new File("/home/hatch/workspace/user/files/Mobile_Bus_Simulator_1.0.9_2_x14a.apks");
        File work = new File("/tmp/il2cpp-test-install-recovery");
        deleteRecursively(work);
        work.mkdirs();

        // ---------- (b) pesan bila target asli juga hilang ----------
        String msgBase = WorkFileRecovery.missingBundleBaseMessage();
        System.out.println("Pesan base hilang: " + msgBase);
        checkContains("(b) pesan mengandung 'pilih file .apks lengkap'",
                msgBase, "pilih file .apks lengkap");
        checkContains("(b) pesan mengandung 'Ekstrak + Rebuild lagi'",
                msgBase, "Ekstrak + Rebuild lagi");
        checkTrue("(b) pesan TIDAK mengandung path mentah /data/user/0",
                msgBase.indexOf("/data/user/0") < 0);

        // ---------- (d) pesan bila file APK mod hilang ----------
        String msgMod = WorkFileRecovery.missingModApkMessage();
        checkEqStr("(d) pesan mod hilang", msgMod,
                "File APK mod tidak ditemukan — tekan Rebuild lagi.");
        checkTrue("(d) pesan mod hilang TIDAK mengandung path mentah",
                msgMod.indexOf("/data/user/0") < 0);

        // ---------- (c) penamaan base re-signed ----------
        checkEqStr("(c) nama base re-signed MBS",
                WorkFileRecovery.resignedBaseFileName("Mobile Bus Simulator_1.0.9"),
                "Mobile Bus Simulator_1.0.9-base-resigned.apk");
        checkEqStr("(c) nama base re-signed null -> game",
                WorkFileRecovery.resignedBaseFileName(null), "game-base-resigned.apk");
        checkEqStr("(c) nama base re-signed kosong -> game",
                WorkFileRecovery.resignedBaseFileName(""), "game-base-resigned.apk");

        // Simulasi penyimpanan base re-signed ke folder Modding Games:
        // (di HP dilakukan saveToModdingGames saat doInstall; di host
        // diuji logika penamaan + penyalinannya.)
        File moddingGames = new File(work, "Modding Games");
        moddingGames.mkdirs();
        File bundleDir = new File(work, "bundle");
        List<File> inner = WorkFileRecovery.extractInnerApks(bundleFile, bundleDir);
        WorkFileRecovery.BundleLayout layout =
                WorkFileRecovery.resolveBundleLayout(inner, null, null);
        File savedBase = new File(moddingGames,
                WorkFileRecovery.resignedBaseFileName("Mobile Bus Simulator_1.0.9"));
        WorkFileRecovery.copyFile(layout.bundleBaseApk, savedBase);
        checkTrue("(c) base re-signed tersimpan di folder Modding Games",
                WorkFileRecovery.isUsable(savedBase));
        checkEq("(c) ukuran salinan sama dengan base asli",
                savedBase.length(), layout.bundleBaseApk.length());

        // ---------- (a) bundleBaseApk hilang -> pulihkan -> install-plan ----------
        File baseApk = layout.bundleBaseApk;
        File splitApk = layout.soSourceApk;
        checkTrue("(a) pra-kondisi: base + split ada",
                WorkFileRecovery.isUsable(baseApk) && WorkFileRecovery.isUsable(splitApk));
        // SIMULASI: sistem menghapus bundle/base.apk antara Ekstrak dan Install.
        checkTrue("(a) hapus base.apk (simulasi)", baseApk.delete());
        checkTrue("(a) bundleBaseApk terdeteksi hilang",
                !WorkFileRecovery.isUsable(baseApk));
        // File mod hasil Rebuild diasumsikan MASIH ADA (tidak ikut dihapus
        // dalam simulasi ini — persis laporan user: Rebuild sudah selesai).
        File modApk = new File(work, "Mobile Bus Simulator_1.0.9-mod-split_config.arm64_v8a.apk");
        ZipUtil.writeFile(modApk, "MOD-PALSU".getBytes("UTF-8"));
        checkTrue("(a) file mod hasil Rebuild masih ada",
                WorkFileRecovery.isUsable(modApk));

        // PEMULIHAN (logika yang dipakai doInstall): ekstrak ulang dari
        // file .apks asli, petakan layout lagi.
        List<File> inner2 = WorkFileRecovery.extractInnerApks(bundleFile, bundleDir);
        WorkFileRecovery.BundleLayout layout2 =
                WorkFileRecovery.resolveBundleLayout(inner2, layout.soEntryName, layout.metadataEntryName);
        checkTrue("(a) pemulihan: bundleBaseApk bisa dipakai lagi",
                WorkFileRecovery.isUsable(layout2.bundleBaseApk));
        checkTrue("(a) pemulihan: soSourceApk bisa dipakai lagi",
                WorkFileRecovery.isUsable(layout2.soSourceApk));
        checkEqStr("(a) pemulihan: base = base.apk",
                layout2.bundleBaseApk.getName(), "base.apk");
        checkEqStr("(a) pemulihan: split sama",
                layout2.soSourceApk.getName(), "split_config.arm64_v8a.apk");

        // Install-plan terbentuk dengan benar dari layout hasil pemulihan.
        String[] names = InstallSessionPlan.planSplit(layout2.splitApkName);
        checkEq("(a) install-plan: tepat 2 entry", names.length, 2);
        checkEqStr("(a) install-plan entry[0]", names[0], "base.apk");
        checkEqStr("(a) install-plan entry[1]", names[1], "split_config.arm64_v8a.apk");
        checkTrue("(a) install-plan entry[0] berakhiran .apk", names[0].endsWith(".apk"));
        checkTrue("(a) install-plan entry[1] berakhiran .apk", names[1].endsWith(".apk"));
        File[] files = new File[]{layout2.bundleBaseApk, modApk};
        checkTrue("(a) install-plan: file base hasil pemulihan ada",
                WorkFileRecovery.isUsable(files[0]));
        checkTrue("(a) install-plan: file mod yang sudah ada dipakai (tanpa Rebuild ulang)",
                WorkFileRecovery.isUsable(files[1]));

        // Bersihkan folder kerja test (/tmp hanya 512 MB).
        deleteRecursively(work);

        System.out.println(failures == 0
                ? "InstallRecoveryTest: ALL OK"
                : "InstallRecoveryTest: " + failures + " FAILURES");
        if (failures > 0) System.exit(1);
    }
}

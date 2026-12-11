import com.moddingtools.patcher.InstallSessionPlan;

/**
 * Harness host untuk logika install v1.2 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/InstallLogicTest.java
 *   java -cp /tmp/il2cpp-test-classes InstallLogicTest
 *
 * Yang diuji (tanpa HP, tanpa PackageInstaller asli):
 *  - penamaan entry session: tunggal -> ["base.apk"],
 *    split -> ["base.apk", "<nama-split>.apk"] (tidak ada lagi "mod" tanpa .apk)
 *  - deteksi nama split
 *  - format status: SUCCESS / PENDING_USER_ACTION / FAILURE dengan pesan
 *    "split requires base" -> pesan tampil (tidak diam), dan status lain.
 */
public class InstallLogicTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    static void checkContains(String name, String got, String want) {
        boolean ok = got != null && got.contains(want);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": \"" + got + "\""
                + (ok ? "" : " (tidak mengandung \"" + want + "\")"));
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        // --- nilai status HARUS sama dengan AOSP (javap -constants, android.jar API 34) ---
        checkTrue("nilai STATUS_PENDING_USER_ACTION = -1",
                InstallSessionPlan.STATUS_PENDING_USER_ACTION == -1);
        checkTrue("nilai STATUS_SUCCESS = 0",
                InstallSessionPlan.STATUS_SUCCESS == 0);
        checkTrue("nilai STATUS_FAILURE = 1",
                InstallSessionPlan.STATUS_FAILURE == 1);
        checkTrue("nilai STATUS_FAILURE_BLOCKED = 2",
                InstallSessionPlan.STATUS_FAILURE_BLOCKED == 2);
        checkTrue("nilai STATUS_FAILURE_ABORTED = 3",
                InstallSessionPlan.STATUS_FAILURE_ABORTED == 3);
        checkTrue("nilai STATUS_FAILURE_INVALID = 4",
                InstallSessionPlan.STATUS_FAILURE_INVALID == 4);
        checkTrue("nilai STATUS_FAILURE_CONFLICT = 5",
                InstallSessionPlan.STATUS_FAILURE_CONFLICT == 5);
        checkTrue("nilai STATUS_FAILURE_STORAGE = 6",
                InstallSessionPlan.STATUS_FAILURE_STORAGE == 6);
        checkTrue("nilai STATUS_FAILURE_INCOMPATIBLE = 7",
                InstallSessionPlan.STATUS_FAILURE_INCOMPATIBLE == 7);
        checkTrue("nilai STATUS_FAILURE_TIMEOUT = 8",
                InstallSessionPlan.STATUS_FAILURE_TIMEOUT == 8);

        // --- penamaan session ---
        String[] single = InstallSessionPlan.planSingle();
        checkTrue("single: tepat 1 entry", single.length == 1);
        checkTrue("single: entry = base.apk", "base.apk".equals(single[0]));
        checkTrue("single: entry berakhiran .apk", single[0].endsWith(".apk"));

        String[] split = InstallSessionPlan.planSplit("split_config.arm64_v8a.apk");
        checkTrue("split: tepat 2 entry", split.length == 2);
        checkTrue("split: entry[0] = base.apk", "base.apk".equals(split[0]));
        checkTrue("split: entry[1] = nama split asli",
                "split_config.arm64_v8a.apk".equals(split[1]));
        checkTrue("split: semua entry berakhiran .apk",
                split[0].endsWith(".apk") && split[1].endsWith(".apk"));
        checkTrue("split: tidak ada entry bernama 'mod' tanpa .apk",
                !"mod".equals(split[0]) && !"mod".equals(split[1]));

        // --- deteksi nama split ---
        checkTrue("isSplit: split_config.arm64_v8a.apk",
                InstallSessionPlan.isSplitApkName("split_config.arm64_v8a.apk"));
        checkTrue("isSplit: config.arm64_v8a.apk",
                InstallSessionPlan.isSplitApkName("config.arm64_v8a.apk"));
        checkTrue("isSplit: base.apk BUKAN split",
                !InstallSessionPlan.isSplitApkName("base.apk"));
        checkTrue("isSplit: game-mod.apk BUKAN split",
                !InstallSessionPlan.isSplitApkName("game-mod.apk"));
        checkTrue("isSplit: null aman",
                !InstallSessionPlan.isSplitApkName(null));

        // --- format status (yang tampil ke user, bukan diam) ---
        String ok = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_SUCCESS, null, "com.Locos.MBS");
        checkContains("status SUCCESS tampil BERHASIL", ok, "BERHASIL");
        checkContains("status SUCCESS tampil package", ok, "com.Locos.MBS");

        String pending = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_PENDING_USER_ACTION, null, null);
        checkContains("status PENDING tampil 'konfirmasi'", pending, "konfirmasi");

        String fail = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_FAILURE, "split requires base", "com.Locos.MBS");
        checkContains("status FAILURE tampil GAGAL", fail, "GAGAL");
        checkContains("status FAILURE tampil pesan sistem asli", fail, "split requires base");

        String conflict = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_FAILURE_CONFLICT, "conflicting signature", null);
        checkContains("status CONFLICT tampil GAGAL", conflict, "GAGAL");
        checkContains("status CONFLICT sarankan uninstall", conflict, "uninstall");

        String storage = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_FAILURE_STORAGE, null, null);
        checkContains("status STORAGE tampil penyimpanan", storage, "penyimpanan");

        String timeout = InstallSessionPlan.formatStatus(
                InstallSessionPlan.STATUS_FAILURE_TIMEOUT, null, null);
        checkContains("status TIMEOUT tampil GAGAL", timeout, "GAGAL");

        String unknown = InstallSessionPlan.formatStatus(99, "aneh", null);
        checkContains("status tak dikenal tetap tampil GAGAL", unknown, "GAGAL");
        checkContains("status tak dikenal tampil pesannya", unknown, "aneh");

        System.out.println(failures == 0 ? "InstallLogicTest: ALL OK"
                : "InstallLogicTest: " + failures + " FAIL");
        if (failures > 0) System.exit(1);
    }
}

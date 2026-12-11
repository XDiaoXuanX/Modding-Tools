import com.moddingtools.patcher.*;
import java.io.File;
import java.io.FileOutputStream;

/**
 * Harness host untuk reset setelah install (v2.1) — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d /tmp/il2cpp-test-classes \
 *     src/com/moddingtools/patcher/InstallReset.java test/ResetAfterInstallTest.java
 *   java -cp /tmp/il2cpp-test-classes ResetAfterInstallTest
 *
 * Yang diuji:
 *  (a) Decider: shouldReset(STATUS_SUCCESS)=true; semua status lain
 *      (PENDING_USER_ACTION, FAILURE, BLOCKED, ABORTED, INVALID,
 *      CONFLICT, STORAGE, INCOMPATIBLE, TIMEOUT, tak dikenal) = false.
 *      Nilai status memakai konstanta InstallSessionPlan (meniru
 *      PackageInstaller: SUCCESS=0, PENDING=-1, FAILURE=1, BLOCKED=2,
 *      ABORTED=3, INVALID=4, CONFLICT=5, STORAGE=6, INCOMPATIBLE=7,
 *      TIMEOUT=8).
 *  (b) Pembersih workDir: folder kerja uji berisi file perantara
 *      (unsigned.apk, signed.apk, libil2cpp.so, libil2cpp-patched.so,
 *      global-metadata.dat, bundle/base.apk, bundle/split.apk) +
 *      folder kunci signing TERPISAH di luar workDir. Setelah dibersihkan:
 *      isi workDir KOSONG, file kunci tetap ada, jumlah terhapus cocok.
 *  (c) Ketahanan: clearWorkDir(null) / folder tak ada = 0, tanpa exception.
 */
public class ResetAfterInstallTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        } else {
            System.out.println("  OK  " + name);
        }
    }

    static void writeDummy(File f, String content) throws Exception {
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(content.getBytes("UTF-8"));
        } finally {
            out.close();
        }
    }

    public static void main(String[] args) throws Exception {
        // --- (a) decider: hanya SUCCESS yang mereset ---
        check(InstallReset.STATUS_SUCCESS == 0, "STATUS_SUCCESS == 0 (== PackageInstaller)");
        check(InstallReset.shouldReset(InstallSessionPlan.STATUS_SUCCESS),
                "shouldReset(SUCCESS)=true");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_PENDING_USER_ACTION),
                "shouldReset(PENDING_USER_ACTION)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE),
                "shouldReset(FAILURE)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_BLOCKED),
                "shouldReset(BLOCKED)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_ABORTED),
                "shouldReset(ABORTED)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_INVALID),
                "shouldReset(INVALID)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_CONFLICT),
                "shouldReset(CONFLICT)=false (game asli belum di-uninstall -> state tetap)");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_STORAGE),
                "shouldReset(STORAGE)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_INCOMPATIBLE),
                "shouldReset(INCOMPATIBLE)=false");
        check(!InstallReset.shouldReset(InstallSessionPlan.STATUS_FAILURE_TIMEOUT),
                "shouldReset(TIMEOUT)=false");
        check(!InstallReset.shouldReset(-999), "shouldReset(-999 tak dikenal)=false");

        // --- (b) pembersih workDir ---
        File root = new File("/tmp/il2cpp-reset-test");
        deleteTree(root);
        File workDir = new File(root, "il2cpp-work");
        File signingDir = new File(root, "signing"); // di LUAR workDir
        writeDummy(new File(workDir, "unsigned.apk"), "unsigned");
        writeDummy(new File(workDir, "signed.apk"), "signed");
        writeDummy(new File(workDir, "libil2cpp.so"), "so");
        writeDummy(new File(workDir, "libil2cpp-patched.so"), "patched");
        writeDummy(new File(workDir, "global-metadata.dat"), "meta");
        writeDummy(new File(workDir, "bundle/base.apk"), "base");
        writeDummy(new File(workDir, "bundle/split_config.arm64_v8a.apk"), "split");
        File keyFile = new File(signingDir, "keystore.p12");
        writeDummy(keyFile, "kunci-signing");
        File modResult = new File(root, "Modding Games/game-mod.apk");
        writeDummy(modResult, "mod-hasil"); // deliverable, di luar workDir

        int deleted = InstallReset.clearWorkDir(workDir);
        // 7 file + 1 subfolder bundle = 8 yang terhapus.
        check(deleted == 8, "clearWorkDir menghapus 8 (7 file + subfolder bundle), dapat " + deleted);
        String[] remaining = workDir.list();
        check(workDir.isDirectory() && remaining != null && remaining.length == 0,
                "workDir masih ada tapi KOSONG setelah dibersihkan");
        check(keyFile.exists(), "file kunci signing di LUAR workDir TETAP ADA");
        check(modResult.exists(), "file mod hasil di folder Modding Games TETAP ADA");

        // --- (c) ketahanan ---
        check(InstallReset.clearWorkDir(null) == 0, "clearWorkDir(null)=0");
        check(InstallReset.clearWorkDir(new File(root, "tidak-ada")) == 0,
                "clearWorkDir(folder tak ada)=0");
        check(InstallReset.clearWorkDir(keyFile) == 0,
                "clearWorkDir(file biasa, bukan dir)=0");
        check(InstallReset.clearWorkDir(workDir) == 0,
                "clearWorkDir(workDir sudah kosong)=0");

        deleteTree(root);
        System.out.println("ResetAfterInstallTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) {
            System.out.println("ResetAfterInstallTest: FAILED");
            System.exit(1);
        }
        System.out.println("ResetAfterInstallTest: ALL OK");
    }

    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteTree(c);
            }
        }
        f.delete();
    }
}

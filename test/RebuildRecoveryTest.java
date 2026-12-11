import com.moddingtools.patcher.*;

import java.io.File;
import java.util.List;

/**
 * Harness host untuk pemulihan rebuild v1.4 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/RebuildRecoveryTest.java
 *   java -cp /tmp/il2cpp-test-classes RebuildRecoveryTest
 *
 * Yang diuji (tanpa HP, memakai .apks MBS 1.0.9 asli):
 *  (a) SIMULASI BUG v1.3: soSourceApk (split) "dihapus sistem" setelah
 *      Patch — pemulihan mengekstrak ulang dari file .apks asli, lalu
 *      rebuild dengan .so patch BERHASIL; byte patch terverifikasi di
 *      APK hasil rebuild pada file offset get_Money (0x241BB38).
 *      Byte asli di offset itu harus "010C01F85E4DC517FE4FBFA9"
 *      (sama seperti screenshot user).
 *  (b) Bila file target asli JUGA hilang -> pesan yang dihasilkan
 *      mengandung "Ekstrak lagi" (bukan path mentah /data/user/0/...).
 *  (c) Migrasi cache lama -> lokasi baru: file (termasuk subfolder)
 *      PINDAH, folder lama kosong.
 * Plus isUsable() dan extractInnerApks() pada file yang hilang.
 */
public class RebuildRecoveryTest {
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

    static void checkEqHex(String name, long got, long expected) {
        boolean ok = got == expected;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": 0x"
                + Long.toHexString(got) + (ok ? "" : " (diharapkan 0x"
                + Long.toHexString(expected) + ")"));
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
        File work = new File("/tmp/il2cpp-test-recovery");
        deleteRecursively(work);
        work.mkdirs();

        // ---------- (b) pesan gagal yang jelas ----------
        String msg = WorkFileRecovery.missingFileMessage("split bundle",
                "split_config.arm64_v8a.apk");
        System.out.println("Pesan file hilang: " + msg);
        checkContains("(b) pesan mengandung 'Ekstrak lagi'", msg, "Ekstrak lagi");
        checkTrue("(b) pesan TIDAK mengandung path mentah /data/user/0",
                msg.indexOf("/data/user/0") < 0);
        checkTrue("(b) pesan menyebut nama file", msg.contains("split_config.arm64_v8a.apk"));
        String msgNull = WorkFileRecovery.missingFileMessage("split bundle", null);
        checkContains("(b) pesan null-name tetap 'Ekstrak lagi'", msgNull, "Ekstrak lagi");

        // ---------- isUsable ----------
        checkTrue("isUsable(null) = false", !WorkFileRecovery.isUsable(null));
        checkTrue("isUsable(file hilang) = false",
                !WorkFileRecovery.isUsable(new File(work, "tidak-ada.apk")));
        File empty = new File(work, "kosong.bin");
        ZipUtil.writeFile(empty, new byte[0]);
        checkTrue("isUsable(file kosong) = false", !WorkFileRecovery.isUsable(empty));
        checkTrue("isUsable(bundle .apks asli) = true", WorkFileRecovery.isUsable(bundleFile));

        // ---------- extractInnerApks pada file hilang -> throw jelas ----------
        boolean threw = false;
        try {
            WorkFileRecovery.extractInnerApks(new File(work, "tidak-ada.apks"),
                    new File(work, "bundle-x"));
        } catch (Exception e) {
            threw = true;
            checkContains("extractInnerApks hilang: pesan jelas", e.getMessage(), "tidak ditemukan");
        }
        checkTrue("extractInnerApks hilang: throw", threw);

        // ---------- (a) ekstrak -> patch -> SIMULASI EVICTION -> pulihkan -> rebuild ----------
        File bundleDir = new File(work, "bundle");
        List<File> inner = WorkFileRecovery.extractInnerApks(bundleFile, bundleDir);
        checkEq("(a) inner APK", inner.size(), 2);
        WorkFileRecovery.BundleLayout layout =
                WorkFileRecovery.resolveBundleLayout(inner, null, null);
        checkTrue("(a) targetIsSplitSo", layout.targetIsSplitSo);
        checkEqStr("(a) soSourceApk", layout.soSourceApk.getName(), "split_config.arm64_v8a.apk");
        checkEqStr("(a) targetApk", layout.targetApk.getName(), "base.apk");
        checkTrue("(a) bundleBaseApk = base.apk",
                layout.bundleBaseApk != null && layout.bundleBaseApk.getName().equals("base.apk"));
        checkEqStr("(a) soEntryName", layout.soEntryName, "lib/arm64-v8a/libil2cpp.so");

        // Ekstrak .so + metadata seperti doExtract().
        File soFile = new File(work, "libil2cpp.so");
        File metaFile = new File(work, "global-metadata.dat");
        checkTrue("(a) ekstrak .so",
                ApkRebuilder.extractEntry(layout.soSourceApk, layout.soEntryName, soFile)
                        && WorkFileRecovery.isUsable(soFile));
        checkTrue("(a) ekstrak metadata",
                ApkRebuilder.extractEntry(layout.metaSourceApk, layout.metadataEntryName, metaFile)
                        && WorkFileRecovery.isUsable(metaFile));

        // Resolve RVA get_Money (oracle v1.1) lalu patch getter.
        Il2CppMetadataParser.ParseResult r = Il2CppMetadataParser.parseFile(metaFile);
        ElfParser.ElfInfo elf = ElfParser.parse(soFile);
        RvaResolver.Result rva = RvaResolver.resolve(ZipUtil.readFile(soFile), elf, r.methods.size());
        checkTrue("(a) RVA resolver OK", rva.ok);
        long rvaMoney = rva.rvaForMethod(45933);
        long fileOffMoney = rva.fileOffsetForMethod(45933);
        checkEqHex("(a) get_Money RVA", rvaMoney, 0x241FB38L);
        checkEqHex("(a) get_Money fileOff", fileOffMoney, 0x241BB38L);

        byte[] soData = ZipUtil.readFile(soFile);
        byte[] patch = Patcher.generateGetterPatch(999999999L);
        Patcher.ApplyResult pr = Patcher.applyPatch(soData, fileOffMoney, patch);
        checkEqStr("(a) byte asli di offset (cocok screenshot user)",
                ZipUtil.toHex(pr.originalBytes).toUpperCase(), "010C01F85E4DC517FE4FBFA9");
        File patchedSoFile = new File(work, "libil2cpp-patched.so");
        ZipUtil.writeFile(patchedSoFile, soData);
        checkTrue("(a) patched .so tersimpan", WorkFileRecovery.isUsable(patchedSoFile));

        // SIMULASI EVICTION: sistem menghapus file split dari folder kerja
        // (persis laporan user: bundle/split_config.arm64_v8a.apk hilang).
        File deletedSplit = layout.soSourceApk;
        checkTrue("(a) hapus split (simulasi eviction)", deletedSplit.delete());
        checkTrue("(a) soSourceApk terdeteksi hilang",
                !WorkFileRecovery.isUsable(deletedSplit));

        // PEMULIHAN (logika yang dipakai doRebuild): ekstrak ulang dari
        // file .apks asli, petakan layout lagi.
        List<File> inner2 = WorkFileRecovery.extractInnerApks(bundleFile, bundleDir);
        WorkFileRecovery.BundleLayout layout2 =
                WorkFileRecovery.resolveBundleLayout(inner2, layout.soEntryName, layout.metadataEntryName);
        checkTrue("(a) pemulihan: soSourceApk bisa dipakai lagi",
                WorkFileRecovery.isUsable(layout2.soSourceApk));
        checkEqStr("(a) pemulihan: nama split sama",
                layout2.soSourceApk.getName(), "split_config.arm64_v8a.apk");
        checkTrue("(a) pemulihan: bundleBaseApk pulih",
                WorkFileRecovery.isUsable(layout2.bundleBaseApk));

        // Rebuild dengan .so patch memakai soSourceApk hasil pemulihan.
        byte[] patchedSo = ZipUtil.readFile(patchedSoFile);
        File outApk = new File(work, "rebuilt.apk");
        ApkRebuilder.rebuildApk(layout2.soSourceApk, patchedSo, layout2.soEntryName, outApk);
        checkTrue("(a) rebuild setelah pemulihan OK", WorkFileRecovery.isUsable(outApk));
        System.out.println("(a) rebuilt.apk: " + outApk.length() + " byte");

        // Verifikasi byte patch ada di APK hasil rebuild.
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(outApk);
        byte[] rebuiltSo = null;
        boolean hasMetaInf = false;
        for (ApkRebuilder.EntryData ed : entries) {
            if (ed.name.equals(layout2.soEntryName)) rebuiltSo = ed.data;
            if (ed.name.startsWith("META-INF/")) hasMetaInf = true;
        }
        checkTrue("(a) entry .so ada di rebuilt APK", rebuiltSo != null);
        checkTrue("(a) META-INF lama dibuang", !hasMetaInf);
        boolean patchOk = false;
        if (rebuiltSo != null && rebuiltSo.length > fileOffMoney + patch.length) {
            patchOk = true;
            for (int i = 0; i < patch.length; i++) {
                if (rebuiltSo[(int) fileOffMoney + i] != patch[i]) { patchOk = false; break; }
            }
        }
        checkTrue("(a) byte patch ada di rebuilt APK pada file offset get_Money", patchOk);

        // ---------- (c) migrasi cache lama -> lokasi baru ----------
        File oldDir = new File(work, "old-cache/il2cpp-work");
        File newDir = new File(work, "new-files/il2cpp-work");
        new File(oldDir, "bundle").mkdirs();
        ZipUtil.writeFile(new File(oldDir, "picked-game.apks"), "BUNDLE-PALSU".getBytes("UTF-8"));
        ZipUtil.writeFile(new File(oldDir, "libil2cpp.so"), "SO-PALSU".getBytes("UTF-8"));
        ZipUtil.writeFile(new File(oldDir, "bundle/base.apk"), "BASE-PALSU".getBytes("UTF-8"));
        List<String> moved = WorkFileRecovery.migrateWorkDir(oldDir, newDir);
        checkEq("(c) item dipindah", moved.size(), 3);
        checkTrue("(c) picked-game.apks pindah",
                new File(newDir, "picked-game.apks").exists());
        checkTrue("(c) libil2cpp.so pindah",
                new File(newDir, "libil2cpp.so").exists());
        checkTrue("(c) subfolder bundle/base.apk pindah",
                new File(newDir, "bundle/base.apk").exists());
        File[] oldLeft = oldDir.listFiles();
        checkTrue("(c) folder lama kosong", oldLeft == null || oldLeft.length == 0);
        List<String> moved2 = WorkFileRecovery.migrateWorkDir(oldDir, newDir);
        checkEq("(c) migrasi ulang: tidak ada yang dipindah", moved2.size(), 0);
        List<String> moved3 = WorkFileRecovery.migrateWorkDir(new File(work, "tidak-ada"), newDir);
        checkEq("(c) migrasi folder tidak ada: kosong", moved3.size(), 0);

        // Bersihkan folder kerja test (/tmp hanya 512 MB).
        deleteRecursively(work);

        System.out.println(failures == 0
                ? "RebuildRecoveryTest: ALL OK"
                : "RebuildRecoveryTest: " + failures + " FAILURES");
        if (failures > 0) System.exit(1);
    }
}

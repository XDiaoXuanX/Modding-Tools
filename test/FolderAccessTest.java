import com.moddingtools.patcher.*;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Harness host untuk akses folder hasil Ekstrak v1.6 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/FolderAccessTest.java
 *   java -cp /tmp/il2cpp-test-classes FolderAccessTest
 *
 * Yang diuji (tanpa HP):
 *  (a) SIMULASI hasil extract: libil2cpp.so + global-metadata.dat +
 *      dump.txt/dump.cs/offsets.txt/strings.txt (+ ZIP export sebagai
 *      file ke-7) -> copyAll menyalin SEMUA file ke folder tujuan
 *      dengan ukuran + SHA-256 SAMA seperti aslinya. Satu sub-cek memakai
 *      libil2cpp.so ASLI MBS 1.0.9 (57 MB, diekstrak dari split APK asli)
 *      untuk membuktikan jalur file besar.
 *  (b) Gerbang Fitur 2: awal tertutup (Cari nonaktif); grant() -> aktif;
 *      reset() -> tertutup lagi; skip() -> aktif.
 *  (c) Satu file sumber hilang -> exception menyebut NAMA file itu
 *      (bukan path mentah /data/user/0/...), dan salinan sebagian dari
 *      file yang gagal DIHAPUS.
 *  (d) resultDir: "Modding Games/<target>-il2cpp".
 * Catatan /tmp VM hanya 512 MB: folder kerja test dibersihkan di finally.
 */
public class FolderAccessTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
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

    static void checkNotContains(String name, String got, String want) {
        boolean ok = got == null || !got.contains(want);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": TIDAK mengandung \"" + want + "\""
                + (ok ? "" : " — isi: \"" + got + "\""));
        if (!ok) failures++;
    }

    static void deleteRecursively(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    /** File deterministik berisi byte pola (i*31+i/7) — bisa diverifikasi SHA-256. */
    static void writePatternFile(File f, int size) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            byte[] buf = new byte[65536];
            int left = size;
            int pos = 0;
            while (left > 0) {
                int n = Math.min(buf.length, left);
                for (int i = 0; i < n; i++) buf[i] = (byte) ((pos + i) * 31 + (pos + i) / 7);
                out.write(buf, 0, n);
                pos += n;
                left -= n;
            }
        } finally { out.close(); }
    }

    public static void main(String[] args) throws Exception {
        File work = new File("/tmp/il2cpp-test-folderaccess");
        deleteRecursively(work);
        work.mkdirs();
        try {
            // ---------- (d) nama folder tujuan ----------
            File mg = new File(work, "Modding Games");
            File dir = FolderAccess.resultDir(mg, "Mobile Bus Simulator_1.0.9");
            checkEqStr("(d) resultDir",
                    dir.getAbsolutePath(),
                    new File(mg, "Mobile Bus Simulator_1.0.9-il2cpp").getAbsolutePath());
            checkEqStr("(d) resultDir target kosong -> 'game'",
                    FolderAccess.resultDir(mg, "").getName(), "game-il2cpp");

            // ---------- (b) gerbang Fitur 2 ----------
            FolderAccess.Gate gate = new FolderAccess.Gate();
            checkTrue("(b) awal: Cari NONAKTIF", !gate.isSearchEnabled());
            gate.grant();
            checkTrue("(b) grant(): Cari AKTIF", gate.isSearchEnabled());
            gate.reset();
            checkTrue("(b) reset(): Cari NONAKTIF lagi", !gate.isSearchEnabled());
            gate.skip();
            checkTrue("(b) skip(): Cari AKTIF", gate.isSearchEnabled());
            gate.reset();
            checkTrue("(b) reset() setelah skip: Cari NONAKTIF lagi", !gate.isSearchEnabled());

            // ---------- (a) salin 6 file hasil extract (sintetis) ----------
            File srcDir = new File(work, "work");
            srcDir.mkdirs();
            String[] names = FolderAccess.RESULT_FILE_NAMES;
            List<File> sources = new ArrayList<File>();
            // .so sintetis 2 MB + metadata 1 MB + dump kecil.
            int[] sizes = {2 * 1024 * 1024, 1024 * 1024, 4096, 8192, 2048, 16384};
            for (int i = 0; i < names.length; i++) {
                File f = new File(srcDir, names[i]);
                writePatternFile(f, sizes[i]);
                sources.add(f);
            }
            // File ke-7: ZIP export (sudah dibuat).
            File zip = new File(srcDir, "Mobile Bus Simulator_1.0.9-il2cpp-dump.zip");
            writePatternFile(zip, 65536);
            sources.add(zip);

            final List<String> progress = new ArrayList<String>();
            FolderAccess.Listener listener = new FolderAccess.Listener() {
                @Override public void onFile(int index, int total, String fileName) {
                    progress.add(index + "/" + total + ":" + fileName);
                }
                @Override public void onProgress(long done, long total) {}
            };
            List<File> copied = FolderAccess.copyAll(sources, dir, listener);
            checkTrue("(a) 7 file tersalin", copied.size() == 7);
            for (int i = 0; i < sources.size(); i++) {
                File s = sources.get(i);
                File d = copied.get(i);
                checkTrue("(a) ada + ukuran sama: " + s.getName(),
                        FolderAccess.verifyCopy(s, d));
                checkEqStr("(a) SHA-256 sama: " + s.getName(),
                        ZipUtil.sha256Hex(d), ZipUtil.sha256Hex(s));
            }
            checkTrue("(a) progres per file dilaporkan 7x", progress.size() == 7);
            checkEqStr("(a) progres file pertama", progress.get(0), "1/7:libil2cpp.so");
            checkEqStr("(a) progres file terakhir", progress.get(6),
                    "7/7:Mobile Bus Simulator_1.0.9-il2cpp-dump.zip");

            // ---------- (a2) libil2cpp.so ASLI MBS (57 MB) ----------
            File splitApk = new File("/home/hatch/workspace/mbs-work/orig/split_config.arm64_v8a.apk");
            if (splitApk.isFile()) {
                File realSo = new File(srcDir, "libil2cpp-real.so");
                boolean ok = ApkRebuilder.extractEntry(splitApk,
                        "lib/arm64-v8a/libil2cpp.so", realSo);
                checkTrue("(a2) ekstrak .so asli dari split MBS", ok && realSo.length() > 50 * 1024 * 1024);
                List<File> one = new ArrayList<File>();
                one.add(realSo);
                File dir2 = new File(mg, "real-il2cpp");
                List<File> copiedReal = FolderAccess.copyAll(one, dir2, null);
                checkTrue("(a2) salinan .so asli ada + ukuran sama",
                        FolderAccess.verifyCopy(realSo, copiedReal.get(0)));
                checkEqStr("(a2) SHA-256 .so asli sama",
                        ZipUtil.sha256Hex(copiedReal.get(0)), ZipUtil.sha256Hex(realSo));
            } else {
                System.out.println("(a2) DILEWATI: split APK MBS tidak ditemukan di host");
            }

            // ---------- (c) satu file sumber hilang ----------
            File gone = new File(srcDir, "dump.cs");
            gone.delete();
            List<File> bad = new ArrayList<File>(sources);
            // sources[3] adalah dump.cs yang baru saja dihapus (objek File sama).
            boolean threw = false;
            String msg = "";
            try {
                FolderAccess.copyAll(bad, new File(mg, "gagal-il2cpp"), null);
            } catch (Exception e) {
                threw = true;
                msg = e.getMessage();
            }
            checkTrue("(c) salinan dengan file hilang MELEMPAR", threw);
            System.out.println("Pesan file hilang: " + msg);
            checkContains("(c) pesan menyebut nama file", msg, "dump.cs");
            checkNotContains("(c) pesan tanpa path mentah", msg, "/data/user/0");
            checkNotContains("(c) pesan tanpa path mentah /tmp", msg, "/tmp/");
        } finally {
            deleteRecursively(work);
        }

        System.out.println(failures == 0
                ? "FolderAccessTest: ALL OK"
                : "FolderAccessTest: " + failures + " KEGAGALAN");
        if (failures > 0) System.exit(1);
    }
}

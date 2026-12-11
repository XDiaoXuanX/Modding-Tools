import com.moddingtools.patcher.*;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Harness host untuk lokasi simpan yang JUJUR v1.9 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes src/com/moddingtools/patcher/SaveLocation.java \
 *         src/com/moddingtools/patcher/ApkRebuilder.java \
 *         src/com/moddingtools/patcher/ZipUtil.java test/SaveLocationTest.java
 *   java -cp /tmp/il2cpp-test-classes SaveLocationTest
 *
 * Yang diuji (tanpa HP):
 *  (a) SIMPAN LANGSUNG: saveDirect menyalin file -> file ADA di path yang
 *      dikembalikan + ukuran SAMA dengan sumber + locationText adalah
 *      path absolut ASLI (bukan path palsu). Ukuran hasil salah -> throw.
 *  (b) JALUR SAF: forSaf dengan tree URI "Modding Games" -> locationText
 *      "Modding Games/<nama>" (nama folder ASLI, bukan path absolut palsu);
 *      tree URI folder LAIN ("Download") -> locationText "Download/<nama>";
 *      ukuran SAF berbeda -> throw menyebut NAMA file (bukan path mentah).
 *      folderNameFromTreeUri: primary%3A... ter-decode, tanpa colon, null.
 *  (c) PENDING-SAVE: set -> hasPending; take -> mengembalikan pending
 *      (kind + sumber benar) DAN mengosongkan store (take kedua = null,
 *      jadi retry tidak jalan dua kali); peek/clear.
 */
public class SaveLocationTest {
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

    static void writeFile(File f, int size, byte fill) throws Exception {
        FileOutputStream out = new FileOutputStream(f);
        try {
            byte[] buf = new byte[8192];
            java.util.Arrays.fill(buf, fill);
            int left = size;
            while (left > 0) {
                int n = Math.min(buf.length, left);
                out.write(buf, 0, n);
                left -= n;
            }
        } finally {
            out.close();
        }
    }

    public static void main(String[] args) throws Exception {
        File work = new File("/tmp/savelocation-test");
        deleteRec(work);
        work.mkdirs();
        try {
            // ---------- (a) simpan langsung ----------
            File src = new File(work, "game-mod-split_config.arm64_v8a.apk");
            writeFile(src, 123456, (byte) 0x5A);
            File destDir = new File(work, "Modding Games");
            final long[] lastPct = new long[]{-1};
            SaveLocation.SavedFile saved = SaveLocation.saveDirect(src, destDir,
                    "game-mod.apk", new ApkRebuilder.ProgressListener() {
                        @Override public void onProgress(long done, long total) {
                            lastPct[0] = total <= 0 ? 0 : done * 100 / total;
                        }
                    });
            checkTrue("(a) hasil langsung: file ada di path yang dikembalikan",
                    saved.file != null && saved.file.exists());
            checkTrue("(a) hasil langsung: ukuran sama dengan sumber",
                    saved.file != null && saved.file.length() == src.length());
            checkEqStr("(a) hasil langsung: locationText = path absolut asli",
                    saved.locationText, new File(destDir, "game-mod.apk").getAbsolutePath());
            checkTrue("(a) hasil langsung: isDirect, bukan SAF",
                    saved.isDirect() && !saved.isSaf());
            checkTrue("(a) progres listener mencapai 100%",
                    lastPct[0] == 100);
            checkTrue("(a) sumber tidak berubah (ukuran tetap)",
                    src.length() == 123456);

            // Salinan dengan ukuran dirusak -> saveDirect harus throw.
            // (Simulasi: tulis ulang dst lebih pendek, lalu panggil ulang
            //  dengan src yang sama tapi dest sudah ada — saveDirect
            //  menimpa penuh, jadi uji verifikasi lewat forSaf di bawah;
            //  di sini pastikan sumber hilang -> throw menyebut nama file.)
            boolean threwMissing = false;
            try {
                SaveLocation.saveDirect(new File(work, "tidak-ada.apk"), destDir, "x.apk", null);
            } catch (Exception e) {
                threwMissing = e.getMessage() != null && e.getMessage().contains("tidak-ada.apk");
            }
            checkTrue("(a) sumber hilang -> throw menyebut NAMA file", threwMissing);

            // ---------- (b) jalur SAF ----------
            String treeMg = "content://com.android.externalstorage.documents/tree/primary%3AModding%20Games";
            checkEqStr("(b) nama folder dari tree URI Modding Games",
                    SaveLocation.folderNameFromTreeUri(treeMg), "Modding Games");
            SaveLocation.SavedFile saf = SaveLocation.forSaf(
                    "content://com.android.externalstorage.documents/document/primary%3AModding%20Games%2Fgame-mod.apk",
                    SaveLocation.folderNameFromTreeUri(treeMg),
                    "game-mod.apk", 123456, 123456);
            checkTrue("(b) hasil SAF: file == null (tidak ada File palsu)",
                    saf.file == null);
            checkTrue("(b) hasil SAF: isSaf, safUri tersimpan",
                    saf.isSaf() && saf.safUri != null && saf.safUri.length() > 0);
            checkEqStr("(b) hasil SAF: locationText = NAMA FOLDER ASLI + nama file",
                    saf.locationText, "Modding Games/game-mod.apk");
            checkTrue("(b) hasil SAF: locationText BUKAN path absolut palsu",
                    !saf.locationText.startsWith("/storage/"));

            String treeDl = "content://com.android.externalstorage.documents/tree/primary%3ADownload";
            SaveLocation.SavedFile safDl = SaveLocation.forSaf(
                    "content://com.android.externalstorage.documents/document/primary%3ADownload%2Fgame-mod.apk",
                    SaveLocation.folderNameFromTreeUri(treeDl),
                    "game-mod.apk", 123456, 123456);
            checkEqStr("(b) folder LAIN dipilih -> locationText menyebut folder itu",
                    safDl.locationText, "Download/game-mod.apk");

            boolean threwSize = false;
            try {
                SaveLocation.forSaf("content://x/doc/1", "Modding Games",
                        "game-mod.apk", 123456, 999);
            } catch (Exception e) {
                threwSize = e.getMessage() != null && e.getMessage().contains("game-mod.apk");
            }
            checkTrue("(b) ukuran SAF berbeda -> throw menyebut NAMA file", threwSize);

            boolean threwZero = false;
            try {
                SaveLocation.forSaf("content://x/doc/1", "Modding Games",
                        "game-mod.apk", 123456, 0);
            } catch (Exception e) {
                threwZero = e.getMessage() != null && e.getMessage().contains("game-mod.apk");
            }
            checkTrue("(b) SAF 0 byte -> throw menyebut NAMA file", threwZero);

            checkEqStr("(b) docId tanpa colon -> dipakai utuh",
                    SaveLocation.folderNameFromTreeDocumentId("Modding Games"), "Modding Games");
            checkEqStr("(b) tree URI null -> \"\"",
                    SaveLocation.folderNameFromTreeUri(null), "");
            checkEqStr("(b) tree URI tanpa /tree/ -> decode docId",
                    SaveLocation.folderNameFromTreeUri("primary%3ADownload"), "Download");

            // ---------- (c) pending-save ----------
            SaveLocation.PendingSaveStore store = new SaveLocation.PendingSaveStore();
            checkTrue("(c) awal: tidak ada pending", !store.hasPending());
            SaveLocation.PendingSave p = new SaveLocation.PendingSave(
                    SaveLocation.PendingSave.KIND_SAVE_MOD,
                    "/tmp/work/signed.apk", "game-mod.apk");
            checkTrue("(c) pending valid", p.isValid());
            store.set(p);
            checkTrue("(c) setelah set: hasPending", store.hasPending());
            checkTrue("(c) peek tidak mengosongkan",
                    store.peek() == p && store.hasPending());
            SaveLocation.PendingSave taken = store.take();
            checkTrue("(c) take: kind + sumber + nama benar",
                    taken != null
                            && SaveLocation.PendingSave.KIND_SAVE_MOD.equals(taken.kind)
                            && "/tmp/work/signed.apk".equals(taken.srcPath)
                            && "game-mod.apk".equals(taken.displayName));
            checkTrue("(c) take: store kosong (retry tidak jalan 2x)",
                    !store.hasPending() && store.take() == null);
            store.set(new SaveLocation.PendingSave(
                    SaveLocation.PendingSave.KIND_FOLDER_ACCESS, "", "game"));
            checkTrue("(c) folder_access valid tanpa srcPath",
                    store.peek() != null && store.peek().isValid());
            store.clear();
            checkTrue("(c) clear: tidak ada pending", !store.hasPending());
            checkTrue("(c) pending tanpa kind tidak valid",
                    !new SaveLocation.PendingSave(null, "/x", "y").isValid());
        } finally {
            deleteRec(work);
        }
        System.out.println(failures == 0 ? "SaveLocationTest: ALL OK"
                : "SaveLocationTest: " + failures + " FAIL");
        if (failures > 0) System.exit(1);
    }

    static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRec(k);
        }
        f.delete();
    }
}
